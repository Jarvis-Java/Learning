# Security architecture and release gate

Baseline: OWASP ASVS 5.0 Level 2 target, OWASP API Security risks, NIST SSDF practices and provider well-architected guidance.

## Identity and access
- External OIDC provider; browser Authorization Code + PKCE; APIs validate JWT issuer, audience, expiry, signature and key rotation.
- MFA required for merchant owners, platform admins, support and finance roles.
- Tenant membership and scoped roles enforced in each service; deny by default.
- Object-level authorization for order, stock, merchant, delivery and support case identifiers.
- No trust in role or tenant claims supplied by frontend without signed issuer validation.

## Data and privacy
- TLS in transit; managed encryption at rest; secrets in cloud secret manager.
- Minimise location precision and retention; request explicit consent for live delivery tracking.
- Never store card PAN/CVV; use provider-hosted checkout/tokenisation.
- Audit privileged access, stock adjustments, refunds, merchant verification and role changes.
- Define retention/deletion for chat, video metadata, uploaded files and location traces.

## Application and supply chain
- Validate request sizes and formats; parameterised queries; safe file upload; CSP and secure cookies.
- Rate limit login, search, checkout, webhook and messaging.
- Verify webhook signatures and replay windows; persist unique provider event IDs.
- SBOM, dependency/license scan, SAST, container scan, IaC scan and image provenance before release.
- Pin versions and automate patch review.

## Current limitation
This review build includes Keycloak local infrastructure but does not yet enforce complete JWT authorization across services. It is not safe for public production deployment until all release gates pass.
