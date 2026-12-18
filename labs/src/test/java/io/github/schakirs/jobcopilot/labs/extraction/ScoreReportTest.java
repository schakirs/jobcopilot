package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.LabResources;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * JC-2.4: scores the saved runs of {@code labs/results/} against the reference dataset and prints the comparison table.
 * No LLM: it only reads files, so it runs in CI and fails if a saved run no longer matches the dataset.
 */
class ScoreReportTest {

    private static final Path RESULTS = Path.of("results");

    private final JsonMapper mapper = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    @Test
    void scores_every_saved_run() throws IOException {
        Map<String, JobOffer> expected = expectedOffers();
        Map<Path, List<ScoreReport.Column>> columnsByModel = new TreeMap<>();
        try (Stream<Path> files = Files.walk(RESULTS)) {
            for (Path file : files.filter(f -> f.getFileName().toString().startsWith("extract-offer")).sorted().toList()) {
                ExtractionRun run = mapper.readValue(file.toFile(), ExtractionRun.class);
                assertThat(run.entriesById()).as(file.toString()).containsOnlyKeys(expected.keySet());
                columnsByModel.computeIfAbsent(file.getParent(), k -> new java.util.ArrayList<>())
                        .add(new ScoreReport.Column(run, ExtractionScorer.score(expected, run.offersById())));
            }
        }
        assertThat(columnsByModel).as("saved runs").isNotEmpty();

        columnsByModel.forEach((directory, columns) -> {
            columns.sort(Comparator.comparing(c -> c.run().promptVersion()));
            System.out.printf("%n## %s%n%n%s%n", columns.getFirst().run().model(), ScoreReport.markdown(columns));
            columns.forEach(c -> System.out.printf("Écarts de %s :%n%s%n%n", c.run().promptVersion(), ScoreReport.differences(c)));
        });
    }

    private Map<String, JobOffer> expectedOffers() {
        return IntStream.rangeClosed(1, ReferenceDatasetTest.OFFER_COUNT)
                .mapToObj(i -> "offer-%02d".formatted(i))
                .collect(Collectors.toMap(id -> id,
                        id -> mapper.readValue(LabResources.read("offers/reference/" + id + ".expected.json"), JobOffer.class)));
    }
}
