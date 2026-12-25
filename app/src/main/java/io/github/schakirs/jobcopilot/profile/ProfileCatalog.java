package io.github.schakirs.jobcopilot.profile;

import java.util.Optional;
import org.springframework.stereotype.Service;

/** What the other modules may read about the candidate. Personal data: for the local model only. */
@Service
public class ProfileCatalog {

    private final ProfileService service;

    ProfileCatalog(ProfileService service) {
        this.service = service;
    }

    /** The profile of the last imported resume, if any. */
    public Optional<CandidateProfile> current() {
        return service.current().map(StoredProfile::toProfile);
    }
}
