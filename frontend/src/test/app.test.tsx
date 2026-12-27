// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router-dom';
import App from '../App';
import { createStore } from '../store';
import { api } from '../api/client';
import live, { initialLive, liveActions } from '../store/liveSlice';
import { ballSymbol } from '../utils/ball';
import type { Ball, Match } from '../api/types';

afterEach(() => { cleanup(); vi.restoreAllMocks(); localStorage.clear(); });

const show = (path: string) => render(
  <Provider store={createStore()}><MemoryRouter initialEntries={[path]}><App /></MemoryRouter></Provider>);

const ball = (seq: number, extra: Partial<Ball> = {}): Ball => ({
  seq, innings: 1, overNumber: 1, ballInOver: seq, label: `0.${seq}`, striker: 'A', nonStriker: 'B', bowler: 'C',
  runsBat: 1, extraType: 'NONE', extraRuns: 0, wicketType: 'NONE', dismissed: null, freeHit: false,
  commentary: null, commentarySource: null, ...extra,
});
const match = { id: 'demo', lastSeq: 5, resetSeq: 0 } as Match;

describe('forms and routes', () => {
  it('validates the signup form before calling the server', async () => {
    const signup = vi.spyOn(api, 'signup');
    show('/signup');
    fireEvent.click(screen.getByRole('button', { name: 'Sign up' }));
    expect(await screen.findByText('Email is required')).toBeTruthy();
    expect(signup).not.toHaveBeenCalled();
  });

  it('logs in and stores the token', async () => {
    vi.spyOn(api, 'login').mockResolvedValue({ token: 'jwt', user: { id: 1, username: 'fan1', email: 'f@x.in', role: 'FAN' } });
    vi.spyOn(api, 'matches').mockResolvedValue([]);
    show('/login');
    fireEvent.input(screen.getByLabelText('Email'), { target: { value: 'f@x.in' } });
    fireEvent.input(screen.getByLabelText('Password'), { target: { value: 'password123' } });
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByText('No matches yet.')).toBeTruthy();
    expect(localStorage.getItem('kb_token')).toBe('jwt');
  });

  it('sends anonymous users from the admin page to login', async () => {
    show('/admin');
    await waitFor(() => expect(screen.getByText('Welcome back')).toBeTruthy());
  });
});

describe('live match state', () => {
  const receive = (state = initialLive, message: Parameters<typeof liveActions.received>[0]) =>
    live(state, liveActions.received(message));

  it('keeps sequence order, ignores duplicates and counts replayed balls', () => {
    let s = receive(initialLive, { type: 'ball', seq: 1, ball: ball(1) });
    s = receive(s, { type: 'ball', seq: 1, ball: ball(1) });
    s = receive(s, { type: 'hello', lastSeq: 3, resetSeq: 0, match: { ...match, lastSeq: 3 } });
    for (const n of [2, 3, 4]) s = receive(s, { type: 'ball', seq: n, ball: ball(n) });
    expect(Object.keys(s.balls)).toEqual(['1', '2', '3', '4']);
    expect(s.lastSeq).toBe(4);
    expect(s.replayed).toBe(2);
  });

  it('does not lose commentary and clears balls on reset', () => {
    let s = receive(initialLive, { type: 'ball', seq: 1, ball: ball(1) });
    s = receive(s, { type: 'commentary', seq: 1, commentary: 'Shot!', source: 'FALLBACK' });
    s = receive(s, { type: 'ball', seq: 1, ball: ball(1) });
    expect(s.balls[1].commentary).toBe('Shot!');
    s = receive(s, { type: 'reset', resetSeq: 1, match });
    expect(Object.keys(s.balls)).toHaveLength(0);
    expect(s.lastSeq).toBe(1);
  });

  it('drops a chat message an admin removed', () => {
    const message = { id: 9, username: 'fan', message: 'x', createdAt: '' };
    let s = receive(initialLive, { type: 'chat', message });
    s = receive(s, { type: 'chat_removed', id: 9 });
    expect(s.chat).toHaveLength(0);
  });

  it('labels deliveries', () => {
    expect(ballSymbol(ball(1, { wicketType: 'BOWLED' }))).toBe('W');
    expect(ballSymbol(ball(1, { runsBat: 0, extraType: 'WIDE', extraRuns: 1 }))).toBe('1wd');
    expect(ballSymbol(ball(1, { runsBat: 0 }))).toBe('•');
  });
});

describe('socket saga', () => {
  it('keeps every replayed ball that arrives in one burst, and reconnects from the last one', async () => {
    const urls: string[] = [];
    let socket!: FakeSocket;
    class FakeSocket {
      onopen?: () => void;
      onmessage?: (e: { data: string }) => void;
      onclose: (() => void) | null = null;
      constructor(url: string) { urls.push(url); socket = this; }
      close() {}
      push(message: unknown) { this.onmessage?.({ data: JSON.stringify(message) }); }
    }
    vi.stubGlobal('WebSocket', FakeSocket);
    vi.spyOn(api, 'balls').mockReturnValue(new Promise(() => {})); // history still loading
    vi.spyOn(api, 'chatHistory').mockResolvedValue([]);
    const store = createStore();
    store.dispatch(liveActions.watch('demo'));
    socket.push({ type: 'hello', lastSeq: 3, resetSeq: 0, match });
    for (const n of [1, 2, 3]) socket.push({ type: 'ball', seq: n, ball: ball(n) });
    expect(store.getState().live.lastSeq).toBe(3);

    socket.onclose?.();
    await waitFor(() => expect(urls).toHaveLength(2), { timeout: 3000 });
    expect(urls[1]).toContain('since=3');
    store.dispatch(liveActions.unwatch());
    vi.unstubAllGlobals();
  });
});
