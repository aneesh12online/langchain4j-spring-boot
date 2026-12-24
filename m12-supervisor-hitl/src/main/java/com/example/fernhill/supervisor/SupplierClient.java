package com.example.fernhill.supervisor;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.agent.AgentUnavailableException;
import dev.langchain4j.service.V;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Talks to an agent of another company through the A2A protocol. */
@Component
class SupplierClient {

    public interface SupplierAgent {

        @Agent(description = "Answers questions about delivery times", outputKey = "delivery")
        String ask(@V("question") String question);
    }

    private final SupplierAgent supplier;

    SupplierClient(@Value("${fernhill.supplier.a2a-url}") String url) {
        // nothing is contacted here: the agent card is fetched with the first question
        this.supplier = AgenticServices.a2aBuilder(url, SupplierAgent.class)
                .resolutionTimeout(Duration.ofSeconds(5))
                .build();
    }

    String deliveryTime(String partNumber) {
        try {
            return supplier.ask("When can you deliver " + partNumber + "?");
        } catch (AgentUnavailableException e) {
            return "The supplier cannot be reached at the moment.";
        }
    }
}
