package com.example.fernhill.supervisor;

import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/claims/{claimId}")
class ClaimController {

    record Claim(String text) {}

    record Decision(boolean accepted, String reason) {}

    record Status(String state, String recommendation, String letter) {}

    private final ClaimWorkflow workflow;

    ClaimController(ClaimWorkflow workflow) {
        this.workflow = workflow;
    }

    @PostMapping
    Status open(@PathVariable String claimId, @RequestBody Claim claim) {
        if (workflow.getAgenticScope(claimId) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The claim exists already");
        }
        return status(workflow.handle(claimId, claim.text()));
    }

    /** May come days later, and may reach another instance of the application. */
    @PostMapping("/decision")
    Status decide(@PathVariable String claimId, @RequestBody Decision decision) {
        AgenticScope scope = workflow.getAgenticScope(claimId);
        if (scope == null || scope.pendingResponseIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No decision is waiting for this claim");
        }
        scope.completePendingResponse((decision.accepted() ? "accepted: " : "rejected: ") + decision.reason());
        return status(workflow.handle(claimId, scope.readState("claim", "")));
    }

    private static Status status(ResultWithAgenticScope<String> result) {
        String recommendation = result.agenticScope().readState("recommendation", "");
        return result.suspended()
                ? new Status("WAITING_FOR_DECISION", recommendation, null)
                : new Status("DONE", recommendation, result.result());
    }
}
