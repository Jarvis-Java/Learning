package com.amit.aiassistant.privacy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class DataExportControllerTest {
    @Test
    void exportsOnlyTheAuthenticatedPrincipalAndDisablesCaching() {
        DataExportService service = mock(DataExportService.class);
        DataExportResponse payload = new DataExportResponse("alice",
                OffsetDateTime.parse("2026-12-25T12:00:00Z"), 0, 0, List.of());
        when(service.exportFor("alice")).thenReturn(payload);
        DataExportController controller = new DataExportController(service);

        var response = controller.export(
                new UsernamePasswordAuthenticationToken("alice", "n/a"));

        assertEquals(payload, response.getBody());
        assertEquals("attachment; filename=\"assistant-data-export.json\"",
                response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertEquals("no-store", response.getHeaders().getCacheControl());
        verify(service).exportFor("alice");
        verifyNoMoreInteractions(service);
    }
}
