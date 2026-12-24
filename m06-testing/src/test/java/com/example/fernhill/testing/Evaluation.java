package com.example.fernhill.testing;

import dev.langchain4j.test.judge.Judge;
import dev.langchain4j.test.judge.JudgeCriterion;
import dev.langchain4j.test.judge.JudgeRequest;
import dev.langchain4j.test.judge.UserMessageContext;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** Runs every case several times and reports how often the answer satisfied all criteria. */
final class Evaluation {

    record Case(String name, String question, List<String> criteria) {}

    record Score(String name, int passes, int runs) {
        double rate() {
            return (double) passes / runs;
        }
    }

    private Evaluation() {}

    static List<Score> run(List<Case> cases, int runs, UnaryOperator<String> application, Judge judge) {
        List<Score> scores = new ArrayList<>();
        for (Case c : cases) {
            int passes = 0;
            for (int i = 0; i < runs; i++) {
                String answer = application.apply(c.question());
                boolean good = judge.evaluate(JudgeRequest.builder()
                                .text(answer)
                                .context(UserMessageContext.from(c.question()))
                                .criteria(c.criteria().stream().map(JudgeCriterion::from).toList())
                                .build())
                        .verdicts().stream().allMatch(verdict -> verdict.isSatisfied());
                passes += good ? 1 : 0;
            }
            scores.add(new Score(c.name(), passes, runs));
        }
        return scores;
    }
}
