package io.github.schakirs.jobcopilot.labs.extraction;

import io.github.schakirs.jobcopilot.labs.cost.TokenUsage;
import java.util.List;

/**
 * Outcome of one extraction, kept for the measurements of JC-2.4.
 *
 * @param offer the valid extraction, or null when every attempt failed
 * @param promptVersion version of the system prompt that produced it
 * @param attempts number of model calls (1 when the first answer was valid)
 * @param errors violations of the last answer, empty on success
 * @param usage tokens summed over all attempts: a retry costs a whole new call, with a longer conversation
 */
public record ExtractionResult(JobOffer offer, String promptVersion, int attempts, List<String> errors, TokenUsage usage) {

    public boolean succeeded() {
        return offer != null;
    }
}
