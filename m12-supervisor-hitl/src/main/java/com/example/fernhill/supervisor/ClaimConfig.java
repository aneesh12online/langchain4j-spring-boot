package com.example.fernhill.supervisor;

import com.example.fernhill.supervisor.ClaimWorkflow.ClaimAnalyst;
import com.example.fernhill.supervisor.ClaimWorkflow.LetterWriter;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.internal.SuspendedResponse;
import dev.langchain4j.agentic.scope.AgenticScopeStore;
import dev.langchain4j.agentic.workflow.HumanInTheLoop;
import dev.langchain4j.model.chat.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClaimConfig {

    @Bean
    ClaimWorkflow claimWorkflow(ChatModel chatModel, AgenticScopeStore store) {
        HumanInTheLoop decision = AgenticServices.humanInTheLoopBuilder()
                .description("The workshop manager decides about the claim")
                .responseProvider(scope -> new SuspendedResponse<>("manager-decision"))
                .outputKey("decision")
                .build();

        return AgenticServices.sequenceBuilder(ClaimWorkflow.class)
                .subAgents(
                        AgenticServices.agentBuilder(ClaimAnalyst.class).chatModel(chatModel).build(),
                        decision,
                        AgenticServices.agentBuilder(LetterWriter.class).chatModel(chatModel).build())
                .outputKey("letter")
                .agenticScopeStore(store)
                .build();
    }
}
