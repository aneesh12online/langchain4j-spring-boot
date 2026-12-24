package com.example.fernhill.memory;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.test.mock.MockChatModel;
import dev.langchain4j.test.service.AiServiceCapture;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static dev.langchain4j.test.service.AiServiceCapture.capture;

@SpringBootTest(properties = {"OPENAI_API_KEY=test-key", "fernhill.memory.max-messages=5"})
class ChatMemoryTest {

    @TestBean
    ChatModel chatModel;

    static ChatModel chatModel() {
        return MockChatModel.thatResponds(request -> AiMessage.from("ok")).thenRepeats();
    }

    @Autowired ShopAssistant assistant;
    @Autowired ConversationService conversations;
    @Autowired JdbcChatMemoryStore store;
    @Autowired ChatMemoryProvider memoryProvider;

    @Test
    void sends_earlier_turns_to_the_model() {
        assistant.chat("priya", "I ride a Tourer");

        AiServiceCapture capture = capture(() -> assistant.chat("priya", "Which tyres fit?"));

        assertThat(capture.lastRequest().messages()).extracting(ChatMessage::type).hasToString(
                "[SYSTEM, USER, AI, USER]");
    }

    @Test
    void keeps_conversations_apart() {
        assistant.chat("ana", "My name is Ana");

        AiServiceCapture capture = capture(() -> assistant.chat("ben", "Who am I?"));

        assertThat(capture.lastRequest().messages()).noneMatch(m -> m.toString().contains("Ana"));
    }

    @Test
    void drops_the_oldest_messages_but_keeps_the_system_message() {
        for (int i = 1; i <= 5; i++) {
            assistant.chat("window", "message " + i);
        }

        List<ChatMessage> stored = store.getMessages("window");

        assertThat(stored).hasSize(5);
        assertThat(stored.getFirst()).isInstanceOf(SystemMessage.class);
        assertThat(stored).contains(UserMessage.from("message 5")).doesNotContain(UserMessage.from("message 1"));
    }

    @Test
    void survives_a_restart() {
        assistant.chat("restart", "I ride a Racer");

        // a second AI Service, as a restarted application would build it
        MockChatModel model = MockChatModel.thatResponds("ok");
        ShopAssistant afterRestart = AiServices.builder(ShopAssistant.class)
                .chatModel(model)
                .chatMemoryProvider(memoryProvider)
                .build();
        afterRestart.chat("restart", "What do I ride?");

        assertThat(model.lastRequest().messages()).contains(UserMessage.from("I ride a Racer"));
    }

    @Test
    void forgets_on_request() {
        conversations.chat("gone", "hello");
        conversations.forget("gone");

        assertThat(store.getMessages("gone")).isEmpty();
    }

    @Test
    void forgets_old_conversations() {
        conversations.chat("old", "hello");

        assertThat(conversations.forgetOlderThan(Duration.ofDays(30))).isZero();
        assertThat(conversations.forgetOlderThan(Duration.ZERO.minusSeconds(5))).isPositive();
    }

    @Test
    void parallel_messages_to_one_conversation_are_all_kept_in_order() {
        CompletableFuture<?>[] calls = IntStream.range(0, 2)
                .mapToObj(i -> CompletableFuture.runAsync(() -> conversations.chat("parallel", "m" + i)))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(calls).join();

        assertThat(store.getMessages("parallel")).extracting(ChatMessage::type).hasToString(
                "[SYSTEM, USER, AI, USER, AI]");
    }
}
