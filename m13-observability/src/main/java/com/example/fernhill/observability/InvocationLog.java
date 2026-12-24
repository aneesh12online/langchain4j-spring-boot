package com.example.fernhill.observability;

import dev.langchain4j.observability.api.event.AiServiceErrorEvent;
import dev.langchain4j.observability.api.event.AiServiceEvent;
import dev.langchain4j.observability.api.event.AiServiceInvocationSummaryEvent;
import dev.langchain4j.observability.api.event.AiServiceResponseReceivedEvent;
import dev.langchain4j.observability.api.event.ToolExecutedEvent;
import dev.langchain4j.observability.api.listener.AiServiceInvocationSummaryListener;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** One line per question: what happened, but not what was said. */
@Component
class InvocationLog implements AiServiceInvocationSummaryListener {

    private static final Logger log = LoggerFactory.getLogger(InvocationLog.class);

    @Override
    public void onEvent(AiServiceInvocationSummaryEvent summary) {
        List<AiServiceEvent> events = summary.events();
        long modelCalls = events.stream().filter(AiServiceResponseReceivedEvent.class::isInstance).count();
        List<String> tools = events.stream()
                .filter(ToolExecutedEvent.class::isInstance).map(ToolExecutedEvent.class::cast)
                .map(event -> event.request().name() + (event.isError() ? "(failed)" : ""))
                .toList();
        boolean failed = events.stream().anyMatch(AiServiceErrorEvent.class::isInstance);
        var context = summary.invocationContext();

        log.info("ai-call id={} method={} outcome={} modelCalls={} tools={} ms={}",
                context.invocationId(), context.methodName(), failed ? "error" : "ok", modelCalls, tools,
                Duration.between(context.timestamp(), Instant.now()).toMillis());
    }
}
