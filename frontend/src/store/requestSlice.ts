import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import type { Api } from '../api/client';

/** Loading / data / error state for any API call, stored under a key such as "matches". */
export interface Request { loading: boolean; data?: unknown; error?: string }
export interface RunPayload { key: string; call: keyof Api; args?: unknown[] }

const requestSlice = createSlice({
  name: 'request',
  initialState: {} as Record<string, Request>,
  reducers: {
    run(s, a: PayloadAction<RunPayload>) { s[a.payload.key] = { ...s[a.payload.key], loading: true, error: undefined }; },
    succeeded(s, a: PayloadAction<{ key: string; data: unknown }>) {
      s[a.payload.key] = { loading: false, data: a.payload.data };
    },
    failed(s, a: PayloadAction<{ key: string; error: string }>) {
      s[a.payload.key] = { ...s[a.payload.key], loading: false, error: a.payload.error };
    },
    cleared() { return {}; },
  },
});

export const requestActions = requestSlice.actions;
export default requestSlice.reducer;
