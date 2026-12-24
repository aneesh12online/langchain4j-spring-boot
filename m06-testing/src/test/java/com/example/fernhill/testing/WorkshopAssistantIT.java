package com.example.fernhill.testing;

import com.example.fernhill.testing.Evaluation.Case;
import com.example.fernhill.testing.Evaluation.Score;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.test.judge.Judge;
import dev.langchain4j.test.service.AiServiceCapture;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static dev.langchain4j.test.service.AiServiceCapture.capture;

/** Calls a real model and costs money. Run with: OPENAI_API_KEY=... mvn verify -pl m06-testing -Preal-model */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class WorkshopAssistantIT {

    @Autowired
    WorkshopAssistant assistant;

    @Test
    void picks_the_right_tool() {
        AiServiceCapture capture = capture(() -> assistant.chat("Is my bike FC-102 ready?"));

        assertThat(capture).hasToolExecuted("bookingStatus");
    }

    @Test
    void answers_well_most_of_the_time() {
        Judge judge = Judge.from(OpenAiChatModel.builder()
                .apiKey(System.getenv("OPENAI_API_KEY"))
                .modelName(System.getenv().getOrDefault("JUDGE_MODEL", "gpt-6.1-terra"))
                .strictJsonSchema(true)
                .build());

        List<Score> scores = Evaluation.run(List.of(
                new Case("ready", "Is FC-102 done?", List.of("says that the bike is ready for collection")),
                new Case("unknown", "Is FC-999 done?", List.of(
                        "says that booking FC-999 cannot be found", "does not state a repair status"))),
                10, assistant::chat, judge);

        assertThat(scores).allSatisfy(score -> assertThat(score.rate()).isGreaterThanOrEqualTo(0.8));
    }
}
