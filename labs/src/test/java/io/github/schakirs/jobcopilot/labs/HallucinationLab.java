package io.github.schakirs.jobcopilot.labs;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaClient;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaConfig;
import io.github.schakirs.jobcopilot.labs.ollama.Options;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * JC-1.4: ask for the salary of an offer that gives none, without then with an explicit way out ("answer null").
 * Needs a local Ollama: ./mvnw -pl labs test -Pllm -Dtest=HallucinationLab
 */
@Tag("llm")
class HallucinationLab {

    private final OllamaClient ollama = new OllamaClient(OllamaConfig.fromEnv());
    private final String offerWithoutSalary = LabResources.read("offers/samples/offre-sans-salaire-fr.txt");

    @Test
    void an_explicit_way_out_reduces_invented_answers() {
        System.out.printf("%nModèle : %s%n", ollama.model());

        String withoutWayOut = ask("prompts/salaire-offre.v1.md");
        String withWayOut = ask("prompts/salaire-offre.v2.md");

        // v1: no assertion, the point is to see whether the model invents an amount.
        // v2: the instruction gives it a legitimate answer when the information is missing.
        assertThat(withWayOut).as("answer with the 'null' instruction").containsIgnoringCase("null");
    }

    private String ask(String promptPath) {
        ChatResult result = ollama.chat(
                List.of(Message.system(LabResources.read(promptPath)), Message.user(offerWithoutSalary)),
                Options.temperature(0).withNumPredict(100));
        String answer = result.content().strip();
        System.out.printf("%n[%s] %s%n", promptPath, answer);
        System.out.printf("[%s] %s%n", promptPath,
                answer.chars().anyMatch(Character::isDigit) ? "contient un chiffre : montant inventé ?" : "aucun chiffre");
        return answer;
    }
}
