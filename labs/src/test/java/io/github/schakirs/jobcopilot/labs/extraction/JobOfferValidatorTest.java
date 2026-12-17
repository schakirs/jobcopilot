package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class JobOfferValidatorTest {

    private final JobOfferValidator validator = new JobOfferValidator();

    static JobOffer offer(String title, List<ContractType> contracts, Integer salaryMin, Integer salaryMax,
            Integer rateMin, Integer rateMax, String currency) {
        return new JobOffer(title, "Acme Fictive", contracts, Seniority.SENIOR, List.of("Java"), List.of(),
                RemotePolicy.HYBRID, "Lyon", salaryMin, salaryMax, rateMin, rateMax, currency);
    }

    @Test
    void accepts_a_consistent_offer() {
        assertThat(validator.violations(offer("Développeur Java", List.of(ContractType.PERMANENT), 55000, 65000, null, null, "EUR")))
                .isEmpty();
    }

    @Test
    void accepts_absent_values() {
        assertThat(validator.violations(offer("Développeur Java", List.of(), null, null, null, null, null))).isEmpty();
    }

    @Test
    void reports_each_broken_rule_in_a_sentence_the_model_can_act_on() {
        List<String> violations = validator.violations(offer(" ",
                List.of(ContractType.FREELANCE, ContractType.FREELANCE), 70000, 60000, 600, 550, null));

        assertThat(violations).hasSize(5);
        assertThat(violations).anyMatch(v -> v.startsWith("title : "));
        assertThat(violations).contains(
                "salaryMin (70000) doit être inférieur ou égal à salaryMax (60000)",
                "dailyRateMin (600) doit être inférieur ou égal à dailyRateMax (550)",
                "currency : obligatoire quand un salaire ou un TJM est extrait",
                "contractTypes : chaque type de contrat ne doit apparaître qu'une fois");
    }

    @Test
    void rejects_negative_amounts() {
        assertThat(validator.violations(offer("Développeur Java", List.of(), -1, null, null, null, "EUR")))
                .singleElement().asString().startsWith("salaryMin : ");
    }
}
