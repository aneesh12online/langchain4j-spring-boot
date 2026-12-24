package com.example.fernhill.agentic;

import com.example.fernhill.agentic.ListingWorkflow.Listing;
import dev.langchain4j.agentic.agent.AgentInvocationException;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.test.mock.MockChatModel;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
class WorkflowTest {

    static ChatModel script;

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return new ScriptedChatModel(() -> script);
    }

    @Autowired ListingWorkflow workflow;
    @Autowired QuestionRouter router;
    @Autowired AgentLog log;

    @BeforeEach
    void clear() {
        log.clear();
    }

    @Test
    void improves_the_text_until_the_score_is_good_enough() {
        Iterator<String> scores = List.of("0.5", "0.9").iterator();
        script = byPrompt(scores);

        Listing listing = workflow.create("U-17");

        assertThat(listing).isEqualTo(new Listing("honest text", "ehrlicher Text", "steel, touring, used", 0.9));
        assertThat(log.calls()).containsSubsequence("facts", "write", "score", "improve", "score");
        assertThat(log.calls()).contains("translate", "tags");
    }

    @Test
    void stops_after_three_rounds_even_when_the_score_stays_low() {
        script = byPrompt(List.of("0.1", "0.2", "0.3").iterator());

        assertThat(workflow.create("U-17").score()).isEqualTo(0.3);
        assertThat(log.calls()).filteredOn("score"::equals).hasSize(3);
    }

    @Test
    void retries_a_provider_error_but_not_a_bug() {
        AtomicInteger calls = new AtomicInteger();
        ChatModel good = byPrompt(List.of("0.9").iterator());
        script = new ScriptedChatModel(() -> {
            if (calls.incrementAndGet() == 1) {
                throw new InternalServerException("overloaded");
            }
            return good;
        });

        assertThat(workflow.create("U-17").score()).isEqualTo(0.9);

        assertThatThrownBy(() -> workflow.create("nope"))
                .isInstanceOf(AgentInvocationException.class).hasRootCauseMessage("Unknown bike nope");
    }

    @Test
    void routes_the_question_to_one_expert() {
        script = MockChatModel.thatResponds("WARRANTY").thenResponds("Five years on the frame.");

        assertThat(router.answer("How long is my frame covered?")).isEqualTo("Five years on the frame.");
    }

    @Test
    void no_expert_means_the_fallback_answer() {
        script = MockChatModel.thatResponds("OTHER");

        assertThat(router.answer("Do you sell pizza?")).startsWith("Please call the shop");
    }

    /** Parallel agents call the model in any order, so the answers depend on the prompt, not on the order. */
    private static ChatModel byPrompt(Iterator<String> scores) {
        return MockChatModel.thatResponds((ChatRequest request) -> {
            String prompt = request.messages().getLast().toString();
            String answer;
            if (prompt.contains("Write a listing")) {
                answer = "exaggerated text";
            } else if (prompt.contains("Score this listing")) {
                answer = scores.next();
            } else if (prompt.contains("Rewrite the listing")) {
                answer = "honest text";
            } else if (prompt.contains("Translate into German")) {
                answer = "ehrlicher Text";
            } else {
                answer = "steel, touring, used";
            }
            return AiMessage.from(answer);
        }).thenRepeats();
    }
}
