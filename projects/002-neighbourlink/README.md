# NeighbourLink — V8 Review Package

This directory records the V8 review checkpoint for Project #002.

## Source package

The complete V8 source archive was supplied in the ChatGPT conversation as:
`neighbourlink-project-002-review-v8.zip`

SHA-256:
`2cd97cad9fca1faf373be7a49ca1dcb88a7ac795091a1d2fe297cd9020bc902d`

**Important:** The ZIP archive itself has not been committed to this repository. This review branch contains this release manifest only; it is not a source-code publication.

## Verification record

See the conversation's V8 checkpoint report. Checks reported there:
- Static repository verification: passed.
- Maven POM XML, JSON and YAML parsing: passed.
- Java domain smoke checks: 5 assertions passed.
- Isolated TypeScript check and frontend search smoke checks: passed.
- ZIP integrity: passed.

Not executed / not verified:
- Full Maven compilation and JUnit suite.
- Full frontend dependency-based production build and test suite.
- Docker Compose startup and image builds.
- PostgreSQL migrations against a running database.
- Keycloak browser login and cross-service OIDC enforcement.
- End-to-end checkout, compensation and operational workflows.
- Security, load, concurrency and resilience testing.

## Release status

**Review build only — not release-certified.** Do not deploy to production based solely on this checkpoint.

## Next step

Attach/commit the actual source archive or source tree to this branch, run CI and integration checks, resolve failures, and review the resulting pull request before merging.
