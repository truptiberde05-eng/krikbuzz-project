// Checks every API contract against a RUNNING backend, including WebSocket replay with 50 clients.
//   PowerShell:  $env:ADMIN_PASSWORD="your-password"; node scripts/smoke-test.mjs
//   CMD:         set ADMIN_PASSWORD=your-password && node scripts/smoke-test.mjs
// It pauses the demo simulator while testing and starts it again at the end.
const BASE = process.env.BASE_URL ?? 'http://localhost:8080';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL ?? 'admin@krikbuzz.local';
let failures = 0;

function check(name, ok, detail = '') {
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? `  (${detail})` : ''}`);
  if (!ok) failures++;
}

async function call(method, path, body, token) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(BASE + path, { method, headers, body: body && JSON.stringify(body) });
  return { status: res.status, body: await res.json().catch(() => null) };
}

/** Opens a socket and records the sequence numbers of the balls it receives. */
function socket(since) {
  const ws = new WebSocket(`${BASE.replace('http', 'ws')}/ws?matchId=demo&since=${since}`);
  const seqs = [];
  ws.onmessage = (e) => {
    const m = JSON.parse(e.data);
    if (m.type === 'ball') seqs.push(m.seq);
  };
  return new Promise((resolve, reject) => {
    ws.onopen = () => resolve({ ws, seqs });
    ws.onerror = () => reject(new Error('WebSocket connection failed'));
  });
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
async function until(test, ms = 10000) {
  const end = Date.now() + ms;
  while (!test() && Date.now() < end) await sleep(25);
}

async function main() {
  const health = await call('GET', '/api/health');
  check('GET /api/health', health.status === 200 && health.body.status === 'ok');

  const name = `smoke${Date.now() % 1e9}`;
  const account = { name, email: `${name}@test.local`, password: 'password123' };
  check('POST /api/auth/signup', (await call('POST', '/api/auth/signup', account)).status === 201);
  const login = await call('POST', '/api/auth/login', account);
  check('POST /api/auth/login', login.status === 200 && login.body.user.role === 'FAN');
  const fan = login.body.token;

  check('GET /api/matches', (await call('GET', '/api/matches')).body?.length >= 1);
  check('simulate without token is 401', (await call('POST', '/api/matches/demo/simulate', { action: 'STEP' })).status === 401);
  check('simulate as fan is 403', (await call('POST', '/api/matches/demo/simulate', { action: 'STEP' }, fan)).status === 403);

  const adminLogin = await call('POST', '/api/auth/login', { email: ADMIN_EMAIL, password: process.env.ADMIN_PASSWORD ?? '' });
  check('admin login', adminLogin.status === 200, 'set ADMIN_PASSWORD to the value in .env');
  if (adminLogin.status !== 200) return;
  const admin = adminLogin.body.token;
  const simulate = (action) => call('POST', '/api/matches/demo/simulate', { action }, admin);

  await simulate('STOP');
  await sleep(500);
  let match = (await call('GET', '/api/matches/demo')).body;
  if (match.status === 'COMPLETED' || match.openPredictionOver === 0) {
    await simulate('RESET');
    match = (await call('GET', '/api/matches/demo')).body;
  }

  const prediction = { innings: match.currentInnings, over: match.openPredictionOver, bucket: '6-10' };
  check('POST predictions', (await call('POST', '/api/matches/demo/predictions', prediction, fan)).status === 201);
  check('duplicate prediction is 409', (await call('POST', '/api/matches/demo/predictions', prediction, fan)).status === 409);
  check('GET leaderboard', (await call('GET', '/api/matches/demo/leaderboard')).body?.some((r) => r.username === name));

  const since = match.lastSeq;
  check('POST simulate (admin)', (await simulate('STEP')).status === 200);
  await simulate('STEP');
  const balls = (await call('GET', `/api/matches/demo/balls?since=${since}`)).body.balls;
  check('GET balls?since=', balls.length === 2 && balls[1].seq === balls[0].seq + 1);

  // Replay: 5 deliveries happen while nobody is connected.
  const last = balls[1].seq;
  for (let i = 0; i < 5; i++) await simulate('STEP');
  const replay = await socket(last);
  await until(() => replay.seqs.length >= 5);
  await sleep(300);
  check('WebSocket replay', replay.seqs.join() === [1, 2, 3, 4, 5].map((i) => last + i).join(), replay.seqs.join(','));
  replay.ws.close();

  const clients = await Promise.all(Array.from({ length: 50 }, () => socket(last + 5)));
  const delays = [];
  for (let i = 0; i < 10; i++) {
    const start = performance.now();
    await simulate('STEP');
    await until(() => clients.every((c) => c.seqs.length > i));
    delays.push(performance.now() - start);
  }
  const expected = clients[0].seqs.join();
  check('50 clients receive the same 10 balls in order',
    clients.every((c) => c.seqs.length === 10 && c.seqs.join() === expected),
    `slowest ball reached all clients in ${Math.max(...delays).toFixed(0)} ms`);
  clients.forEach((c) => c.ws.close());

  const chat = (message) => call('POST', '/api/matches/demo/chat', { message }, fan);
  check('chat abuse is 422', (await chat('you idiot')).status === 422);
  const statuses = [];
  for (let i = 0; i < 5; i++) statuses.push((await chat(`Good over ${i}`)).status);
  check('POST chat, then 429 on the 6th message', statuses.join() === '201,201,201,201,429', statuses.join());

  const shown = (await call('GET', '/api/matches/demo/chat')).body.find((c) => c.username === name);
  check('fan cannot delete chat', (await call('DELETE', `/api/matches/demo/chat/${shown.id}`, null, fan)).status === 403);
  check('admin hides chat', (await call('DELETE', `/api/matches/demo/chat/${shown.id}`, null, admin)).status === 204);

  const answer = await call('POST', '/api/matches/demo/ask', { question: 'What is the score?' }, fan);
  check('POST ask', answer.status === 200 && answer.body.answer.length > 0, answer.body?.source);

  await sleep(1500);
  const all = (await call('GET', `/api/matches/demo/balls?since=${since}`)).body.balls;
  check('commentary written for deliveries', all.every((b) => b.commentary));
  await simulate('START');
}

try {
  await main();
} catch (error) {
  check('script ran to the end', false, error.message);
}
console.log(failures ? `\n${failures} check(s) failed` : '\nAll checks passed');
process.exit(failures ? 1 : 0);
