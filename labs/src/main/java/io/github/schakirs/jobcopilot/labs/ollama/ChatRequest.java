package io.github.schakirs.jobcopilot.labs.ollama;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * Body of {@code POST /api/chat}. {@code stream = false}: one JSON answer instead of one line per fragment.
 * {@code format}: a JSON schema that constrains the generation (structured output); not sent when null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
record ChatRequest(String model, List<Message> messages, boolean stream, Options options, JsonNode format) {
}
