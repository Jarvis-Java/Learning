# ADR 0008: User feedback on assistant messages

- Status: Accepted
- Decision: store one mutable rating per assistant message, scoped to its conversation owner.
- Context: product quality needs an explicit user signal that can be joined to model and retrieval release metadata without collecting prompts in analytics.
- Consequences: the message ownership predicate is part of the insert-select; repeated submissions update one row. Feedback deletion follows conversation retention. Ratings are subjective and are not a correctness oracle.
- Alternatives: append-only unlimited feedback was rejected initially to avoid duplicate submissions inflating aggregates.
