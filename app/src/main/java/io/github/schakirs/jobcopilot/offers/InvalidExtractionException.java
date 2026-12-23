package io.github.schakirs.jobcopilot.offers;

import java.util.List;

/** The model answered with valid JSON, but its content breaks a business rule. */
class InvalidExtractionException extends RuntimeException {

    private final List<String> violations;

    InvalidExtractionException(List<String> violations) {
        super("Extraction invalide : " + String.join(" ; ", violations));
        this.violations = List.copyOf(violations);
    }

    List<String> violations() {
        return violations;
    }
}
