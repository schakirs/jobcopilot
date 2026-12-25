package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.offers.OfferCatalog;
import io.github.schakirs.jobcopilot.offers.OfferCreated;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;

/** Computes the embedding of each offer with the local model, once, when the offer is created. */
@Service
class OfferIndexer {

    private final OfferCatalog offers;
    private final EmbeddingModel embeddingModel;
    private final OfferEmbeddingStore store;
    private final String model;

    OfferIndexer(OfferCatalog offers, EmbeddingModel embeddingModel, OfferEmbeddingStore store,
            @Value("${spring.ai.ollama.embedding.model}") String model) {
        this.offers = offers;
        this.embeddingModel = embeddingModel;
        this.store = store;
        this.model = model;
    }

    /**
     * Runs after the commit of the offer, in another thread: the API has already answered. If it fails, Spring Modulith
     * keeps the event in {@code event_publication} and sends it again at the next start.
     */
    @ApplicationModuleListener
    void on(OfferCreated event) {
        index(event.offerId());
    }

    /**
     * Embeds the offers that have no vector, or a vector of another model: vectors of two models cannot be compared.
     * Each offer is saved on its own, so an interrupted run continues where it stopped.
     */
    int reindex() {
        Set<Long> upToDate = new HashSet<>(store.offersEmbeddedWith(model));
        List<Long> toIndex = offers.allIds().stream().filter(id -> !upToDate.contains(id)).toList();
        toIndex.forEach(this::index);
        return toIndex.size();
    }

    String model() {
        return model;
    }

    private void index(long offerId) {
        offers.textOf(offerId).ifPresent(text -> store.save(offerId, model, embeddingModel.embed(text)));
    }
}
