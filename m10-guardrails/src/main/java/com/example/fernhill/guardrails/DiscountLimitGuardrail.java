package com.example.fernhill.guardrails;

import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DiscountLimitGuardrail implements ToolInputGuardrail {

    private final int maxPercent;

    public DiscountLimitGuardrail(@Value("${fernhill.max-discount-percent}") int maxPercent) {
        this.maxPercent = maxPercent;
    }

    @Override
    public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
        Object percent = request.toolArgumentsAsMap().get("percent");
        if (percent instanceof Number number && number.intValue() >= 0 && number.intValue() <= maxPercent) {
            return success();
        }
        return failure("Not allowed. The highest discount is " + maxPercent
                + " percent. Do not try again, tell the customer to ask the shop.");
    }
}
