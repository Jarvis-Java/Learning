# Test strategy

## Data portability addition

- Controller test verifies that the authenticated principal is forwarded as the
  export owner, the JSON response is returned as an attachment and caching is
  disabled.
- Service queries must always constrain data through the authenticated owner's
  conversations. Add PostgreSQL integration coverage for two principals before
  production deployment, including an empty export and conversations with no
  messages.
- Verify deterministic ordering and ensure no rows belonging to another owner
  appear in the serialized response.

## Existing test layers

- Unit tests for service rules and validation.
- MVC/controller tests for HTTP contracts and security context propagation.
- PostgreSQL integration tests for SQL constraints and tenant isolation.
- CI runs Maven verification on pull requests.
