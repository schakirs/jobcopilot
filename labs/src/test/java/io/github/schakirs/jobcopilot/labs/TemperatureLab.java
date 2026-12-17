package io.github.schakirs.jobcopilot.labs;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaClient;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaConfig;
import io.github.schakirs.jobcopilot.labs.ollama.Options;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * JC-1.3: the same request five times at temperature 0, then five times at temperature 1.
 * Needs a local Ollama: ./mvnw -pl labs test -Pllm -Dtest=TemperatureLab
 */
@Tag("llm")
class TemperatureLab {

    private static final int RUNS = 5;

    private final OllamaClient ollama = new OllamaClient(OllamaConfig.fromEnv());
    private final List<Message> messages = List.of(
            Message.system(LabResources.read("prompts/resume-offre.v1.md")),
            Message.user(LabResources.read("offers/samples/offre-fr.txt")));

    @Test
    void temperature_changes_how_much_the_answers_vary() {
        System.out.printf("%nModèle : %s%n", ollama.model());

        Set<String> atZero = run(0.0);
        Set<String> atOne = run(1.0);

        System.out.printf("%nRéponses distinctes sur %d : %d à temperature 0, %d à temperature 1%n",
                RUNS, atZero.size(), atOne.size());

        // No assertion on the number of distinct answers: temperature 0 is not a determinism guarantee
        // (GPU arithmetic, batching), and that is precisely what this lab lets you observe.
        assertThat(atZero).isNotEmpty();
        assertThat(atOne).isNotEmpty();
    }

    private Set<String> run(double temperature) {
        System.out.printf("%n--- temperature %.1f ---%n", temperature);
        List<String> answers = new ArrayList<>();
        for (int i = 1; i <= RUNS; i++) {
            ChatResult result = ollama.chat(messages, Options.temperature(temperature).withNumPredict(150));
            System.out.printf("[%d] (%d tokens) %s%n", i, result.outputTokens(), result.content());
            answers.add(result.content().strip());
        }
        return new LinkedHashSet<>(answers);
    }
}
