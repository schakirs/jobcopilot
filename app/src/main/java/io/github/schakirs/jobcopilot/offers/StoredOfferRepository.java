package io.github.schakirs.jobcopilot.offers;

import org.springframework.data.repository.ListCrudRepository;

interface StoredOfferRepository extends ListCrudRepository<StoredOffer, Long> {
}
