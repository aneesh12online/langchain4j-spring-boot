package com.example.fernhill.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.invocation.InvocationParameters;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.service.Result;
import dev.langchain4j.test.mock.MockChatModel;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
class KnowledgeAssistantTest {

    static MockChatModel script;

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return new ScriptedChatModel(() -> script);
    }

    @Autowired KnowledgeAssistant assistant;

    @Test
    void puts_the_best_matching_text_into_the_prompt() {
        script = MockChatModel.thatResponds("Five years (warranty.txt).");

        Result<String> result = assistant.answer("c1", "How long is the frame covered?", role("customer"));

        assertThat(script.lastRequest())
                .hasLastUserMessageContaining("warranty of five years")
                .hasLastUserMessageContaining("file_name: warranty.txt");
        assertThat(files(result)).contains("warranty.txt").doesNotContain("goodwill.txt");
    }

    @Test
    void staff_also_see_staff_documents() {
        script = MockChatModel.thatResponds("Ask the manager to sign (goodwill.txt).");

        Result<String> result = assistant.answer("c2",
                "Free frame repair after the warranty has ended?", role("staff"));

        assertThat(files(result)).contains("goodwill.txt");
    }

    @Test
    void a_missing_role_is_treated_as_customer() {
        script = MockChatModel.thatResponds("I do not know.");

        Result<String> result = assistant.answer("c3",
                "Free frame repair after the warranty has ended?", new InvocationParameters());

        assertThat(files(result)).doesNotContain("goodwill.txt");
    }

    @Test
    void a_follow_up_question_is_rewritten_before_the_search() {
        script = MockChatModel.thatResponds("One working day.")
                .thenResponds("What does a full service include and how long does it take?") // rewritten query
                .thenResponds("Three working days.");

        assistant.answer("c4", "How long does a basic service take?", role("customer"));
        Result<String> result = assistant.answer("c4", "And the other one?", role("customer"));

        assertThat(script.requests()).hasSize(3);
        assertThat(files(result).getFirst()).isEqualTo("servicing.txt");
    }

    private static InvocationParameters role(String role) {
        return InvocationParameters.from("role", role);
    }

    private static List<String> files(Result<String> result) {
        return result.sources().stream().map(Content::textSegment)
                .map(segment -> segment.metadata().getString(Document.FILE_NAME)).toList();
    }
}
