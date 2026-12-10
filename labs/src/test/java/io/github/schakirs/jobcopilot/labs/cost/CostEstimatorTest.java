package io.github.schakirs.jobcopilot.labs.cost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class CostEstimatorTest {

    // Fixed test grid, independent of the real prices in pricing.properties (which change over time).
    private static final String TEST_GRID = """
            cheap-model.input=0.10
            cheap-model.output=0.50
            mid-model.input=2.00
            mid-model.output=10.00
            """;

    // One offer analysed: prompt + offer text in, structured JSON out.
    private static final TokenUsage TYPICAL_OFFER = new TokenUsage(800, 300);

    private final CostEstimator estimator = new CostEstimator(catalog(TEST_GRID));

    @Test
    void estimates_one_hundred_offers_per_day() {
        CostEstimate estimate = estimator.estimate("mid-model", TYPICAL_OFFER, 100);

        // 800 x 2 / 1M + 300 x 10 / 1M = 0.0016 + 0.0030
        assertThat(estimate.perOffer()).isEqualByComparingTo("0.0046");
        assertThat(estimate.perDay()).isEqualByComparingTo("0.46");
        assertThat(estimate.perMonth()).isEqualByComparingTo("13.80");
    }

    @Test
    void output_tokens_weigh_more_than_input_tokens() {
        CostEstimate inputOnly = estimator.estimate("mid-model", new TokenUsage(1_000, 0), 1);
        CostEstimate outputOnly = estimator.estimate("mid-model", new TokenUsage(0, 1_000), 1);

        assertThat(outputOnly.perOffer()).isEqualByComparingTo(inputOnly.perOffer().multiply(BigDecimal.valueOf(5)));
    }

    @Test
    void cost_depends_on_the_model() {
        CostEstimate cheap = estimator.estimate("cheap-model", TYPICAL_OFFER, 100);
        CostEstimate mid = estimator.estimate("mid-model", TYPICAL_OFFER, 100);

        // 800 x 0.10 / 1M + 300 x 0.50 / 1M = 0.00023 per offer
        assertThat(cheap.perMonth()).isEqualByComparingTo("0.69");
        assertThat(mid.perMonth()).isGreaterThan(cheap.perMonth());
    }

    @Test
    void no_offer_costs_nothing() {
        assertThat(estimator.estimate("mid-model", TYPICAL_OFFER, 0).perMonth()).isZero();
    }

    @Test
    void summary_is_rounded_for_display() {
        assertThat(estimator.estimate("mid-model", TYPICAL_OFFER, 100).summary())
                .isEqualTo("mid-model : 0.0046 $ par offre, 0.46 $ par jour, 13.80 $ par mois");
    }

    @Test
    void rejects_unknown_model_and_negative_values() {
        assertThatThrownBy(() -> estimator.estimate("unknown", TYPICAL_OFFER, 1))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("unknown");
        assertThatThrownBy(() -> estimator.estimate("mid-model", TYPICAL_OFFER, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TokenUsage(-1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_a_grid_without_output_price() {
        assertThatThrownBy(() -> catalog("orphan.input=1.00"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("orphan.output");
    }

    @Test
    void default_grid_prices_the_claude_models() {
        PricingCatalog catalog = PricingCatalog.loadDefault();

        assertThat(catalog.all()).containsKeys("claude-haiku-5-5", "claude-sonnet-5-5", "claude-opus-5-5");
        catalog.all().values().forEach(pricing ->
                assertThat(pricing.outputPerMillion()).isGreaterThan(pricing.inputPerMillion()));
    }

    private static PricingCatalog catalog(String grid) {
        try {
            return PricingCatalog.load(new ByteArrayInputStream(grid.getBytes(StandardCharsets.ISO_8859_1)));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
