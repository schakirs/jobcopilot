package io.github.schakirs.jobcopilot.profile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * What is extracted from a resume: only what helps to compare it with an offer. No name, e-mail, phone or address,
 * on purpose. The number of years of experience is not a field either: the model copies the dates,
 * {@link ExperienceCalculator} does the maths.
 */
public record CandidateProfile(
        @NotEmpty List<String> targetRoles,
        @NotEmpty List<String> skills,
        List<String> languages,
        List<@Valid Experience> experiences) {

    public CandidateProfile {
        targetRoles = targetRoles == null ? List.of() : List.copyOf(targetRoles);
        skills = skills == null ? List.of() : List.copyOf(skills);
        languages = languages == null ? List.of() : List.copyOf(languages);
        experiences = experiences == null ? List.of() : List.copyOf(experiences);
    }

    /**
     * One job. Dates are {@code YYYY-MM}, or {@code YYYY} when the resume gives no month.
     * {@code endDate} is {@code null} for the current job.
     */
    public record Experience(
            @NotBlank String title,
            @Pattern(regexp = DATE, message = "doit être au format AAAA-MM ou AAAA") String startDate,
            @Pattern(regexp = DATE, message = "doit être au format AAAA-MM ou AAAA") String endDate,
            String summary) {

        static final String DATE = "\\d{4}(-(0[1-9]|1[0-2]))?";
    }
}
