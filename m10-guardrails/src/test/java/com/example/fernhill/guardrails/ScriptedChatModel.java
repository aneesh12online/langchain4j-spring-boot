package com.example.fernhill.guardrails;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.function.Supplier;

/** Lets every test of a shared Spring context use its own MockChatModel. */
record ScriptedChatModel(Supplier<? extends ChatModel> current) implements ChatModel {

    @Override
    public ChatResponse chat(ChatRequest request) {
        return current.get().chat(request);
    }
}
