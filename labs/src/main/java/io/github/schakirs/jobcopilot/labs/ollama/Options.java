package io.github.schakirs.jobcopilot.labs.ollama;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sampling options sent to Ollama. A null field is not sent, so the model default applies.
 *
 * @param temperature randomness of the next-token choice: 0 always takes the most likely token, higher values spread the choice
 * @param numPredict maximum number of output tokens; the answer is cut when it is reached ({@code done_reason = length})
 * @param seed seed of the random generator, to replay the same sampling
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Options(
        Double temperature,
        @JsonProperty("num_predict") Integer numPredict,
        Integer seed) {

    public static Options temperature(double temperature) {
        return new Options(temperature, null, null);
    }

    public Options withNumPredict(int maxOutputTokens) {
        return new Options(temperature, maxOutputTokens, seed);
    }
}
