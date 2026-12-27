# ARCHFLOW

**Systems in motion** — an interactive system-design learning platform.

## Project decisions
- Java 25
- Spring Boot backend
- React + TypeScript + Vite frontend
- GSAP-powered motion and interactive architecture diagrams
- PostgreSQL + Flyway
- Dark visual identity
- AI tutor planned for Phase 2

## Local setup
The initial IntelliJ-ready source archive is available in the ChatGPT conversation as **ARCHFLOW-IntelliJ-Project.zip**. Extract the archive and open the project folder in IntelliJ IDEA.

From the extracted project root:

```bash
docker compose up --build
```

Frontend: http://localhost:5173  
Backend health: http://localhost:8080/api/v1/health

Refer to the project README in the source archive for prerequisites, environment variables, API details and troubleshooting.

## Delivery status
This repository entry records the project and its setup information. The complete source archive has not yet been expanded into individual tracked source files in this repository.
