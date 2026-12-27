# Requirement compliance

PASS = executed and verified. NV = implemented, not verified (CI verifies it if green). FAIL = not done.

| Requirement | Status | Evidence or gap |
|---|---|---|
| Signup body `{name,email,password}` | NV | `ApiIntegrationTest` |
| Prediction body `{innings,over,bucket}` | NV | `ApiIntegrationTest` |
| Cricket rules and pick locking | PASS | JUnit 5 |
| Scoring 10/3/0 | PASS | JUnit 5 |
| Replay ordering logic | PASS | `ReplayHubTest` |
| WebSocket endpoint | NV | `WebSocketReplayTest` |
| Java 17 Spring Boot build | NV | Maven Central unavailable |
| Login, BCrypt, JWT, roles | NV | integration and `JwtServiceTest` |
| Leaderboard and history | NV | |
| Chat limit, moderation, admin hide | NV | limiter alone is PASS |
| Groq commentary, ask, moderation, fallback | NV | real Groq never called |
| Three innings highlights | NV | builder alone is PASS |
| Simulator lifecycle | NV | `SimulatorServiceTest` |
| PostgreSQL schema, seed, constraints, v1 upgrade | PASS | PostgreSQL 16, local, via psql |
| Application with PostgreSQL | NV | CI end-to-end job |
| Aiven SSL | NV | not tried |
| Frontend unit tests and production build | PASS | 8 tests |
| Browser console, mobile layout | NV | no browser check in this upgrade |
| Docker image | NV | CI docker job |
| Render, UptimeRobot | FAIL | not deployed |
| Under 1 s fan-out | NV | smoke test prints it; no measurement taken |
| Redis Pub/Sub, multiple instances | FAIL | not implemented; needed only if the brief requires it |
| Testcontainers | NOT APPLICABLE | H2 in tests; CI end-to-end uses real PostgreSQL |

## Local verification, 27 Dec 2026
47 backend tests and all 20 smoke checks passed against PostgreSQL. This supersedes the NV and not-measured entries above for those behaviors. Aiven and Render are not covered.
