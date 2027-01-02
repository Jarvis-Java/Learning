package com.amit.aiassistant.privacy;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class LegalHoldControllerTest {
    @Test
    void placementUsesAuthenticatedAdministratorAndRequestEvidence() {
        LegalHoldService service = mock(LegalHoldService.class);
        LegalHoldController controller = new LegalHoldController(service);
        var auth = new UsernamePasswordAuthenticationToken("privacy-admin", "n/a");
        var request = new LegalHoldRequest("conversation-42", "Regulatory inquiry", "CASE-2026-42");
        var expected = new LegalHoldView(UUID.randomUUID(), "conversation-42", "Regulatory inquiry",
                "CASE-2026-42", "privacy-admin", null, null, null, null);
        when(service.place("conversation-42", "Regulatory inquiry", "CASE-2026-42", "privacy-admin"))
                .thenReturn(expected);

        assertEquals(expected, controller.place(request, auth));
        verify(service).place("conversation-42", "Regulatory inquiry", "CASE-2026-42", "privacy-admin");
    }

    @Test
    void releaseRequiresAuthenticatedActor() {
        LegalHoldService service = mock(LegalHoldService.class);
        LegalHoldController controller = new LegalHoldController(service);
        var auth = new UsernamePasswordAuthenticationToken("reviewer", "n/a");
        UUID holdId = UUID.randomUUID();
        var request = new LegalHoldReleaseRequest("Matter closed");
        var expected = new LegalHoldView(holdId, "conversation-42", "Regulatory inquiry",
                "CASE-2026-42", "privacy-admin", null, "reviewer", null, "Matter closed");
        when(service.release(holdId, "Matter closed", "reviewer")).thenReturn(expected);

        assertEquals(expected, controller.release(holdId, request, auth));
        verify(service).release(holdId, "Matter closed", "reviewer");
    }

    @Test
    void activeListDelegatesWithLimit() {
        LegalHoldService service = mock(LegalHoldService.class);
        LegalHoldController controller = new LegalHoldController(service);
        when(service.active(20)).thenReturn(List.of());
        assertEquals(List.of(), controller.active(20));
        verify(service).active(20);
    }
}
