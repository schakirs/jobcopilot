package io.github.schakirs.jobcopilot.labs.extraction;

import java.util.List;

/**
 * What we want to extract from a job offer. Every field is nullable on purpose: {@code null} means
 * "absent from the text", which lets the model say "I don't know" instead of inventing a value.
 * Salaries are yearly gross amounts, daily rates (TJM) are per day for freelance missions,
 * both in the offer's own currency, never converted.
 * Bean Validation arrives with JC-2.3.
 */
public record JobOffer(
        String title,
        String company,
        List<ContractType> contractTypes,
        Seniority seniority,
        List<String> requiredSkills,
        List<String> niceToHaveSkills,
        RemotePolicy remote,
        String location,
        Integer salaryMin,
        Integer salaryMax,
        Integer dailyRateMin,
        Integer dailyRateMax,
        String currency) {
}
