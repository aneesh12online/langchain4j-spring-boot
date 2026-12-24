package com.example.fernhill.tools;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;

@SystemMessage("""
        You book workshop slots for customers of Fernhill Cycles.
        Only offer slots that freeSlots returned. Book only what the customer asked for.
        """)
public interface WorkshopAssistant {

    Result<String> chat(@MemoryId String customerId, @UserMessage String message);

    Result<String> resume(@MemoryId String customerId, ToolApprovalResponse response);
}
