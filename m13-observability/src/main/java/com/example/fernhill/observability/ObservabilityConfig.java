package com.example.fernhill.observability;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.observation.listener.ObservationChatModelListener;
import dev.langchain4j.service.AiServices;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ObservabilityConfig {

    /** The starters add every ChatModelListener bean to the models they create. */
    @Bean
    ObservationChatModelListener chatObservations(ObservationRegistry observations, MeterRegistry meters) {
        return new ObservationChatModelListener(observations, meters);
    }

    /** AI Service listeners are set on the builder, @AiService has no attribute for them. */
    @Bean
    WorkshopAssistant workshopAssistant(ChatModel chatModel, BookingTools tools, InvocationLog invocationLog) {
        return AiServices.builder(WorkshopAssistant.class)
                .chatModel(chatModel)
                .tools(tools)
                .registerListener(invocationLog)
                .build();
    }
}
