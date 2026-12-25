package com.amit.aiassistant.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationConverterTest {

    @Test
    void mapsConfiguredRolesToSpringAuthoritiesAndUsesSubjectAsPrincipal() {
        JwtAuthenticationConverter converter = new SecurityConfiguration()
                .jwtAuthenticationConverter("roles");
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("user-123")
                .claim("roles", List.of("USER", "ADMIN"))
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("user-123");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }

    @Test
    void supportsProviderSpecificRoleClaimName() {
        JwtAuthenticationConverter converter = new SecurityConfiguration()
                .jwtAuthenticationConverter("groups");
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("user-456")
                .claim("groups", List.of("USER"))
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication).isNotNull();
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");
    }
}
