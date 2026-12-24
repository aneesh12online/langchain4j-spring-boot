package com.example.fernhill.guardrails;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** A legal promise must come from the shop, not from a model. */
@Component
public class NoPromisesGuardrail implements OutputGuardrail {

    private static final Pattern PROMISE =
            Pattern.compile("\\b(we|i) (guarantee|promise)\\b|\\bfull refund\\b", Pattern.CASE_INSENSITIVE);

    @Override
    public OutputGuardrailResult validate(AiMessage answer) {
        String text = answer.text();
        if (text == null || !PROMISE.matcher(text).find()) {
            return success(); // text is null while the model is calling a tool
        }
        return reprompt("answer contains a promise",
                "Rewrite your answer. Do not promise or guarantee anything and do not mention refunds.");
    }
}
