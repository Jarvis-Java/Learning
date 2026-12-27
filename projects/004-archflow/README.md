# ARCHFLOW

**Systems in motion.** An interactive system-design learning platform built with Java 25, Spring Boot, PostgreSQL, React, TypeScript and GSAP.

This first implementation is a runnable vertical slice: a dark editorial landing page, an API-backed lesson catalogue, a database-seeded API Gateway lesson, and a reusable animated request-flow player with play/pause, replay, step navigation and playback speed.

## Technology

- Java 25, Spring Boot 3.5.7, Spring Web, Spring Data JPA, Hibernate
- PostgreSQL 17, Flyway migrations, JSONB scene definitions
- React 19, TypeScript, Vite, GSAP, Lucide icons
- Docker Compose, multi-stage Dockerfiles
- Spring Boot Actuator and a basic MVC test

AI is intentionally deferred to Phase 2. Authentication, authoring/admin workflows, progress tracking, assessment, and the remaining simulation catalogue are in the backlog; they are not represented as completed features in this initial slice.

## Quick start — Docker (recommended)

Requirements: Docker Desktop / Docker Engine with Compose v2.

```bash
docker compose up --build
```

Open:

- Frontend: http://localhost:5173
- API health: http://localhost:8080/api/v1/health
- Lessons: http://localhost:8080/api/v1/lessons
- First lesson: http://localhost:8080/api/v1/lessons/api-gateway-request-flow

Stop containers:

```bash
docker compose down
```

Remove the local database volume as well (destructive — removes local data):

```bash
docker compose down -v
```

## Run locally from IntelliJ IDEA

Requirements:

- IntelliJ IDEA (Java support enabled)
- JDK 25
- Maven 3.9+
- Node.js 22+ and npm
- Docker (for PostgreSQL)

1. Extract the project ZIP to a folder, for example `C:\work\archflow`.
2. Open the root `archflow` folder in IntelliJ IDEA.
3. Import the root `pom.xml` as a Maven project. Set Project SDK and Maven runner JRE to JDK 25.
4. Start only PostgreSQL:

   ```bash
   docker compose up -d postgres
   ```

5. In IntelliJ, run `com.archflow.ArchflowApplication` from `backend/src/main/java`.
6. In the IntelliJ terminal, run the frontend:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

7. Open http://localhost:5173.

The backend reads its local PostgreSQL connection from `backend/src/main/resources/application.yml`. The defaults match the Compose database. Override them with environment variables when needed.

## Build and test

Backend:

```bash
cd backend
mvn clean verify
```

Frontend:

```bash
cd frontend
npm install
npm run build
npm test
```

## API contract

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/health` | Basic application health |
| GET | `/api/v1/lessons` | List lesson summaries |
| GET | `/api/v1/lessons/{slug}` | Fetch lesson and scene configuration |

Scene definitions are stored as PostgreSQL JSONB and returned to the frontend. Playback is client-side; no network call is made for animation frames.

## Repository map

```text
archflow/
├── backend/       Spring Boot API, JPA model, Flyway migration, test
├── frontend/      React app, GSAP animation player, styles
├── docs/          Product and engineering documentation
├── infrastructure/Deployment notes and future IaC
├── docker-compose.yml
└── README.md
```

## Backlog and delivery plan

### Milestone 0 — Foundation (implemented in this slice)
- [x] Multi-module repository layout
- [x] Java 25 / Spring Boot backend baseline
- [x] PostgreSQL and Flyway schema/seed migration
- [x] Lesson list and lesson detail APIs
- [x] Dark responsive landing page
- [x] Reusable event-driven animation player
- [x] Play, pause, replay, step navigation and speed control
- [x] Dockerfiles and Compose stack
- [x] Health endpoint and starter test

### Milestone 1 — Animation platform
- [ ] Define and validate a versioned scene JSON schema
- [ ] Add node registry, edge types, labels and animation presets
- [ ] Fix timeline seeking and deterministic replay for arbitrary step selection
- [ ] Add reduced-motion and keyboard-accessible controls
- [ ] Add unit tests for event sequencing and invalid scene handling
- [ ] Add Redis-ready cache abstraction only when lesson traffic justifies it

### Milestone 2 — Learning experience
- [ ] Learning paths, courses, lesson navigation and search
- [ ] User registration, secure login and role-based access
- [ ] User progress, bookmarks and resume position
- [ ] Admin lesson authoring and publishing workflow
- [ ] Add simulations: cache hit/miss, load balancing, Kafka, replication and circuit breaker

### Milestone 3 — Learning assessment
- [ ] Quiz and scenario data model
- [ ] Assessment APIs and scoring
- [ ] Topic-level progress and learning analytics
- [ ] Java code panels and runnable example repository links

### Milestone 4 — AI (Phase 2)
- [ ] Spring AI tutor with curated lesson context
- [ ] RAG ingestion and retrieval evaluation
- [ ] Explain current animation event in context
- [ ] Architecture trade-off and interview question generation
- [ ] Rate limits, cost controls, prompt-injection protections and telemetry

### Milestone 5 — Production readiness
- [ ] JWT/session security design and threat model
- [ ] OpenAPI specification and contract tests
- [ ] Testcontainers integration tests and Playwright E2E tests
- [ ] Structured logs, tracing, metrics and alerting
- [ ] CI pipeline, image scanning and SBOM
- [ ] Terraform for GCP Cloud Run, Cloud SQL, Artifact Registry and Secret Manager
- [ ] Production secrets, backups, migrations and deployment runbook

## Production notes

The Compose credentials are local-development defaults only. Before deploying publicly, configure managed database credentials, HTTPS, strict CORS, authentication/authorization, rate limiting, secrets management, backups and monitoring. The current API is a learning-project foundation, not an authenticated multi-user production service yet.


## Version 2 — DSA & System Design Academy

Version 2 adds an interactive Academy to the existing visual lab. The Academy currently includes 18 guided scenarios across two tracks:

- **DSA:** two pointers, sliding window, prefix sums, hash maps, linked-list cycle detection, monotonic stacks, tree traversal, BST invariants, graph BFS, Dijkstra and dynamic programming.
- **System design:** cache-aside, load balancing, Kafka partition/consumer flow, primary-replica replication, circuit breakers, database sharding, token-bucket rate limiting and eventual consistency.

Each scenario includes a mental model, step-by-step trace, Java/pseudocode example, complexity or trade-off notes, and a multiple-choice knowledge check with an explanation. Search and track filters make the scenario library navigable. The Academy's animated concept map is a teaching visual; it is not a live distributed-system simulator.

### Version 2 local verification

From `projects/004-archflow`:

```powershell
cd frontend
npm install
npm run build
```

Then rebuild the Docker frontend from the project root:

```powershell
docker compose up -d --build frontend
```

Open `http://127.0.0.1:5173` (use the IPv4 loopback address if the browser's localhost resolution is problematic).

**Scope note:** this release expands the learning UI and curated content. It does not yet provide user accounts, persistent learner progress, an authoring CMS, executable code sandboxes, or AI tutoring. Those require separate backend/security work and are not claimed as implemented.
