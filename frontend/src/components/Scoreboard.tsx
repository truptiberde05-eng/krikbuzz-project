import type { Ball, Match } from '../api/types';
import { ballSymbol, ballStyle } from '../utils/ball';

export default function Scoreboard({ match, balls }: { match: Match; balls: Ball[] }) {
  const now = match.innings[match.currentInnings - 1];
  const latest = balls[balls.length - 1];
  const thisOver = latest ? balls.filter((b) => b.innings === latest.innings && b.overNumber === latest.overNumber) : [];

  return (
    <section className="card" aria-label="Scoreboard">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-sm text-muted">{now.battingTeam} · innings {now.number}</p>
          <p className="font-score text-6xl font-bold" data-testid="score">
            {now.runs}/{now.wickets} <span className="text-2xl text-muted">({now.overs} ov)</span>
          </p>
        </div>
        <dl className="flex gap-6 text-sm">
          <div><dt className="text-muted">Run rate</dt><dd className="font-score text-2xl">{now.runRate.toFixed(2)}</dd></div>
          {now.target && <div><dt className="text-muted">Target</dt><dd className="font-score text-2xl">{now.target}</dd></div>}
          {now.requiredRunRate != null && (
            <div><dt className="text-muted">Required</dt><dd className="font-score text-2xl">{now.requiredRunRate.toFixed(2)}</dd></div>
          )}
        </dl>
      </div>
      {match.result && <p className="mt-3 font-semibold text-pitch">{match.result}</p>}
      {match.freeHit && <p className="mt-3 inline-block rounded bg-amber-400 px-2 py-0.5 text-sm font-bold text-ink">FREE HIT</p>}

      <div className="mt-4 grid gap-3 border-t border-line pt-4 sm:grid-cols-2">
        <ul className="space-y-1">
          <li>🏏 <strong>{match.striker.name}</strong>* {match.striker.runs} <span className="text-muted">({match.striker.balls})</span></li>
          <li className="pl-6">{match.nonStriker.name} {match.nonStriker.runs} <span className="text-muted">({match.nonStriker.balls})</span></li>
        </ul>
        {match.bowler && (
          <p className="sm:text-right">
            <span className="text-muted">Bowling</span> <strong>{match.bowler.name}</strong>{' '}
            {match.bowler.wickets}-{match.bowler.runs} ({match.bowler.overs})
          </p>
        )}
      </div>
      {thisOver.length > 0 && (
        <div className="mt-4 flex flex-wrap items-center gap-2" aria-label="This over">
          <span className="text-sm text-muted">Over {latest.overNumber}</span>
          {thisOver.map((b) => (
            <span key={b.seq} className={`animate-in grid h-8 min-w-8 place-items-center rounded-full px-1 text-xs font-bold ${ballStyle(b)}`}>
              {ballSymbol(b)}
            </span>
          ))}
        </div>
      )}
    </section>
  );
}
