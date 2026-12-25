package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.offers.ContractType;
import io.github.schakirs.jobcopilot.offers.RemotePolicy;
import io.github.schakirs.jobcopilot.offers.Seniority;
import java.util.List;

/**
 * One offer of the result. {@code similarity} orders the offers of one search; it is not a percentage of suitability.
 * {@code unknownCriteria} lists the requested filters that the offer says nothing about: to check with the recruiter.
 */
record OfferMatch(
        long offerId,
        String title,
        String company,
        double similarity,
        List<ContractType> contractTypes,
        RemotePolicy remote,
        Seniority seniority,
        Integer dailyRateMin,
        Integer dailyRateMax,
        String currency,
        List<String> unknownCriteria) {
}
