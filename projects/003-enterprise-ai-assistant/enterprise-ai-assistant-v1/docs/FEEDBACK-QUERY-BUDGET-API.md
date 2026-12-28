# Feedback analytics query-budget API

Administrators can inspect their own remaining daily analytics allowance without consuming a query.

## Endpoint

`GET /api/v1/admin/feedback/query-budget`

- Requires the existing ADMIN authorization on the feedback administration controller.
- The principal is derived from Spring Security; no principal or date can be supplied by the caller.
- Reads only the caller's UTC-day counter and does not increment it.
- Returns `usageDay`, `dailyLimit`, `used`, `remaining`, and `resetsAt` (UTC midnight at the start of the next day).
- The response contains no other administrator identifiers or analytics data.

Example response:

```json
{
  "usageDay": "2026-12-28",
  "dailyLimit": 20,
  "used": 7,
  "remaining": 13,
  "resetsAt": "2026-12-29T00:00:00Z"
}
```

The status endpoint is intentionally outside the metered analytics operation: it only reads one row by the authenticated principal and does not execute aggregate feedback queries. It should still be protected by the same ADMIN role and normal gateway rate controls.
