# JWT authentication and role-based access control

## Modes

The application supports two mutually exclusive stateless authentication modes.

| Mode | Configuration | Intended use |
|---|---|---|
| Basic | `APP_SECURITY_MODE=basic` (default) | Local IntelliJ learning only |
| JWT resource server | `APP_SECURITY_MODE=jwt` | Integration with an external OIDC identity provider |

The application is a resource server. It does not issue access tokens, store passwords for real users, implement login/registration, or act as an OAuth2 authorization server. Use a trusted identity provider (for example, Keycloak, Entra ID, Okta or Auth0) to authenticate users and issue signed access tokens.

## JWT production configuration

Activate the production profile and provide:

- `JWT_ISSUER_URI`: exact issuer URL published by the identity provider.
- `JWT_ROLES_CLAIM`: claim containing an array of role names; defaults to `roles`.
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, provider API credentials and other deployment secrets.

Example environment:

```bash
SPRING_PROFILES_ACTIVE=prod
APP_SECURITY_MODE=jwt
JWT_ISSUER_URI=https://identity.example.com/realms/enterprise
JWT_ROLES_CLAIM=roles
```

Spring Security validates JWT signatures using issuer discovery/JWKs and validates the issuer claim. Do not disable issuer validation or accept unsigned tokens. The identity provider should issue short-lived access tokens and rotate signing keys.

## Role contract

The configured roles claim is expected to be an array of strings, for example:

```json
{
  "sub": "user-123",
  "iss": "https://identity.example.com/realms/enterprise",
  "aud": ["enterprise-ai-api"],
  "roles": ["USER"]
}
```

Authorities are mapped to `ROLE_USER` and `ROLE_ADMIN`. All application APIs require USER. Routes under `/api/v1/admin/**` require ADMIN. Health endpoints remain public. Configure the identity provider to issue the expected claim and role names.

**Audience validation:** issuer validation is enabled by issuer discovery, but the API must also validate its intended audience. Before production, configure an explicit audience validator matching your identity provider's access-token contract; do not assume every issuer-issued token is intended for this API.

## Tenant isolation

The authenticated principal name (JWT `sub`) continues to determine the tenant namespace in the knowledge base and conversation ownership. The subject must be stable and unique within the issuer. For multi-issuer deployments, use a composite immutable identity such as issuer + subject or a trusted internal tenant/user identifier; do not assume subjects are globally unique across identity providers.

## Local development

Basic Auth remains the default so the project can be started without an identity provider. Override the demo credentials and never use the defaults outside local development.

## Verification checklist

- Verify JWT signature, issuer, expiry and not-before claims.
- Add and configure explicit audience validation for the API.
- Confirm roles are mapped from the provider's actual access-token claim (not an ID token).
- Test USER, ADMIN, missing-role, expired-token, wrong-issuer and wrong-audience cases.
- Ensure every tenant-scoped database/vector query uses a server-derived identity.
- Use TLS end-to-end and manage issuer/JWK availability and key rotation.
