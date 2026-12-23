package io.github.schakirs.jobcopilot.offers;

import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import io.github.schakirs.jobcopilot.offers.ComparisonReport.Column;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * JC-3.6: extracts the 20 reference offers of module 2 with the local model, then with the cloud model,
 * and writes one run per model plus a comparison table in {@code app/results/}.
 *
 * <p>Real models, so out of the build. To run it, from the repository root:
 * <pre>
 * docker compose up -d ollama                # the local model (llama3.1:8b, pulled on first start)
 * # ANTHROPIC_API_KEY in .env (or the environment); without it, only the local model runs
 * ./mvnw -pl app test -Pllm -Dtest=ModelComparisonLab
 * </pre>
 * About 30 minutes on CPU for the local model, under a minute and under 1 cent for Haiku.
 */
@Tag("llm")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ModelComparisonLab {

    private static final Path REFERENCE = Path.of("../labs/src/test/resources/offers/reference");
    private static final Path RESULTS = Path.of("results");

    private final JsonMapper json = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    @Autowired
    @Qualifier("localClient")
    ChatClient localClient;

    @Autowired
    @Qualifier("cloudClient")
    ChatClient cloudClient;

    @Autowired
    JobOfferRules rules;

    @Autowired
    MeterRegistry registry;

    @Value("${spring.ai.ollama.chat.model}")
    String localModel;

    @Value("${spring.ai.anthropic.chat.model}")
    String cloudModel;

    @Value("${spring.ai.anthropic.api-key:}")
    String anthropicKey;

    @Test
    void comparesTheLocalAndCloudModelsOnTheReferenceOffers() throws IOException {
        Map<String, String> texts = new TreeMap<>();
        Map<String, JobOffer> expected = new TreeMap<>();
        try (Stream<Path> files = Files.list(REFERENCE)) {
            for (Path txt : files.filter(p -> p.toString().endsWith(".txt")).sorted().toList()) {
                String id = txt.getFileName().toString().replace(".txt", "");
                texts.put(id, Files.readString(txt, StandardCharsets.UTF_8));
                expected.put(id, json.readValue(REFERENCE.resolve(id + ".expected.json").toFile(), JobOffer.class));
            }
        }

        List<Column> columns = new ArrayList<>();
        columns.add(column(run("local", localModel, localClient, texts), expected));
        if (anthropicKey.isBlank()) {
            System.out.println("ANTHROPIC_API_KEY absente : seul le modèle local a tourné.");
        } else {
            columns.add(column(run("cloud", cloudModel, cloudClient, texts), expected));
        }

        String table = ComparisonReport.markdown(columns);
        Files.writeString(RESULTS.resolve("comparison.md"), table, StandardCharsets.UTF_8);
        System.out.println(table);
    }

    private ComparisonRun run(String client, String model, ChatClient chatClient, Map<String, String> texts)
            throws IOException {
        OfferExtractor extractor = new OfferExtractor(chatClient);
        List<ComparisonRun.Entry> entries = new ArrayList<>();
        for (var offer : texts.entrySet()) {
            double input = tokens(client, "input");
            double output = tokens(client, "output");
            long start = System.nanoTime();
            JobOffer extracted = null;
            String error = null;
            try {
                extracted = extractor.extract(offer.getValue());
            } catch (RuntimeException e) {
                error = e.getClass().getSimpleName() + " : " + e.getMessage();
            }
            long millis = (System.nanoTime() - start) / 1_000_000;
            List<String> violations = extracted == null ? List.of() : rules.violations(extracted);
            entries.add(new ComparisonRun.Entry(offer.getKey(), millis, (long) (tokens(client, "input") - input),
                    (long) (tokens(client, "output") - output), error, violations, extracted));
            System.out.printf("%s %s : %d ms%s%n", model, offer.getKey(), millis, error == null ? "" : " — " + error);
        }
        ComparisonRun run = new ComparisonRun(client, model, OfferExtractor.PROMPT_VERSION, entries);
        Path file = RESULTS.resolve(model.replace(':', '-')).resolve(OfferExtractor.PROMPT_VERSION + ".json");
        Files.createDirectories(file.getParent());
        json.writeValue(file.toFile(), run);
        return run;
    }

    private Column column(ComparisonRun run, Map<String, JobOffer> expected) {
        return new Column(run, OfferScorer.score(expected, run.offersById()));
    }

    /** Sum of {@code jobcopilot.tokens} for this client and type, over every model and feature. */
    private double tokens(String client, String type) {
        return registry.find("jobcopilot.tokens").tags("client", client, "type", type).counters().stream()
                .mapToDouble(Counter::count).sum();
    }
}
