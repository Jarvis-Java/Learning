package com.amit.aiassistant.knowledge;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class KnowledgeGovernanceController {
    private final KnowledgeGovernanceService service;

    public KnowledgeGovernanceController(KnowledgeGovernanceService service) {
        this.service = service;
    }

    @GetMapping("/knowledge/governance/mine")
    public List<KnowledgeDocumentView> mine(@RequestParam(defaultValue = "50") int limit,
                                             Authentication authentication) {
        return service.mine(authentication.getName(), limit);
    }

    @GetMapping("/admin/knowledge/review-queue")
    @PreAuthorize("hasRole('ADMIN')")
    public KnowledgeReviewQueuePage queue(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) String cursor) {
        return service.reviewQueuePage(cursor, limit);
    }

    @PostMapping("/admin/knowledge/{documentId}/decision")
    @PreAuthorize("hasRole('ADMIN')")
    public KnowledgeDocumentView decide(@PathVariable UUID documentId,
            @Valid @RequestBody KnowledgeReviewDecisionRequest request, Authentication authentication) {
        KnowledgeDocumentView decided = service.decide(documentId, request.decision(),
                request.reason(), authentication.getName());
        if (decided.status() == KnowledgeDocumentStatus.APPROVED) {
            return service.publish(documentId, authentication.getName());
        }
        return decided;
    }

    @PostMapping("/admin/knowledge/{documentId}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public KnowledgeDocumentView retryPublication(@PathVariable UUID documentId,
                                                   Authentication authentication) {
        return service.publish(documentId, authentication.getName());
    }
}
