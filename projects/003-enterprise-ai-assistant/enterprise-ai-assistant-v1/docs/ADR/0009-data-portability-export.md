# ADR 0009: Owner-scoped JSON data export

- Status: Accepted
- Date: 2026-12-25

## Context

Users need a portable copy of the conversation history held by the assistant.
The export must not accept an arbitrary owner identifier from the caller.

## Decision

Expose a read-only JSON attachment at `GET /api/v1/privacy/export`. Resolve the
owner from Spring Security and constrain every query through the conversations
table. Return conversation and message data only. Disable intermediary caching.

## Consequences

- A user can retrieve their own conversation history in a machine-readable format.
- The initial implementation is synchronous and suitable for bounded data volumes.
- Large exports will require an asynchronous, encrypted and expiring artifact flow.
- Export does not imply deletion, retention-policy enforcement or regulatory
  certification.
