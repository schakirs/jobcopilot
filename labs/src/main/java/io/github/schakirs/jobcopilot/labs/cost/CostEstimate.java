package io.github.schakirs.jobcopilot.labs.cost;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Estimated cost in US dollars, exact (not rounded) so it can be compared and summed. */
public record CostEstimate(String model, BigDecimal perOffer, BigDecimal perDay, BigDecimal perMonth) {

    /** Human-readable summary, rounded to the cent (to 1/10 000 of a dollar for a single offer). */
    public String summary() {
        return "%s : %s $ par offre, %s $ par jour, %s $ par mois".formatted(
                model,
                perOffer.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                perDay.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                perMonth.setScale(2, RoundingMode.HALF_UP).toPlainString());
    }
}
