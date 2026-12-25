package io.github.schakirs.jobcopilot.matching;

import java.util.Arrays;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The {@code offer_embedding} table: one vector per offer. Plain SQL rather than Spring AI's {@code VectorStore}, so that
 * the search can join {@code job_offer} and filter on its columns instead of copying them into a JSON metadata field.
 */
@Repository
class OfferEmbeddingStore {

    private final JdbcClient jdbc;

    OfferEmbeddingStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Safe to call twice for the same offer: an event can be delivered again. */
    void save(long offerId, String model, float[] embedding) {
        jdbc.sql("""
                        INSERT INTO offer_embedding (offer_id, model, embedding)
                        VALUES (:offerId, :model, CAST(:embedding AS vector))
                        ON CONFLICT (offer_id) DO UPDATE
                        SET model = EXCLUDED.model, embedding = EXCLUDED.embedding, embedded_at = now()
                        """)
                .param("offerId", offerId)
                .param("model", model)
                // pgvector reads "[0.1, 0.2, ...]", which is how Java prints an array
                .param("embedding", Arrays.toString(embedding))
                .update();
    }

    List<Long> offersEmbeddedWith(String model) {
        return jdbc.sql("SELECT offer_id FROM offer_embedding WHERE model = :model")
                .param("model", model)
                .query(Long.class)
                .list();
    }
}
