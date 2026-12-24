package com.example.fernhill.structured;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Checks the answer against the Bean Validation rules and tells the model what to fix. */
@Component
public class ValidTicketGuardrail implements OutputGuardrail {

    private final JsonMapper json;
    private final Validator validator;

    public ValidTicketGuardrail(JsonMapper json, Validator validator) {
        this.json = json;
        this.validator = validator;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage answer) {
        RepairTicket ticket;
        try {
            ticket = json.readValue(answer.text(), RepairTicket.class);
        } catch (JacksonException e) {
            return reprompt("not a repair ticket", "Return only a JSON object that matches the format.");
        }
        String problems = validator.validate(ticket).stream()
                .map(ValidTicketGuardrail::describe)
                .sorted()
                .collect(Collectors.joining("; "));
        return problems.isEmpty()
                ? success()
                : reprompt(problems, "Fix these problems and return the whole JSON object again: " + problems);
    }

    private static String describe(ConstraintViolation<?> violation) {
        return violation.getPropertyPath() + " " + violation.getMessage();
    }
}
