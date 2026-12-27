# ARCHFLOW

**Systems in motion** — an interactive system-design learning platform.

## Project decisions
- Java 25 and Spring Boot 3.5
- React 19, TypeScript, Vite and GSAP
- PostgreSQL 17 and Flyway
- Dark editorial interface
- AI tutor deferred to Phase 2

## Initial implementation archive
The IntelliJ-ready source archive is supplied separately in the ChatGPT conversation as **ARCHFLOW-IntelliJ-Project.zip**. Download that archive, extract its `ARCHFLOW` folder, and open the extracted folder in IntelliJ IDEA.

## Run locally
From the extracted project folder:

```bash
docker compose up --build
```

Then open http://localhost:5173. The backend health endpoint is http://localhost:8080/api/v1/health.

See the archive's README.md for IntelliJ setup, local prerequisites, API endpoints, implementation backlog and known limitations.

## Repository note
This directory is the ARCHFLOW project entry. The source archive is currently distributed separately; it has not been expanded into individual tracked source files in this repository yet.
