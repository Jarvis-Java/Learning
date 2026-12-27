# Implementation Backlog

Priorities: P0 = release blocker; P1 = next increment; P2 = later enhancement.

| ID | Priority | Story | Acceptance criteria |
|---|---|---|---|
| AF-001 | P0 | Local environment | One Compose command starts database, API and UI |
| AF-002 | P0 | Lesson API | List/detail endpoints return persisted content |
| AF-003 | P0 | Scene player | User can play, pause, replay, step and change speed |
| AF-004 | P1 | Scene schema | Versioned schema validation rejects unknown node/event references |
| AF-005 | P1 | Timeline seeking | Selecting any event seeks to its exact deterministic state |
| AF-006 | P1 | Accessibility | Keyboard controls, focus state and reduced motion supported |
| AF-007 | P1 | Learning paths | Browse paths, courses and lessons |
| AF-008 | P1 | Identity | Secure account lifecycle and role-based access |
| AF-009 | P1 | Progress | Persist completion and resume position |
| AF-010 | P1 | Admin authoring | Draft, preview, publish and version a lesson scene |
| AF-011 | P1 | Simulation library | Cache, load balancer, queue, replication and resilience scenarios |
| AF-012 | P2 | Assessments | Quiz submissions, scoring and explanations |
| AF-013 | P2 | AI tutor | Ground answers in curated lesson content using Spring AI |
| AF-014 | P2 | Observability | Traces, metrics, structured logs and actionable alerts |
| AF-015 | P2 | GCP deployment | Terraform and repeatable Cloud Run release pipeline |

## Suggested PR sequence

1. `feat/foundation-local-stack` — current initial vertical slice.
2. `feat/scene-schema-and-timeline` — schema validation, timeline seeking and tests.
3. `feat/learning-catalogue` — paths, courses and lesson navigation.
4. `feat/identity-and-progress` — secure identity and learner progress.
5. `feat/simulation-library` — additional architecture simulations.
6. `feat/assessment-engine` — quizzes and design challenges.
7. `feat/ai-tutor-phase-two` — grounded AI tutor.
8. `feat/gcp-deployment` — Terraform, CI/CD and operations.
