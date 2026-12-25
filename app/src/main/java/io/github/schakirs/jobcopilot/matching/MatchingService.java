package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.profile.CandidateProfile;
import io.github.schakirs.jobcopilot.profile.ProfileCatalog;
import java.util.List;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Compares the candidate profile with the offers. */
@Service
class MatchingService {

    static final int LIMIT = 10;

    private final ProfileCatalog profiles;
    private final EmbeddingModel embeddingModel;
    private final OfferSearch search;
    private final String model;

    MatchingService(ProfileCatalog profiles, EmbeddingModel embeddingModel, OfferSearch search,
            @Value("${spring.ai.ollama.embedding.model}") String model) {
        this.profiles = profiles;
        this.embeddingModel = embeddingModel;
        this.search = search;
        this.model = model;
    }

    /**
     * The profile is embedded on each search, with the same local model as the offers. Its vector is personal data too,
     * so it is not stored: about half a second on CPU is a fair price for that.
     */
    List<OfferMatch> closestOffers(MatchCriteria criteria) {
        CandidateProfile profile = profiles.current().orElseThrow(NoProfileException::new);
        return search.closest(embeddingModel.embed(ProfileText.of(profile)), model, criteria, LIMIT);
    }

    static class NoProfileException extends RuntimeException {
    }
}
