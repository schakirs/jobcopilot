package io.github.schakirs.jobcopilot.offers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Offline: the scoring and the table of JC-3.6, without any model. */
class ComparisonReportTest {

    private static final JobOffer EXPECTED = new JobOffer("Tech Lead Java", "Hélios Billetterie",
            List.of(ContractType.PERMANENT), Seniority.LEAD, List.of("Java", "Kafka"), List.of(), RemotePolicy.HYBRID,
            "Paris", 70000, 80000, null, null, "EUR");

    @Test
    void scoresFieldByFieldIgnoringCaseAndListOrder() {
        JobOffer close = new JobOffer(" tech lead java ", "Hélios Billetterie", List.of(ContractType.PERMANENT),
                Seniority.SENIOR, List.of("kafka", "Java"), List.of(), RemotePolicy.HYBRID, "Paris", 70000, 80000,
                null, null, "EUR");

        OfferScorer.Score score = OfferScorer.score(Map.of("offer-01", EXPECTED, "offer-02", EXPECTED),
                Map.of("offer-01", close));

        assertThat(score.correctByField().get("title")).isEqualTo(1);
        assertThat(score.correctByField().get("requiredSkills")).isEqualTo(1);
        assertThat(score.correctByField().get("seniority")).isZero();
        assertThat(score.perfectOnAllFields()).isZero();
        assertThat(score.differences()).extracting(OfferScorer.Difference::offerId).contains("offer-02");
    }

    @Test
    void rendersOneColumnPerModelWithLatencyAndCost() {
        ComparisonRun local = run("local", "llama3.1:8b", 85_000, 1_800, 300);
        ComparisonRun cloud = run("cloud", "claude-haiku-5-5", 2_000, 2_000, 400);
        Map<String, JobOffer> expected = Map.of("offer-01", EXPECTED);

        String table = ComparisonReport.markdown(List.of(
                new ComparisonReport.Column(local, OfferScorer.score(expected, local.offersById())),
                new ComparisonReport.Column(cloud, OfferScorer.score(expected, cloud.offersById()))));

        assertThat(table).contains("| Champ | llama3.1:8b | claude-haiku-5-5 |")
                .contains("| **Score principal (hors montants)** | **100 %** | **100 %** |")
                .contains("| Latence moyenne | 85,0 s | 2,0 s |")
                .contains("| Coût des 20 offres | 0 $ (local) | 0.0004 $ |");
    }

    private static ComparisonRun run(String client, String model, long millis, long input, long output) {
        return new ComparisonRun(client, model, "extract-offer.v3",
                List.of(new ComparisonRun.Entry("offer-01", millis, input, output, null, List.of(), EXPECTED)));
    }
}
