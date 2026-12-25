# Assistant feedback and quality signals

## API

Submit or replace a rating for an assistant message:

```http
POST /api/v1/conversations/{conversationId}/messages/{messageId}/feedback
Content-Type: application/json

{
  "rating": 5,
  "category": "HELPFUL",
  "comment": "The explanation was clear."
}
```

The rating is an integer from 1 to 5. Categories are optional and default to GENERAL. Comments are optional and limited to 1,000 characters. The endpoint returns 204 on success and 404 when the message is not an assistant message owned by the authenticated principal. Repeating the request updates the existing rating rather than creating a duplicate.

List feedback for an owned conversation:

```http
GET /api/v1/conversations/{conversationId}/feedback
```

Get the current principal's aggregate quality signals:

```http
GET /api/v1/feedback/summary
```

## Privacy and abuse controls
- Feedback is bound to the authenticated owner and conversation in the SQL statement; callers cannot supply an owner.
- Only assistant messages can be rated.
- Feedback listing and summaries are owner-scoped.
- Do not include raw feedback comments in metrics or audit logs.
- Comments are untrusted user input; escape them in any future UI and never inject them into system prompts.
- Apply retention and deletion with the associated conversation lifecycle before production.

## Interpreting scores
Ratings are subjective product signals, not factuality labels. Segment trends by model/version and feature only in an appropriately authorized analytics layer. Do not use small cohorts to infer individual behavior.
