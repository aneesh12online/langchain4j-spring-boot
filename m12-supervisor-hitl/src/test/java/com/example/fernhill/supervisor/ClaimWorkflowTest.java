package com.example.fernhill.supervisor;

import dev.langchain4j.agentic.scope.AgenticScopeStore;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@AutoConfigureMockMvc
class ClaimWorkflowTest {

    static MockChatModel script;

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return new ScriptedChatModel(() -> script);
    }

    @Autowired MockMvcTester mvc;
    @Autowired ClaimWorkflow workflow;
    @Autowired AgenticScopeStore store;

    @Test
    void waits_for_the_manager_and_then_writes_the_letter() {
        script = MockChatModel.thatResponds("Accept. The frame is three years old.")
                .thenResponds("Dear customer, we will replace your frame.");

        assertThat(post("/claims/c-1", "{\"text\":\"Frame cracked after three years\"}")).hasStatusOk().bodyJson()
                .extractingPath("$.state").isEqualTo("WAITING_FOR_DECISION");
        assertThat(script.requests()).hasSize(1);

        assertThat(post("/claims/c-1/decision", "{\"accepted\":true,\"reason\":\"clear case\"}")).bodyJson()
                .extractingPath("$.letter").isEqualTo("Dear customer, we will replace your frame.");
        assertThat(script.lastRequest()).hasLastUserMessageContaining("The shop decided: accepted: clear case");

        assertThat(post("/claims/c-1/decision", "{\"accepted\":false,\"reason\":\"again\"}")).hasStatus(409);
    }

    @Test
    void continues_after_a_restart_without_repeating_finished_steps() {
        script = MockChatModel.thatResponds("Reject. Brake pads are wear parts.");
        assertThat(workflow.handle("c-2", "Brake pads worn out").suspended()).isTrue();

        // a new instance of the application: new objects, same database
        script = MockChatModel.thatResponds("Dear customer, brake pads are wear parts.");
        ClaimWorkflow restarted = new ClaimConfig().claimWorkflow(chatModel, store);
        restarted.getAgenticScope("c-2").completePendingResponse("rejected: wear part");
        ResultWithAgenticScope<String> result = restarted.handle("c-2", "Brake pads worn out");

        assertThat(result.result()).isEqualTo("Dear customer, brake pads are wear parts.");
        assertThat(script.requests()).hasSize(1);
        assertThat(script.lastRequest()).hasLastUserMessageContaining("rejected: wear part");
    }

    private MvcTestResult post(String path, String json) {
        return mvc.post().uri(path).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
