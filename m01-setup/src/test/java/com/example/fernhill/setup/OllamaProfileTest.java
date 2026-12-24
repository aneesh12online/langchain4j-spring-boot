package com.example.fernhill.setup;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("ollama")
class OllamaProfileTest {

    @Autowired
    ChatModel chatModel;

    @Test
    void creates_the_ollama_model_instead() {
        assertThat(chatModel).isInstanceOf(OllamaChatModel.class);
        assertThat(chatModel.defaultRequestParameters().modelName()).isEqualTo("llama3.1");
    }
}
