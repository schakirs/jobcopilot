package io.github.schakirs.jobcopilot.labs;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.extraction.ExtractionPrompts;
import io.github.schakirs.jobcopilot.labs.extraction.ExtractionResult;
import io.github.schakirs.jobcopilot.labs.extraction.OfferExtractor;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaClient;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaConfig;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * JC-2.3: extract the 20 reference offers with prompt v1, Ollama structured output and validation with retry.
 * Prints each extraction; comparing them with the expected JSON is JC-2.4.
 * Needs a local Ollama: ./mvnw -pl labs test -Pllm -Dtest=OfferExtractionLab
 */
@Tag("llm")
class OfferExtractionLab {

    private static final int OFFER_COUNT = 20;

    private final OllamaClient ollama = new OllamaClient(OllamaConfig.fromEnv());
    private final ExtractionPrompts prompts = new ExtractionPrompts("extract-offer.v1",
            LabResources.read("prompts/extract-offer.v1.md"),
            LabResources.read("prompts/extract-offer-correction.v1.md"));
    private final OfferExtractor extractor = new OfferExtractor(ollama::chat, prompts);

    @Test
    void extracts_the_reference_offers() {
        System.out.printf("%nModèle : %s, prompt : %s%n", ollama.model(), prompts.version());
        int succeeded = 0;
        int calls = 0;
        long inputTokens = 0;
        for (int i = 1; i <= OFFER_COUNT; i++) {
            String id = "offer-%02d".formatted(i);
            long start = System.nanoTime();
            ExtractionResult result = extractor.extract(LabResources.read("offers/reference/" + id + ".txt"));
            long seconds = (System.nanoTime() - start) / 1_000_000_000;

            System.out.printf("%n=== %s : %s en %d tentative(s), %d s, %d tokens en entrée%n", id,
                    result.succeeded() ? "OK" : "ÉCHEC", result.attempts(), seconds, result.usage().inputTokens());
            System.out.println(result.succeeded()
                    ? JsonMapper.shared().writerWithDefaultPrettyPrinter().writeValueAsString(result.offer())
                    : String.join("\n", result.errors()));
            succeeded += result.succeeded() ? 1 : 0;
            calls += result.attempts();
            inputTokens += result.usage().inputTokens();
        }
        System.out.printf("%nBilan : %d/%d extractions valides, %d appels au modèle, %d tokens en entrée au total%n",
                succeeded, OFFER_COUNT, calls, inputTokens);

        assertThat(succeeded).as("valid extractions").isPositive();
    }
}
