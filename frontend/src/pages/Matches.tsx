import { Link } from 'react-router-dom';
import type { Match } from '../api/types';
import { useFetch } from '../hooks/useRequest';
import { Empty, ErrorBox, Loading } from '../components/States';

export default function Matches() {
  const { data, loading, error, run } = useFetch<Match[]>('matches', 'matches');
  if (loading && !data) return <Loading label="Loading matches…" />;
  if (error) return <ErrorBox message={error} onRetry={() => run()} />;
  if (!data?.length) return <Empty message="No matches yet." />;

  return (
    <div className="space-y-4">
      <h1 className="font-score text-3xl font-bold">Matches</h1>
      {data.map((m) => (
        <Link key={m.id} to={`/matches/${m.id}`} className="card block transition hover:border-pitch">
          <div className="flex items-center justify-between text-sm text-muted">
            <span>{m.title}</span>
            <span className={`rounded-full px-2 py-0.5 font-semibold ${m.status === 'LIVE' ? 'bg-red-500 text-white' : 'bg-line'}`}>{m.status}</span>
          </div>
          {[m.teamA, m.teamB].map((team) => {
            const innings = m.innings.find((i) => i.battingTeam === team);
            return (
              <p key={team} className="mt-2 flex justify-between font-score text-2xl">
                <span>{team}</span>
                <span>{innings && m.lastSeq > m.resetSeq ? `${innings.runs}/${innings.wickets} (${innings.overs})` : '–'}</span>
              </p>
            );
          })}
          <p className="mt-2 text-sm text-muted">{m.result ?? m.venue}</p>
        </Link>
      ))}
    </div>
  );
}
