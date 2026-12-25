package io.github.schakirs.jobcopilot.offers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import io.github.schakirs.jobcopilot.FakeEmbeddingModel;
import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * The whole chain except the model: HTTP, validation, rules, Spring Data JDBC and Flyway on a real Postgres.
 * The extractor is replaced: what the model would answer is given by each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FakeEmbeddingModel.Configuration.class})
@ActiveProfiles("test")
class OfferControllerTests {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    OfferExtractor extractor;

    @Test
    void storesAValidExtractionAndReturnsIt() {
        when(extractor.extract(anyString())).thenReturn(new JobOffer("Tech Lead Java", "Hélios Billetterie",
                List.of(ContractType.PERMANENT, ContractType.FREELANCE), Seniority.LEAD, List.of("Java", "Kafka"),
                List.of("Kubernetes"), RemotePolicy.HYBRID, "Paris", 70000, 80000, null, null, "EUR"));

        MvcTestResult created = post("{\"text\": \"Tech Lead Java chez Hélios Billetterie (société fictive)\"}");

        assertThat(created).hasStatus(HttpStatus.CREATED);
        String location = created.getResponse().getHeader("Location");
        assertThat(location).startsWith("/api/offers/");
        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.offer.title", v -> v.assertThat().isEqualTo("Tech Lead Java"))
                .hasPathSatisfying("$.offer.contractTypes", v -> v.assertThat().asArray().containsExactly("PERMANENT", "FREELANCE"))
                .hasPathSatisfying("$.offer.niceToHaveSkills", v -> v.assertThat().asArray().containsExactly("Kubernetes"))
                .hasPathSatisfying("$.promptVersion", v -> v.assertThat().isEqualTo("extract-offer.v3"))
                .hasPathSatisfying("$.model", v -> v.assertThat().isEqualTo("llama3.1:8b"));
    }

    @Test
    void rejectsAnExtractionThatBreaksABusinessRule() {
        when(extractor.extract(anyString())).thenReturn(new JobOffer("Développeur Java", null, List.of(), null,
                List.of(), List.of(), null, null, 65000, 55000, null, null, null));

        assertThat(post("{\"text\": \"Développeur Java, 65-55 K\"}"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .hasPathSatisfying("$.violations", v -> v.assertThat().asArray().containsExactlyInAnyOrder(
                        "salaryMin (65000) doit être inférieur ou égal à salaryMax (55000)",
                        "currency : obligatoire quand un salaire ou un TJM est extrait"));
    }

    @Test
    void rejectsABlankTextWithoutCallingTheModel() {
        assertThat(post("{\"text\": \"  \"}")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void answersNotFoundForAnUnknownOffer() {
        assertThat(mvc.get().uri("/api/offers/999999")).hasStatus(HttpStatus.NOT_FOUND);
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri("/api/offers").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
