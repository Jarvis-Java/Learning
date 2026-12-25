# Threat model

Assets: customer identity, merchant tenant data, inventory, order state, payment references, delivery coordinates, messages, media and platform administrative controls.

Threats: account takeover; IDOR and cross-tenant access; stock race/oversell; duplicate payment capture; webhook spoof/replay; fraudulent merchants; location scraping; delivery-partner impersonation; malicious uploads; message abuse; secrets and dependency compromise.

Controls: OIDC/MFA; tenant-scoped authorization; idempotency and optimistic/pessimistic locking; signed webhook validation and unique inbox; merchant verification; search rate limits; location consent and TTL; partner identity checks; upload scanning; moderation; secret manager; SBOM and dependency scanning.

Residual risks: complete JWT enforcement, rate limiting, media scanning, webhook implementation, end-to-end saga and operational access reviews remain release blockers.
