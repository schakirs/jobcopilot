package io.github.schakirs.jobcopilot.profile;

import org.springframework.data.repository.ListCrudRepository;

interface StoredProfileRepository extends ListCrudRepository<StoredProfile, Long> {
}
