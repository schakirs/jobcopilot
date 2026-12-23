package io.github.schakirs.jobcopilot.offers;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Field-by-field score of extractions against the annotated reference offers.
 * Copy of the module 2 scorer (labs/.../ExtractionScorer.java) on the app's {@link JobOffer}, so that both modules
 * stay independent: same normalisation (case, spaces, list order ignored), same main score (amounts excluded).
 */
final class OfferScorer {

    static final List<String> AMOUNT_FIELDS = List.of("salaryMin", "salaryMax", "dailyRateMin", "dailyRateMax", "currency");

    static final List<String> FIELDS =
            Arrays.stream(JobOffer.class.getRecordComponents()).map(RecordComponent::getName).toList();

    static final List<String> MAIN_FIELDS = FIELDS.stream().filter(field -> !AMOUNT_FIELDS.contains(field)).toList();

    private OfferScorer() {
    }

    static Score score(Map<String, JobOffer> expected, Map<String, JobOffer> actual) {
        Map<String, Integer> correctByField = new LinkedHashMap<>();
        FIELDS.forEach(field -> correctByField.put(field, 0));
        List<Difference> differences = new ArrayList<>();
        int perfectOnMainFields = 0;
        int perfectOnAllFields = 0;
        for (String id : new TreeSet<>(expected.keySet())) {
            JobOffer wanted = expected.get(id);
            JobOffer got = actual.get(id);
            boolean mainOk = true;
            boolean allOk = true;
            for (String field : FIELDS) {
                Object wantedValue = value(wanted, field);
                Object gotValue = got == null ? "(échec)" : value(got, field);
                if (got != null && Objects.equals(normalise(wantedValue), normalise(gotValue))) {
                    correctByField.merge(field, 1, Integer::sum);
                } else {
                    differences.add(new Difference(id, field, wantedValue, gotValue));
                    allOk = false;
                    mainOk &= AMOUNT_FIELDS.contains(field);
                }
            }
            perfectOnMainFields += mainOk ? 1 : 0;
            perfectOnAllFields += allOk ? 1 : 0;
        }
        return new Score(expected.size(), correctByField, perfectOnMainFields, perfectOnAllFields, differences);
    }

    private static Object value(JobOffer offer, String field) {
        try {
            return JobOffer.class.getMethod(field).invoke(offer);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No accessor for " + field, e);
        }
    }

    private static Object normalise(Object value) {
        return switch (value) {
            case null -> null;
            case String text -> text.strip().toLowerCase(Locale.ROOT);
            case Collection<?> items -> items.stream().map(OfferScorer::normalise).collect(Collectors.toSet());
            default -> value;
        };
    }

    record Difference(String offerId, String field, Object expected, Object actual) {
    }

    record Score(int offers, Map<String, Integer> correctByField, int perfectOnMainFields, int perfectOnAllFields,
            List<Difference> differences) {

        /** Main score: share of right values over the main fields of every offer, in percent. */
        double mainAccuracy() {
            int right = MAIN_FIELDS.stream().mapToInt(correctByField::get).sum();
            return 100.0 * right / (MAIN_FIELDS.size() * offers);
        }
    }
}
