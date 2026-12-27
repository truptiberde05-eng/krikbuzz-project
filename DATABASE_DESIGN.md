# Database

```
users 1---* predictions *---1 matches 1---* players
users 1---* chat_messages *---1 matches 1---* balls *---1 players
```

| Table | Purpose | Important constraints |
|---|---|---|
| `users` | accounts, BCrypt hash, role | unique username and email |
| `matches` | teams, status, `last_seq`, `reset_seq` | status check |
| `players` | 11 per team, batting order, bowler flag | unique (match, team, order) |
| `balls` | one row per delivery | unique (match_id, seq), which is also the replay index |
| `predictions` | one per user, innings, over | unique (user_id, match_id, round_seq, innings, over_no) |
| `innings_summaries` | three highlights per finished innings | key (match_id, round_seq, innings) |
| `chat_messages` | accepted messages | index (match_id, id) |

Foreign keys connect the tables. The score is not stored: it is calculated from `balls`, so there is
no second copy that could go wrong.

Useful queries:
```sql
SELECT seq, innings, over_no, ball_in_over, runs_bat, extra_type, wicket_type FROM balls ORDER BY seq DESC LIMIT 10;
SELECT u.username, SUM(p.points) FROM predictions p JOIN users u ON u.id = p.user_id GROUP BY u.username ORDER BY 2 DESC;
```

## Configuration and upgrades
Connection: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS`, `DB_SSL_MODE` (`require` for Aiven), or a
full `DB_URL`. `schema.sql` creates missing tables at startup; it does **not** alter existing ones.
A database made by the first version needs `database/migrations/001_upgrade_from_v1.sql` once, after a
backup. User names are not unique (email is). Hidden chat messages are kept with `hidden = true`.
