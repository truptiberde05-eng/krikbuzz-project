# Walkthrough: how to explain this project

## 30-second summary
"One Spring Boot service serves a React app, a REST API and a WebSocket. Every delivery is stored in
PostgreSQL first and then pushed to fans. The score is never stored as a number: it is recalculated by
replaying the stored balls through the cricket rules. AI is optional and never blocks scoring."

## Path of one ball (learn this first)
1. `SimulatorService.tick` runs every 2 s and calls `ScoringService.bowl`.
2. `bowl` takes a per-match lock (`MatchLocks`) and opens a transaction.
3. `MatchQueryService.state` replays stored balls into `MatchState` / `InningsState`.
4. The new ball is applied, gets the next `seq`, is saved, and finished overs are settled.
5. After commit: `LiveFeed.publishBalls`, then a score message, then commentary on another thread.

## Questions to expect
**How is a password stored?** BCrypt hash (`SecurityConfig`, `AuthService`). Never plain text.

**How does JWT work here?** Login returns a signed token with user id and role. `JwtFilter` checks the
signature and expiry on each request. `SecurityConfig` allows `simulate` only for ADMIN, so hiding a button
in React is not the protection.

**Why don't wides count as balls?** `BallInput.isLegal()` is false for wides and no-balls, so
`legalBalls` does not increase. A no-ball also gives a free hit. Byes are not charged to the bowler.

**How does replay avoid gaps and duplicates?** (`ReplayHub`) Each client has a cursor: the last `seq` sent.
A publish only says "there is something new"; the hub reads everything after the cursor from the database
and sends it in order, holding that client's lock. Replay and live delivery are the same code, so there is
no switch-over moment where a ball can slip through. The browser also ignores repeats by `seq`.

**How do predictions lock?** Any over that has not started is open (later overs, or the next innings). Submit and bowl use the same match
lock, so they cannot interleave. A unique constraint stops duplicates. 10 / 3 / 0 points (`PredictionScorer`).
`round_seq` lets the same over number be predicted again in the next demo round.

**How is AI kept honest?** For Ask the Match and innings highlights, Java writes factual sentences from the
data and Groq only picks their numbers. For commentary, the fact is written by Java and Groq adds colour,
which is rejected if it contains numbers or invents a four, six or wicket (`TextRules.isSafeColour`).

**How is chat moderated by an admin?** `DELETE .../chat/{id}` (ADMIN only) marks the row hidden and tells
connected clients to remove it.

**What if Groq fails?** `LlmClient` never throws. On timeout, error or rate limit it returns empty and pauses;
each feature has a plain fallback.

**Chat safety?** 5 messages per 10 s per user (sliding window), word and link rules, then AI moderation,
422 on rejection. React escapes text, so a message cannot run as script.

**Docker?** Three stages: build React, build the jar with React inside, run on a small Java 17 image as a
non-root user with `MaxRAMPercentage=70`.

## Scaling to 100,000 users (say what is missing, honestly)
Today it is one server: locks, rate limits and sockets live in memory, and each client's replay is its own
database query. To scale I would (1) keep recent balls in a cache so a publish does not query per client,
(2) run several socket servers and fan out with Redis Pub/Sub, (3) keep a single scorer per match, or use a
database lock, (4) move rate limits to Redis, (5) store the scorecard snapshot instead of replaying on every
read, and (6) use read replicas and a CDN for the React files.

## Honest limits
Simplified cricket (fixed bowling rotation, no super over or DLS), one instance, JWT in localStorage.
