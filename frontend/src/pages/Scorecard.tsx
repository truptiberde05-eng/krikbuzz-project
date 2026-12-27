import { useEffect } from 'react';
import type { Summary } from '../api/types';
import { useRequest } from '../hooks/useRequest';
import { useMatch } from './MatchCentre';

export default function Scorecard() {
  const { match } = useMatch();
  const { data: summaries, run } = useRequest<Summary[]>(`summary:${match.id}`, 'summary');

  // Highlights are written in the background, so look again shortly after an innings changes.
  useEffect(() => {
    run(match.id);
    const later = setTimeout(() => run(match.id), 9000);
    return () => clearTimeout(later);
  }, [run, match.id, match.currentInnings, match.status, match.resetSeq]);

  return (
    <div className="space-y-4">
      {match.innings.map((i) => (
        <section key={i.number} className="card overflow-x-auto">
          <h2 className="mb-2 font-semibold">{i.battingTeam} {i.runs}/{i.wickets} <span className="text-muted">({i.overs} ov, extras {i.extras})</span></h2>
          <table className="w-full text-sm">
            <thead className="text-left text-muted"><tr><th>Batter</th><th>R</th><th>B</th><th>4s</th><th>6s</th></tr></thead>
            <tbody>
              {i.batters.map((b) => (
                <tr key={b.name} className="border-t border-line">
                  <td className="py-1.5">{b.name} {!b.out && <span className="text-pitch">*</span>}</td>
                  <td className="font-bold">{b.runs}</td><td>{b.balls}</td><td>{b.fours}</td><td>{b.sixes}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {i.bowlers.length > 0 && (
            <table className="mt-4 w-full text-sm">
              <thead className="text-left text-muted"><tr><th>Bowler</th><th>O</th><th>R</th><th>W</th></tr></thead>
              <tbody>
                {i.bowlers.map((b) => (
                  <tr key={b.name} className="border-t border-line">
                    <td className="py-1.5">{b.name}</td><td>{b.overs}</td><td>{b.runs}</td><td className="font-bold">{b.wickets}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      ))}
      {summaries?.map((s, n) => (
        <section key={n} className="card">
          <h2 className="mb-2 font-semibold">{s.battingTeam}: innings highlights</h2>
          <ul className="list-disc space-y-1 pl-5 text-sm">{s.highlights.map((h) => <li key={h}>{h}</li>)}</ul>
        </section>
      ))}
    </div>
  );
}
