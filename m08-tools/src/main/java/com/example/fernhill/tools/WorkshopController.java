package com.example.fernhill.tools;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.service.tool.policy.ToolApprovalRequest;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import dev.langchain4j.service.tool.policy.ToolApprovalStateException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Chapter 18 replaces the customer id in the path with the signed-in user. */
@RestController
@RequestMapping("/customers/{customerId}")
class WorkshopController {

    record Message(String text) {}

    record PendingCall(String tool, Map<String, Object> arguments) {}

    record Reply(String answer, List<PendingCall> waitingForApproval, String approvalRequest) {}

    record Approval(String approvalRequest, boolean approved) {}

    private final WorkshopAssistant assistant;

    WorkshopController(WorkshopAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/messages")
    Reply send(@PathVariable String customerId, @RequestBody Message message) {
        return reply(assistant.chat(customerId, message.text()));
    }

    @PostMapping("/approvals")
    Reply decide(@PathVariable String customerId, @RequestBody Approval approval) {
        ToolApprovalRequest request = ToolApprovalRequest.fromJson(approval.approvalRequest());
        ToolApprovalResponse response = request.decide(call -> approval.approved()
                ? ToolApprovalDecision.approve()
                : ToolApprovalDecision.reject("The customer said no. Do not book. Ask what they would like instead."));
        return reply(assistant.resume(customerId, response));
    }

    private static Reply reply(Result<String> result) {
        ToolApprovalRequest request = result.toolApprovalRequest();
        if (request == null) {
            return new Reply(result.content(), List.of(), null);
        }
        List<PendingCall> pending = request.pendingToolCalls().stream()
                .map(call -> new PendingCall(call.toolName(), call.toolArgumentsAsMap()))
                .toList();
        return new Reply(null, pending, request.toJson());
    }

    /** Already answered, changed on the way, or a new message while a call is waiting. */
    @ExceptionHandler
    ProblemDetail conflict(ToolApprovalStateException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Approval state: " + e.kind());
    }

    @ExceptionHandler
    ProblemDetail unreadable(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The approval request is not valid.");
    }
}
