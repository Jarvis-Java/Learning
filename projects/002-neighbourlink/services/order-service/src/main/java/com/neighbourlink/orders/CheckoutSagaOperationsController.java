package com.neighbourlink.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/checkout/sagas")
public class CheckoutSagaOperationsController {
    private final CheckoutSagaService sagas;

    public CheckoutSagaOperationsController(CheckoutSagaService sagas) {
        this.sagas = sagas;
    }

    @GetMapping("/recovery")
    public List<CheckoutSagaService.SagaRecord> recoveryQueue(
            @RequestParam(defaultValue = "50") int limit, @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        return sagas.findRecoveryQueue(limit);
    }

    @PostMapping("/{orderId}/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@PathVariable UUID orderId, @Valid @RequestBody ResolutionRequest request,
                        @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        sagas.resolve(orderId, request.resolution(), jwt.getSubject());
    }

    private static void requireOperator(Jwt jwt) {
        if (jwt == null) throw new AccessDeniedException("Authenticated operator identity is required");
        Map<String, Object> access = jwt.getClaim("realm_access");
        Object rolesValue = access == null ? null : access.get("roles");
        boolean allowed = rolesValue instanceof List<?> roles
            && (roles.contains("PLATFORM_ADMIN") || roles.contains("SUPPORT_AGENT"));
        if (!allowed) throw new AccessDeniedException("Only platform administrators or support agents may operate saga recovery");
    }

    public record ResolutionRequest(@NotBlank @Size(max = 2000) String resolution) {}
}
