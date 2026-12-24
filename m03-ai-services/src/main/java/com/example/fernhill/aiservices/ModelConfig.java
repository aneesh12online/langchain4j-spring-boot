package com.example.fernhill.aiservices;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ModelConfig {

    /** A second, cheaper model next to the auto-configured openAiChatModel. */
    @Bean
    ChatModel fastChatModel(@Value("${langchain4j.open-ai.chat-model.api-key}") String apiKey,
                            @Value("${fernhill.models.fast}") String modelName) {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .build();
    }
}
