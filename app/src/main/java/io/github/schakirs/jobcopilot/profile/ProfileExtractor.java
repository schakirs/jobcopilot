package io.github.schakirs.jobcopilot.profile;

import io.github.schakirs.jobcopilot.platform.RecordOutputConverter;
import io.github.schakirs.jobcopilot.platform.TokenUsageAdvisor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Extracts a {@link CandidateProfile} from the text of a resume. A resume is personal data: only the local client is
 * injected here, and nothing in this module knows the cloud one.
 */
@Component
class ProfileExtractor {

    static final String PROMPT_VERSION = "extract-profile.v1";

    /** Context window in tokens: prompt, resume and answer must all fit. */
    private static final int CONTEXT_WINDOW = 8192;

    private final ChatClient chatClient;
    private final RecordOutputConverter<CandidateProfile> converter = new RecordOutputConverter<>(CandidateProfile.class);
    private final String systemPrompt = load("prompts/" + PROMPT_VERSION + ".md");
    private final String cvMessage = load("prompts/cv-message.v1.md");

    ProfileExtractor(@Qualifier("localClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    CandidateProfile extract(String cvText) {
        return chatClient.prompt()
                // Ollama cuts a prompt that is too long without saying so: truncate(false) makes it fail instead
                .options(OllamaChatOptions.builder().numCtx(CONTEXT_WINDOW).truncate(false))
                .system(systemPrompt)
                .user(cvMessage.replace("{{cv}}", cvText))
                .advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "profile"))
                .call()
                .entity(converter, spec -> spec.useProviderStructuredOutput().validateSchema());
    }

    private static String load(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Prompt not found: " + path, e);
        }
    }
}
