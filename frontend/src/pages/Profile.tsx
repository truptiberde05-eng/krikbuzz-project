import type { Prediction } from '../api/types';
import { useFetch } from '../hooks/useRequest';
import { useAppSelector } from '../store';
import { Empty, ErrorBox, Loading } from '../components/States';

export default function Profile() {
  const user = useAppSelector((s) => s.auth.user)!;
  const { data, loading, error, run } = useFetch<Prediction[]>('myPredictions', 'myPredictions');
  return (
    <div className="space-y-4">
      <section className="card">
        <h1 className="font-score text-3xl font-bold">{user.username}</h1>
        <p className="text-muted">{user.email} · {user.role}</p>
        {data && <p className="mt-2 text-pitch">{data.reduce((sum, p) => sum + p.points, 0)} points from {data.length} recent predictions</p>}
      </section>
      <h2 className="font-semibold">My predictions</h2>
      {loading && !data && <Loading />}
      {error && <ErrorBox message={error} onRetry={() => run()} />}
      {data?.length === 0 && <Empty message="You have not predicted an over yet." />}
      {data?.map((p) => (
        <div key={p.id} className="card flex justify-between !p-3">
          <span>{p.matchId} · innings {p.innings}, over {p.overNumber}: {p.bucket} runs</span>
          <span className="font-semibold">{!p.settled ? 'Pending' : p.actualRuns == null ? 'Void' : `${p.points} pts`}</span>
        </div>
      ))}
    </div>
  );
}
