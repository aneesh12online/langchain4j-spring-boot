package com.example.fernhill.support;

import dev.langchain4j.guardrails.PatternBasedPromptInjectionGuardrail;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.memory.ChatMemoryAccess;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;

@SystemMessage(fromResource = "prompts/support.txt")
public interface SupportAssistant extends ChatMemoryAccess {

    @InputGuardrails({PatternBasedPromptInjectionGuardrail.class, CardNumberGuardrail.class})
    Result<String> chat(@MemoryId String customer, @UserMessage String message);

    Result<String> resume(@MemoryId String customer, ToolApprovalResponse response);
}
