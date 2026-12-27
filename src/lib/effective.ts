// Effective reps: how much of a growth stimulus a set is, on a scale where a hard set is 5
// (docs/TRAINING-MODES.md, "Effective reps per set", has the studies behind each number). A set to failure
// is worth the same with a heavy or a light weight; stopping short takes off a little per rep in reserve.
// The constants are tuning knobs, kept here.
import { addDays } from './calc';
import type { MuscleId, Muscles, WorkoutSet } from './model';

/** What a set to failure is worth, whatever its weight; sets of fewer reps count the reps they have. */
export const HARD_SET = 5;
/** Share of a set lost per rep left in reserve. */
export const PER_RIR = 0.06;
/** What each rep after failure (forced, rest-pause, drop) counts. */
export const AFTER_FAILURE = 0.5;
/** The highest RIR that can be logged: the "5+" chip. */
export const MAX_RIR = 5;
/** What "5+" is taken as: somewhere from 5 to about 10 (≈ half a hard set). */
export const EASY_RIR = 8;
/** How much a secondary muscle gets of an exercise's effective reps. */
export const SECONDARY = 0.5;
/** Effort is estimated against the best lift of this many days up to the set's own. */
export const BEST_DAYS = 42;

/**
 * Effective reps of one set, to one decimal: `reps` done with `rir` reps left in reserve (0 = failure),
 * plus the reps after failure.
 */
export function effectiveReps(reps: number, rir: number, afterFailure = 0): number {
  if (!(reps > 0)) return 0;
  const hard = Math.min(reps, HARD_SET) * Math.max(0, 1 - PER_RIR * Math.max(0, rir));
  const extra = AFTER_FAILURE * Math.max(0, Math.round(afterFailure || 0));
  return Math.round((hard + extra) * 10) / 10;
}

/**
 * Reps in reserve estimated from the exercise's best e1RM at the time (no effort logged): the reps this
 * weight would allow to failure by the inverse of the 1RM formula, minus the reps done. Not rounded.
 */
export function estimateRir(weight: number, reps: number, e1rm: number, formula: 'epley' | 'brzycki' = 'epley'): number {
  if (!(weight > 0) || !(reps > 0) || !(e1rm > 0)) return 2;
  if (weight >= e1rm) return 0;
  const rm = formula === 'brzycki' ? 37 - (36 * weight) / e1rm : 30 * (e1rm / weight - 1);
  return Math.max(0, rm - reps);
}

/**
 * The best e1RM of the BEST_DAYS up to and including `date`: how strong the lifter was then. The best of
 * all time would make every set from before they got stronger (or after a layoff) look easy.
 */
export function bestAround(history: readonly { date: string; e1rm: number }[], date: string): number {
  const from = addDays(date, -BEST_DAYS);
  let best = 0;
  for (const h of history) if (h.date > from && h.date <= date) best = Math.max(best, h.e1rm);
  return best;
}

/**
 * Effective reps of a logged set, whatever mode is on now: the effort stored with the set (RIR, reps
 * after failure, warm-up) when there is one, else estimated from `e1rm` (`bestAround` its date; `est`).
 * Sets without reps, and body-weight sets without an RIR, count 0.
 */
export function setEffective(s: WorkoutSet, e1rm: number, formula: 'epley' | 'brzycki' = 'epley'): { n: number; est: boolean } {
  if (s.warmup || !(s.reps! > 0)) return { n: 0, est: false };
  if (s.rir != null) return { n: effectiveReps(s.reps!, s.rir >= MAX_RIR ? EASY_RIR : s.rir, s.after), est: false };
  if (!(s.weight! > 0)) return { n: 0, est: false };
  return { n: effectiveReps(s.reps!, estimateRir(s.weight!, s.reps!, e1rm, formula), s.after), est: true };
}

export interface MuscleTotal {
  /** Effective reps from exercises with this muscle as primary. */
  direct: number;
  /** Secondary share from other exercises (SECONDARY × their effective reps). */
  indirect: number;
}

/** Effective reps per muscle of a session, from (muscles, effective reps) per set. */
export function muscleTotals(sets: Iterable<{ muscles?: Muscles; effective: number }>): Map<MuscleId, MuscleTotal> {
  const out = new Map<MuscleId, MuscleTotal>();
  const get = (m: MuscleId) => out.get(m) ?? out.set(m, { direct: 0, indirect: 0 }).get(m)!;
  for (const s of sets) {
    if (!s.muscles || !(s.effective > 0)) continue;
    for (const m of s.muscles.primary) get(m).direct += s.effective;
    for (const m of s.muscles.secondary) if (!s.muscles.primary.includes(m)) get(m).indirect += s.effective * SECONDARY;
  }
  return out;
}

/** A session is a muscle's main session when its direct work reaches half the goal; less is extra work. */
export const isMainSession = (direct: number, goalMin: number): boolean => direct >= goalMin / 2;
