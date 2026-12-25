package io.github.schakirs.jobcopilot.matching;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.FakeEmbeddingModel;
import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import io.github.schakirs.jobcopilot.profile.ProfileCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Filters and order on a real pgvector. The offers are placed at a chosen distance from the profile: the closer the
 * {@code weight} to 1, the more the offer vector looks like the profile vector.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FakeEmbeddingModel.Configuration.class})
@ActiveProfiles("test")
class OfferMatchesTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeEmbeddingModel embeddingModel;

    @Autowired
    ProfileCatalog profiles;

    @Autowired
    OfferEmbeddingStore store;

    @BeforeEach
    void setUp() {
        jdbc.sql("DELETE FROM job_offer").update();
        jdbc.sql("DELETE FROM candidate_profile").update();
        jdbc.sql("""
                INSERT INTO candidate_profile (target_roles, skills, prompt_version, model, imported_at)
                VALUES ('{Développeur Java senior}', '{Java,Kafka}', 'test', 'test', now())""").update();
    }

    @Test
    void sortsTheOffersByDistanceWithTheProfile() {
        offer("moyenne", "{PERMANENT}", null, null, null, 0.5);
        offer("proche", "{PERMANENT}", null, null, null, 0.9);
        offer("loin", "{PERMANENT}", null, null, null, 0.1);

        assertTitles("", "proche", "moyenne", "loin");
    }

    @Test
    void filtersFirstEvenWhenAnIncompatibleOfferIsCloser() {
        offer("cdi", "{PERMANENT}", "ON_SITE", "SENIOR", null, 0.9);
        offer("freelance", "{FREELANCE}", "HYBRID", "SENIOR", 600, 0.5);
        offer("cdi ou freelance", "{PERMANENT,FREELANCE}", "FULL_REMOTE", "LEAD", 550, 0.3);

        assertTitles("?contract=FREELANCE", "freelance", "cdi ou freelance");
        assertTitles("?remote=HYBRID&remote=FULL_REMOTE", "freelance", "cdi ou freelance");
        assertTitles("?seniority=SENIOR", "cdi", "freelance");
        assertTitles("?contract=FREELANCE&minDailyRate=580", "freelance");
    }

    @Test
    void keepsUnknownValuesAndSaysSo() {
        offer("tjm inconnu", "{FREELANCE}", null, "SENIOR", null, 0.9);
        offer("tjm trop bas", "{FREELANCE}", "HYBRID", "SENIOR", 400, 0.8);
        offer("tjm suffisant", "{FREELANCE}", "HYBRID", "SENIOR", 500, 0.7);

        assertThat(mvc.get().uri("/api/offers/matches?minDailyRate=500&remote=HYBRID")).hasStatusOk().bodyJson()
                .hasPathSatisfying("$[*].title", v -> v.assertThat().asArray().containsExactly("tjm inconnu", "tjm suffisant"))
                .hasPathSatisfying("$[0].unknownCriteria", v -> v.assertThat().asArray().containsExactly("remote", "minDailyRate"))
                .hasPathSatisfying("$[1].unknownCriteria", v -> v.assertThat().asArray().isEmpty());
    }

    @Test
    void returnsTenOffersAtMost() {
        for (int i = 0; i < 12; i++) {
            offer("offre " + i, "{PERMANENT}", null, null, null, 0.5);
        }

        assertThat(mvc.get().uri("/api/offers/matches")).bodyJson().extractingPath("$").asArray().hasSize(10);
    }

    @Test
    void ignoresTheVectorsOfAnotherModel() {
        long id = offer("ancien modèle", "{PERMANENT}", null, null, null, 0.9);
        jdbc.sql("UPDATE offer_embedding SET model = 'old-model' WHERE offer_id = :id").param("id", id).update();

        assertTitles("");
    }

    @Test
    void asksForAResumeWhenThereIsNoProfile() {
        jdbc.sql("DELETE FROM candidate_profile").update();

        assertThat(mvc.get().uri("/api/offers/matches")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void refusesAnUnknownFilterValue() {
        assertThat(mvc.get().uri("/api/offers/matches?contract=STAGE")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri("/api/offers/matches?minDailyRate=-1")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private void assertTitles(String query, String... titles) {
        assertThat(mvc.get().uri("/api/offers/matches" + query)).hasStatusOk().bodyJson()
                .extractingPath("$[*].title").asArray().containsExactly((Object[]) titles);
    }

    private long offer(String title, String contractTypes, String remote, String seniority, Integer dailyRate, double weight) {
        long id = jdbc.sql("""
                        INSERT INTO job_offer (raw_text, title, contract_types, remote, seniority, daily_rate_max,
                                               prompt_version, model, extracted_at)
                        VALUES (:title, :title, CAST(:contractTypes AS text[]), :remote, :seniority, :dailyRate, 'test', 'test', now())
                        RETURNING id""")
                .param("title", title).param("contractTypes", contractTypes).param("remote", remote)
                .param("seniority", seniority).param("dailyRate", dailyRate)
                .query(Long.class).single();
        float[] profile = embeddingModel.embed(ProfileText.of(profiles.current().orElseThrow()));
        float[] other = embeddingModel.embed("un autre texte");
        float[] mixed = new float[profile.length];
        for (int i = 0; i < mixed.length; i++) {
            mixed[i] = (float) (weight * profile[i] + (1 - weight) * other[i]);
        }
        store.save(id, "bge-m3", mixed);
        return id;
    }
}
