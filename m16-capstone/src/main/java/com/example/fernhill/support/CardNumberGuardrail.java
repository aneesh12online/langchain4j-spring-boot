package com.example.fernhill.support;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Customers paste card numbers into chats. Neither the provider nor our database should get them. */
@Component
public class CardNumberGuardrail implements InputGuardrail {

    private static final Pattern CARD = Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");

    @Override
    public InputGuardrailResult validate(UserMessage message) {
        String text = message.singleText();
        return CARD.matcher(text).find()
                ? successWith(CARD.matcher(text).replaceAll("[card number]"))
                : success();
    }
}
