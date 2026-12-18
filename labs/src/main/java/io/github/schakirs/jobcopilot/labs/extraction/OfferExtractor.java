package io.github.schakirs.jobcopilot.labs.extraction;

import io.github.schakirs.jobcopilot.labs.cost.TokenUsage;
import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import io.github.schakirs.jobcopilot.labs.ollama.Options;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Extracts a {@link JobOffer} from the text of an offer, with a bounded retry.
 *
 * <ol>
 *   <li>The system prompt carries the instructions and the generated schema; the offer goes in the user message,
 *       normally between {@code <offre>} tags, so that the model can tell data from instructions.</li>
 *   <li>The same schema goes in the request: the provider constrains the decoding (form).</li>
 *   <li>The answer is parsed and validated (content). If it fails, the invalid answer and the precise errors are
 *       appended to the conversation and the model tries again, at most {@value #MAX_ATTEMPTS} calls in all.
 *       After that, the result is a failure with its errors: the caller decides (log, manual review), nothing loops.</li>
 * </ol>
 */
public final class OfferExtractor {

    static final int MAX_ATTEMPTS = 3;

    /** Temperature 0: an extraction wants the most likely answer, the same every time, not creativity. */
    private static final Options OPTIONS = Options.temperature(0);

    private final StructuredChatModel model;
    private final ExtractionPrompts prompts;
    private final JobOfferValidator validator = new JobOfferValidator();
    private final ObjectNode schema = JobOfferSchema.generate();
    private final String systemPrompt;
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public OfferExtractor(StructuredChatModel model, ExtractionPrompts prompts) {
        this.model = model;
        this.prompts = prompts;
        this.systemPrompt = prompts.system().replace("{{schema}}", schema.toPrettyString());
    }

    public ExtractionResult extract(String offerText) {
        List<Message> conversation = new ArrayList<>(List.of(
                Message.system(systemPrompt),
                Message.user(prompts.offerMessage().replace("{{offre}}", offerText.strip()))));
        long inputTokens = 0;
        long outputTokens = 0;
        List<String> errors = List.of();
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            ChatResult answer = model.chat(conversation, OPTIONS, schema);
            inputTokens += answer.inputTokens();
            outputTokens += answer.outputTokens();
            ParsedAnswer parsed = parse(answer.content());
            errors = parsed.errors();
            if (errors.isEmpty()) {
                return new ExtractionResult(parsed.offer(), prompts.version(), attempt, List.of(),
                        new TokenUsage(inputTokens, outputTokens));
            }
            conversation.add(Message.assistant(answer.content()));
            conversation.add(Message.user(prompts.correction().replace("{{errors}}", bulletList(errors))));
        }
        return new ExtractionResult(null, prompts.version(), MAX_ATTEMPTS, errors, new TokenUsage(inputTokens, outputTokens));
    }

    private ParsedAnswer parse(String content) {
        JobOffer offer;
        try {
            offer = mapper.readValue(content, JobOffer.class);
        } catch (JacksonException e) {
            return new ParsedAnswer(null, List.of("JSON invalide : " + e.getOriginalMessage()));
        }
        if (offer == null) {
            return new ParsedAnswer(null, List.of("JSON invalide : réponse vide"));
        }
        return new ParsedAnswer(offer, validator.violations(offer));
    }

    private static String bulletList(List<String> errors) {
        return errors.stream().map(error -> "- " + error).collect(Collectors.joining("\n"));
    }

    private record ParsedAnswer(JobOffer offer, List<String> errors) {
    }
}
