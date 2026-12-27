import { useCallback, useEffect } from 'react';
import type { Api } from '../api/client';
import { useAppDispatch, useAppSelector } from '../store';
import { requestActions } from '../store/requestSlice';

/** Reads the state of an API call and gives a function to (re)run it. */
export function useRequest<T>(key: string, apiCall: keyof Api) {
  const dispatch = useAppDispatch();
  const state = useAppSelector((s) => s.request[key]);
  const run = useCallback(
    (...args: unknown[]) => dispatch(requestActions.run({ key, call: apiCall, args })),
    [dispatch, key, apiCall]);
  return { data: state?.data as T | undefined, loading: !!state?.loading, error: state?.error, run };
}

/** Runs the call when the component appears. */
export function useFetch<T>(key: string, apiCall: keyof Api, arg?: string) {
  const request = useRequest<T>(key, apiCall);
  const { run } = request;
  useEffect(() => { run(...(arg === undefined ? [] : [arg])); }, [run, arg]);
  return request;
}
