package com.example.fernhill.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Conditional workflow: the model picks a topic, ordinary Java picks the agent. */
@Component
public class QuestionRouter {

    public enum Topic { WARRANTY, FITTING, OTHER }

    public interface TopicAgent {

        @UserMessage("Is this message about WARRANTY, about FITTING a bike to a rider, or OTHER?\n{{question}}")
        @Agent(description = "Finds the topic of a question", outputKey = "topic")
        Topic topic(@V("question") String question);
    }

    public interface WarrantyAgent {

        @UserMessage("You know the warranty terms: frames five years, parts two years. Answer: {{question}}")
        @Agent(description = "Answers warranty questions", outputKey = "answer")
        String answer(@V("question") String question);
    }

    public interface FittingAgent {

        @UserMessage("You help riders find the right frame size. Ask for the inside leg length. Answer: {{question}}")
        @Agent(description = "Answers fitting questions", outputKey = "answer")
        String answer(@V("question") String question);
    }

    private final UntypedAgent router;

    QuestionRouter(ChatModel chatModel) {
        UntypedAgent experts = AgenticServices.conditionalBuilder()
                .subAgents(scope -> scope.readState("topic", Topic.OTHER) == Topic.WARRANTY,
                        AgenticServices.agentBuilder(WarrantyAgent.class).chatModel(chatModel).build())
                .subAgents(scope -> scope.readState("topic", Topic.OTHER) == Topic.FITTING,
                        AgenticServices.agentBuilder(FittingAgent.class).chatModel(chatModel).build())
                .build();
        this.router = AgenticServices.sequenceBuilder()
                .subAgents(AgenticServices.agentBuilder(TopicAgent.class).chatModel(chatModel).build(), experts)
                .output(scope -> scope.readState("answer", "Please call the shop, we are happy to help."))
                .build();
    }

    String answer(String question) {
        return (String) router.invoke(Map.of("question", question));
    }
}
