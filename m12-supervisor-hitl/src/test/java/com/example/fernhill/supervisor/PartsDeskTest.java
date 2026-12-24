package com.example.fernhill.supervisor;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.test.mock.MockChatModel;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PartsDeskTest {

    @Test
    void the_model_plans_and_the_agents_act() {
        MockChatModel model = MockChatModel
                .thatResponds(plan("checkStock", "{\"partNumber\":\"BRAKE-PAD-R\"}"))
                .thenCallsTool("piecesInStock", Map.of("partNumber", "BRAKE-PAD-R"))
                .thenResponds("None in stock.")
                .thenResponds(plan("order", "{\"partNumber\":\"BRAKE-PAD-R\",\"pieces\":10}"))
                .thenCallsTool("sendOrder", Map.of("partNumber", "BRAKE-PAD-R", "pieces", 10))
                .thenResponds("Ordered.")
                .thenResponds(plan("done", "{\"response\":\"There were none left, so I ordered 10.\"}"));
        PartsDesk desk = new PartsDesk(model);

        assertThat(desk.handle("Make sure we have rear brake pads"))
                .isEqualTo("There were none left, so I ordered 10.");
        assertThat(desk.orders()).containsExactly("10 x BRAKE-PAD-R");
        assertThat(model.requests()).hasSize(7);
        assertThat(model.requests().getFirst().messages().getFirst().toString())
                .contains("Never order more than 20 pieces");
    }

    @Test
    void stops_at_the_limit_when_the_model_never_says_done() {
        MockChatModel model = MockChatModel.thatResponds(request ->
                AiMessage.from(
                        request.messages().getFirst().toString().contains("planner expert")
                                ? plan("checkStock", "{\"partNumber\":\"CHAIN-11\"}")
                                : "14 in stock")).thenRepeats();

        String answer = new PartsDesk(model).handle("Check the chains");

        assertThat(answer).isEqualTo("14 in stock"); // the last agent answer, there is no summary
        assertThat(model.requests()).hasSize(8); // four plans and four agent calls
    }

    private static String plan(String agent, String arguments) {
        return "{\"agentName\":\"" + agent + "\",\"arguments\":" + arguments + "}";
    }
}
