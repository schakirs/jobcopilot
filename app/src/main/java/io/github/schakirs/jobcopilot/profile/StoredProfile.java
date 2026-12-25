package io.github.schakirs.jobcopilot.profile;

import io.github.schakirs.jobcopilot.profile.CandidateProfile.Experience;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

/**
 * The row of {@code candidate_profile} and its {@code candidate_experience} rows (one Spring Data JDBC aggregate).
 * Neither the PDF nor its text is kept: a better prompt means importing the resume again.
 */
@Table("candidate_profile")
record StoredProfile(
        @Id Long id,
        List<String> targetRoles,
        List<String> skills,
        List<String> languages,
        @MappedCollection(idColumn = "profile_id", keyColumn = "position") List<StoredExperience> experiences,
        String promptVersion,
        String model,
        Instant importedAt) {

    @Table("candidate_experience")
    record StoredExperience(String title, String startDate, String endDate, String summary) {
    }

    static StoredProfile of(CandidateProfile profile, String promptVersion, String model, Instant importedAt) {
        return new StoredProfile(null, profile.targetRoles(), profile.skills(), profile.languages(),
                profile.experiences().stream()
                        .map(e -> new StoredExperience(e.title(), e.startDate(), e.endDate(), e.summary())).toList(),
                promptVersion, model, importedAt);
    }

    CandidateProfile toProfile() {
        return new CandidateProfile(targetRoles, skills, languages, experiences.stream()
                .map(e -> new Experience(e.title(), e.startDate(), e.endDate(), e.summary())).toList());
    }
}
