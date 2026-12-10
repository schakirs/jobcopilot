package io.github.schakirs.jobcopilot.labs.ollama;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Body of {@code POST /api/chat}. {@code stream = false}: one JSON answer instead of one line per fragment. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record ChatRequest(String model, List<Message> messages, boolean stream, Options options) {
}
