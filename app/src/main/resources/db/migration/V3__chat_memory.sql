-- JC-3.4: conversation memory of the coach (Spring AI JdbcChatMemoryRepository, Postgres dialect).
-- Same schema as Spring AI's schema-postgresql.sql, created here because the schema only changes through Flyway
-- (spring.ai.chat.memory.repository.jdbc.initialize-schema=never).
-- Contains personal data (interview answers): a retention period and a purge come with module 10.
CREATE TABLE spring_ai_chat_memory (
    conversation_id VARCHAR(36) NOT NULL,
    content         TEXT        NOT NULL,
    type            VARCHAR(10) NOT NULL CHECK (type IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    "timestamp"     TIMESTAMP   NOT NULL,
    sequence_id     BIGINT      NOT NULL
);

CREATE INDEX spring_ai_chat_memory_conversation_id_timestamp_idx
    ON spring_ai_chat_memory (conversation_id, "timestamp");

CREATE INDEX spring_ai_chat_memory_conversation_id_sequence_id_idx
    ON spring_ai_chat_memory (conversation_id, sequence_id);
