package io.github.schakirs.jobcopilot;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts the whole application against a real Postgres (Testcontainers).
 * Ollama is configured but never called: no model is needed in CI.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class JobCopilotApplicationTests {

    @Autowired
    JdbcClient jdbc;

    @Autowired
    OllamaChatModel ollamaChatModel;

    @Test
    void appliesFlywayMigrations() {
        Long vectorExtensions = jdbc.sql("select count(*) from pg_extension where extname = 'vector'")
                .query(Long.class)
                .single();

        assertThat(vectorExtensions).isEqualTo(1);
    }

    @Test
    void configuresTheLocalChatModel() {
        assertThat(ollamaChatModel.getOptions().getModel()).isEqualTo("llama3.1:8b");
        assertThat(ollamaChatModel.getOptions().getTemperature()).isEqualTo(0.1);
    }
}
