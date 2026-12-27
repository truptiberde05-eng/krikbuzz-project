import axios from 'axios';
import type { Answer, AuthResponse, Ball, ChatMessage, LeaderboardRow, Match, Prediction, Summary, User, Bucket } from './types';

export const http = axios.create({ baseURL: '/api', timeout: 15000 });

export const tokenStore = {
  get(): string | null {
    try { return localStorage.getItem('kb_token'); } catch { return null; }
  },
  set(token: string | null) {
    try {
      if (token) localStorage.setItem('kb_token', token);
      else localStorage.removeItem('kb_token');
    } catch { /* storage may be blocked */ }
  },
};

http.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

/** A readable message from any failed request. */
export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    return error.response?.data?.message ?? 'Cannot reach the server. Is the backend running?';
  }
  return 'Something went wrong';
}

const data = <T>(p: Promise<{ data: T }>) => p.then((r) => r.data);

export const api = {
  signup: (body: { name: string; email: string; password: string }) =>
    data(http.post<AuthResponse>('/auth/signup', body)),
  login: (body: { email: string; password: string }) => data(http.post<AuthResponse>('/auth/login', body)),
  me: () => data(http.get<User>('/me')),
  myPredictions: () => data(http.get<Prediction[]>('/me/predictions')),
  health: () => data(http.get<{ status: string }>('/health')),
  matches: () => data(http.get<Match[]>('/matches')),
  balls: (id: string, since = 0) => data(http.get<{ balls: Ball[] }>(`/matches/${id}/balls?since=${since}`)),
  predict: (id: string, body: { innings: number; over: number; bucket: Bucket }) =>
    data(http.post<Prediction>(`/matches/${id}/predictions`, body)),
  leaderboard: (id: string) => data(http.get<LeaderboardRow[]>(`/matches/${id}/leaderboard`)),
  summary: (id: string) => data(http.get<Summary[]>(`/matches/${id}/summary`)),
  chatHistory: (id: string) => data(http.get<ChatMessage[]>(`/matches/${id}/chat`)),
  sendChat: (id: string, message: string) => data(http.post<ChatMessage>(`/matches/${id}/chat`, { message })),
  hideChat: (id: string, messageId: number) => data(http.delete<void>(`/matches/${id}/chat/${messageId}`)),
  ask: (id: string, question: string) => data(http.post<Answer>(`/matches/${id}/ask`, { question })),
  simulate: (id: string, action: 'START' | 'STOP' | 'STEP' | 'RESET') =>
    data(http.post<Match>(`/matches/${id}/simulate`, { action })),
};
export type Api = typeof api;
