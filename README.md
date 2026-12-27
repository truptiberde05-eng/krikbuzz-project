# Krikbuzz Live

Real-time cricket match centre with AI: live scoreboard, ball-by-ball commentary, over predictions,
leaderboard, moderated fan chat and "Ask the Match". All teams and players are fictional.

> **Verification status.** see [REQUIREMENT_COMPLIANCE.md](REQUIREMENT_COMPLIANCE.md). Check the GitHub Actions result.

## Quick start (details in PROJECT_SETUP.md)

```
psql -U postgres -c "CREATE DATABASE krikbuzz;"
copy .env.example .env            (then set DB_PASS and ADMIN_PASSWORD)
mvn spring-boot:run
cd frontend && npm ci && npm run dev      (second terminal)
```

Open http://localhost:5173. The demo match starts by itself.

## Folders

| Folder | Content |
|---|---|
| `src/`, `pom.xml` | Spring Boot 3 application (Java 17, Maven) |
| `frontend/` | React, TypeScript, Redux Toolkit and Saga, Tailwind |
| `database/` | `schema.sql`, `seed.sql` (same files the backend runs at startup) |
| `scripts/` | `smoke-test.mjs`: checks a running server |
| `.github/workflows/` | Builds and tests on GitHub after each push |

## Documentation
[Setup](PROJECT_SETUP.md) · [Architecture](ARCHITECTURE.md) · [API](API_DOCUMENTATION.md) ·
[Database](DATABASE_DESIGN.md) · [Testing](TESTING.md) · [Deployment](DEPLOYMENT.md) · [Walkthrough](WALKTHROUGH.md)

## Known limits
- Runs as **one** backend server (match locks and rate limits live in memory).
- Simplified cricket: bowlers rotate in a fixed order, no super over, no DLS.
- Spring Boot 3.5 was used because 3.x was required; its free support ended in June 2026.
  Plan a move to 4.x for real production use.
- The JWT is kept in `localStorage`, which is simple but exposed if a script injection ever occurred.
- Request and response bodies are this project's own design.
