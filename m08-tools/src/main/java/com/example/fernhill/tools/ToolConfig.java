package com.example.fernhill.tools;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ToolConfig {

    /** Built by hand, because @AiService in the 1.25.0-beta35 starter cannot set a tool call policy. */
    @Bean
    WorkshopAssistant workshopAssistant(ChatModel chatModel, ChatMemoryProvider memory, WorkshopTools tools) {
        return AiServices.builder(WorkshopAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memory)
                .tools(tools)
                .toolCallPolicy(ToolCallPolicy.limitCalls("freeSlots", 5))
                // only errors written for the model reach the model, everything else fails the request
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                // the model wrote the bad arguments, so it may see what was wrong and correct them
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .build();
    }

    @Bean
    ChatMemoryProvider chatMemoryProvider() {
        return id -> MessageWindowChatMemory.builder().id(id).maxMessages(30).build();
    }
}
