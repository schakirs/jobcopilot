package io.github.schakirs.jobcopilot.labs.ollama;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Raw answer of {@code POST /api/chat}, as Ollama sends it (durations in nanoseconds). */
@JsonIgnoreProperties(ignoreUnknown = true)
record ChatResponse(
        String model,
        Message message,
        @JsonProperty("done_reason") String doneReason,
        @JsonProperty("prompt_eval_count") long promptEvalCount,
        @JsonProperty("eval_count") long evalCount,
        @JsonProperty("total_duration") long totalDuration,
        @JsonProperty("load_duration") long loadDuration,
        @JsonProperty("eval_duration") long evalDuration) {
}
