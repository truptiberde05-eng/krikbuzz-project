# Testing

    mvn clean verify                                        # Java 17, project root
    cd frontend && npm ci && npm test && npm run build      # Node 22.22.2+ or 24.15+
    node scripts/smoke-test.mjs                             # running server, ADMIN_PASSWORD set

## Backend report
- `mvn clean verify`: 47 tests passed (Windows 11, 27 Dec 2026).
- Domain tests only, `javac --release 17` + JUnit 5.10.1 console launcher: 24 found, 24 passed, 0 failed.
- Spring tests (API, WebSocket, chat, LLM fallback, JWT, simulator): included in those 47 tests.

## Frontend report (Node 22.22)
- `tsc --noEmit`: passed. `npm test`: 8 of 8 passed. `npm run build`: succeeded (JS 485 kB, 162 kB gzip).

## Database report (PostgreSQL 16, local)
- `schema.sql` + `seed.sql` applied twice to an empty database: no errors.
- `001_upgrade_from_v1.sql` on a database with the v1 schema and one prediction: row kept, bucket derived,
  new-format insert accepted.
- A duplicate prediction was rejected by the unique constraint.

## Not run
Docker, Aiven and Render. The local smoke test passed all 20 checks (50 clients, slowest ball 104 ms).
