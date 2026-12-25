package io.github.schakirs.jobcopilot.offers;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Extract, check, store. Nothing is stored when the extraction breaks a rule:
 * the caller gets the violations and decides (fix the text, retry, review by hand).
 * {@link OfferCreated} is recorded in the same transaction as the offer: both are saved, or neither.
 */
@Service
class OfferService {

    private final OfferExtractor extractor;
    private final JobOfferRules rules;
    private final StoredOfferRepository repository;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final String model;

    OfferService(OfferExtractor extractor, JobOfferRules rules, StoredOfferRepository repository,
            ApplicationEventPublisher events, TransactionTemplate transaction,
            @Value("${spring.ai.ollama.chat.model}") String model) {
        this.extractor = extractor;
        this.rules = rules;
        this.repository = repository;
        this.events = events;
        this.transaction = transaction;
        this.model = model;
    }

    StoredOffer create(String rawText) {
        JobOffer offer = extractor.extract(rawText);
        List<String> violations = rules.violations(offer);
        if (!violations.isEmpty()) {
            throw new InvalidExtractionException(violations);
        }
        StoredOffer extracted = StoredOffer.of(offer, rawText, OfferExtractor.PROMPT_VERSION, model, Instant.now());
        return transaction.execute(status -> {
            StoredOffer stored = repository.save(extracted);
            events.publishEvent(new OfferCreated(stored.id()));
            return stored;
        });
    }

    Optional<StoredOffer> find(long id) {
        return repository.findById(id);
    }
}
