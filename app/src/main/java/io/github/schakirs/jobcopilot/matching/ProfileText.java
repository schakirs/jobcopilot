package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.profile.CandidateProfile;
import io.github.schakirs.jobcopilot.profile.CandidateProfile.Experience;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The text of the profile that is embedded and compared with the offers. It only says what the job is about:
 * dates and languages would add noise, and the hard criteria (contract, daily rate) are SQL filters.
 */
final class ProfileText {

    private ProfileText() {
    }

    static String of(CandidateProfile profile) {
        return """
                %s

                Compétences : %s

                Expériences :
                %s""".formatted(
                String.join(", ", profile.targetRoles()),
                String.join(", ", profile.skills()),
                profile.experiences().stream().map(ProfileText::line).collect(Collectors.joining("\n")));
    }

    private static String line(Experience experience) {
        return "- " + experience.title() + Objects.requireNonNullElse(experience.summary(), "").transform(
                summary -> summary.isBlank() ? "" : " : " + summary);
    }
}
