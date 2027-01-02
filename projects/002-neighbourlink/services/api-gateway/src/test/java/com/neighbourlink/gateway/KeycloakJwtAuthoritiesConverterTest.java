package com.neighbourlink.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeycloakJwtAuthoritiesConverterTest {
    @Test
    void mapsRealmRolesAndScopesToSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .subject("user-123")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300))
            .claim("scope", "openid profile")
            .claim("realm_access", Map.of("roles", List.of("CUSTOMER", "PLATFORM_ADMIN")))
            .build();

        Set<String> authorities = new KeycloakJwtAuthoritiesConverter().convert(jwt).stream()
            .map(Object::toString).collect(Collectors.toSet());

        assertEquals(4, authorities.size());
        assertTrue(authorities.contains("ROLE_CUSTOMER"));
        assertTrue(authorities.contains("ROLE_PLATFORM_ADMIN"));
        assertTrue(authorities.contains("SCOPE_openid"));
        assertTrue(authorities.contains("SCOPE_profile"));
    }

    @Test
    void ignoresMissingRoleAndScopeClaims() {
        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "none")
            .subject("user-123").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        assertTrue(new KeycloakJwtAuthoritiesConverter().convert(jwt).isEmpty());
    }
}
