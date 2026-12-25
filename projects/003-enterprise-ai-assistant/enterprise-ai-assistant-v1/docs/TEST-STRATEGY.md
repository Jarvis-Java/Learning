# Test strategy

## Fast tests
- Pure unit tests for validation, normalization, chunking, prompt safety and budget calculations.
- Repository/service tests for ownership predicates and SQL parameter binding.
- Controller tests for authentication, validation and 404 behavior.

## Integration tests
Run PostgreSQL/pgvector through Testcontainers in CI or a disposable local environment. Verify schema creation, transaction boundaries, cascade deletion, tenant isolation, vector metadata filtering and feedback upsert semantics against the actual database engine.

## Security regression suite
- Alice cannot list Bob's conversations, messages or feedback.
- Alice cannot submit feedback for Bob's assistant message even if she knows both IDs.
- User messages cannot be rated through the feedback endpoint.
- Missing authentication is rejected.
- Ratings outside 1..5 and comments over 1,000 characters are rejected.
- Repeated submission updates one row; concurrent submission does not create duplicates.

## Evaluation
Run deterministic retrieval regression cases on every retrieval change. Track precision/recall/F1 and empty-result rate; separately review human feedback. Neither metric family alone proves answer factuality.
