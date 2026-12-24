package com.example.fernhill.support;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.service.tool.policy.ToolApprovalRequest;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/support")
class SupportController {

    record Message(String text) {}

    record Approval(String approvalRequest, boolean approved) {}

    record Action(String name, Map<String, Object> details) {}

    record Reply(String answer, List<String> sources, List<Action> confirm, String approvalRequest) {}

    private final SupportAssistant assistant;

    SupportController(SupportAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/messages")
    Reply send(@RequestBody Message message, Principal customer) {
        return reply(assistant.chat(customer.getName(), message.text()));
    }

    @PostMapping("/approvals")
    Reply decide(@RequestBody Approval approval, Principal customer) {
        var response = ToolApprovalRequest.fromJson(approval.approvalRequest()).decide(call -> approval.approved()
                ? ToolApprovalDecision.approve()
                : ToolApprovalDecision.reject("The customer decided against it."));
        return reply(assistant.resume(customer.getName(), response));
    }

    @DeleteMapping("/messages")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forget(Principal customer) {
        ChatMemory memory = assistant.getChatMemory(customer.getName());
        if (memory != null) {
            memory.clear();
            assistant.evictChatMemory(customer.getName());
        }
    }

    private static Reply reply(Result<String> result) {
        ToolApprovalRequest request = result.toolApprovalRequest();
        if (request != null) {
            List<Action> actions = request.pendingToolCalls().stream()
                    .map(call -> new Action(call.toolName(), call.toolArgumentsAsMap())).toList();
            return new Reply(null, List.of(), actions, request.toJson());
        }
        List<String> sources = result.sources() == null ? List.of() : result.sources().stream()
                .map(content -> content.textSegment().metadata().getString(Document.FILE_NAME))
                .distinct().toList();
        return new Reply(result.content(), sources, List.of(), null);
    }
}
