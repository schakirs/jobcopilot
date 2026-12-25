package io.github.schakirs.jobcopilot.offers;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** What the other modules may read about offers. */
@Service
public class OfferCatalog {

    private final StoredOfferRepository repository;

    OfferCatalog(StoredOfferRepository repository) {
        this.repository = repository;
    }

    /** The original text of an offer, as it was submitted. */
    public Optional<String> textOf(long offerId) {
        return repository.findById(offerId).map(StoredOffer::rawText);
    }

    public List<Long> allIds() {
        return repository.findAllIds();
    }
}
