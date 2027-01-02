package com.amit.aiassistant.privacy;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/privacy/legal-holds")
@PreAuthorize("hasRole('ADMIN')")
public class LegalHoldController {
    private final LegalHoldService service;

    public LegalHoldController(LegalHoldService service) {
        this.service = service;
    }

    @GetMapping
    public List<LegalHoldView> active(@RequestParam(defaultValue = "100") int limit) {
        return service.active(limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LegalHoldView place(@Valid @RequestBody LegalHoldRequest request, Authentication authentication) {
        return service.place(request.conversationId(), request.reason(),
                request.legalReference(), authentication.getName());
    }

    @PostMapping("/{holdId}/release")
    public LegalHoldView release(@PathVariable UUID holdId,
                                 @Valid @RequestBody LegalHoldReleaseRequest request,
                                 Authentication authentication) {
        return service.release(holdId, request.releaseReason(), authentication.getName());
    }
}
