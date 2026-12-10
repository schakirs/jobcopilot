package io.github.schakirs.jobcopilot.labs.ollama;

import io.github.schakirs.jobcopilot.labs.cost.TokenUsage;
import java.time.Duration;

/**
 * What a lab needs from one call: the text, the token counters and the timings.
 *
 * @param inputTokens tokens read by the model (Ollama: {@code prompt_eval_count})
 * @param outputTokens tokens generated (Ollama: {@code eval_count})
 * @param doneReason {@code stop} when the model finished, {@code length} when cut by {@code num_predict}
 */
public record ChatResult(
        String content,
        long inputTokens,
        long outputTokens,
        String doneReason,
        Duration total,
        Duration load,
        Duration generation) {

    public TokenUsage usage() {
        return new TokenUsage(inputTokens, outputTokens);
    }

    /** Generation speed, in output tokens per second. */
    public double tokensPerSecond() {
        return generation.isZero() ? 0 : outputTokens * 1_000_000_000.0 / generation.toNanos();
    }

    static ChatResult from(ChatResponse response) {
        return new ChatResult(
                response.message() == null ? "" : response.message().content(),
                response.promptEvalCount(),
                response.evalCount(),
                response.doneReason(),
                Duration.ofNanos(response.totalDuration()),
                Duration.ofNanos(response.loadDuration()),
                Duration.ofNanos(response.evalDuration()));
    }
}
