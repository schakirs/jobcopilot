package io.github.schakirs.jobcopilot.offers;

import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Checks the content of an extraction, after the schema has guaranteed its form (rules of the module 2 labs).
 * Two layers: Bean Validation on the record, then business rules across fields.
 * Each violation is a plain sentence, returned to the API client.
 */
@Component
class JobOfferRules {

    private final Validator validator;

    JobOfferRules(Validator validator) {
        this.validator = validator;
    }

    List<String> violations(JobOffer offer) {
        List<String> violations = new ArrayList<>();
        validator.validate(offer).stream()
                .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                .sorted(Comparator.naturalOrder())
                .forEach(violations::add);
        checkRange(violations, "salaryMin", offer.salaryMin(), "salaryMax", offer.salaryMax());
        checkRange(violations, "dailyRateMin", offer.dailyRateMin(), "dailyRateMax", offer.dailyRateMax());
        boolean hasAmount = Stream.of(offer.salaryMin(), offer.salaryMax(), offer.dailyRateMin(), offer.dailyRateMax())
                .anyMatch(Objects::nonNull);
        if (hasAmount && (offer.currency() == null || offer.currency().isBlank())) {
            violations.add("currency : obligatoire quand un salaire ou un TJM est extrait");
        }
        if (offer.contractTypes().size() != Set.copyOf(offer.contractTypes()).size()) {
            violations.add("contractTypes : chaque type de contrat ne doit apparaître qu'une fois");
        }
        return List.copyOf(violations);
    }

    private static void checkRange(List<String> violations, String minName, Integer min, String maxName, Integer max) {
        if (min != null && max != null && min > max) {
            violations.add("%s (%d) doit être inférieur ou égal à %s (%d)".formatted(minName, min, maxName, max));
        }
    }
}
