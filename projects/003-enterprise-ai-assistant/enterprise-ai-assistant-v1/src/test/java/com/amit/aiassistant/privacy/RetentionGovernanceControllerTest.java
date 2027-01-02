package com.amit.aiassistant.privacy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RetentionGovernanceControllerTest {
    @Test
    void previewDelegatesToGovernanceServiceIncludingLegalHoldCount() {
        RetentionGovernanceService service = mock(RetentionGovernanceService.class);
        RetentionPreview preview = new RetentionPreview(180,
                java.time.OffsetDateTime.parse("2026-06-28T00:00:00Z"), 2, 8, 1);
        when(service.preview()).thenReturn(preview);

        assertEquals(preview, new RetentionGovernanceController(service).preview());
        verify(service).preview();
    }

    @Test
    void purgeRequiresExactConfirmationBeforeCallingService() {
        RetentionGovernanceService service = mock(RetentionGovernanceService.class);
        RetentionGovernanceController controller = new RetentionGovernanceController(service);
        var auth = new UsernamePasswordAuthenticationToken("admin", "n/a");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.purge(new RetentionPurgeRequest("yes"), auth));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(service);
    }

    @Test
    void purgeUsesAuthenticatedAdministrator() {
        RetentionGovernanceService service = mock(RetentionGovernanceService.class);
        RetentionPurgeResult result = new RetentionPurgeResult(
                java.time.OffsetDateTime.parse("2026-12-25T12:00:00Z"), 180, 2, 8, 1);
        when(service.purge("ops-admin")).thenReturn(result);
        var auth = new UsernamePasswordAuthenticationToken("ops-admin", "n/a");

        assertEquals(result, new RetentionGovernanceController(service).purge(
                new RetentionPurgeRequest(RetentionPurgeRequest.REQUIRED_CONFIRMATION), auth));
        verify(service).purge("ops-admin");
    }
}
