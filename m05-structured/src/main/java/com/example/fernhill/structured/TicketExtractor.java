package com.example.fernhill.structured;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.OutputGuardrails;
import dev.langchain4j.service.spring.AiService;

@AiService
@SystemMessage("""
        You turn customer emails into repair tickets for a bicycle workshop.
        Only use facts from the email. Leave out what the email does not say.
        Urgency is SAFETY when brakes, steering, frame or fork are affected.
        """)
public interface TicketExtractor {

    @UserMessage("Email:\n{{email}}")
    @OutputGuardrails(value = ValidTicketGuardrail.class, maxRetries = 2)
    RepairTicket extract(String email);
}
