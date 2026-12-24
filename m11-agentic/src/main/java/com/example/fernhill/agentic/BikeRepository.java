package com.example.fernhill.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.V;
import java.util.Map;
import org.springframework.stereotype.Component;

/** A plain Spring bean as a step of the workflow. No model is called here. */
@Component
public class BikeRepository {

    private final Map<String, String> bikes = Map.of(
            "U-17", "Fernhill Tourer, 2023, frame size 54, steel, new tyres, scratch on the fork, 640 euros");

    @Agent(description = "Loads the facts about a used bike", outputKey = "facts")
    public String facts(@V("bikeId") String bikeId) {
        String facts = bikes.get(bikeId);
        if (facts == null) {
            throw new IllegalArgumentException("Unknown bike " + bikeId);
        }
        return facts;
    }
}
