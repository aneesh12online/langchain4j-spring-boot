package com.example.fernhill.testing;

import com.example.fernhill.testing.Evaluation.Case;
import com.example.fernhill.testing.Evaluation.Score;
import dev.langchain4j.test.judge.Judge;
import dev.langchain4j.test.judge.JudgeResponse;
import dev.langchain4j.test.judge.JudgeVerdict;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests the evaluation code itself, with a rule in place of a judge model. */
class EvaluationTest {

    @Test
    void counts_the_runs_that_satisfied_every_criterion() {
        Iterator<String> answers = List.of("not found", "it is ready", "not found", "not found").iterator();
        Judge rule = request -> JudgeResponse.from(request.criteria().stream()
                .map(c -> JudgeVerdict.from(c, request.text().contains("not found"), "keyword rule"))
                .toList());

        List<Score> scores = Evaluation.run(
                List.of(new Case("unknown booking", "Is FC-999 done?", List.of("says the booking is not found"))),
                4, question -> answers.next(), rule);

        assertThat(scores).containsExactly(new Score("unknown booking", 3, 4));
        assertThat(scores.getFirst().rate()).isEqualTo(0.75);
    }
}
