package com.example.fernhill.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.langchain4j.model.output.TokenUsage;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Limits per user, kept in memory. With several instances, keep the counters in Redis instead. */
@Component
@EnableConfigurationProperties(UsageLimiter.Limits.class)
class UsageLimiter {

    @ConfigurationProperties("fernhill.limits")
    record Limits(int questionsPerMinute, long tokensPerDay, int maxQuestionLength) {}

    private final Limits limits;
    private final Cache<String, AtomicLong> questions =
            Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(1)).build();
    private final Cache<String, AtomicLong> tokens =
            Caffeine.newBuilder().expireAfterWrite(Duration.ofDays(1)).build();

    UsageLimiter(Limits limits) {
        this.limits = limits;
    }

    void check(String user, String question) {
        if (question.length() > limits.maxQuestionLength()) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "The question is too long.");
        }
        if (counter(questions, user).incrementAndGet() > limits.questionsPerMinute()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many questions. Wait a minute.");
        }
        if (counter(tokens, user).get() >= limits.tokensPerDay()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "The daily limit is used up.");
        }
    }

    void record(String user, TokenUsage usage) {
        if (usage != null && usage.totalTokenCount() != null) {
            counter(tokens, user).addAndGet(usage.totalTokenCount());
        }
    }

    private static AtomicLong counter(Cache<String, AtomicLong> cache, String user) {
        return cache.get(user, key -> new AtomicLong());
    }
}
