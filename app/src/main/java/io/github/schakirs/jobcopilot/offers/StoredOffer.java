package io.github.schakirs.jobcopilot.offers;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * A row of {@code job_offer} (Spring Data JDBC aggregate): the extraction, the raw text it came from,
 * and the prompt and model that produced it. Lists map to Postgres {@code text[]} columns.
 */
@Table("job_offer")
record StoredOffer(
        @Id Long id,
        String rawText,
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
        String currency,
        String promptVersion,
        String model,
        Instant extractedAt) {

    static StoredOffer of(JobOffer offer, String rawText, String promptVersion, String model, Instant extractedAt) {
        return new StoredOffer(null, rawText, offer.title(), offer.company(), offer.contractTypes(), offer.seniority(),
                offer.requiredSkills(), offer.niceToHaveSkills(), offer.remote(), offer.location(),
                offer.salaryMin(), offer.salaryMax(), offer.dailyRateMin(), offer.dailyRateMax(), offer.currency(),
                promptVersion, model, extractedAt);
    }

    JobOffer toJobOffer() {
        return new JobOffer(title, company, contractTypes, seniority, requiredSkills, niceToHaveSkills, remote,
                location, salaryMin, salaryMax, dailyRateMin, dailyRateMax, currency);
    }
}
