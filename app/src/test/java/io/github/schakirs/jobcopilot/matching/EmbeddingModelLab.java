package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.matching.MatchingDataset.Label;
import io.github.schakirs.jobcopilot.matching.MatchingDataset.Offer;
import io.github.schakirs.jobcopilot.matching.Ranking.Ranked;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions;
import org.springframework.ai.ollama.management.ModelManagementOptions;
import org.springframework.ai.ollama.management.PullModelStrategy;

/**
 * JC-4.4: which embedding model ranks the right offers first for a French profile?
 *
 * <p>Real models, so out of the build. No Spring context and no database: vectors are compared in memory.
 * From the repository root:
 * <pre>
 * docker compose up -d ollama        # models are pulled on the first run (about 1.5 GB)
 * ./mvnw -pl app test -Pllm -Dtest=EmbeddingModelLab
 * </pre>
 */
@Tag("llm")
class EmbeddingModelLab {

    /**
     * Some models are trained with a prefix that says whether the text is a question or a document. Spring AI does not
     * add it: forgetting it lowers the quality without any error.
     */
    record Candidate(String model, String queryPrefix, String documentPrefix) {
    }

    record Result(Candidate candidate, int dimensions, double millisPerOffer, Ranking ranking) {
    }

    private static final List<Candidate> CANDIDATES = List.of(
            new Candidate("nomic-embed-text", "search_query: ", "search_document: "),
            new Candidate("bge-m3", "", ""));

    private static final Path RESULTS = Path.of("results");

    @Test
    void compares_the_embedding_models_on_the_annotated_offers() throws IOException {
        MatchingDataset dataset = MatchingDataset.load();
        List<Result> results = CANDIDATES.stream().map(c -> run(c, dataset)).toList();

        String report = report(results);
        Files.writeString(RESULTS.resolve("embeddings.md"), report, StandardCharsets.UTF_8);
        System.out.println(report);
    }

    private Result run(Candidate candidate, MatchingDataset dataset) {
        EmbeddingModel model = ollama(candidate.model());

        // First call: also loads the model in memory, so it stays out of the timing
        float[] profile = model.embed(candidate.queryPrefix() + dataset.profile());

        List<Ranked> ranked = new ArrayList<>();
        long start = System.nanoTime();
        for (Offer offer : dataset.offers()) {
            float[] vector = model.embed(candidate.documentPrefix() + offer.text());
            ranked.add(new Ranked(offer.id(), offer.label(), Ranking.cosine(profile, vector)));
        }
        double millis = (System.nanoTime() - start) / 1e6 / dataset.offers().size();
        return new Result(candidate, profile.length, millis, new Ranking(ranked));
    }

    static EmbeddingModel ollama(String model) {
        String baseUrl = Objects.requireNonNullElse(System.getenv("OLLAMA_BASE_URL"), "http://localhost:11434");
        return OllamaEmbeddingModel.builder()
                .ollamaApi(OllamaApi.builder().baseUrl(baseUrl).build())
                // truncate(false): a text that is too long fails, instead of being cut silently
                .options(OllamaEmbeddingOptions.builder().model(model).truncate(false).build())
                .modelManagementOptions(ModelManagementOptions.builder()
                        .pullModelStrategy(PullModelStrategy.WHEN_MISSING).timeout(Duration.ofMinutes(30)).build())
                .build();
    }

    private static String report(List<Result> results) {
        StringBuilder out = new StringBuilder("# Comparaison des modèles d'embedding (JC-4.4)\n\n");
        out.append(row("Mesure", results, r -> "`" + r.candidate().model() + "`"));
        out.append("|---|").append("---|".repeat(results.size())).append('\n');
        out.append(row("Offres pertinentes dans les 10 premières", results,
                r -> r.ranking().relevantInTop(10) + "/10"));
        out.append(row("Rappel@10", results,
                r -> percent((double) r.ranking().relevantInTop(10) / r.ranking().count(Label.RELEVANT))));
        out.append(row("Paires bien classées, contre un autre métier", results,
                r -> percent(r.ranking().pairsWellOrdered(Label.OTHER_JOB))));
        out.append(row("Paires bien classées, contre un mauvais niveau", results,
                r -> percent(r.ranking().pairsWellOrdered(Label.WRONG_LEVEL))));
        for (Label label : Label.values()) {
            out.append(row("Similarité moyenne, " + label, results,
                    r -> number("%.3f", r.ranking().averageSimilarity(label))));
        }
        out.append(row("Rang des offres pertinentes en anglais (04, 17)", results,
                r -> r.ranking().rankOf("offer-04") + " et " + r.ranking().rankOf("offer-17")));
        out.append(row("Dimensions", results, r -> String.valueOf(r.dimensions())));
        out.append(row("Temps par offre", results, r -> number("%.0f ms", r.millisPerOffer())));

        out.append("\n## Classement complet\n\n");
        out.append(row("Rang", results, r -> "`" + r.candidate().model() + "`"));
        out.append("|---|").append("---|".repeat(results.size())).append('\n');
        for (int i = 0; i < results.getFirst().ranking().offers().size(); i++) {
            int rank = i;
            out.append(row(String.valueOf(rank + 1), results, r -> {
                Ranked o = r.ranking().offers().get(rank);
                return o.offer().replace("offer-", "") + " " + o.label() + " " + number("%.3f", o.similarity());
            }));
        }
        return out.toString();
    }

    private static String row(String name, List<Result> results, Function<Result, String> value) {
        return "| " + name + " | " + results.stream().map(value).collect(Collectors.joining(" | ")) + " |\n";
    }

    private static String percent(double value) {
        return number("%.0f %%", value * 100);
    }

    private static String number(String format, double value) {
        return String.format(Locale.FRANCE, format, value);
    }
}
