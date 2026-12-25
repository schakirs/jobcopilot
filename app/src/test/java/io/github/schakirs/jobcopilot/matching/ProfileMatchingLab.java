package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.matching.MatchingDataset.Label;
import io.github.schakirs.jobcopilot.matching.MatchingDataset.Offer;
import io.github.schakirs.jobcopilot.matching.Ranking.Ranked;
import io.github.schakirs.jobcopilot.profile.CandidateProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * JC-4.3: what do the structured profile and the seniority filter change, on the 26 annotated offers?
 *
 * <p>The seniority of each offer is the one llama3.1:8b extracted in module 2, mistakes included, not the expected one:
 * a filter is only as good as the extraction behind it. Offers 21 to 26 were never extracted, so they count as unknown
 * and stay in the results, as in {@link OfferSearch}.
 * <pre>
 * docker compose up -d ollama
 * ./mvnw -pl app test -Pllm -Dtest=ProfileMatchingLab
 * </pre>
 */
@Tag("llm")
class ProfileMatchingLab {

    private static final Path EXTRACTIONS = Path.of("../labs/results/llama3.1-8b/extract-offer.v2.json");

    @Test
    void measures_the_profile_text_and_the_seniority_filter() throws IOException {
        MatchingDataset dataset = MatchingDataset.load();
        JsonMapper json = JsonMapper.shared();
        CandidateProfile profile = json.readValue(
                MatchingDataset.MATCHING.resolve("profile-extracted.json").toFile(), CandidateProfile.class);
        Map<String, String> seniority = new HashMap<>();
        for (JsonNode extraction : json.readTree(EXTRACTIONS.toFile()).get("extractions")) {
            JsonNode value = extraction.get("offer").get("seniority");
            seniority.put(extraction.get("id").asString(), value.isNull() ? null : value.asString());
        }

        EmbeddingModel model = EmbeddingModelLab.ollama("bge-m3");
        Map<String, float[]> offers = new HashMap<>();
        dataset.offers().forEach(o -> offers.put(o.id(), model.embed(o.text())));
        float[] cv = model.embed(dataset.profile());
        float[] extracted = model.embed(ProfileText.of(profile));
        Predicate<Offer> all = o -> true;
        Predicate<Offer> senior = o -> seniority.get(o.id()) == null || seniority.get(o.id()).equals("SENIOR");

        String report = "# Profil structuré et filtre de séniorité (JC-4.3)\n\n"
                + "| Texte comparé aux offres | Filtre | Pertinentes dans les 10 premières | Rappel@10 | Offres restantes |\n"
                + "|---|---|---|---|---|\n"
                + row("CV entier", "aucun", dataset, cv, offers, all)
                + row("Profil structuré", "aucun", dataset, extracted, offers, all)
                + row("CV entier", "SENIOR", dataset, cv, offers, senior)
                + row("Profil structuré", "SENIOR", dataset, extracted, offers, senior)
                + "\n## Profil structuré, filtre SENIOR\n\n"
                + list(rank(dataset, extracted, offers, senior));
        Files.writeString(Path.of("results/profile-matching.md"), report, StandardCharsets.UTF_8);
        System.out.println(report);
    }

    private static Ranking rank(MatchingDataset dataset, float[] profile, Map<String, float[]> offers, Predicate<Offer> filter) {
        return new Ranking(dataset.offers().stream().filter(filter)
                .map(o -> new Ranked(o.id(), o.label(), Ranking.cosine(profile, offers.get(o.id())))).toList());
    }

    /** Recall is counted on all the relevant offers: one that the filter wrongly removed is a miss. */
    private static String row(String text, String filter, MatchingDataset dataset, float[] profile,
            Map<String, float[]> offers, Predicate<Offer> predicate) {
        Ranking ranking = rank(dataset, profile, offers, predicate);
        long relevant = dataset.offers().stream().filter(o -> o.label() == Label.RELEVANT).count();
        long found = ranking.relevantInTop(10);
        return "| %s | %s | %d/10 | %s | %d |\n".formatted(text, filter, found,
                String.format(Locale.FRANCE, "%.0f %%", 100.0 * found / relevant), ranking.offers().size());
    }

    private static String list(Ranking ranking) {
        StringBuilder out = new StringBuilder();
        List<Ranked> offers = ranking.offers();
        for (int i = 0; i < offers.size(); i++) {
            out.append("%d. %s %s %s\n".formatted(i + 1, offers.get(i).offer(), offers.get(i).label(),
                    String.format(Locale.FRANCE, "%.3f", offers.get(i).similarity())));
        }
        return out.toString();
    }
}
