import { buffers, eventChannel, type EventChannel } from 'redux-saga';
import { all, call, delay, fork, put, race, select, take, takeEvery, takeLatest } from 'redux-saga/effects';
import type { PayloadAction } from '@reduxjs/toolkit';
import { api, errorMessage, tokenStore } from '../api/client';
import type { AuthResponse, Ball, ChatMessage, SocketMessage, User } from '../api/types';
import { authActions } from './authSlice';
import { requestActions, type RunPayload } from './requestSlice';
import { cacheMatch, liveActions, type LiveState } from './liveSlice';

function* authenticate(request: () => Promise<AuthResponse>) {
  try {
    const result: AuthResponse = yield call(request);
    tokenStore.set(result.token);
    yield put(authActions.authSucceeded(result));
  } catch (e) {
    yield put(authActions.authFailed(errorMessage(e)));
  }
}

function* restoreSession() {
  if (!tokenStore.get()) return;
  try {
    const user: User = yield call(api.me);
    yield put(authActions.sessionRestored(user));
  } catch {
    tokenStore.set(null);
    yield put(authActions.sessionRestored(null));
  }
}

function* logout() {
  tokenStore.set(null);
  yield put(requestActions.cleared());
}

function* runRequest({ payload }: PayloadAction<RunPayload>) {
  try {
    const fn = api[payload.call] as (...args: unknown[]) => Promise<unknown>;
    const data: unknown = yield call(fn, ...(payload.args ?? []));
    yield put(requestActions.succeeded({ key: payload.key, data }));
  } catch (e) {
    yield put(requestActions.failed({ key: payload.key, error: errorMessage(e) }));
  }
}

type SocketEvent = SocketMessage | { type: 'open' } | { type: 'closed' };

/** Turns WebSocket callbacks into events a saga can wait for. */
function socketChannel(matchId: string, since: number): EventChannel<SocketEvent> {
  return eventChannel((emit) => {
    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const socket = new WebSocket(
      `${protocol}://${window.location.host}/ws?matchId=${encodeURIComponent(matchId)}&since=${since}`);
    socket.onopen = () => emit({ type: 'open' });
    socket.onmessage = (event) => emit(JSON.parse(event.data) as SocketMessage);
    // A normal message, not redux-saga's END: END would stop the whole reconnect loop.
    socket.onclose = () => emit({ type: 'closed' });
    return () => {
      socket.onclose = null;
      socket.close();
    };
    // Keep every message: without a buffer, anything arriving while the saga is busy is lost.
  }, buffers.expanding<SocketEvent>(100));
}

function* loadHistory(matchId: string) {
  try {
    const [history, chat]: [{ balls: Ball[] }, ChatMessage[]] = yield all(
      [call(api.balls, matchId, 0), call(api.chatHistory, matchId)]);
    yield put(liveActions.historyLoaded({ balls: history.balls, chat }));
  } catch {
    // The socket still delivers balls; history is retried on the next reconnect.
  }
}

/** Reconnects forever, always asking for deliveries after the last one received. */
function* connectLoop(matchId: string) {
  let wait = 1000;
  while (true) {
    yield put(liveActions.connecting());
    const state: LiveState = yield select((s: { live: LiveState }) => s.live);
    const channel: EventChannel<SocketEvent> = yield call(socketChannel, matchId, state.lastSeq);
    let pause = wait;
    try {
      while (true) {
        const { message, drop } = yield race({ message: take(channel), drop: take(liveActions.simulateDrop.type) });
        if (drop) { pause = 8000; break; }
        if (message.type === 'closed') break;
        if (message.type === 'open') wait = 1000;
        else {
          yield put(liveActions.received(message));
          if (message.type === 'hello' || message.type === 'score' || message.type === 'reset') cacheMatch(message.match);
          // fork: keep reading the socket while history loads.
          if (message.type === 'hello') yield fork(loadHistory, matchId);
        }
      }
    } finally {
      channel.close();
    }
    yield put(liveActions.disconnected());
    yield delay(pause);
    wait = Math.min(wait * 2, 10000);
  }
}

function* watchMatch({ payload }: PayloadAction<string>) {
  yield race({ run: call(connectLoop, payload), stop: take(liveActions.unwatch.type) });
}

export default function* rootSaga() {
  yield takeLatest(authActions.loginRequested.type, function* (a: ReturnType<typeof authActions.loginRequested>) {
    yield* authenticate(() => api.login(a.payload));
  });
  yield takeLatest(authActions.signupRequested.type, function* (a: ReturnType<typeof authActions.signupRequested>) {
    yield* authenticate(() => api.signup(a.payload));
  });
  yield takeLatest(authActions.loggedOut.type, logout);
  yield takeEvery(requestActions.run.type, runRequest);
  yield takeLatest(liveActions.watch.type, watchMatch);
  yield call(restoreSession);
}
