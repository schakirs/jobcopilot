package io.github.schakirs.jobcopilot.labs;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.extraction.ExtractionPrompts;
import io.github.schakirs.jobcopilot.labs.extraction.ExtractionResult;
import io.github.schakirs.jobcopilot.labs.extraction.ExtractionRun;
import io.github.schakirs.jobcopilot.labs.extraction.OfferExtractor;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaClient;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * JC-2.3 and JC-2.4: extract the 20 reference offers with one prompt version, Ollama structured output and validation
 * with retry, then save the run in {@code labs/results/<model>/<prompt>.json}. {@code ScoreReportTest} scores it.
 * Needs a local Ollama: ./mvnw -pl labs test -Pllm -Dtest=OfferExtractionLab -Dprompt=extract-offer.v2
 */
@Tag("llm")
class OfferExtractionLab {

    private static final int OFFER_COUNT = 20;

    private final String promptVersion = System.getProperty("prompt", "extract-offer.v1");
    private final OllamaClient ollama = new OllamaClient(OllamaConfig.fromEnv());
    private final ExtractionPrompts prompts = new ExtractionPrompts(promptVersion,
            LabResources.read("prompts/" + promptVersion + ".md"),
            LabResources.read("prompts/extract-offer-correction.v1.md"),
            LabResources.read("prompts/offer-message.v1.md"));
    private final OfferExtractor extractor = new OfferExtractor(ollama::chat, prompts);
    private final JsonMapper mapper = JsonMapper.shared();

    @Test
    void extracts_the_reference_offers_and_saves_the_run() throws IOException {
        System.out.printf("%nModèle : %s, prompt : %s%n", ollama.model(), promptVersion);
        List<ExtractionRun.Entry> entries = new ArrayList<>();
        for (int i = 1; i <= OFFER_COUNT; i++) {
            String id = "offer-%02d".formatted(i);
            long start = System.nanoTime();
            ExtractionResult result = extractor.extract(LabResources.read("offers/reference/" + id + ".txt"));
            long seconds = (System.nanoTime() - start) / 1_000_000_000;

            System.out.printf("%n=== %s : %s en %d tentative(s), %d s, %d tokens en entrée%n", id,
                    result.succeeded() ? "OK" : "ÉCHEC", result.attempts(), seconds, result.usage().inputTokens());
            System.out.println(result.succeeded()
                    ? mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result.offer())
                    : String.join("\n", result.errors()));
            entries.add(new ExtractionRun.Entry(id, result.attempts(), seconds, result.usage().inputTokens(),
                    result.usage().outputTokens(), result.errors(), result.offer()));
        }

        Path file = Path.of("results", ollama.model().replace(':', '-'), promptVersion + ".json");
        Files.createDirectories(file.getParent());
        mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(),
                new ExtractionRun(ollama.model(), promptVersion, entries));
        System.out.printf("%nRun enregistré dans labs/%s. Score : ./mvnw -pl labs test -Dtest=ScoreReportTest%n", file);

        assertThat(entries).filteredOn(entry -> entry.offer() != null).as("valid extractions").isNotEmpty();
    }
}
