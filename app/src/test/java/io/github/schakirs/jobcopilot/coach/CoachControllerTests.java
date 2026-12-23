package io.github.schakirs.jobcopilot.coach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import reactor.core.publisher.Flux;

/**
 * The coach with a simulated model and a real Postgres: what matters is what the model receives
 * (system prompt, history) and what is stored.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class CoachControllerTests {

    private static final String CONVERSATION = "0b7c2f1e-5d4a-4c3b-9a8e-1f2d3c4b5a69";
    private static final String OTHER_CONVERSATION = "9e8d7c6b-5a49-4382-a1b0-c9d8e7f6a5b4";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoBean
    OllamaChatModel model;

    @BeforeEach
    void simulateTheModel() {
        jdbc.sql("delete from spring_ai_chat_memory").update();
        when(model.getOptions()).thenReturn(OllamaChatOptions.builder().build());
        when(model.call(any(Prompt.class))).thenReturn(answer("Question 1 : pourquoi Spring AI ?", 300, 40));
    }

    @Test
    void sendsTheSystemPromptAndTheHistoryOfTheSameConversation() {
        assertThat(chat(CONVERSATION, "Bonjour, je suis prêt.")).hasStatusOk();
        assertThat(chat(CONVERSATION, "Pour la portabilité entre fournisseurs.")).hasStatusOk();

        ArgumentCaptor<Prompt> prompts = ArgumentCaptor.forClass(Prompt.class);
        verify(model, atLeastOnce()).call(prompts.capture());
        List<Message> second = prompts.getValue().getInstructions();
        assertThat(second.getFirst().getMessageType()).isEqualTo(MessageType.SYSTEM);
        assertThat(second.getFirst().getText()).contains("trame en 5 temps");
        assertThat(second).extracting(Message::getText).containsSubsequence(
                "Bonjour, je suis prêt.", "Question 1 : pourquoi Spring AI ?", "Pour la portabilité entre fournisseurs.");

        assertThat(storedMessages(CONVERSATION)).isEqualTo(4);
        assertThat(storedMessages(OTHER_CONVERSATION)).isZero();
    }

    @Test
    void createsAConversationIdWhenTheClientHasNone() {
        assertThat(mvc.post().uri("/api/coach/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Bonjour\"}"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.conversationId", v -> v.assertThat().asString().hasSize(36))
                .hasPathSatisfying("$.answer", v -> v.assertThat().isEqualTo("Question 1 : pourquoi Spring AI ?"));
    }

    @Test
    void streamsTheAnswerAndStoresItOnceComplete() throws Exception {
        when(model.stream(any(Prompt.class))).thenReturn(Flux.just(answer("Question "), answer("2 : "), answer("la mémoire ?")));

        MvcTestResult result = mvc.post().uri("/api/coach/stream").contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .content("{\"conversationId\": \"%s\", \"message\": \"Suivante\"}".formatted(CONVERSATION))
                .exchange();

        assertThat(result).hasStatusOk().hasHeader(CoachController.CONVERSATION_HEADER, CONVERSATION);
        // SSE is always UTF-8 (the spec says so), but text/event-stream carries no charset: decode it explicitly
        assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("data:Question ", "data:2 : ", "data:la mémoire ?");
        assertThat(storedMessages(CONVERSATION)).isEqualTo(2);
    }

    @Test
    void publishesTheTokensOfTheCoachInTheActuator() {
        assertThat(chat(CONVERSATION, "Bonjour")).hasStatusOk();

        assertThat(mvc.get().uri("/actuator/metrics/jobcopilot.tokens?tag=feature:coach&tag=type:input&tag=client:local"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.measurements[0].value", v -> v.assertThat().asNumber().satisfies(
                        n -> assertThat(n.doubleValue()).isGreaterThanOrEqualTo(300)));
    }

    @Test
    void rejectsAnInvalidConversationId() {
        assertThat(chat("pas-un-uuid", "Bonjour")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private MvcTestResult chat(String conversationId, String message) {
        return mvc.post().uri("/api/coach/chat").contentType(MediaType.APPLICATION_JSON)
                .content("{\"conversationId\": \"%s\", \"message\": \"%s\"}".formatted(conversationId, message))
                .exchange();
    }

    private long storedMessages(String conversationId) {
        return jdbc.sql("select count(*) from spring_ai_chat_memory where conversation_id = ?")
                .param(conversationId).query(Long.class).single();
    }

    private static ChatResponse answer(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    private static ChatResponse answer(String text, int input, int output) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))),
                ChatResponseMetadata.builder().model("llama3.1:8b").usage(new DefaultUsage(input, output)).build());
    }
}
