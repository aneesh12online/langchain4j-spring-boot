package com.example.fernhill.guardrails;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import org.springframework.stereotype.Component;

/** Rewrites the message, so the provider never receives the original values. */
@Component
public class PersonalDataGuardrail implements InputGuardrail {

    private final PersonalData personalData;

    public PersonalDataGuardrail(PersonalData personalData) {
        this.personalData = personalData;
    }

    @Override
    public InputGuardrailResult validate(UserMessage message) {
        String original = message.singleText();
        String masked = personalData.mask(original);
        return masked.equals(original) ? success() : successWith(masked);
    }
}
