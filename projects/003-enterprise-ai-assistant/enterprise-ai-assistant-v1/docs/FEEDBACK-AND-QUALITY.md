# Feedback and quality signals

## User feedback
Authenticated users can rate their own assistant messages from 1–5 and optionally provide a category/comment. Feedback is owner-scoped, and one row per assistant message is enforced by a unique key. Re-submitting a rating updates that row idempotently. The user-facing summary is limited to the authenticated principal.

## Administrator analytics
`GET /api/v1/admin/feedback/daily?from=2026-12-01&to=2026-12-26` returns UTC daily aggregates for an inclusive range of at most 90 days. The endpoint requires ROLE_ADMIN and returns response count, average rating, positive (4–5) and negative (1–2) counts, and positive rate. Ratings of 3 are neutral and are included in the denominator.

The response deliberately excludes owners, comments, conversation IDs, prompts and assistant text. The date window is validated server-side. Use this data to identify trends and trigger human review, not as a factuality label: feedback is subjective and self-selected.

For broad production use, add minimum-cohort suppression, access audit events and a dedicated time-series index after measuring query plans. No third-party code is reused.
