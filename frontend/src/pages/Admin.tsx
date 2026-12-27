import { Pause, Play, RotateCcw, StepForward } from 'lucide-react';
import type { Match } from '../api/types';
import { useFetch, useRequest } from '../hooks/useRequest';
import { useEffect } from 'react';
import { ErrorBox, Loading, Success } from '../components/States';

export default function Admin() {
  const matches = useFetch<Match[]>('matches', 'matches');
  const health = useFetch<{ status: string }>('health', 'health');
  const action = useRequest<Match>('simulate', 'simulate');
  const { run: reload } = matches;
  useEffect(() => { if (action.data) reload(); }, [action.data, reload]);

  const send = (id: string, name: 'START' | 'STOP' | 'STEP' | 'RESET') => {
    if (name === 'RESET' && !window.confirm('Delete all deliveries and predictions for this match?')) return;
    action.run(id, name);
  };

  return (
    <div className="space-y-4">
      <h1 className="font-score text-3xl font-bold">Admin dashboard</h1>
      {health.data && <p className="text-muted">Server {health.data.status}</p>}
      {action.error && <ErrorBox message={action.error} />}
      {action.data && !action.loading && <Success message={`Updated ${action.data.title}.`} />}
      {matches.loading && !matches.data && <Loading />}
      {matches.error && <ErrorBox message={matches.error} onRetry={() => reload()} />}
      {matches.data?.map((m) => (
        <section key={m.id} className="card space-y-3">
          <p><strong>{m.title}</strong> <span className="text-muted">· {m.status} · simulator {m.simulating ? 'running' : 'stopped'}</span></p>
          <div className="flex flex-wrap gap-2">
            <button className="btn" disabled={action.loading} onClick={() => send(m.id, 'START')}><Play size={16} aria-hidden />Start</button>
            <button className="btn-ghost" disabled={action.loading} onClick={() => send(m.id, 'STOP')}><Pause size={16} aria-hidden />Stop</button>
            <button className="btn-ghost" disabled={action.loading} onClick={() => send(m.id, 'STEP')}><StepForward size={16} aria-hidden />One ball</button>
            <button className="btn-ghost" disabled={action.loading} onClick={() => send(m.id, 'RESET')}><RotateCcw size={16} aria-hidden />Reset</button>
          </div>
        </section>
      ))}
    </div>
  );
}
