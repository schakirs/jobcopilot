package io.github.schakirs.jobcopilot.offers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;

/**
 * Unit test with a simulated ChatModel: checks what is sent to the model and how its JSON comes back.
 */
class OfferExtractorTest {

    private static final String ANSWER = """
            {"title": "Développeur Java senior", "company": "Atelier Brume", "contractTypes": ["PERMANENT"],
             "seniority": "SENIOR", "requiredSkills": ["Java", "Spring Boot"], "niceToHaveSkills": [],
             "remote": "HYBRID", "location": "Nantes", "salaryMin": 60000, "salaryMax": 70000,
             "dailyRateMin": null, "dailyRateMax": null, "currency": "EUR"}
            """;

    private final ChatModel model = mock(ChatModel.class);

    @Test
    void extractsTheOfferFromTheModelAnswer() {
        when(model.getOptions()).thenReturn(OllamaChatOptions.builder().build());
        when(model.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(ANSWER)))));

        JobOffer offer = new OfferExtractor(ChatClient.builder(model).build())
                .extract("  Développeur Java senior chez Atelier Brume (société fictive), Nantes.  ");

        assertThat(offer.title()).isEqualTo("Développeur Java senior");
        assertThat(offer.contractTypes()).containsExactly(ContractType.PERMANENT);
        assertThat(offer.seniority()).isEqualTo(Seniority.SENIOR);
        assertThat(offer.salaryMax()).isEqualTo(70000);
        assertThat(offer.dailyRateMin()).isNull();

        ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
        // One call: a null salary or TJM is a valid answer, the validation advisor does not ask again
        verify(model).call(prompt.capture());
        assertThat(prompt.getValue().getSystemMessage().getText())
                .contains("<regles>")
                .doesNotContain("{{schema}}");
        assertThat(prompt.getValue().getUserMessage().getText())
                .startsWith("<offre>\nDéveloppeur Java senior chez Atelier Brume");
    }

    @Test
    void schemaKeepsTheRecordOrderAndAllowsNullScalars() {
        String schema = JobOfferOutputConverter.generateSchema();

        assertThat(schema.indexOf("\"title\"")).isLessThan(schema.indexOf("\"salaryMin\""));
        assertThat(schema).containsPattern("\"salaryMin\"\\s*:\\s*\\{\\s*\"type\"\\s*:\\s*\\[\\s*\"integer\",\\s*\"null\"");
        assertThat(schema).contains("\"additionalProperties\" : false");
    }
}
