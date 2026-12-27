import { useMatch } from './MatchCentre';
import { ballStyle, ballSymbol } from '../utils/ball';
import { Empty } from '../components/States';

export default function Commentary() {
  const { balls } = useMatch();
  if (!balls.length) return <Empty message="No deliveries yet. Commentary appears as soon as play starts." />;
  return (
    <ol className="space-y-2" aria-label="Ball-by-ball commentary">
      {[...balls].reverse().map((b) => (
        <li key={b.seq} className="animate-in card flex gap-3 !p-3">
          <span className={`grid h-9 min-w-9 place-items-center rounded-full px-1 text-xs font-bold ${ballStyle(b)}`}>{ballSymbol(b)}</span>
          <div>
            <p className="text-xs text-muted">
              Innings {b.innings} · {b.label}{b.freeHit && ' · free hit'}{b.commentarySource === 'GROQ' && ' · AI'}
            </p>
            <p>{b.commentary ?? <span className="text-muted">{b.bowler} to {b.striker} — writing commentary…</span>}</p>
          </div>
        </li>
      ))}
    </ol>
  );
}
