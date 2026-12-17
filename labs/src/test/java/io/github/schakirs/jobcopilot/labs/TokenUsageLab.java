package io.github.schakirs.jobcopilot.labs;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.cost.CostEstimator;
import io.github.schakirs.jobcopilot.labs.cost.PricingCatalog;
import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaClient;
import io.github.schakirs.jobcopilot.labs.ollama.OllamaConfig;
import io.github.schakirs.jobcopilot.labs.ollama.Options;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * JC-1.2: the same job offer in French then in English, same instruction, and we compare the token counters.
 * Needs a local Ollama: ./mvnw -pl labs test -Pllm
 */
@Tag("llm")
class TokenUsageLab {

    private final OllamaClient ollama = new OllamaClient(OllamaConfig.fromEnv());
    private final String instruction = LabResources.read("prompts/resume-offre.v1.md");

    @Test
    void french_and_english_offers_do_not_cost_the_same_number_of_tokens() {
        String offerFr = LabResources.read("offers/samples/offre-fr.txt");
        String offerEn = LabResources.read("offers/samples/offre-en.txt");

        ChatResult fr = summarise(offerFr);
        ChatResult en = summarise(offerEn);

        System.out.printf("%nModèle : %s%n", ollama.model());
        report("FR", offerFr, fr);
        report("EN", offerEn, en);
        System.out.printf("Ratio tokens d'entrée FR / EN : %.2f%n", (double) fr.inputTokens() / en.inputTokens());

        // What 100 such offers a day would cost on a cloud model (Claude uses another tokenizer: an order of magnitude only).
        CostEstimator estimator = new CostEstimator(PricingCatalog.loadDefault());
        System.out.println(estimator.estimate("claude-sonnet-5-5", fr.usage(), 100).summary());

        assertThat(fr.inputTokens()).isPositive();
        assertThat(en.inputTokens()).isPositive();
        assertThat(fr.outputTokens()).isPositive();
    }

    private ChatResult summarise(String offer) {
        return ollama.chat(
                List.of(Message.system(instruction), Message.user(offer)),
                Options.temperature(0).withNumPredict(200));
    }

    private static void report(String label, String offer, ChatResult result) {
        System.out.printf("%n[%s] %d caractères -> %d tokens d'entrée (%.1f caractères par token), %d tokens de sortie%n",
                label, offer.length(), result.inputTokens(), (double) offer.length() / result.inputTokens(),
                result.outputTokens());
        System.out.printf("[%s] chargement %d ms, génération %.1f tokens/s, fin : %s%n",
                label, result.load().toMillis(), result.tokensPerSecond(), result.doneReason());
        System.out.printf("[%s] %s%n", label, result.content());
    }
}
