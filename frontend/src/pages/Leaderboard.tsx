import { useEffect } from 'react';
import type { LeaderboardRow } from '../api/types';
import { useRequest } from '../hooks/useRequest';
import { useMatch } from './MatchCentre';
import { Empty, ErrorBox, Loading } from '../components/States';

export default function Leaderboard() {
  const { match, balls } = useMatch();
  const { data, loading, error, run } = useRequest<LeaderboardRow[]>(`leaderboard:${match.id}`, 'leaderboard');
  const latest = balls[balls.length - 1];
  const overKey = latest ? `${latest.innings}.${latest.overNumber}` : 'none';

  // Points only change when an over finishes, so refresh when the over changes.
  useEffect(() => { run(match.id); }, [run, match.id, overKey, match.resetSeq, match.status]);

  if (loading && !data) return <Loading />;
  if (error) return <ErrorBox message={error} onRetry={() => run(match.id)} />;
  if (!data?.length) return <Empty message="No predictions yet. Be the first on the board." />;

  return (
    <div className="card overflow-x-auto">
      <table className="w-full">
        <thead className="text-left text-sm text-muted"><tr><th>#</th><th>Fan</th><th>Picks</th><th>Correct</th><th>Accuracy</th><th className="text-right">Points</th></tr></thead>
        <tbody>
          {data.map((r) => (
            <tr key={r.userId} className="border-t border-line">
              <td className="py-2">{r.rank}</td><td>{r.username}</td><td>{r.predictions}</td><td>{r.exactHits}</td><td>{r.accuracy}%</td>
              <td className="text-right font-score text-xl font-bold text-pitch">{r.points}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
