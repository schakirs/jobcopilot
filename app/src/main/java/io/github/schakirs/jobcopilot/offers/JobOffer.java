package io.github.schakirs.jobcopilot.offers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * What is extracted from a job offer (same contract as the module 2 labs).
 * Scalar fields are nullable on purpose: {@code null} means "absent from the text" (lists are empty instead),
 * which lets the model say "I don't know" instead of inventing a value.
 * Salaries are yearly gross amounts, daily rates (TJM) are per day for freelance missions,
 * both in the offer's own currency, never converted.
 * The order of the components is the order of the JSON schema, hence the order in which the model generates the fields.
 */
public record JobOffer(
        @NotBlank String title,
        String company,
        List<ContractType> contractTypes,
        Seniority seniority,
        List<String> requiredSkills,
        List<String> niceToHaveSkills,
        RemotePolicy remote,
        String location,
        @Positive Integer salaryMin,
        @Positive Integer salaryMax,
        @Positive Integer dailyRateMin,
        @Positive Integer dailyRateMax,
        String currency) {

    public JobOffer {
        contractTypes = contractTypes == null ? List.of() : List.copyOf(contractTypes);
        requiredSkills = requiredSkills == null ? List.of() : List.copyOf(requiredSkills);
        niceToHaveSkills = niceToHaveSkills == null ? List.of() : List.copyOf(niceToHaveSkills);
    }
}
