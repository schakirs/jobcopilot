package io.github.schakirs.jobcopilot.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

class TokenUsageAdvisorTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final ChatModel model = mock(ChatModel.class);
    private final ChatClient client = ChatClientsConfiguration.client(model, registry, "local");

    @BeforeEach
    void defaultOptions() {
        when(model.getOptions()).thenReturn(ChatOptions.builder().build());
    }

    @Test
    void countsInputAndOutputTokensPerModelClientAndFeature() {
        when(model.call(any(Prompt.class))).thenReturn(response("Bonjour", 120, 30));

        client.prompt().user("Salut").advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "coach")).call().content();
        client.prompt().user("Encore").advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "coach")).call().content();

        assertThat(tokens("input", "coach")).isEqualTo(240);
        assertThat(tokens("output", "coach")).isEqualTo(60);
        assertThat(registry.get("jobcopilot.llm.latency").tag("feature", "coach").timer().count()).isEqualTo(2);
    }

    @Test
    void namesTheFeatureUnknownWhenTheCallerGivesNone() {
        when(model.call(any(Prompt.class))).thenReturn(response("Bonjour", 10, 5));

        client.prompt().user("Salut").call().content();

        assertThat(tokens("input", "unknown")).isEqualTo(10);
    }

    @Test
    void countsAStreamOnceWithTheUsageOfItsLastChunk() {
        when(model.stream(any(Prompt.class))).thenReturn(Flux.just(
                response("Bon", 0, 0), response("jour", 0, 0), response("", 80, 12)));

        List<String> chunks = client.prompt().user("Salut")
                .advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "coach"))
                .stream().content().collectList().block();

        assertThat(chunks).contains("Bon", "jour");
        assertThat(tokens("input", "coach")).isEqualTo(80);
        assertThat(tokens("output", "coach")).isEqualTo(12);
    }

    private double tokens(String type, String feature) {
        return registry.get("jobcopilot.tokens")
                .tags("type", type, "model", "llama3.1:8b", "client", "local", "feature", feature)
                .counter().count();
    }

    static ChatResponse response(String text, int input, int output) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))),
                ChatResponseMetadata.builder().model("llama3.1:8b").usage(new DefaultUsage(input, output)).build());
    }
}
