package io.github.schakirs.jobcopilot.profile;

import java.io.IOException;
import java.time.YearMonth;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
class ProfileController {

    private final ProfileService service;

    ProfileController(ProfileService service) {
        this.service = service;
    }

    @PostMapping(path = "/cv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ProfileResponse importCv(@RequestParam MultipartFile file) throws IOException {
        return ProfileResponse.of(service.importCv(file.getBytes()));
    }

    @GetMapping
    ResponseEntity<ProfileResponse> current() {
        return ResponseEntity.of(service.current().map(ProfileResponse::of));
    }

    @ExceptionHandler
    ProblemDetail invalidCv(InvalidCvException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        problem.setTitle("CV inutilisable");
        problem.setProperty("violations", e.violations());
        return problem;
    }

    /** {@code yearsOfExperience} is calculated on each read: it grows with time, unlike a stored number. */
    record ProfileResponse(CandidateProfile profile, int yearsOfExperience, String promptVersion, String model) {

        static ProfileResponse of(StoredProfile stored) {
            CandidateProfile profile = stored.toProfile();
            return new ProfileResponse(profile, ExperienceCalculator.years(profile.experiences(), YearMonth.now()),
                    stored.promptVersion(), stored.model());
        }
    }
}
