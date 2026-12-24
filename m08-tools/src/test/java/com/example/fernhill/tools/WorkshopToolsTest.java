package com.example.fernhill.tools;

import com.example.fernhill.tools.WorkshopCalendar.Booking;
import com.example.fernhill.tools.WorkshopCalendar.ServiceType;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.Result;
import dev.langchain4j.test.mock.MockChatModel;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@AutoConfigureMockMvc
class WorkshopToolsTest {

    static MockChatModel script;

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return new ScriptedChatModel(() -> script);
    }

    @Autowired WorkshopAssistant assistant;
    @Autowired WorkshopCalendar calendar;
    @Autowired MockMvcTester mvc;
    @Autowired JsonMapper json;

    final String customer = "customer-" + UUID.randomUUID();

    @Test
    void the_model_sees_only_the_parameters_it_may_choose() {
        script = MockChatModel.thatResponds("Hello.");

        assistant.chat(customer, "Hi");

        var bookSlot = script.lastRequest().toolSpecifications().stream()
                .filter(tool -> tool.name().equals("bookSlot")).findFirst().orElseThrow();
        assertThat(bookSlot.parameters().properties()).containsOnlyKeys("slot", "type");
    }

    @Test
    void a_read_only_tool_runs_without_approval() {
        script = MockChatModel.thatCallsTool("freeSlots", Map.of("day", "2027-03-15"))
                .thenResponds("Nine, eleven or two o'clock.");

        Result<String> result = assistant.chat(customer, "What is free on 15 March 2027?");

        assertThat(result.toolApprovalRequest()).isNull();
        assertThat(result.toolExecutions().getFirst().result()).contains("2027-03-15T09:00");
    }

    @Test
    void books_only_after_the_customer_approved() {
        script = MockChatModel.thatCallsTool("bookSlot", Map.of("slot", "2027-03-16T09:00", "type", "FULL"))
                .thenResponds("Booked for 16 March at nine.");

        MvcTestResult first = post("messages", Map.of("text", "Full service on 16 March at 9, please"));

        assertThat(first).hasStatusOk().bodyJson()
                .extractingPath("$.waitingForApproval[0].tool").isEqualTo("bookSlot");
        assertThat(calendar.bookingsOf(customer)).isEmpty();

        String request = approvalRequest(first);
        MvcTestResult second = post("approvals", Map.of("approvalRequest", request, "approved", true));

        assertThat(second).hasStatusOk().bodyJson()
                .extractingPath("$.answer").isEqualTo("Booked for 16 March at nine.");
        assertThat(calendar.bookingsOf(customer)).containsExactly(
                new Booking(customer, LocalDateTime.parse("2027-03-16T09:00"), ServiceType.FULL));

        assertThat(post("approvals", Map.of("approvalRequest", request, "approved", true))).hasStatus(409);
    }

    @Test
    void a_rejected_call_does_not_run() {
        script = MockChatModel.thatCallsTool("bookSlot", Map.of("slot", "2027-03-17T09:00", "type", "BASIC"))
                .thenResponds("Which day would suit you better?");

        MvcTestResult first = post("messages", Map.of("text", "Book something"));
        post("approvals", Map.of("approvalRequest", approvalRequest(first), "approved", false));

        assertThat(calendar.bookingsOf(customer)).isEmpty();
        assertThat(script.lastRequest().messages().getLast().toString()).contains("The customer said no");
    }

    @Test
    void a_new_message_while_waiting_is_a_conflict_and_garbage_is_a_bad_request() {
        script = MockChatModel.thatCallsTool("bookSlot", Map.of("slot", "2027-03-18T09:00", "type", "BASIC"));
        post("messages", Map.of("text", "Book something"));

        assertThat(post("messages", Map.of("text", "Hello?"))).hasStatus(409)
                .bodyText().contains("CALLS_WAIT_FOR_APPROVAL");
        assertThat(post("approvals", Map.of("approvalRequest", "{}", "approved", true))).hasStatus(400);
    }

    @Test
    void the_model_can_correct_bad_arguments() {
        script = MockChatModel.thatCallsTool("freeSlots", Map.of("day", "next Monday"))
                .thenCallsTool("freeSlots", Map.of("day", "2027-03-15"))
                .thenResponds("Nine o'clock is free.");

        Result<String> result = assistant.chat(customer, "Next Monday?");

        assertThat(result.toolExecutions()).extracting(e -> e.hasFailed()).containsExactly(true, false);
    }

    @Test
    void the_policy_stops_a_model_that_keeps_searching() {
        script = MockChatModel.thatCallsTool("freeSlots", Map.of("day", "2027-03-15"));
        for (int i = 0; i < 5; i++) {
            script.thenCallsTool("freeSlots", Map.of("day", "2027-03-15"));
        }
        script.thenResponds("Please call us.");

        assistant.chat(customer, "Find me a slot");

        assertThat(script.lastRequest().messages().getLast().toString()).contains("at most 5 times per user message");
    }

    private MvcTestResult post(String path, Map<String, ?> body) {
        return mvc.post().uri("/customers/{id}/{path}", customer, path)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)).exchange();
    }

    private String approvalRequest(MvcTestResult result) {
        return json.readTree(result.getResponse().getContentAsByteArray()).get("approvalRequest").asString();
    }
}
