# Identity Service

**Port:** 8091

**Responsibility:** OIDC token validation and identity/tenant membership boundary. Local development uses Keycloak realm `neighbourlink`.

## Authentication boundary
- Validates bearer JWTs using the configured OIDC issuer (`OIDC_ISSUER_URI`). Signature, issuer, expiry and standard JWT validation are delegated to Spring Security's OAuth2 Resource Server/JWK support.
- Maps Keycloak `realm_access.roles` to `ROLE_*` authorities and OAuth `scope` values to `SCOPE_*` authorities.
- `/actuator/health` is public for container probes. `/internal/v1/info` requires `ROLE_PLATFORM_ADMIN`. All other routes require an authenticated JWT by default.
- Local realm import is in `infra/keycloak/neighbourlink-realm.json`.

## Local configuration
Set `OIDC_ISSUER_URI` to the issuer URL reachable from the service container. In Docker Compose this is `http://keycloak:8080/realms/neighbourlink`; from the host it is `http://localhost:8180/realms/neighbourlink`.

## Important limitations
This service validates access tokens; it is not an authorization server and does not implement user registration, password reset, MFA, account recovery, tenant membership persistence, consent, or administrative provisioning APIs. The gateway and every downstream service must independently enforce authentication and tenant/object-level authorization before production. The development realm is not a production identity configuration.
