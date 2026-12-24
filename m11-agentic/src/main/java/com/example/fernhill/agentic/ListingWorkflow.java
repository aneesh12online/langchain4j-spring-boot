package com.example.fernhill.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.V;

/** The only type the rest of the application needs to know. */
public interface ListingWorkflow {

    record Listing(String text, String german, String tags, double score) {}

    @Agent("Creates a checked and translated listing for a used bike")
    Listing create(@V("bikeId") String bikeId);
}
