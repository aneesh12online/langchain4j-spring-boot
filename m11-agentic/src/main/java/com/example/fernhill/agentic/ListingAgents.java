package com.example.fernhill.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/** Agents that prepare the listing of a used bike. Each one does a single job. */
public final class ListingAgents {

    private ListingAgents() {}

    public interface ListingWriter {

        @UserMessage("Write a listing of at most 60 words for this used bike. Use only these facts: {{facts}}")
        @Agent(description = "Writes the first draft of a listing", outputKey = "listing")
        String write(@V("facts") String facts);
    }

    public interface ListingReviewer {

        @UserMessage("""
                Score this listing of a used bike from 0.0 to 1.0.
                Take points off for claims that are not in the facts.
                Facts: {{facts}}
                Listing: {{listing}}
                Return only the number.
                """)
        @Agent(description = "Scores a listing", outputKey = "score")
        double score(@V("facts") String facts, @V("listing") String listing);
    }

    public interface ListingEditor {

        @UserMessage("""
                Rewrite the listing so that every claim is backed by the facts.
                Facts: {{facts}}
                Listing: {{listing}}
                Return only the listing.
                """)
        @Agent(description = "Improves a listing", outputKey = "listing")
        String improve(@V("facts") String facts, @V("listing") String listing);
    }

    public interface Translator {

        @UserMessage("Translate into {{language}}. Return only the translation.\n{{listing}}")
        @Agent(description = "Translates a listing")
        String translate(@V("listing") String listing, @V("language") String language);
    }

    public interface TagWriter {

        @UserMessage("Return three search tags for this listing, separated by commas.\n{{listing}}")
        @Agent(description = "Finds search tags", outputKey = "tags")
        String tags(@V("listing") String listing);
    }
}
