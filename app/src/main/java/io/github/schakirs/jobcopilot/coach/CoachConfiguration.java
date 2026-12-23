package io.github.schakirs.jobcopilot.coach;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/**
 * The interview coach: the local model (the conversation holds personal data: answers, career),
 * a versioned system prompt and a conversation memory stored in Postgres.
 */
@Configuration(proxyBeanMethods = false)
class CoachConfiguration {

    static final String SYSTEM_PROMPT = "prompts/coach-system.v1.md";

    /**
     * Keeps the last 20 messages (10 exchanges) of each conversation. The model is stateless: the whole window
     * is sent again on every call, so this bound is what keeps the cost and latency of a long conversation flat.
     */
    static final int MEMORY_WINDOW = 20;

    @Bean
    ChatMemory chatMemory(ChatMemoryRepository repository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(MEMORY_WINDOW)
                .build();
    }

    /** Starts from the platform's local client (and its logger) and adds what is specific to the coach. */
    @Bean
    ChatClient coachClient(@Qualifier("localClient") ChatClient localClient, ChatMemory chatMemory) {
        return localClient.mutate()
                .defaultSystem(new ClassPathResource(SYSTEM_PROMPT))
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }
}
