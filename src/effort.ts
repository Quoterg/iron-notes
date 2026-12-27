// Effective reps of logged sets for the screens that sum them (day log muscles, Muscles screen): a lazy
// module. Sets logged without effort are estimated from their exercise's best e1RM of the weeks before
// them (`bestAround`), as on the logging screen, so every screen shows the same numbers.
import { loadOf, realLoad, usesBodyWeight } from './lib/load';
import { oneRM } from './lib/calc';
import { bestAround, setEffective } from './lib/effective';
import type { WorkoutSet } from './lib/model';
import { bodyWeights, exById, loadedSetsOf, settings } from './state';

export async function effectiveOf(sets: readonly WorkoutSet[]): Promise<(s: WorkoutSet) => { n: number; est: boolean }> {
  const formula = settings.value.formula;
  // Only exercises with sets that need an estimate read their history (once; cached until it changes).
  const need = new Set(sets.filter((s) => s.rir == null && !s.warmup && (s.weight! > 0 || usesBodyWeight(loadOf(exById.value.get(s.exerciseId)))) && s.reps! > 0).map((s) => s.exerciseId));
  const history = new Map<string, { date: string; e1rm: number }[]>();
  await Promise.all(
    [...need].map(async (id) => {
      history.set(id, (await loadedSetsOf(id)).filter((s) => !s.planned && !s.warmup).map((s) => ({ date: s.date, e1rm: oneRM(s.weight ?? 0, s.reps ?? 0, formula) })));
    }),
  );
  // The set itself at its real load too (body weight ±), so it compares with that best.
  const at = sets.some((s) => usesBodyWeight(loadOf(exById.value.get(s.exerciseId)))) ? await bodyWeights() : () => undefined;
  const best = new Map<string, number>(); // per exercise and day
  const bestOf = (id: string, date: string) => {
    const key = id + date;
    let b = best.get(key);
    if (b === undefined) best.set(key, (b = bestAround(history.get(id) ?? [], date)));
    return b;
  };
  return (s) => {
    const t = loadOf(exById.value.get(s.exerciseId));
    const real = usesBodyWeight(t) ? { ...s, weight: realLoad(s.weight, t, at(s.date)) } : s;
    return setEffective(real, bestOf(s.exerciseId, s.date), formula);
  };
}
