# Deployment

## 1. GitHub (do this first: CI is the first real compile of the backend)
Create an empty **public** repository on github.com (no README), then in the `krikbuzz-final` folder:

    git init
    git add .
    git status            # make sure no .env file is listed
    git commit -m "Krikbuzz Live"
    git branch -M main
    git remote add origin https://github.com/YOUR_NAME/krikbuzz-live.git
    git push -u origin main

Open the **Actions** tab. All four jobs (backend, frontend, end-to-end, docker) should be green. If one is red,
copy the first `ERROR` lines and fix them before deploying.

## 2. Aiven PostgreSQL
1. Create a free PostgreSQL service at aiven.io.
2. Set `DB_HOST`, `DB_PORT`, `DB_NAME` (`defaultdb`), `DB_USER`, `DB_PASS` from the service page and `DB_SSL_MODE=require`.

Tables and demo data are created on first start.

## 3. Groq
Create a key at console.groq.com. It goes only into `LLM_API_KEY` on the server.

## 4. Render
New → Web Service → connect the repository.

| Setting | Value |
|---|---|
| Language | Docker |
| Branch | main |
| Root directory | (empty) |
| Health check path | `/api/health` |
| Region | the one closest to your Aiven region |

Environment variables: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS`, `DB_SSL_MODE`, `LLM_API_KEY`, `JWT_SECRET` (32+ characters),
`ADMIN_EMAIL`, `ADMIN_PASSWORD`, `CORS_ORIGINS` (your `https://NAME.onrender.com` address, no trailing slash).
Render sets `PORT` itself. Run **one** instance only.

A free instance sleeps when idle and takes a while to wake, so open the link before anyone judges it.

## 5. UptimeRobot
New monitor → HTTP(s) → URL `https://NAME.onrender.com/api/health` → interval 5 minutes. This reports outages
and keeps a free instance from idling. Check your Render plan's monthly free hours.

## 6. Submit
Submit the public repository URL and the Render URL. The repository must meet the brief's creation date rule.

## 7. Checklist on the live link
- [ ] `/api/health` returns `{"status":"ok"}`
- [ ] The demo score changes by itself; the badge says Live
- [ ] "Test reconnect" shows replayed balls
- [ ] Sign up, predict an over, see the leaderboard update when the over ends
- [ ] Chat works; an abusive message is refused; the sixth quick message is refused
- [ ] Ask "Who is the top scorer?" and "Who will win?" (the second must be refused)
- [ ] Commentary shows "AI" on some balls
- [ ] Refresh the page on `/matches/demo`: it still loads
- [ ] `BASE_URL=https://NAME.onrender.com ADMIN_PASSWORD=... node scripts/smoke-test.mjs`
