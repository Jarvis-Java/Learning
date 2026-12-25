package com.neighbourlink.gateway;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

@Configuration
public class GatewaySecurityConfiguration {

    @Bean
    CorsWebFilter corsWebFilter(@Value("${app.cors.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "Accept"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(
        @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
        @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
        @Value("${app.security.audience:neighbourlink-api}") String audience) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> issuerValidator = JwtValidators.createDefaultWithIssuer(issuer);
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience().contains(audience)
            ? OAuth2TokenValidatorResult.success()
            : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Required API audience is missing", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuerValidator, audienceValidator));
        return decoder;
    }

    @Bean
    SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(exchange -> exchange
                .pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .pathMatchers("/api/v1/identity/**", "/api/v1/discovery/**").authenticated()
                .pathMatchers(HttpMethod.POST, "/api/v1/orders").denyAll()
                .pathMatchers(HttpMethod.POST, "/api/v1/orders/*/transitions").hasAnyRole("STORE_OPERATOR", "SUPPORT_AGENT", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/checkout", "/api/v1/checkout/**").hasAnyRole("CUSTOMER", "SUPPORT_AGENT", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/orders/**").hasAnyRole("CUSTOMER", "SUPPORT_AGENT", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/v1/catalog/**").hasAnyRole("MERCHANT_OWNER", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.PUT, "/api/v1/catalog/**").hasAnyRole("MERCHANT_OWNER", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/v1/catalog/**").hasAnyRole("MERCHANT_OWNER", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/catalog/**").hasAnyRole("MERCHANT_OWNER", "STORE_OPERATOR", "CUSTOMER", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/v1/inventory/**").hasAnyRole("MERCHANT_OWNER", "STORE_OPERATOR", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/v1/inventory/**").hasAnyRole("STORE_OPERATOR", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/inventory/**").hasAnyRole("MERCHANT_OWNER", "STORE_OPERATOR", "CUSTOMER", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/merchants/**").hasAnyRole("MERCHANT_OWNER", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/payments/**").hasAnyRole("FINANCE_AUDITOR", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/v1/fulfillment/jobs").hasAnyRole("STORE_OPERATOR", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/v1/fulfillment/jobs/*/locations").hasAnyRole("DELIVERY_PARTNER", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.GET, "/api/v1/fulfillment/jobs/available").hasRole("DELIVERY_PARTNER")
                .pathMatchers(HttpMethod.POST, "/api/v1/fulfillment/jobs/*/accept").hasRole("DELIVERY_PARTNER")
                .pathMatchers(HttpMethod.POST, "/api/v1/fulfillment/jobs/*/assign").hasAnyRole("STORE_OPERATOR", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/fulfillment/**").hasAnyRole("DELIVERY_PARTNER", "STORE_OPERATOR", "SUPPORT_AGENT", "PLATFORM_ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/v1/notifications/**").hasAnyRole("SUPPORT_AGENT", "PLATFORM_ADMIN")
                .pathMatchers("/api/v1/notifications/**").authenticated()
                .anyExchange().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(this::convertJwt)))
            .build();
    }

    private Mono<AbstractAuthenticationToken> convertJwt(Jwt jwt) {
        var authorities = new KeycloakJwtAuthoritiesConverter().convert(jwt);
        return Mono.just(new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username")));
    }
}
