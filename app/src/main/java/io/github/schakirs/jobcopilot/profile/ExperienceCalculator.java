package io.github.schakirs.jobcopilot.profile;

import io.github.schakirs.jobcopilot.profile.CandidateProfile.Experience;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Years of experience from the extracted dates. In Java and not in the prompt: module 2 showed that the model reads
 * well and calculates badly. Each month counts once, so two overlapping jobs are not added up.
 */
final class ExperienceCalculator {

    private ExperienceCalculator() {
    }

    /** Full years worked up to {@code today}. An experience without a start date is ignored. */
    static int years(List<Experience> experiences, YearMonth today) {
        Set<YearMonth> worked = new HashSet<>();
        for (Experience e : experiences) {
            if (e.startDate() == null) {
                continue;
            }
            YearMonth end = e.endDate() == null ? today : month(e.endDate(), 12);
            for (YearMonth m = month(e.startDate(), 1); !m.isAfter(end) && !m.isAfter(today); m = m.plusMonths(1)) {
                worked.add(m);
            }
        }
        return worked.size() / 12;
    }

    /** A year alone means January for a start and December for an end. */
    private static YearMonth month(String date, int defaultMonth) {
        return date.length() == 4 ? YearMonth.of(Integer.parseInt(date), defaultMonth) : YearMonth.parse(date);
    }
}
