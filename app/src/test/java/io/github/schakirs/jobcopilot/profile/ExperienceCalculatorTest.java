package io.github.schakirs.jobcopilot.profile;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.profile.CandidateProfile.Experience;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExperienceCalculatorTest {

    private static final YearMonth TODAY = YearMonth.of(2026, 12);

    @Test
    void adds_consecutive_jobs_up_to_today() {
        assertThat(years(job("2022-03", null), job("2018-09", "2022-02"))).isEqualTo(8);
    }

    @Test
    void counts_overlapping_jobs_once() {
        assertThat(years(job("2020-01", "2023-12"), job("2022-01", "2023-12"))).isEqualTo(4);
    }

    @Test
    void does_not_count_a_gap() {
        assertThat(years(job("2015-01", "2016-12"), job("2020-01", "2021-12"))).isEqualTo(4);
    }

    @Test
    void reads_a_year_alone_as_january_to_december() {
        assertThat(years(job("2019", "2021"))).isEqualTo(3);
    }

    @Test
    void ignores_a_missing_start_and_never_counts_the_future() {
        assertThat(years(job(null, "2020-12"), job("2026-01", "2040-12"))).isEqualTo(1);
        assertThat(years()).isZero();
    }

    private static int years(Experience... experiences) {
        return ExperienceCalculator.years(List.of(experiences), TODAY);
    }

    private static Experience job(String start, String end) {
        return new Experience("Développeur Java", start, end, null);
    }
}
