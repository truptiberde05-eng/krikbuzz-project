# Setup on Windows 11

## 1. Install
- **Java 17** (for example Eclipse Temurin 17)
- **Maven 3.9+**
- **Node.js 24 LTS (24.15 or newer)**, or 22.22.2+
- **PostgreSQL 16** or newer (remember the `postgres` password)
- **Git**

Check: `java -version`, `mvn -v`, `node -v`, `psql --version`.
If `psql` is not found, add `C:\Program Files\PostgreSQL\16\bin` to PATH (change 16 to your version).

## 2. Extract
Unzip `krikbuzz-final.zip` and open a terminal in the `krikbuzz-final` folder.

## 3. Database
```
psql -U postgres -c "CREATE DATABASE krikbuzz;"
```
The backend creates the tables and demo data on every start (safe to repeat). To do it by hand:
```
psql -U postgres -d krikbuzz -f database/schema.sql
psql -U postgres -d krikbuzz -f database/seed.sql
```

## 4. Configuration
CMD and PowerShell: `copy .env.example .env`, then `notepad .env`.
For a local database set `DB_HOST=localhost`, `DB_PORT=5432`, `DB_NAME=krikbuzz`, `DB_USER=postgres`,
`DB_SSL_MODE=disable`. Set `DB_PASS`, `JWT_SECRET` (32+ characters) and `ADMIN_PASSWORD` (8+ characters).

## 5. Groq (optional)
1. Create an API key at console.groq.com.
2. Put it in `.env`: `LLM_API_KEY=your-key`.
3. Restart the backend. AI commentary lines are then marked "AI" on the Commentary tab.

Optional: `LLM_MODEL` (default `openai/gpt-oss-120b`), `LLM_BASE_URL`, `LLM_CONNECT_TIMEOUT_MS`,
`LLM_TIMEOUT_MS`, `LLM_RPM`. Model names and free limits change; if the log shows HTTP 404 or 400,
pick a current model from the Groq console. Without a key, built-in fallbacks are used.

## 6. Run
Terminal 1:
```
mvn spring-boot:run
```
Terminal 2:
```
cd frontend
npm ci
npm run dev
```
Open http://localhost:5173. Admin login: `ADMIN_EMAIL` and `ADMIN_PASSWORD` from `.env`.

## 7. Test
```
mvn verify
```
```
cd frontend
npm test
npm run build
```
With the backend running, from the project folder:

PowerShell: `$env:ADMIN_PASSWORD="your-password"; node scripts/smoke-test.mjs`

CMD (two lines):
```
set ADMIN_PASSWORD=your-password
node scripts/smoke-test.mjs
```

## 8. Git and GitHub
Create an **empty** repository on github.com first, then in the project folder:
```
git init
git add .
git status          (check that .env is NOT listed)
git commit -m "Krikbuzz Live"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/krikbuzz-live.git
git push -u origin main
```
The **Actions** tab on GitHub then builds and tests the project automatically.

## Troubleshooting
| Problem | Fix |
|---|---|
| `password authentication failed` | `DB_PASS` in `.env` is wrong |
| `database "krikbuzz" does not exist` | Run step 3 |
| Port 8080 busy | Stop the other program, or set `SERVER_PORT` and edit `frontend/vite.config.ts` |
| No admin account | `ADMIN_PASSWORD` was empty or short; set it and restart |
| Match finished | Admin page: **Reset**, then **Start** |
| `mvn` build error | Read the first `[ERROR]` line; it names the file and line |

## Demo users and match
No fan account is pre-made: use **Sign up**. The admin account is created from `ADMIN_EMAIL` and
`ADMIN_PASSWORD`. The match with id `demo` starts by itself and begins a new round when it finishes.
