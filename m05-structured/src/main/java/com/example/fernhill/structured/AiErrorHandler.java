package com.example.fernhill.structured;

import dev.langchain4j.exception.LangChain4jException;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.exception.TimeoutException;
import dev.langchain4j.guardrail.OutputGuardrailException;
import dev.langchain4j.service.output.OutputParsingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
class AiErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(AiErrorHandler.class);

    @ExceptionHandler({OutputParsingException.class, OutputGuardrailException.class})
    ProblemDetail unusableAnswer(RuntimeException e) {
        log.warn("The model did not return a usable answer: {}", e.getMessage());
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "The email could not be turned into a ticket.");
    }

    @ExceptionHandler({RateLimitException.class, TimeoutException.class})
    ProblemDetail busy(LangChain4jException e) {
        log.warn("Model provider busy: {}", e.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "The assistant is busy. Please try again shortly.");
    }

    @ExceptionHandler(LangChain4jException.class)
    ProblemDetail providerFailed(LangChain4jException e) {
        log.error("Model call failed", e);
        return problem(HttpStatus.BAD_GATEWAY, "The assistant is not available.");
    }

    @ExceptionHandler
    ProblemDetail unreachable(ResourceAccessException e) {
        log.warn("Model provider not reachable: {}", e.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "The assistant is not available. Please try again shortly.");
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
