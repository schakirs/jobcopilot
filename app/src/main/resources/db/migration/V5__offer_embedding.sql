-- JC-4.2: one vector per offer, computed when the offer is created.
CREATE TABLE offer_embedding (
    offer_id    BIGINT PRIMARY KEY REFERENCES job_offer (id) ON DELETE CASCADE,
    -- Vectors of two models cannot be compared: this column says which offers to embed again after a change
    model       TEXT         NOT NULL,
    -- 1024 is the size of bge-m3 (JC-4.4)
    embedding   vector(1024) NOT NULL,
    embedded_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- No HNSW index yet: with a few offers, the exact search is instant and perfect (see JC-4.5).
