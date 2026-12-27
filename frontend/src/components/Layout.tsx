import { Link, NavLink, Outlet } from 'react-router-dom';
import { LogOut, Radio, Shield, User as UserIcon } from 'lucide-react';
import { useAppDispatch, useAppSelector } from '../store';
import { authActions } from '../store/authSlice';

export default function Layout() {
  const user = useAppSelector((s) => s.auth.user);
  const dispatch = useAppDispatch();
  const link = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-1 rounded-lg px-3 py-1.5 ${isActive ? 'bg-line text-pitch' : 'text-muted hover:text-white'}`;

  return (
    <>
      <header className="sticky top-0 z-10 border-b border-line bg-ink/90 backdrop-blur">
        <nav className="mx-auto flex max-w-5xl flex-wrap items-center gap-2 px-4 py-3" aria-label="Main">
          <Link to="/" className="mr-auto flex items-center gap-2 font-score text-2xl font-bold">
            <Radio className="text-pitch" aria-hidden /> KRIKBUZZ <span className="text-pitch">LIVE</span>
          </Link>
          <NavLink to="/matches" className={link}>Matches</NavLink>
          {user ? (
            <>
              {user.role === 'ADMIN' && <NavLink to="/admin" className={link}><Shield size={16} aria-hidden />Admin</NavLink>}
              <NavLink to="/profile" className={link}><UserIcon size={16} aria-hidden />{user.username}</NavLink>
              <button className="btn-ghost !py-1.5" onClick={() => dispatch(authActions.loggedOut())} aria-label="Log out">
                <LogOut size={16} aria-hidden />
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={link}>Log in</NavLink>
              <Link to="/signup" className="btn !py-1.5">Sign up</Link>
            </>
          )}
        </nav>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-6"><Outlet /></main>
    </>
  );
}
