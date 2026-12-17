package io.github.schakirs.jobcopilot.labs.extraction;

import io.github.schakirs.jobcopilot.labs.ollama.ChatResult;
import io.github.schakirs.jobcopilot.labs.ollama.Message;
import io.github.schakirs.jobcopilot.labs.ollama.Options;
import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * The one thing the extractor needs from a model: answer a conversation under a JSON schema.
 * {@code OllamaClient::chat} fits it; tests plug in a fake model. Spring AI's {@code ChatModel} plays this role
 * from module 3, for every provider.
 */
@FunctionalInterface
public interface StructuredChatModel {

    ChatResult chat(List<Message> messages, Options options, JsonNode schema);
}
