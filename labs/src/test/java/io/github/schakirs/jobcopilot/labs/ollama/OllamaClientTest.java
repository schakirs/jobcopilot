package io.github.schakirs.jobcopilot.labs.ollama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Unit test without Ollama: a mock HTTP server checks the request we send and replays a recorded answer. */
class OllamaClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final OllamaClient client = new OllamaClient(new OllamaConfig("http://ollama.test", "test-model"), builder);

    @Test
    void sends_a_non_streamed_chat_request_and_reads_the_token_counters() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "model": "test-model",
                          "stream": false,
                          "messages": [
                            {"role": "system", "content": "Réponds en une phrase."},
                            {"role": "user", "content": "Résume cette offre."}
                          ],
                          "options": {"temperature": 0.0, "num_predict": 50}
                        }""", true))
                .andRespond(withSuccess("""
                        {
                          "model": "test-model",
                          "message": {"role": "assistant", "content": "Une offre de développeur Java."},
                          "done_reason": "stop",
                          "done": true,
                          "total_duration": 2000000000,
                          "load_duration": 500000000,
                          "prompt_eval_count": 42,
                          "prompt_eval_duration": 100000000,
                          "eval_count": 12,
                          "eval_duration": 1200000000
                        }""", MediaType.APPLICATION_JSON));

        ChatResult result = client.chat(
                List.of(Message.system("Réponds en une phrase."), Message.user("Résume cette offre.")),
                Options.temperature(0).withNumPredict(50));

        server.verify();
        assertThat(result.content()).isEqualTo("Une offre de développeur Java.");
        assertThat(result.inputTokens()).isEqualTo(42);
        assertThat(result.outputTokens()).isEqualTo(12);
        assertThat(result.doneReason()).isEqualTo("stop");
        assertThat(result.load()).isEqualTo(Duration.ofMillis(500));
        assertThat(result.tokensPerSecond()).isEqualTo(10.0);
    }

    @Test
    void omits_options_left_to_the_model_default() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(content().json("""
                        {"options": {"temperature": 1.0}}""", false))
                .andExpect(request -> assertThat(request.getBody().toString()).doesNotContain("num_predict", "seed"))
                .andRespond(withSuccess("""
                        {"message": {"role": "assistant", "content": "ok"}, "done_reason": "stop",
                         "prompt_eval_count": 1, "eval_count": 1,
                         "total_duration": 1, "load_duration": 0, "eval_duration": 1}""",
                        MediaType.APPLICATION_JSON));

        client.chat(List.of(Message.user("ping")), Options.temperature(1));

        server.verify();
    }

    @Test
    void sends_the_json_schema_in_the_format_field() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(content().json("""
                        {
                          "model": "test-model",
                          "stream": false,
                          "messages": [{"role": "user", "content": "Extrais l'offre."}],
                          "options": {"temperature": 0.0},
                          "format": {"type": "object", "properties": {"title": {"type": "string"}}}
                        }""", true))
                .andRespond(withSuccess("""
                        {"model": "test-model", "message": {"role": "assistant", "content": "{\\"title\\": \\"Dev\\"}"},
                         "done_reason": "stop", "done": true, "total_duration": 1, "load_duration": 0,
                         "prompt_eval_count": 10, "eval_count": 5, "eval_duration": 1}""", MediaType.APPLICATION_JSON));
        JsonNode schema = JsonMapper.shared().readTree("""
                {"type": "object", "properties": {"title": {"type": "string"}}}""");

        ChatResult result = client.chat(List.of(Message.user("Extrais l'offre.")), Options.temperature(0), schema);

        server.verify();
        assertThat(result.content()).isEqualTo("{\"title\": \"Dev\"}");
    }
}
