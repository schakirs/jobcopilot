package io.github.schakirs.jobcopilot.profile;

import java.util.List;

/** The resume cannot be used: unreadable PDF, no text in it, too long, or an extraction that breaks a rule. */
class InvalidCvException extends RuntimeException {

    private final List<String> violations;

    InvalidCvException(String message) {
        this(message, List.of());
    }

    InvalidCvException(String message, List<String> violations) {
        super(message);
        this.violations = List.copyOf(violations);
    }

    List<String> violations() {
        return violations;
    }
}
