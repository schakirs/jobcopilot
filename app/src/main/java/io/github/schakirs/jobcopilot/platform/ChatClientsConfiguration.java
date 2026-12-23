package io.github.schakirs.jobcopilot.platform;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The two chat clients of the application, one per model.
 *
 * <p>With two model starters on the classpath, Spring AI cannot choose which model the
 * auto-configured {@code ChatClient.Builder} should use, so it is disabled
 * ({@code spring.ai.chat.client.enabled=false}) and each client is built here.
 * Inject them by name: {@code ChatClient localClient} or {@code ChatClient cloudClient}.
 */
@Configuration(proxyBeanMethods = false)
class ChatClientsConfiguration {

    /**
     * Local model (Ollama). The default for everything, and the only client allowed to see
     * personal data (resume, profile, notes).
     */
    @Bean
    ChatClient localClient(OllamaChatModel model) {
        return client(model);
    }

    /**
     * Cloud model (Anthropic). Public data only, such as job offers: personal data never goes
     * through this client unless it is explicitly configured to.
     */
    @Bean
    ChatClient cloudClient(AnthropicChatModel model) {
        return client(model);
    }

    static ChatClient client(ChatModel model) {
        return ChatClient.builder(model)
                // Logs each request and response at DEBUG (logging.level.org.springframework.ai.chat.client.advisor)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
