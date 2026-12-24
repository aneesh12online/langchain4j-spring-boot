package com.example.fernhill.agentic;

import dev.langchain4j.agentic.observability.AgentListener;
import dev.langchain4j.agentic.observability.AgentRequest;
import dev.langchain4j.agentic.observability.AgentResponse;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class AgentLog implements AgentListener {

    private static final Logger log = LoggerFactory.getLogger(AgentLog.class);
    private final List<String> calls = new CopyOnWriteArrayList<>();

    @Override
    public void beforeAgentInvocation(AgentRequest request) {
        calls.add(request.agentName());
        log.info("start {}", request.agentName());
    }

    @Override
    public void afterAgentInvocation(AgentResponse response) {
        log.info("end   {}", response.agentName());
    }

    /** Without this, only the outer workflow is reported. */
    @Override
    public boolean inheritedBySubagents() {
        return true;
    }

    List<String> calls() {
        return List.copyOf(calls);
    }

    void clear() {
        calls.clear();
    }
}
