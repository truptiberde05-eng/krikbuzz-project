import { useEffect, useMemo } from 'react';
import { NavLink, Outlet, useOutletContext, useParams } from 'react-router-dom';
import { Wifi, WifiOff } from 'lucide-react';
import type { Ball, Match } from '../api/types';
import { useAppDispatch, useAppSelector } from '../store';
import { liveActions } from '../store/liveSlice';
import Scoreboard from '../components/Scoreboard';
import { Loading } from '../components/States';

export interface MatchContext { match: Match; balls: Ball[] }
export const useMatch = () => useOutletContext<MatchContext>();

const tabs = [['', 'Scorecard'], ['commentary', 'Commentary'], ['predictions', 'Predict'],
  ['leaderboard', 'Leaderboard'], ['chat', 'Fan chat'], ['ask', 'Ask the Match']];

export default function MatchCentre() {
  const { id = 'demo' } = useParams();
  const dispatch = useAppDispatch();
  const { match, balls, status, replayed, matchId } = useAppSelector((s) => s.live);

  useEffect(() => {
    dispatch(liveActions.watch(id));
    return () => { dispatch(liveActions.unwatch()); };
  }, [dispatch, id]);

  const ordered = useMemo(() => Object.values(balls).sort((a, b) => a.seq - b.seq), [balls]);

  if (!match || matchId !== id) {
    return <Loading label={status === 'offline' ? 'Cannot connect. Retrying…' : 'Connecting to the match…'} />;
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="font-score text-2xl font-bold">{match.teamA} v {match.teamB}</h1>
        <div className="flex items-center gap-3 text-sm" aria-live="polite">
          {replayed > 0 && <span className="text-amber-300">Replayed {replayed} missed {replayed === 1 ? 'ball' : 'balls'}</span>}
          <span className={`flex items-center gap-1 ${status === 'live' ? 'text-pitch' : 'text-red-300'}`}>
            {status === 'live' ? <Wifi size={16} aria-hidden /> : <WifiOff size={16} aria-hidden />}
            {status === 'live' ? 'Live' : status === 'connecting' ? 'Connecting' : 'Offline'}
          </span>
          <button className="btn-ghost !py-1" disabled={status !== 'live'} onClick={() => dispatch(liveActions.simulateDrop())}
            title="Disconnect for 8 seconds to see missed balls being replayed">
            Test reconnect
          </button>
        </div>
      </div>
      <Scoreboard match={match} balls={ordered} />
      <nav className="flex gap-1 overflow-x-auto border-b border-line" aria-label="Match sections">
        {tabs.map(([path, label]) => (
          <NavLink key={label} to={path} end className={({ isActive }) =>
            `whitespace-nowrap border-b-2 px-3 py-2 ${isActive ? 'border-pitch text-pitch' : 'border-transparent text-muted'}`}>
            {label}
          </NavLink>
        ))}
      </nav>
      <Outlet context={{ match, balls: ordered } satisfies MatchContext} />
    </div>
  );
}
