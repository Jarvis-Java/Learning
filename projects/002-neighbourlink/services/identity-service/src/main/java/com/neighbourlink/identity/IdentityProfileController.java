package com.neighbourlink.identity;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/identity")
public class IdentityProfileController {
    @GetMapping("/me")
    public Profile me(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        List<String> roles = realmAccess != null && realmAccess.get("roles") instanceof List<?> values
            ? values.stream().filter(String.class::isInstance).map(String.class::cast).toList()
            : List.of();
        return new Profile(jwt.getSubject(), jwt.getClaimAsString("preferred_username"),
            jwt.getClaimAsString("email"), jwt.getClaimAsString("tenant_id"), roles);
    }

    public record Profile(String subject, String username, String email, String tenantId, List<String> roles) {}
}
