package com.example.fernhill.support;

import dev.langchain4j.exception.LangChain4jException;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.exception.TimeoutException;
import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.service.tool.policy.ToolApprovalStateException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler
    ProblemDetail refused(InputGuardrailException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Please rephrase your question.");
    }

    @ExceptionHandler
    ProblemDetail conflict(ToolApprovalStateException e) {
        return problem(HttpStatus.CONFLICT, "Please answer the open question first, or reload the chat.");
    }

    @ExceptionHandler
    ProblemDetail invalid(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "The request is not valid.");
    }

    @ExceptionHandler({RateLimitException.class, TimeoutException.class})
    ProblemDetail busy(LangChain4jException e) {
        log.warn("Model provider busy: {}", e.getClass().getSimpleName());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "The assistant is busy. Please try again shortly.");
    }

    @ExceptionHandler
    ProblemDetail failed(LangChain4jException e) {
        log.error("Assistant failed", e);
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
