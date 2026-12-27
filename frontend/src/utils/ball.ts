import type { Ball } from '../api/types';

/** Short text for a delivery: W, 4, 1wd, 2lb and so on. */
export function ballSymbol(b: Ball): string {
  if (b.wicketType !== 'NONE') return 'W';
  const suffix: Record<string, string> = { WIDE: 'wd', NO_BALL: 'nb', BYE: 'b', LEG_BYE: 'lb' };
  if (b.extraType !== 'NONE') return `${b.runsBat + b.extraRuns}${suffix[b.extraType]}`;
  return b.runsBat === 0 ? '•' : String(b.runsBat);
}

export function ballStyle(b: Ball): string {
  if (b.wicketType !== 'NONE') return 'bg-red-500 text-white';
  if (b.runsBat === 4) return 'bg-sky-400 text-ink';
  if (b.runsBat === 6) return 'bg-pitch text-ink';
  if (b.extraType !== 'NONE') return 'bg-amber-400 text-ink';
  return 'bg-line';
}
