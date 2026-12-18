package io.github.schakirs.jobcopilot.labs.extraction;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Compares extractions with the hand-checked expected ones, field by field.
 *
 * <ul>
 *   <li>Texts: equal after trimming, case ignored. A typo is an error: the candidate would search for the wrong word.</li>
 *   <li>Lists: compared as sets, order ignored, each element normalised like a text.</li>
 *   <li>A failed extraction counts as wrong on every field.</li>
 * </ul>
 * The main score leaves out the amounts (salary, daily rate, currency): most offers show none, so they are reported
 * apart, as a hallucination test.
 */
public final class ExtractionScorer {

    public static final List<String> AMOUNT_FIELDS = List.of("salaryMin", "salaryMax", "dailyRateMin", "dailyRateMax", "currency");

    public static final List<String> FIELDS =
            Arrays.stream(JobOffer.class.getRecordComponents()).map(RecordComponent::getName).toList();

    public static final List<String> MAIN_FIELDS =
            FIELDS.stream().filter(field -> !AMOUNT_FIELDS.contains(field)).toList();

    private ExtractionScorer() {
    }

    public static Score score(Map<String, JobOffer> expected, Map<String, JobOffer> actual) {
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
            case Collection<?> items -> items.stream().map(ExtractionScorer::normalise).collect(Collectors.toSet());
            default -> value;
        };
    }

    /** One field where the extraction differs from the expected value. */
    public record Difference(String offerId, String field, Object expected, Object actual) {
    }

    /**
     * @param offers number of reference offers
     * @param correctByField per field, in record order, the number of offers where it is right
     */
    public record Score(int offers, Map<String, Integer> correctByField, int perfectOnMainFields, int perfectOnAllFields,
            List<Difference> differences) {

        /** Main score: share of right values over the main fields of every offer, in percent. */
        public double mainAccuracy() {
            int right = MAIN_FIELDS.stream().mapToInt(correctByField::get).sum();
            return 100.0 * right / (MAIN_FIELDS.size() * offers);
        }

        public Set<String> fieldsWithErrors() {
            return differences.stream().map(Difference::field).collect(Collectors.toCollection(TreeSet::new));
        }
    }
}
