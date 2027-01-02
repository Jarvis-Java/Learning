package com.amit.aiassistant.privacy;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin/privacy/retention")
@PreAuthorize("hasRole('ADMIN')")
public class RetentionGovernanceController {
    private final RetentionGovernanceService service;

    public RetentionGovernanceController(RetentionGovernanceService service) {
        this.service = service;
    }

    @GetMapping("/preview")
    public RetentionPreview preview() {
        return service.preview();
    }

    @PostMapping("/purge")
    public RetentionPurgeResult purge(@Valid @RequestBody RetentionPurgeRequest request,
                                      Authentication authentication) {
        if (!RetentionPurgeRequest.REQUIRED_CONFIRMATION.equals(request.confirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Explicit retention purge confirmation is required");
        }
        return service.purge(authentication.getName());
    }
}
