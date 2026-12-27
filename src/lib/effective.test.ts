import { describe, expect, it } from 'vitest';
import { bestAround, effectiveReps, estimateRir, isMainSession, muscleTotals, setEffective } from './effective';
import type { WorkoutSet } from './model';
import { oneRM } from './calc';

describe('effective reps per set (the table in docs/TRAINING-MODES.md)', () => {
  it.each([
    [5, 0, 0, 5], // to failure: 5, heavy…
    [8, 0, 0, 5],
    [12, 0, 0, 5],
    [30, 0, 0, 5], // …or light
    [3, 0, 0, 3], // very heavy: only the reps there are
    [1, 0, 0, 1],
    [8, 1, 0, 4.7],
    [8, 2, 0, 4.4],
    [10, 4, 0, 3.8],
    [3, 2, 0, 2.6],
    [10, 10, 0, 2],
    [10, 20, 0, 0], // warm-up effort
    [8, 0, 5, 7.5], // + 3 rest-pause + 2 forced
  ])('%i reps, %i RIR, +%i after failure → %d', (reps, rir, extra, want) => {
    expect(effectiveReps(reps, rir, extra)).toBe(want);
  });

  it('counts nothing without reps', () => {
    expect(effectiveReps(0, 0)).toBe(0);
    expect(effectiveReps(NaN, 0, 3)).toBe(0);
  });

  it('has no cliffs: one rep more in reserve never costs more than a third of a rep', () => {
    for (let reps = 1; reps <= 30; reps++)
      for (let rir = 0; rir < 25; rir++) {
        const drop = effectiveReps(reps, rir) - effectiveReps(reps, rir + 1);
        expect(drop).toBeGreaterThanOrEqual(0);
        expect(drop).toBeLessThan(0.41); // 0.3 and the rounding
      }
  });
});

describe('estimated RIR (Standard mode)', () => {
  it('inverts the 1RM formula', () => {
    const e = oneRM(100, 10); // 10RM at 100
    expect(estimateRir(100, 10, e)).toBeCloseTo(0);
    expect(estimateRir(100, 7, e)).toBeCloseTo(3);
    const b = oneRM(100, 10, 'brzycki');
    expect(estimateRir(100, 8, b, 'brzycki')).toBeCloseTo(2);
  });
  it('a new best counts as failure; no history assumes 2', () => {
    expect(estimateRir(120, 5, 110)).toBe(0);
    expect(estimateRir(100, 5, 0)).toBe(2);
    expect(estimateRir(0, 5, 100)).toBe(2);
  });
});

describe('the best lift a set is estimated from', () => {
  it('is that of the six weeks before it, so getting stronger leaves old sets alone', () => {
    const h = [{ date: '2024-01-10', e1rm: 100 }, { date: '2024-02-20', e1rm: 110 }, { date: '2026-01-10', e1rm: 180 }];
    expect(bestAround(h, '2024-01-10')).toBe(100);
    expect(bestAround(h, '2024-02-20')).toBe(110);
    expect(bestAround(h, '2025-01-01')).toBe(0);
  });
});

describe('per muscle', () => {
  const bench = { primary: ['chest' as const], secondary: ['triceps' as const, 'frontDelts' as const] };
  const dips = { primary: ['triceps' as const], secondary: ['chest' as const, 'frontDelts' as const] };
  it('primary counts fully as direct, secondary half as indirect', () => {
    const t = muscleTotals([
      { muscles: bench, effective: 8 },
      { muscles: bench, effective: 6 },
      { muscles: dips, effective: 8 },
      { muscles: undefined, effective: 8 },
      { muscles: bench, effective: 0 },
    ]);
    expect(t.get('chest')).toEqual({ direct: 14, indirect: 4 });
    expect(t.get('triceps')).toEqual({ direct: 8, indirect: 7 });
    expect(t.get('frontDelts')).toEqual({ direct: 0, indirect: 11 });
    expect(t.has('lats')).toBe(false);
  });
  it('main session from half the goal; less is extra work', () => {
    expect(isMainSession(10, 20)).toBe(true);
    expect(isMainSession(8, 20)).toBe(false); // one set of dips on pull day
  });
});

describe('effective reps of a logged set', () => {
  const s = (x: Partial<WorkoutSet>): WorkoutSet => ({ id: 'a', date: '2026-10-28', exerciseId: 'e', order: 1, weight: 100, reps: 8, ...x });
  const best = oneRM(100, 10); // this weight is a 10RM
  it('uses the stored effort when there is one', () => {
    expect(setEffective(s({ rir: 0 }), best)).toEqual({ n: 5, est: false });
    expect(setEffective(s({ rir: 0, after: 3 }), best)).toEqual({ n: 6.5, est: false });
    expect(setEffective(s({ rir: 2 }), best)).toEqual({ n: 4.4, est: false });
    expect(setEffective(s({ rir: 5 }), best)).toEqual({ n: 2.6, est: false }); // "5+": about half
  });
  it('warm-ups and sets without reps count 0', () => {
    expect(setEffective(s({ warmup: true, rir: 0 }), best).n).toBe(0);
    expect(setEffective(s({ reps: undefined, time: 60 }), best).n).toBe(0);
  });
  it('estimates from e1RM without logged effort; body weight needs an RIR', () => {
    expect(setEffective(s({}), best)).toEqual({ n: 4.4, est: true }); // 8 with a 10RM ≈ 2 RIR
    expect(setEffective(s({ weight: 0 }), best).n).toBe(0);
    expect(setEffective(s({ weight: 0, rir: 1 }), best).n).toBe(4.7);
  });
});
