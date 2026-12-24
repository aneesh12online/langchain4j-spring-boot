package com.example.fernhill.rag;

import dev.langchain4j.invocation.InvocationParameters;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

@AiService(wiringMode = AiServiceWiringMode.EXPLICIT,
        chatModel = "openAiChatModel",
        chatMemoryProvider = "chatMemoryProvider",
        retrievalAugmentor = "retrievalAugmentor")
public interface KnowledgeAssistant {

    @SystemMessage("""
            You answer questions about Fernhill Cycles.
            Use only the information that comes with the question, and name the file it is from.
            If the information does not answer the question, say that you do not know.
            """)
    Result<String> answer(@MemoryId String conversationId, @UserMessage String question,
                          InvocationParameters parameters);
}
