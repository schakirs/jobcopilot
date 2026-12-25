package io.github.schakirs.jobcopilot.offers;

import java.util.List;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface StoredOfferRepository extends ListCrudRepository<StoredOffer, Long> {

    @Query("SELECT id FROM job_offer ORDER BY id")
    List<Long> findAllIds();
}
