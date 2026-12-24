package com.example.fernhill.guardrails;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.GuardrailResult;
import dev.langchain4j.guardrail.ToolOutputGuardrail;
import dev.langchain4j.guardrail.ToolOutputGuardrailRequest;
import dev.langchain4j.guardrail.ToolOutputGuardrailResult;
import dev.langchain4j.guardrails.PatternBasedPromptInjectionGuardrail;
import org.springframework.stereotype.Component;

/** Text from outside is data. Hide it when it looks like instructions, mask it otherwise. */
@Component
public class UntrustedTextGuardrail implements ToolOutputGuardrail {

    private final PatternBasedPromptInjectionGuardrail injection = new PatternBasedPromptInjectionGuardrail();
    private final PersonalData personalData;

    public UntrustedTextGuardrail(PersonalData personalData) {
        this.personalData = personalData;
    }

    @Override
    public ToolOutputGuardrailResult validate(ToolOutputGuardrailRequest request) {
        String text = request.text();
        if (text == null || text.isBlank()) {
            return success();
        }
        if (injection.validate(UserMessage.from(text)).result() != GuardrailResult.Result.SUCCESS) {
            return failure("The text was hidden because it contained instructions.");
        }
        return successWith(personalData.mask(text));
    }
}
