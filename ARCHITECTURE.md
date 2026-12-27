# Architecture

```
React (pages -> Redux Saga -> Axios / WebSocket)
        |  REST /api/*            |  /ws
Controllers                  MatchSocketHandler
        |                          |
Services (scoring, simulator, predictions, chat, ask, commentary)
        |                          |
Repositories (JPA)             ReplayHub
        |                          |
              PostgreSQL            Groq (optional)
```

## Backend packages
| Package | Job |
|---|---|
| `domain` | Plain Java rules with no Spring: scoring, points, rate limit, replay, text rules |
| `controller` | HTTP in and out, validation |
| `service` | Workflows and transactions |
| `repository`, `entity` | Database access |
| `security` | JWT, roles, CORS |
| `ws` | WebSocket |
| `ai` | Groq client |

## Key ideas, in simple words

**The scorebook is the truth.** Only deliveries are stored. The score, strike and bowler are calculated
by replaying them through the rules. It is like a bank balance worked out from the passbook entries,
so the total can never disagree with the history.

**Sequence numbers.** Every delivery gets the next number for its match. Numbers never go backwards,
even after a reset.

**Replay.** Each connected client has a bookmark: the last number sent to it. The server always sends
"everything after your bookmark", read from the database. Replay and live updates are the same code,
so there is no gap between them. A client that reconnects passes `since=<last number>`.

**Race conditions.** A lock per match means a delivery and a prediction cannot be processed together.
The transaction commits before clients are told. A unique constraint also blocks duplicate predictions.

**Asynchronous commentary.** The ball is saved and broadcast first. A background thread writes the
commentary and sends it afterwards, so a slow AI call never delays the score.

**AI cannot invent statistics.**
- Ask the Match: the server writes fact sentences from the database. Groq only replies with the numbers
  of the facts that answer the question. The text shown is always the server's own sentences.
- Commentary: the factual part is built from the stored ball. Groq adds one colour sentence, which is
  discarded if it contains digits, common number words, or claims an event that did not happen.

**Free-tier protection.** At most `LLM_RPM` calls per minute, with commentary limited to half.
After an error or "quota exceeded" the client pauses and fallbacks are used. Most deliveries therefore
get fallback commentary on the free tier; every delivery still gets commentary.

## Workflows
1. **Delivery:** simulator -> lock -> apply rules -> save ball -> settle predictions if the over ended
   -> commit -> WebSocket -> commentary.
2. **Prediction:** lock -> is this the open over? -> already predicted? -> save.
3. **Chat:** rate limit -> word filter -> Groq moderation -> save -> broadcast.
4. **Login:** BCrypt check -> signed JWT -> sent as `Authorization: Bearer ...`.

## Frontend
`store/` holds three slices: `auth`, `request` (loading/data/error for API calls) and `live` (match state).
`sagas.ts` does all asynchronous work, including the reconnecting WebSocket.

## Single instance, and how Redis would extend it (not implemented)
Subscribers, match locks, rate limits and simulators are held in memory, so run exactly one instance.
To run several: publish "match X has new events" on a Redis channel after each commit and let every instance
call its own `ReplayHub.publish`; PostgreSQL stays the event log, so replay is unchanged. A missed Redis
message is recovered by the next one. Locks would become database row locks, the simulator would need a
leader, and rate limits would move to Redis.
