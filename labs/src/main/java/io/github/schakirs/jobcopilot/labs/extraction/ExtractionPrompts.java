package io.github.schakirs.jobcopilot.labs.extraction;

import java.util.Objects;

/**
 * The versioned prompts of an extraction, read from files by the caller (never written in the code).
 *
 * @param version name of the system prompt version, logged with each result (e.g. {@code extract-offer.v1})
 * @param system system prompt template, with a {@code {{schema}}} placeholder
 * @param correction message sent after an invalid answer, with an {@code {{errors}}} placeholder
 * @param offerMessage user message that carries the offer, with an {@code {{offre}}} placeholder: normally the offer
 *        between {@code <offre>} tags, the bare offer for the naive prompt of the injection lab (JC-2.5)
 */
public record ExtractionPrompts(String version, String system, String correction, String offerMessage) {

    public ExtractionPrompts {
        Objects.requireNonNull(version, "version");
        requirePlaceholder(system, "{{schema}}");
        requirePlaceholder(correction, "{{errors}}");
        requirePlaceholder(offerMessage, "{{offre}}");
    }

    private static void requirePlaceholder(String template, String placeholder) {
        if (template == null || !template.contains(placeholder)) {
            throw new IllegalArgumentException("Prompt template without " + placeholder);
        }
    }
}
