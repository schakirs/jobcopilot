package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

/** No LLM: a fake model replays scripted answers and records what it was sent. */
class OfferExtractorTest {

    private static final ExtractionPrompts PROMPTS = new ExtractionPrompts("extract-offer.test",
            "Extrais l'offre. Schéma : {{schema}}", "Invalide :\n{{errors}}", "<offre>\n{{offre}}\n</offre>");

    private static final String VALID = """
            {"title": "Développeur Java senior", "company": "Acme Fictive", "contractTypes": ["PERMANENT"],
             "seniority": "SENIOR", "requiredSkills": ["Java"], "niceToHaveSkills": [], "remote": "HYBRID",
             "location": "Lyon", "salaryMin": 55000, "salaryMax": 65000, "dailyRateMin": null, "dailyRateMax": null,
             "currency": "EUR"}""";

    private final Deque<String> answers = new ArrayDeque<>();
    private final List<List<Message>> calls = new ArrayList<>();
    private final OfferExtractor extractor = new OfferExtractor((messages, options, schema) -> {
        calls.add(List.copyOf(messages));
        assertThat(options.temperature()).isZero();
        assertThat(schema.get("properties").has("title")).isTrue();
        return new ChatResult(answers.removeFirst(), 100, 20, "stop", Duration.ZERO, Duration.ZERO, Duration.ZERO);
    }, PROMPTS);

    @Test
    void returns_the_first_valid_answer_with_the_offer_between_tags_and_the_schema_in_the_system_prompt() {
        answers.add(VALID);

        ExtractionResult result = extractor.extract("  Acme Fictive recrute un développeur Java senior.  ");

        assertThat(result.succeeded()).isTrue();
        assertThat(result.attempts()).isEqualTo(1);
        assertThat(result.promptVersion()).isEqualTo("extract-offer.test");
        assertThat(result.offer().salaryMin()).isEqualTo(55000);
        assertThat(result.usage().inputTokens()).isEqualTo(100);
        List<Message> sent = calls.getFirst();
        assertThat(sent.get(0).role()).isEqualTo("system");
        assertThat(sent.get(0).content()).doesNotContain("{{schema}}").contains("\"additionalProperties\"");
        assertThat(sent.get(1).content()).isEqualTo("<offre>\nAcme Fictive recrute un développeur Java senior.\n</offre>");
    }

    @Test
    void sends_the_invalid_answer_and_its_errors_back_then_accepts_the_correction() {
        answers.add("Voici le JSON : {");
        answers.add(VALID.replace("\"salaryMin\": 55000", "\"salaryMin\": 75000"));
        answers.add(VALID);

        ExtractionResult result = extractor.extract("Une offre.");

        assertThat(result.succeeded()).isTrue();
        assertThat(result.attempts()).isEqualTo(3);
        assertThat(result.usage().inputTokens()).isEqualTo(300);
        assertThat(result.usage().outputTokens()).isEqualTo(60);
        List<Message> second = calls.get(1);
        assertThat(second).hasSize(4);
        assertThat(second.get(2)).isEqualTo(Message.assistant("Voici le JSON : {"));
        assertThat(second.get(3).content()).startsWith("Invalide :\n- JSON invalide : ");
        assertThat(calls.get(2).getLast().content())
                .isEqualTo("Invalide :\n- salaryMin (75000) doit être inférieur ou égal à salaryMax (65000)");
    }

    @Test
    void gives_up_after_three_attempts_with_the_last_errors() {
        answers.add("{\"title\": \"Dev\", \"salaire\": 1}");
        answers.add("{\"title\": \"Dev\", \"salaire\": 1}");
        answers.add("{\"title\": \" \"}");

        ExtractionResult result = extractor.extract("Une offre.");

        assertThat(result.succeeded()).isFalse();
        assertThat(result.attempts()).isEqualTo(OfferExtractor.MAX_ATTEMPTS);
        assertThat(result.errors()).singleElement().asString().startsWith("title : ");
        assertThat(calls).hasSize(3);
    }
}
