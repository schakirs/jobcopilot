package io.github.schakirs.jobcopilot.offers;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import io.github.schakirs.jobcopilot.platform.RecordOutputConverter;
import io.github.schakirs.jobcopilot.platform.TokenUsageAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Extracts a {@link JobOffer} from the text of an offer with the local model.
 * Job offers are public data, but the local model stays the default until JC-3.6 measures the cloud one.
 *
 * <p>What the module 2 labs did by hand (provider format, parsing, bounded retry) is now done by Spring AI:
 * {@code entity()} parses the answer, {@code useProviderStructuredOutput()} sends the schema as Ollama's
 * {@code format}, and {@code validateSchema()} adds the StructuredOutputValidationAdvisor, which asks the model
 * again when the JSON does not match the schema. The schema itself is still ours ({@link RecordOutputConverter}),
 * and so are the business rules ({@link JobOfferRules}).
 */
@Component
class OfferExtractor {

    static final String PROMPT_VERSION = "extract-offer.v3";

    private final ChatClient chatClient;
    private final RecordOutputConverter<JobOffer> converter = new RecordOutputConverter<>(JobOffer.class);
    private final String systemPrompt = load("prompts/" + PROMPT_VERSION + ".md");
    private final String offerMessage = load("prompts/offer-message.v1.md");

    OfferExtractor(@Qualifier("localClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    JobOffer extract(String offerText) {
        // No template parameters on purpose: the prompt holds JSON examples whose braces a template engine would read.
        // The offer goes in the user message, between <offre> tags, so the model can tell data from instructions.
        return chatClient.prompt()
                .system(systemPrompt)
                .user(offerMessage.replace("{{offre}}", offerText.strip()))
                .advisors(a -> a.param(TokenUsageAdvisor.FEATURE, "offers"))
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
