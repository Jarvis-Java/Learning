package com.neighbourlink.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakJwtAuthoritiesTest {

    private final SecurityConfiguration configuration = new SecurityConfiguration();

    @Test
    void mapsKeycloakRealmRolesAndScopesToSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .claim("preferred_username", "local-admin")
            .claim("scope", "openid profile orders:read")
            .claim("realm_access", Map.of("roles", List.of("PLATFORM_ADMIN", "MERCHANT_OWNER")))
            .build();

        var authentication = configuration.keycloakJwtAuthenticationConverter().convert(jwt);
        Set<String> authorities = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());

        assertEquals("local-admin", authentication.getName());
        assertTrue(authorities.contains("ROLE_PLATFORM_ADMIN"));
        assertTrue(authorities.contains("ROLE_MERCHANT_OWNER"));
        assertTrue(authorities.contains("SCOPE_openid"));
        assertTrue(authorities.contains("SCOPE_profile"));
        assertTrue(authorities.contains("SCOPE_orders:read"));
    }

    @Test
    void toleratesMissingOptionalRoleAndScopeClaims() {
        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "none").build();
        var authentication = configuration.keycloakJwtAuthenticationConverter().convert(jwt);
        assertTrue(authentication.getAuthorities().isEmpty());
    }
}
