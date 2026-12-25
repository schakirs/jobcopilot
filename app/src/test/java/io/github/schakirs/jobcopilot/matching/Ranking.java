package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.matching.MatchingDataset.Label;
import java.util.Comparator;
import java.util.List;

/** The offers sorted by similarity with the profile, and the measures that say whether this order is good. */
record Ranking(List<Ranked> offers) {

    record Ranked(String offer, Label label, double similarity) {
    }

    Ranking {
        offers = offers.stream().sorted(Comparator.comparingDouble(Ranked::similarity).reversed()).toList();
    }

    /** Cosine similarity: compares the direction of two vectors and ignores their length. pgvector's {@code <=>} is 1 minus this. */
    static double cosine(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Vectors from different models: " + a.length + " and " + b.length + " dimensions");
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / Math.sqrt(normA * normB);
    }

    long count(Label label) {
        return offers.stream().filter(o -> o.label() == label).count();
    }

    /** Relevant offers found in the first k. Divided by {@code count(RELEVANT)}, this is recall@k. */
    long relevantInTop(int k) {
        return offers.stream().limit(k).filter(o -> o.label() == Label.RELEVANT).count();
    }

    /**
     * Take one relevant offer and one offer of the other label at random: how often is the relevant one ranked first?
     * 1.0 is a perfect separation, 0.5 is a coin toss. Unlike raw similarities, it can be compared between models.
     */
    double pairsWellOrdered(Label other) {
        List<Ranked> relevant = with(Label.RELEVANT);
        List<Ranked> others = with(other);
        double won = 0;
        for (Ranked r : relevant) {
            for (Ranked o : others) {
                won += r.similarity() > o.similarity() ? 1 : r.similarity() == o.similarity() ? 0.5 : 0;
            }
        }
        return won / (relevant.size() * others.size());
    }

    double averageSimilarity(Label label) {
        return with(label).stream().mapToDouble(Ranked::similarity).average().orElseThrow();
    }

    int rankOf(String offer) {
        return offers.stream().map(Ranked::offer).toList().indexOf(offer) + 1;
    }

    private List<Ranked> with(Label label) {
        return offers.stream().filter(o -> o.label() == label).toList();
    }
}
