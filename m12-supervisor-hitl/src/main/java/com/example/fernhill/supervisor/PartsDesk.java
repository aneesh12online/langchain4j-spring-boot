package com.example.fernhill.supervisor;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Service;

/** A supervisor: the model decides which agent runs next, within limits set here. */
@Service
public class PartsDesk {

    public interface StockAgent {

        @UserMessage("Find out how many pieces of {{partNumber}} are in stock.")
        @Agent("Knows how many pieces of a part are in stock")
        String checkStock(@V("partNumber") String partNumber);
    }

    public interface OrderAgent {

        @UserMessage("Order {{pieces}} pieces of {{partNumber}} from the supplier.")
        @Agent("Orders parts from the supplier")
        String order(@V("partNumber") String partNumber, @V("pieces") int pieces);
    }

    static class StockTools {

        private final Map<String, Integer> stock = Map.of("CHAIN-11", 14, "BRAKE-PAD-R", 0);

        @Tool("Returns the number of pieces in stock")
        int piecesInStock(@P("part number") String partNumber) {
            return stock.getOrDefault(partNumber, 0);
        }
    }

    static class OrderTools {

        private final List<String> orders = new CopyOnWriteArrayList<>();

        @Tool("Sends an order to the supplier")
        String sendOrder(@P("part number") String partNumber, @P("number of pieces") int pieces) {
            orders.add(pieces + " x " + partNumber);
            return "ordered";
        }
    }

    private final OrderTools orderTools = new OrderTools();
    private final SupervisorAgent supervisor;

    PartsDesk(ChatModel chatModel) {
        this.supervisor = AgenticServices.supervisorBuilder()
                .chatModel(chatModel)
                .supervisorContext("Check the stock before ordering. Never order more than 20 pieces.")
                .subAgents(
                        AgenticServices.agentBuilder(StockAgent.class)
                                .chatModel(chatModel).tools(new StockTools()).build(),
                        AgenticServices.agentBuilder(OrderAgent.class)
                                .chatModel(chatModel).tools(orderTools).build())
                .maxAgentsInvocations(4)
                .responseStrategy(SupervisorResponseStrategy.SUMMARY)
                .build();
    }

    String handle(String request) {
        return supervisor.invoke(request);
    }

    List<String> orders() {
        return List.copyOf(orderTools.orders);
    }
}
