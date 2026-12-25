package io.github.schakirs.jobcopilot.matching;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.matching.MatchingDataset.Label;
import io.github.schakirs.jobcopilot.matching.MatchingDataset.Offer;
import org.junit.jupiter.api.Test;

/** Runs in CI, without a model: every offer is judged once and every label is used. */
class MatchingDatasetTest {

    private final MatchingDataset dataset = MatchingDataset.load();

    @Test
    void judges_each_of_the_26_offers_once() {
        assertThat(dataset.offers()).hasSize(26).extracting(Offer::id).doesNotHaveDuplicates();
        assertThat(dataset.offers()).allSatisfy(o -> assertThat(o.text()).isNotBlank());
        assertThat(dataset.offers()).extracting(Offer::label).contains(Label.values());
    }

    @Test
    void uses_a_fictional_profile() {
        assertThat(dataset.profile()).contains("Profil fictif");
    }
}
