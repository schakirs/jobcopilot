package io.github.schakirs.jobcopilot.offers;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * One model's run over the reference offers, saved as JSON in {@code app/results/<model>/<prompt>.json}
 * so that the comparison can be rendered again without calling the models.
 */
record ComparisonRun(String client, String model, String promptVersion, List<Entry> extractions) {

    /**
     * @param offer the extraction, or null when the call failed
     * @param violations business rules broken by the extraction (it is scored anyway)
     */
    record Entry(String id, long millis, long inputTokens, long outputTokens, String error, List<String> violations,
            JobOffer offer) {
    }

    Map<String, JobOffer> offersById() {
        return extractions.stream().filter(e -> e.offer() != null).collect(Collectors.toMap(Entry::id, Entry::offer));
    }

    long inputTokens() {
        return extractions.stream().mapToLong(Entry::inputTokens).sum();
    }

    long outputTokens() {
        return extractions.stream().mapToLong(Entry::outputTokens).sum();
    }

    double averageSeconds() {
        return extractions.stream().mapToLong(Entry::millis).average().orElse(0) / 1000;
    }

    double maxSeconds() {
        return extractions.stream().mapToLong(Entry::millis).max().orElse(0) / 1000.0;
    }

    long failures() {
        return extractions.stream().filter(e -> e.offer() == null).count();
    }

    long ruleViolations() {
        return extractions.stream().filter(e -> !e.violations().isEmpty()).count();
    }
}
