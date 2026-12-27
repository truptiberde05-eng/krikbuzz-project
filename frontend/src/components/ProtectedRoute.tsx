import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAppSelector } from '../store';
import { Empty, Loading } from './States';

/** This only hides pages. The backend is what really enforces permissions. */
export default function ProtectedRoute({ children, role }: { children: ReactNode; role?: 'ADMIN' }) {
  const { user, checking } = useAppSelector((s) => s.auth);
  const location = useLocation();
  if (checking) return <Loading label="Checking your session…" />;
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  if (role && user.role !== role) return <Empty message="This page is for administrators." />;
  return <>{children}</>;
}
