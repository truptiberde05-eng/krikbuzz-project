# API

Base URL `http://localhost:8080`. Protected routes need `Authorization: Bearer <token>`.
Errors look like `{"status":409,"error":"Conflict","message":"..."}`.

| Method and path | Auth | Request body | Success |
|---|---|---|---|
| GET `/api/health` | none | | 200 `{"status":"ok"}` (503 if the database is down) |
| POST `/api/auth/signup` | none | `{name, email, password}` (`username` also accepted) | 201 `{token, user:{id,name,username,email,role}}` |
| POST `/api/auth/login` | none | `{email, password}` | 200 same as signup |
| GET `/api/matches` | none | | 200 list of match objects |
| GET `/api/matches/{id}/balls?since={seq}` | none | | 200 `{matchId, since, lastSeq, resetSeq, balls[]}` |
| POST `/api/matches/{id}/predictions` | user | `{innings, over, bucket}`, bucket is `0-5`, `6-10` or `11+` | 201 prediction |
| GET `/api/matches/{id}/leaderboard` | none | | 200 `[{rank,userId,username,points,predictions,exactHits,accuracy}]` |
| POST `/api/matches/{id}/chat` | user | `{message (1-280)}` | 201 `{id,username,message,createdAt}` |
| POST `/api/matches/{id}/ask` | user | `{question (1-300)}` | 200 `{question,answer,source,facts[]}` |
| POST `/api/matches/{id}/simulate` | ADMIN | optional `{action: START\|STOP\|STEP\|RESET, intervalMs: 500-2900}` | 200 match object |

Extra routes used by the UI: GET `/api/matches/{id}`, GET `/api/matches/{id}/chat`,
GET `/api/me`, GET `/api/me/predictions` (points history).

GET `/api/matches/{id}/summary` (public): the latest finished innings, each with exactly three `highlights`.

## Status codes
400 invalid input · 401 not logged in or wrong password · 403 not admin · 404 unknown match ·
409 duplicate account, duplicate or locked prediction · 422 chat rejected by moderation ·
429 rate limit (chat 5 per 10 s, ask 10 per minute, login 10 per minute)

## Ball object
`seq, innings, overNumber, ballInOver, label, striker, nonStriker, bowler, runsBat, extraType,
extraRuns, wicketType, dismissed, freeHit, commentary (null until written), commentarySource, createdAt`

`ballInOver` counts legal balls, so a wide and the ball bowled after it share a number.

## WebSocket `/ws?matchId=demo&since=0`
Read-only and public. Messages are JSON with a `type`:

| type | fields | notes |
|---|---|---|
| `hello` | lastSeq, resetSeq, match | first message |
| `ball` | seq, ball | replayed after `since`, then live, strictly increasing |
| `score` | match | scoreboard after a delivery |
| `commentary` | seq, commentary, source | arrives after its ball |
| `chat` | message | |
| `reset` | resetSeq, match | discard balls up to resetSeq |

On reconnect, use `since` = the last ball `seq` you received. Sequence numbers can skip after a reset.

## Prediction rules
Only the next over that has not started is open. It locks at that over's first delivery, including a
wide or no-ball. Points: correct bucket 10, adjacent bucket 3, otherwise 0. Over runs include extras.

## Examples

    POST /api/auth/signup
    {"name":"Demo User","email":"demo@example.com","password":"StrongPassword123!"}

    POST /api/matches/demo/predictions      (Authorization: Bearer <token>)
    {"innings":1,"over":3,"bucket":"6-10"}

A pick is accepted for any over that has not started: later overs of the current innings, or the next
innings. 400 = invalid value, 409 = that over is locked or already predicted.

## Chat moderation (admin)
`DELETE /api/matches/{id}/chat/{messageId}` returns 204 and hides the message. 401 without a token, 403 for a fan.
Connected clients receive `{"type":"chat_removed","id":...}`.
