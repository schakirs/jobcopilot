package io.github.schakirs.jobcopilot.labs.cost;

/**
 * Tokens consumed by one model call: what we send (input) and what the model generates (output).
 * Providers bill these two counters separately, at different prices.
 */
public record TokenUsage(long inputTokens, long outputTokens) {

    public TokenUsage {
        if (inputTokens < 0 || outputTokens < 0) {
            throw new IllegalArgumentException("Token counts must be positive or zero");
        }
    }
}
