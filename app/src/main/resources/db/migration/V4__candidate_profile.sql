-- JC-4.1: the candidate profile extracted from the resume. One row: JobCopilot has one user.
-- No PDF, no raw text, no name or contact details: matching does not need them.
CREATE TABLE candidate_profile (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    target_roles   TEXT[]      NOT NULL,
    skills         TEXT[]      NOT NULL,
    languages      TEXT[]      NOT NULL DEFAULT '{}',
    prompt_version TEXT        NOT NULL,
    model          TEXT        NOT NULL,
    imported_at    TIMESTAMPTZ NOT NULL
);

CREATE TABLE candidate_experience (
    profile_id BIGINT  NOT NULL REFERENCES candidate_profile (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    title      TEXT    NOT NULL,
    -- YYYY-MM or YYYY, as in the resume; end_date is null for the current job
    start_date TEXT,
    end_date   TEXT,
    summary    TEXT,
    PRIMARY KEY (profile_id, position)
);
