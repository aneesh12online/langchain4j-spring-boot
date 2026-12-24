package com.example.fernhill.supervisor;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.scope.AgenticScopeAccess;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/** Prepares a warranty decision, waits for a person, then writes the letter. */
public interface ClaimWorkflow extends AgenticScopeAccess {

    @Agent
    ResultWithAgenticScope<String> handle(@MemoryId String claimId, @V("claim") String claim);

    interface ClaimAnalyst {

        @UserMessage("""
                Recommend whether to accept this warranty claim, in two sentences.
                Terms: frames five years, other parts two years, no wear parts, no crash damage.
                Claim: {{claim}}
                """)
        @Agent(description = "Recommends a decision", outputKey = "recommendation")
        String analyse(@V("claim") String claim);
    }

    interface LetterWriter {

        @UserMessage("""
                Write a short, friendly letter to the customer.
                Claim: {{claim}}
                The shop decided: {{decision}}
                """)
        @Agent(description = "Writes the letter", outputKey = "letter")
        String write(@V("claim") String claim, @V("decision") String decision);
    }
}
