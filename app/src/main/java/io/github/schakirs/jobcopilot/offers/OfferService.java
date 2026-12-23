package io.github.schakirs.jobcopilot.offers;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Extract, check, store. Nothing is stored when the extraction breaks a rule:
 * the caller gets the violations and decides (fix the text, retry, review by hand).
 */
@Service
class OfferService {

    private final OfferExtractor extractor;
    private final JobOfferRules rules;
    private final StoredOfferRepository repository;
    private final String model;

    OfferService(OfferExtractor extractor, JobOfferRules rules, StoredOfferRepository repository,
            @Value("${spring.ai.ollama.chat.model}") String model) {
        this.extractor = extractor;
        this.rules = rules;
        this.repository = repository;
        this.model = model;
    }

    StoredOffer create(String rawText) {
        JobOffer offer = extractor.extract(rawText);
        List<String> violations = rules.violations(offer);
        if (!violations.isEmpty()) {
            throw new InvalidExtractionException(violations);
        }
        return repository.save(StoredOffer.of(offer, rawText, OfferExtractor.PROMPT_VERSION, model, Instant.now()));
    }

    Optional<StoredOffer> find(long id) {
        return repository.findById(id);
    }
}
