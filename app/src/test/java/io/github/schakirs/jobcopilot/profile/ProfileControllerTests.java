package io.github.schakirs.jobcopilot.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.schakirs.jobcopilot.TestcontainersConfiguration;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.anthropic.AnthropicChatModel;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The whole chain on a real Postgres and a real (fictional) PDF. Only the two models are simulated. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ProfileControllerTests {

    private static final String ANSWER = """
            {"targetRoles": ["Développeur backend Java"], "skills": ["Java", "Kafka"], "languages": ["français", "anglais"],
             "experiences": [
               {"title": "Développeur backend senior", "startDate": "2022-03", "endDate": null, "summary": "Services Spring Boot"},
               {"title": "Développeur Java", "startDate": "%s", "endDate": "2022-02", "summary": null}]}
            """;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    StoredProfileRepository repository;

    @MockitoBean
    OllamaChatModel local;

    @MockitoBean
    AnthropicChatModel cloud;

    @BeforeEach
    void emptyDatabase() {
        repository.deleteAll();
        when(local.getOptions()).thenReturn(OllamaChatOptions.builder().build());
    }

    @Test
    void importsTheCvWithTheLocalModelOnlyAndReturnsTheProfile() throws IOException {
        localModelAnswers(ANSWER.formatted("2018-09"));

        assertThat(importCv("cv-fictif.pdf")).hasStatusOk();

        assertThat(mvc.get().uri("/api/profile")).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.profile.skills", v -> v.assertThat().asArray().containsExactly("Java", "Kafka"))
                .hasPathSatisfying("$.profile.experiences[1].title", v -> v.assertThat().isEqualTo("Développeur Java"))
                .hasPathSatisfying("$.yearsOfExperience", v -> v.assertThat().asNumber().satisfies(
                        years -> assertThat(years.intValue()).isGreaterThanOrEqualTo(8)))
                .hasPathSatisfying("$.promptVersion", v -> v.assertThat().isEqualTo("extract-profile.v1"));

        ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(local).call(prompt.capture());
        assertThat(prompt.getValue().getUserMessage().getText()).startsWith("<cv>").contains("Camille Exemple");
        // The rule of the project: a resume never reaches the cloud model
        verify(cloud, never()).call(any(Prompt.class));
    }

    @Test
    void aNewImportReplacesTheProfile() throws IOException {
        localModelAnswers(ANSWER.formatted("2018-09"));

        importCv("cv-fictif.pdf");
        importCv("cv-fictif.pdf");

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void keepsThePreviousProfileWhenTheExtractionBreaksARule() throws IOException {
        localModelAnswers(ANSWER.formatted("2018-09"));
        importCv("cv-fictif.pdf");
        localModelAnswers(ANSWER.formatted("septembre 2018"));

        assertThat(importCv("cv-fictif.pdf")).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT).bodyJson()
                .hasPathSatisfying("$.violations", v -> v.assertThat().asArray().containsExactly(
                        "experiences[1].startDate : doit être au format AAAA-MM ou AAAA"));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void refusesAScanWithoutCallingTheModel() throws IOException {
        assertThat(importCv("cv-scan-sans-texte.pdf")).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        verify(local, never()).call(any(Prompt.class));
    }

    @Test
    void answersNotFoundBeforeTheFirstImport() {
        assertThat(mvc.get().uri("/api/profile")).hasStatus(HttpStatus.NOT_FOUND);
    }

    private void localModelAnswers(String json) {
        when(local.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(json)))));
    }

    private MvcTestResult importCv(String pdf) throws IOException {
        return mvc.post().uri("/api/profile/cv").multipart()
                .file("file", CvReaderTest.pdf(pdf)).exchange();
    }
}
