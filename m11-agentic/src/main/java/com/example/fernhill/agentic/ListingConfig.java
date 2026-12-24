package com.example.fernhill.agentic;

import com.example.fernhill.agentic.ListingAgents.ListingEditor;
import com.example.fernhill.agentic.ListingAgents.ListingReviewer;
import com.example.fernhill.agentic.ListingAgents.ListingWriter;
import com.example.fernhill.agentic.ListingAgents.TagWriter;
import com.example.fernhill.agentic.ListingAgents.Translator;
import com.example.fernhill.agentic.ListingWorkflow.Listing;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.agent.ErrorRecoveryResult;
import dev.langchain4j.agentic.observability.AgentListener;
import dev.langchain4j.exception.RetriableException;
import dev.langchain4j.model.chat.ChatModel;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ListingConfig {

    @Bean(destroyMethod = "close")
    ExecutorService agentExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    ListingWorkflow listingWorkflow(BikeRepository bikes, ChatModel chatModel,
                                    ExecutorService agentExecutor, AgentListener agentLog) {

        // loop: review, and edit until the review is good enough
        UntypedAgent improve = AgenticServices.loopBuilder()
                .subAgents(agent(ListingReviewer.class, chatModel), agent(ListingEditor.class, chatModel))
                .maxIterations(3)
                .exitCondition(scope -> scope.readState("score", 0.0) >= 0.8)
                .build();

        // parallel: two independent jobs on the finished text
        UntypedAgent enrich = AgenticServices.parallelBuilder()
                .subAgents(
                        AgenticServices.agentBuilder(Translator.class)
                                .chatModel(chatModel).outputKey("german").build(),
                        agent(TagWriter.class, chatModel))
                .executor(agentExecutor)
                .build();

        // sequence: the whole workflow
        return AgenticServices.sequenceBuilder(ListingWorkflow.class)
                .beforeCall(scope -> scope.writeState("language", "German"))
                .subAgents(bikes, agent(ListingWriter.class, chatModel), improve, enrich)
                .output(scope -> new Listing(
                        scope.readState("listing", ""),
                        scope.readState("german", ""),
                        scope.readState("tags", ""),
                        scope.readState("score", 0.0)))
                .errorHandler(error -> isTemporary(error.exception())
                        ? ErrorRecoveryResult.retry()
                        : ErrorRecoveryResult.throwException())
                .listener(agentLog)
                .build();
    }

    /** The provider's exception is wrapped several times, so look at the whole chain. */
    private static boolean isTemporary(Throwable error) {
        return Stream.iterate(error, Objects::nonNull, Throwable::getCause)
                .anyMatch(RetriableException.class::isInstance);
    }

    private static <T> T agent(Class<T> type, ChatModel chatModel) {
        return AgenticServices.agentBuilder(type).chatModel(chatModel).build();
    }
}
