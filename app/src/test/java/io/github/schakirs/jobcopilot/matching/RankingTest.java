package io.github.schakirs.jobcopilot.matching;

import static io.github.schakirs.jobcopilot.matching.MatchingDataset.Label.OTHER_JOB;
import static io.github.schakirs.jobcopilot.matching.MatchingDataset.Label.RELEVANT;
import static io.github.schakirs.jobcopilot.matching.MatchingDataset.Label.WRONG_LEVEL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import io.github.schakirs.jobcopilot.matching.Ranking.Ranked;
import java.util.List;
import org.junit.jupiter.api.Test;

class RankingTest {

    private final Ranking ranking = new Ranking(List.of(
            new Ranked("baker", OTHER_JOB, 0.2),
            new Ranked("java-1", RELEVANT, 0.9),
            new Ranked("php", OTHER_JOB, 0.8),
            new Ranked("java-2", RELEVANT, 0.7),
            new Ranked("java-junior", WRONG_LEVEL, 0.7)));

    @Test
    void cosine_compares_directions_not_lengths() {
        // The example of the lesson: axes "Java" and "cooking"
        float[] cv = {9, 1};
        assertThat(Ranking.cosine(cv, new float[] {8, 2})).isCloseTo(0.99, within(0.005));
        assertThat(Ranking.cosine(cv, new float[] {1, 9})).isCloseTo(0.22, within(0.005));
        assertThat(Ranking.cosine(cv, new float[] {18, 2})).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void cosine_refuses_vectors_of_different_models() {
        assertThatIllegalArgumentException().isThrownBy(() -> Ranking.cosine(new float[768], new float[1024]));
    }

    @Test
    void sorts_by_similarity_and_counts_the_relevant_offers_found() {
        assertThat(ranking.offers()).extracting(Ranked::offer).startsWith("java-1", "php").endsWith("baker");
        assertThat(ranking.relevantInTop(2)).isEqualTo(1);
        assertThat(ranking.relevantInTop(4)).isEqualTo(2);
        assertThat(ranking.rankOf("php")).isEqualTo(2);
    }

    @Test
    void counts_the_pairs_in_the_right_order() {
        // java-1 beats php and baker, java-2 beats baker only
        assertThat(ranking.pairsWellOrdered(OTHER_JOB)).isEqualTo(0.75);
        // java-1 wins, java-2 is tied (half a point)
        assertThat(ranking.pairsWellOrdered(WRONG_LEVEL)).isEqualTo(0.75);
    }
}
