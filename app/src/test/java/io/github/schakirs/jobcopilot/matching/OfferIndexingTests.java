package io.github.schakirs.jobcopilot.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import io.github.schakirs.jobcopilot.FakeEmbeddingModel;
import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** From POST /api/offers to the vector in Postgres, through the event. Only the two models are simulated. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FakeEmbeddingModel.Configuration.class})
@ActiveProfiles("test")
class OfferIndexingTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeEmbeddingModel embeddingModel;

    @Autowired
    IncompleteEventPublications incompleteEvents;

    @MockitoBean
    OllamaChatModel chatModel;

    @BeforeEach
    void setUp() {
        jdbc.sql("DELETE FROM job_offer").update();
        jdbc.sql("DELETE FROM event_publication").update();
        embeddingModel.available = true;
        when(chatModel.getOptions()).thenReturn(OllamaChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("""
                {"title": "Développeur Java", "company": null, "contractTypes": [], "seniority": null, "requiredSkills": [],
                 "niceToHaveSkills": [], "remote": null, "location": null, "salaryMin": null, "salaryMax": null,
                 "dailyRateMin": null, "dailyRateMax": null, "currency": null}""")))));
    }

    @Test
    void embedsAnOfferAfterItsCreation() {
        createOffer();

        awaitVectors(1);
        assertThat(jdbc.sql("SELECT model FROM offer_embedding").query(String.class).single()).isEqualTo("bge-m3");
    }

    @Test
    void keepsTheEventWhenTheModelIsDownAndEmbedsTheOfferLater() {
        embeddingModel.available = false;

        createOffer();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(
                jdbc.sql("SELECT status FROM event_publication").query(String.class).single()).isEqualTo("FAILED"));
        assertThat(vectors()).isZero();

        embeddingModel.available = true;
        // What republish-outstanding-events-on-restart does at startup
        incompleteEvents.resubmitIncompletePublications(event -> true);

        awaitVectors(1);
    }

    @Test
    void reindexesOnlyMissingVectorsAndThoseOfAnotherModel() {
        createOffer();
        createOffer();
        createOffer();
        awaitVectors(3);
        jdbc.sql("UPDATE offer_embedding SET model = 'old-model' WHERE offer_id = (SELECT min(id) FROM job_offer)").update();
        jdbc.sql("DELETE FROM offer_embedding WHERE offer_id = (SELECT max(id) FROM job_offer)").update();

        assertThat(mvc.post().uri("/api/matching/reindex")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{\"indexed\": 2, \"model\": \"bge-m3\"}");

        assertThat(jdbc.sql("SELECT count(*) FROM offer_embedding WHERE model = 'bge-m3'").query(Long.class).single())
                .isEqualTo(3);
    }

    private void createOffer() {
        assertThat(mvc.post().uri("/api/offers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"Développeur Java (offre fictive)\"}")).hasStatus(HttpStatus.CREATED);
    }

    private void awaitVectors(long expected) {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(vectors()).isEqualTo(expected));
    }

    private long vectors() {
        return jdbc.sql("SELECT count(*) FROM offer_embedding").query(Long.class).single();
    }
}
