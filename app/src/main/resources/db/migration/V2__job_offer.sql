-- JC-3.3: job offers extracted by the model, with the raw text and how they were extracted.
CREATE TABLE job_offer (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    raw_text            TEXT        NOT NULL,
    title               TEXT        NOT NULL,
    company             TEXT,
    contract_types      TEXT[]      NOT NULL DEFAULT '{}',
    seniority           TEXT,
    required_skills     TEXT[]      NOT NULL DEFAULT '{}',
    nice_to_have_skills TEXT[]      NOT NULL DEFAULT '{}',
    remote              TEXT,
    location            TEXT,
    salary_min          INTEGER,
    salary_max          INTEGER,
    daily_rate_min      INTEGER,
    daily_rate_max      INTEGER,
    currency            CHAR(3),
    -- Traceability: which prompt and which model produced this extraction (re-extract when they change)
    prompt_version      TEXT        NOT NULL,
    model               TEXT        NOT NULL,
    extracted_at        TIMESTAMPTZ NOT NULL
);
