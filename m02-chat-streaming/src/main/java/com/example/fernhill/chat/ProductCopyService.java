package com.example.fernhill.chat;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.output.FinishReason;
import org.springframework.stereotype.Service;

@Service
class ProductCopyService {

    record Draft(String text, int inputTokens, int outputTokens, boolean complete) {}

    private final ChatModel chatModel;

    ProductCopyService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    Draft write(String product, int maxTokens) {
        ChatRequest request = ChatRequest.builder()
                .messages(
                        SystemMessage.from("You write product copy for Fernhill Cycles. Two sentences, no superlatives."),
                        UserMessage.from("Product: " + product))
                .parameters(OpenAiChatRequestParameters.builder()
                        .maxCompletionTokens(maxTokens)
                        .build())
                .build();

        ChatResponse response = chatModel.chat(request);

        return new Draft(
                response.aiMessage().text(),
                response.tokenUsage().inputTokenCount(),
                response.tokenUsage().outputTokenCount(),
                response.finishReason() == FinishReason.STOP);
    }
}
