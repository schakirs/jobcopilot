package io.github.schakirs.jobcopilot.labs.extraction;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * One run of the extraction lab, saved as JSON in {@code labs/results/<model>/<prompt>.json} so that the score can be
 * computed again without calling the model (a run takes about 30 minutes on CPU).
 */
public record ExtractionRun(String model, String promptVersion, List<Entry> extractions) {

    /**
     * @param offer the extraction, or null when it failed
     * @param outputTokens null when unknown (the v1 run was rebuilt from the console output)
     */
    public record Entry(String id, int attempts, long seconds, long inputTokens, Long outputTokens,
            List<String> errors, JobOffer offer) {
    }

    public Map<String, JobOffer> offersById() {
        return extractions.stream()
                .filter(entry -> entry.offer() != null)
                .collect(Collectors.toMap(Entry::id, Entry::offer));
    }

    public Map<String, Entry> entriesById() {
        return extractions.stream().collect(Collectors.toMap(Entry::id, Function.identity()));
    }
}
