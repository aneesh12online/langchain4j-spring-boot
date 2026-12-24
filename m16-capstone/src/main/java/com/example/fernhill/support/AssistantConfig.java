package com.example.fernhill.support;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.observation.listener.ObservationChatModelListener;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AssistantConfig {

    @Bean
    ObservationChatModelListener chatObservations(ObservationRegistry observations, MeterRegistry meters) {
        return new ObservationChatModelListener(observations, meters);
    }

    @Bean
    SupportAssistant supportAssistant(ChatModel chatModel, ChatMemoryStore store,
                                      RetrievalAugmentor retrieval, OrderTools orderTools) {
        return AiServices.builder(SupportAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(customer -> MessageWindowChatMemory.builder()
                        .id(customer).maxMessages(30).chatMemoryStore(store).build())
                .retrievalAugmentor(retrieval)
                .tools(orderTools)
                .toolCallPolicy(ToolCallPolicy.limitCalls("findOrder", 5))
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .build();
    }
}
