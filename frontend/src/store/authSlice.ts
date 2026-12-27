import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import { tokenStore } from '../api/client';
import type { AuthResponse, User } from '../api/types';

interface AuthState { user: User | null; checking: boolean; loading: boolean; error: string | null }

const initialState: AuthState = { user: null, checking: !!tokenStore.get(), loading: false, error: null };

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    loginRequested(s, _a: PayloadAction<{ email: string; password: string }>) { s.loading = true; s.error = null; },
    signupRequested(s, _a: PayloadAction<{ name: string; email: string; password: string }>) {
      s.loading = true; s.error = null;
    },
    authSucceeded(s, a: PayloadAction<AuthResponse>) { s.loading = false; s.user = a.payload.user; s.checking = false; },
    authFailed(s, a: PayloadAction<string>) { s.loading = false; s.error = a.payload; },
    sessionRestored(s, a: PayloadAction<User | null>) { s.user = a.payload; s.checking = false; },
    loggedOut(s) { s.user = null; s.error = null; },
    errorCleared(s) { s.error = null; },
  },
});

export const authActions = authSlice.actions;
export default authSlice.reducer;
