# Data portability and privacy export

## Endpoint

`GET /api/v1/privacy/export` returns a JSON attachment containing the authenticated
principal's conversations and messages. The owner is derived exclusively from the
Spring Security `Authentication` object; clients cannot supply an owner query
parameter or export another principal's data.

## Included

- Conversation identifiers, titles and timestamps.
- Message identifiers, roles, content and timestamps.
- Export timestamp and conversation/message totals.

## Excluded by design

- Provider credentials, JWTs, passwords and environment configuration.
- Vector embeddings and internal retrieval indexes.
- Other users' records, operational metrics and infrastructure logs.
- Audit metadata and feedback comments (these have separate governance policies).

## Security and operational notes

- Both SQL reads join or filter through `conversations.owner = ?`.
- Responses use `Cache-Control: no-store` and an attachment content disposition.
- Treat the downloaded JSON as sensitive: store it securely and delete it when no
  longer needed.
- This endpoint is synchronous and intended for bounded personal exports. Large
  tenants should use an asynchronous export job with encrypted object storage,
  expiry, notification and download authorization.
- This feature is an export mechanism, not an account deletion workflow or a
  legal-compliance certification.

## Example

```http
GET /api/v1/privacy/export
Authorization: Bearer <access-token>
Accept: application/json
```
