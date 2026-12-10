package io.github.schakirs.jobcopilot.labs.cost;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * JC-1.5: estimates what analysing job offers costs on a cloud model.
 *
 * <p>cost of one call = input tokens x input price + output tokens x output price,
 * with prices given per million tokens. The daily and monthly figures multiply that by the volume.
 */
public final class CostEstimator {

    static final int DAYS_PER_MONTH = 30;
    private static final int PER_MILLION = 6;

    private final PricingCatalog catalog;

    public CostEstimator(PricingCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    public CostEstimate estimate(String model, TokenUsage perOffer, int offersPerDay) {
        Objects.requireNonNull(perOffer, "perOffer");
        if (offersPerDay < 0) {
            throw new IllegalArgumentException("offersPerDay must be positive or zero");
        }
        ModelPricing pricing = catalog.pricingOf(model);

        // movePointLeft(6) divides by one million exactly: no rounding with BigDecimal.
        BigDecimal inputCost = BigDecimal.valueOf(perOffer.inputTokens())
                .multiply(pricing.inputPerMillion()).movePointLeft(PER_MILLION);
        BigDecimal outputCost = BigDecimal.valueOf(perOffer.outputTokens())
                .multiply(pricing.outputPerMillion()).movePointLeft(PER_MILLION);

        BigDecimal costPerOffer = inputCost.add(outputCost);
        BigDecimal costPerDay = costPerOffer.multiply(BigDecimal.valueOf(offersPerDay));
        BigDecimal costPerMonth = costPerDay.multiply(BigDecimal.valueOf(DAYS_PER_MONTH));
        return new CostEstimate(model, costPerOffer, costPerDay, costPerMonth);
    }
}
