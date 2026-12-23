package io.github.schakirs.jobcopilot.platform;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.Ordered;
import reactor.core.publisher.Flux;

/**
 * Counts the tokens of every model call and times it, in Micrometer:
 * {@code jobcopilot.tokens} (tags {@code type=input|output}, {@code model}, {@code client}, {@code feature})
 * and {@code jobcopilot.llm.latency}.
 *
 * <p>Spring AI already publishes {@code gen_ai.client.token.usage} per model. This advisor adds what the business
 * needs to read a bill: which client (local or cloud) and which feature (offers, coach) spent the tokens.
 * A caller names its feature with {@code .advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "offers"))}.
 */
public final class TokenUsageAdvisor implements CallAdvisor, StreamAdvisor {

    /** Advisor parameter naming the feature that makes the call. */
    public static final String FEATURE = "jobcopilot.feature";

    /**
     * Advisors form an onion: the smallest order sees the request first and the response last.
     * StructuredOutputValidationAdvisor (order {@code LOWEST_PRECEDENCE - 2000}) calls the rest of the chain again
     * when the JSON is invalid. Placed inside it, this advisor runs once per model call: the latency timer counts
     * every call actually made, and each call's tokens are added up. Placed outside, it would run once per request
     * and time the whole request, retries included. Measured on Spring AI 2.0.4: the token total is the same in both
     * places, because the validation advisor sums the usage of its attempts in the response it returns.
     * The model call itself is last ({@code LOWEST_PRECEDENCE}).
     */
    static final int ORDER = Ordered.LOWEST_PRECEDENCE - 1000;

    private static final String UNKNOWN = "unknown";

    private final MeterRegistry registry;
    private final String client;

    public TokenUsageAdvisor(MeterRegistry registry, String client) {
        this.registry = registry;
        this.client = client;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        long start = System.nanoTime();
        ChatClientResponse response = chain.nextCall(request);
        record(request, response.chatResponse(), System.nanoTime() - start);
        return response;
    }

    /** In a stream, the usage comes with the last chunk: keep the last one that carries it, record at the end. */
    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        long start = System.nanoTime();
        AtomicReference<ChatResponse> withUsage = new AtomicReference<>();
        return chain.nextStream(request)
                .doOnNext(response -> {
                    if (hasUsage(response.chatResponse())) {
                        withUsage.set(response.chatResponse());
                    }
                })
                .doOnComplete(() -> record(request, withUsage.get(), System.nanoTime() - start));
    }

    private void record(ChatClientRequest request, ChatResponse response, long nanos) {
        String feature = String.valueOf(request.context().getOrDefault(FEATURE, UNKNOWN));
        String model = response == null || isBlank(response.getMetadata().getModel())
                ? UNKNOWN : response.getMetadata().getModel();
        Timer.builder("jobcopilot.llm.latency")
                .tags("model", model, "client", client, "feature", feature)
                .register(registry)
                .record(Duration.ofNanos(nanos));
        if (hasUsage(response)) {
            Usage usage = response.getMetadata().getUsage();
            count("input", usage.getPromptTokens(), model, feature);
            count("output", usage.getCompletionTokens(), model, feature);
        }
    }

    private void count(String type, Integer tokens, String model, String feature) {
        if (tokens != null && tokens > 0) {
            registry.counter("jobcopilot.tokens", "type", type, "model", model, "client", client, "feature", feature)
                    .increment(tokens);
        }
    }

    private static boolean hasUsage(ChatResponse response) {
        return response != null && response.getMetadata().getUsage() != null
                && response.getMetadata().getUsage().getTotalTokens() != null
                && response.getMetadata().getUsage().getTotalTokens() > 0;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String getName() {
        return "tokenUsage";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
