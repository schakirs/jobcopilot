package io.github.schakirs.jobcopilot.labs.ollama;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Thin client for Ollama's {@code POST /api/chat}, written with RestClient and no AI framework,
 * to see exactly what goes over the wire. Spring AI's {@code ChatModel} will hide this from module 3.
 */
public final class OllamaClient {

    /** A local model can take minutes to answer, above all the first call, which loads it into memory. */
    private static final Duration READ_TIMEOUT = Duration.ofMinutes(5);

    private final RestClient restClient;
    private final String model;

    public OllamaClient(OllamaConfig config) {
        this(config, RestClient.builder().requestFactory(jdkRequestFactory()));
    }

    /** Takes a builder so that tests can bind a mock server to it. */
    OllamaClient(OllamaConfig config, RestClient.Builder builder) {
        Objects.requireNonNull(config, "config");
        this.model = config.model();
        this.restClient = builder.baseUrl(config.baseUrl()).build();
    }

    public String model() {
        return model;
    }

    public ChatResult chat(List<Message> messages, Options options) {
        return chat(messages, options, null);
    }

    /**
     * Same call, with a JSON schema in Ollama's {@code format} field: the server constrains the decoding,
     * token by token, so that the answer is valid JSON matching the schema (form, not content).
     */
    public ChatResult chat(List<Message> messages, Options options, JsonNode schema) {
        ChatRequest request = new ChatRequest(model, List.copyOf(messages), false, options, schema);
        ChatResponse response = restClient.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(ChatResponse.class);
        if (response == null) {
            throw new IllegalStateException("Empty answer from Ollama");
        }
        return ChatResult.from(response);
    }

    private static JdkClientHttpRequestFactory jdkRequestFactory() {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}
