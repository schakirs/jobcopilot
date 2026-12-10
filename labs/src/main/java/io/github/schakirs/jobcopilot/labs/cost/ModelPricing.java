package io.github.schakirs.jobcopilot.labs.cost;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Price of a model, in US dollars per million tokens, as cloud providers publish it.
 * Output tokens usually cost several times more than input tokens.
 */
public record ModelPricing(String model, BigDecimal inputPerMillion, BigDecimal outputPerMillion) {

    public ModelPricing {
        Objects.requireNonNull(model, "model");
        requirePositiveOrZero(inputPerMillion, "inputPerMillion");
        requirePositiveOrZero(outputPerMillion, "outputPerMillion");
    }

    private static void requirePositiveOrZero(BigDecimal price, String name) {
        Objects.requireNonNull(price, name);
        if (price.signum() < 0) {
            throw new IllegalArgumentException(name + " must be positive or zero");
        }
    }
}
