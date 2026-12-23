package io.github.schakirs.jobcopilot.coach;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import io.github.schakirs.jobcopilot.platform.TokenUsageAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Chat with the interview coach. The client keeps the conversation id: the first call can leave it out,
 * the server creates one and returns it (in the body for /chat, in the {@value #CONVERSATION_HEADER} header for /stream).
 */
@RestController
@RequestMapping("/api/coach")
class CoachController {

    static final String CONVERSATION_HEADER = "X-Conversation-Id";

    private final ChatClient coachClient;

    CoachController(@Qualifier("coachClient") ChatClient coachClient) {
        this.coachClient = coachClient;
    }

    @PostMapping("/chat")
    CoachReply chat(@Valid @RequestBody CoachMessage message) {
        String conversationId = message.conversationIdOrNew();
        String answer = prompt(conversationId, message.message()).call().content();
        return new CoachReply(conversationId, answer);
    }

    /** Server-Sent Events: the answer arrives token by token, the memory stores it once the stream is complete. */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    ResponseEntity<Flux<String>> stream(@Valid @RequestBody CoachMessage message) {
        String conversationId = message.conversationIdOrNew();
        return ResponseEntity.ok()
                .header(CONVERSATION_HEADER, conversationId)
                .body(prompt(conversationId, message.message()).stream().content());
    }

    private ChatClient.ChatClientRequestSpec prompt(String conversationId, String text) {
        return coachClient.prompt()
                .user(text)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param(TokenUsageAdvisor.FEATURE, "coach"));
    }

    record CoachMessage(
            @Pattern(regexp = "[0-9a-fA-F-]{36}", message = "doit être un UUID") String conversationId,
            @NotBlank @Size(max = 8_000) String message) {

        String conversationIdOrNew() {
            return conversationId != null ? conversationId : UUID.randomUUID().toString();
        }
    }

    record CoachReply(String conversationId, String answer) {
    }
}
