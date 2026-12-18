package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.extraction.ExtractionScorer.Difference;
import io.github.schakirs.jobcopilot.labs.extraction.ExtractionScorer.Score;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExtractionScorerTest {

    private static JobOffer offer(String title, List<String> skills, Integer salaryMin) {
        return new JobOffer(title, "Acme Fictive", List.of(ContractType.PERMANENT), Seniority.SENIOR, skills, List.of(),
                RemotePolicy.HYBRID, "Lyon", salaryMin, 65000, null, null, "EUR");
    }

    private final JobOffer expected = offer("Développeur Java senior", List.of("Java", "Spring Boot"), 55000);

    @Test
    void ignores_case_surrounding_spaces_and_list_order() {
        JobOffer actual = offer("  développeur JAVA senior ", List.of("spring boot", "Java"), 55000);

        Score score = ExtractionScorer.score(Map.of("offer-01", expected), Map.of("offer-01", actual));

        assertThat(score.differences()).isEmpty();
        assertThat(score.perfectOnAllFields()).isEqualTo(1);
        assertThat(score.mainAccuracy()).isEqualTo(100.0);
    }

    @Test
    void counts_a_typo_or_an_extra_skill_as_an_error_and_keeps_amounts_out_of_the_main_score() {
        JobOffer actual = offer("Développeur Java senior", List.of("Java 21", "Spring Boot"), 65000);

        Score score = ExtractionScorer.score(Map.of("offer-01", expected), Map.of("offer-01", actual));

        assertThat(score.correctByField()).containsEntry("requiredSkills", 0).containsEntry("salaryMin", 0)
                .containsEntry("title", 1);
        assertThat(score.differences()).containsExactly(
                new Difference("offer-01", "requiredSkills", List.of("Java", "Spring Boot"), List.of("Java 21", "Spring Boot")),
                new Difference("offer-01", "salaryMin", 55000, 65000));
        assertThat(score.perfectOnMainFields()).isZero();
        assertThat(score.mainAccuracy()).isEqualTo(100.0 * 7 / 8);
    }

    @Test
    void a_wrong_amount_alone_keeps_the_offer_perfect_on_the_main_fields() {
        Score score = ExtractionScorer.score(Map.of("offer-01", expected),
                Map.of("offer-01", offer("Développeur Java senior", List.of("Java", "Spring Boot"), 1)));

        assertThat(score.perfectOnMainFields()).isEqualTo(1);
        assertThat(score.perfectOnAllFields()).isZero();
    }

    @Test
    void a_failed_extraction_is_wrong_on_every_field() {
        Score score = ExtractionScorer.score(Map.of("offer-01", expected), Map.of());

        assertThat(score.correctByField().values()).containsOnly(0);
        assertThat(score.differences()).hasSize(ExtractionScorer.FIELDS.size());
    }
}
