import { configureStore } from '@reduxjs/toolkit';
import createSagaMiddleware from 'redux-saga';
import { useDispatch, useSelector } from 'react-redux';
import auth from './authSlice';
import request from './requestSlice';
import live from './liveSlice';
import rootSaga from './sagas';

export function createStore() {
  const saga = createSagaMiddleware();
  const store = configureStore({
    reducer: { auth, request, live },
    middleware: (defaults) => defaults({ thunk: false }).concat(saga),
  });
  saga.run(rootSaga);
  return store;
}

export type AppStore = ReturnType<typeof createStore>;
export const useAppDispatch = useDispatch.withTypes<AppStore['dispatch']>();
export const useAppSelector = useSelector.withTypes<ReturnType<AppStore['getState']>>();
