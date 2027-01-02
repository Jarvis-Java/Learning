# ARCHFLOW — Architecture Overview

## Architectural style

Start with a modular monolith. The product's first bottleneck is content and animation authoring, not service-to-service scale. Keep clear module boundaries and extract services only when measured operational or team constraints justify it.

## Runtime components

- React SPA: renders navigation, lesson content and diagrams.
- Spring Boot API: lesson catalogue and scene configuration endpoints.
- PostgreSQL: relational lesson metadata and JSONB scene definitions.
- Flyway: versioned schema and seed-data migrations.
- GSAP: deterministic client-side playback timeline.

## Request path

1. Browser requests `GET /api/v1/lessons/{slug}`.
2. Spring MVC delegates to `LessonController`.
3. Spring Data JPA loads the lesson and JSONB scene.
4. API returns lesson metadata and scene events.
5. React builds the node/edge diagram.
6. GSAP drives packet movement and event state locally in the browser.

## Key decision: playback is client-side

Animation frames should not call the backend. The API provides an immutable scene definition; the browser runs the timeline locally. This keeps playback smooth and reduces server load. Later, user progress can be saved at meaningful checkpoints rather than per frame.

## Data ownership

`lessons` owns published lesson metadata and its versioned scene JSON. In a later milestone, split scene revisions into their own table with author, status and audit metadata so published lesson versions remain reproducible.

## Security boundary

The initial vertical slice exposes read-only lesson endpoints and does not implement user authentication. Before multi-user release, add authentication, authorization, request throttling, content validation, secure headers and production CORS rules.
