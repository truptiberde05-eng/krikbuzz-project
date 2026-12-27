import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import type { Ball, ChatMessage, Match, SocketMessage } from '../api/types';

export interface LiveState {
  matchId: string | null;
  match: Match | null;
  balls: Record<number, Ball>;
  lastSeq: number;
  chat: ChatMessage[];
  status: 'connecting' | 'live' | 'offline';
  replayUpTo: number;
  replayed: number;
}

export const initialLive: LiveState = {
  matchId: null, match: null, balls: {}, lastSeq: 0, chat: [], status: 'offline', replayUpTo: 0, replayed: 0,
};

const cacheKey = (id: string) => `kb_match_${id}`;

/** The last scorecard seen, so something is on screen while offline. */
export function cachedMatch(id: string): Match | null {
  try { return JSON.parse(localStorage.getItem(cacheKey(id)) ?? 'null') as Match | null; } catch { return null; }
}
export function cacheMatch(match: Match) {
  try { localStorage.setItem(cacheKey(match.id), JSON.stringify(match)); } catch { /* storage may be blocked */ }
}

function dropUpTo(s: LiveState, seq: number) {
  for (const key of Object.keys(s.balls)) if (Number(key) <= seq) delete s.balls[Number(key)];
}

const liveSlice = createSlice({
  name: 'live',
  initialState: initialLive,
  reducers: {
    watch(s, a: PayloadAction<string>) {
      if (s.matchId !== a.payload) return { ...initialLive, matchId: a.payload, match: cachedMatch(a.payload) };
      s.status = 'connecting';
    },
    unwatch(s) { s.status = 'offline'; },
    simulateDrop(_s) { /* handled by the socket saga */ },
    disconnected(s) { s.status = 'offline'; },
    connecting(s) { s.status = 'connecting'; },
    received(s, a: PayloadAction<SocketMessage>) {
      const m = a.payload;
      switch (m.type) {
        case 'hello':
          s.status = 'live';
          s.match = m.match;
          // The server was re-seeded: forget everything we had.
          if (s.lastSeq > m.lastSeq) { s.balls = {}; s.lastSeq = 0; }
          dropUpTo(s, m.resetSeq);
          // Deliveries up to this number that arrive from now on are a replay of what we missed.
          s.replayUpTo = s.lastSeq > 0 ? m.lastSeq : 0;
          s.replayed = 0;
          break;
        case 'ball':
          if (m.seq > s.lastSeq) {
            s.lastSeq = m.seq;
            if (m.seq <= s.replayUpTo) s.replayed += 1;
          }
          // Never replace commentary we already have with an empty one.
          s.balls[m.seq] = { ...m.ball, commentary: m.ball.commentary ?? s.balls[m.seq]?.commentary ?? null };
          break;
        case 'score':
          // Score messages are unsequenced: never let an older one overwrite a newer one.
          if (!s.match || m.match.lastSeq >= s.match.lastSeq) s.match = m.match;
          break;
        case 'commentary':
          if (s.balls[m.seq]) { s.balls[m.seq].commentary = m.commentary; s.balls[m.seq].commentarySource = m.source; }
          break;
        case 'chat':
          if (!s.chat.some((c) => c.id === m.message.id)) s.chat = [...s.chat, m.message].slice(-100);
          break;
        case 'chat_removed':
          s.chat = s.chat.filter((c) => c.id !== m.id);
          break;
        case 'reset':
          s.match = m.match;
          dropUpTo(s, m.resetSeq);
          break;
      }
    },
    /** Fills in history and commentary from REST. It does not move lastSeq past a gap. */
    historyLoaded(s, a: PayloadAction<{ balls: Ball[]; chat: ChatMessage[] }>) {
      for (const ball of a.payload.balls) {
        if (s.match && ball.seq <= s.match.resetSeq) continue;
        s.balls[ball.seq] = { ...ball, commentary: ball.commentary ?? s.balls[ball.seq]?.commentary ?? null };
      }
      // The server's list is the truth (an admin may have hidden some); keep only newer live messages.
      const newest = a.payload.chat.reduce((max, c) => Math.max(max, c.id), 0);
      const byId = new Map([...a.payload.chat, ...s.chat.filter((c) => c.id > newest)].map((c) => [c.id, c]));
      s.chat = [...byId.values()].sort((x, y) => x.id - y.id).slice(-100);
    },
  },
});

export const liveActions = liveSlice.actions;
export default liveSlice.reducer;
