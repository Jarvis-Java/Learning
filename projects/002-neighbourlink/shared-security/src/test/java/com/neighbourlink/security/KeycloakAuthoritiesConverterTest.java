package com.neighbourlink.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class KeycloakAuthoritiesConverterTest {
    @Test void mapsRealmRolesAndScopes() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "none").subject("subject")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
            .claim("scope", "openid profile")
            .claim("realm_access", Map.of("roles", List.of("CUSTOMER", "PLATFORM_ADMIN"))).build();
        Set<String> actual = new KeycloakAuthoritiesConverter().convert(jwt).stream()
            .map(Object::toString).collect(Collectors.toSet());
        assertEquals(Set.of("ROLE_CUSTOMER", "ROLE_PLATFORM_ADMIN", "SCOPE_openid", "SCOPE_profile"), actual);
    }

    @Test void handlesMissingClaims() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "none").subject("subject")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        assertTrue(new KeycloakAuthoritiesConverter().convert(jwt).isEmpty());
    }
}
