import { describe, expect, it } from 'vitest';
import { recordIds } from './calc';
import { DEFAULT_SETTINGS, type Exercise, type RoutineDay, type WorkoutSet } from './model';
import { defaultPlan, editPlan, isDone, nextPlanned, planSummary, plannedSets, workoutFromDay } from './routines';
import { progressedSets } from './targets';
import './strings-later'; // as every later screen does: plan summaries use its strings

const bench: Exercise = { id: 'b', name: 'Bench', categoryId: 'c', type: 'weight,reps' };
const pullup: Exercise = { id: 'p', name: 'Pull Up', categoryId: 'c', type: 'reps' };
const run: Exercise = { id: 'r', name: 'Run', categoryId: 'c', type: 'distance,time' };

describe('plans', () => {
  it('defaults to 3 × 8 (weighted), 3 × 10 (reps only), 1 set otherwise', () => {
    expect(defaultPlan(bench)).toEqual([{ reps: 8 }, { reps: 8 }, { reps: 8 }]);
    expect(defaultPlan(pullup)).toEqual([{ reps: 10 }, { reps: 10 }, { reps: 10 }]);
    expect(defaultPlan(run)).toEqual([{}]);
  });
  it('summarises plans', () => {
    expect(planSummary([{ reps: 8 }, { reps: 8 }, { reps: 8 }], bench, DEFAULT_SETTINGS)).toBe('3 × 8');
    expect(planSummary([{ reps: 5, weight: 100 }, { reps: 5, weight: 100 }], bench, DEFAULT_SETTINGS)).toBe('2 × 5 · 100 kg');
    expect(planSummary([{ reps: 8, weight: 80 }, { reps: 6, weight: 85 }], bench, DEFAULT_SETTINGS)).toBe('80 kg × 8, 85 kg × 6');
    expect(planSummary([{ distance: 5 }], run, DEFAULT_SETTINGS)).toBe('1 set · 5 km');
  });
});

describe('plannedSets', () => {
  const day: RoutineDay = { id: 'd', name: 'A', items: [{ exerciseId: 'b', sets: [{ reps: 8 }, { reps: 8, weight: 90 }] }, { exerciseId: 'p', sets: [{}] }] };
  it('fills open values from the last done set and marks every set planned', () => {
    let n = 0;
    const last = (id: string): WorkoutSet[] => (id === 'b' ? [{ id: 'x', date: '2026-01-01', exerciseId: 'b', order: 1, weight: 80, reps: 10 }] : []);
    const sets = plannedSets(day, '2026-01-08', last, () => ++n);
    expect(sets.map((s) => [s.exerciseId, s.weight, s.reps, s.order, s.planned])).toEqual([
      ['b', 80, 8, 1, true],
      ['b', 90, 8, 2, true],
      ['p', undefined, undefined, 3, true],
    ]);
    expect(sets.every((s) => s.date === '2026-01-08')).toBe(true);
  });
});

describe('planned sets and records', () => {
  const done: WorkoutSet = { id: 'a', date: '2026-01-01', exerciseId: 'b', order: 1, weight: 80, reps: 8 };
  it("a routine's planned sets never hold records, until done", () => {
    const planned: WorkoutSet = { id: 'p', date: '2026-01-08', exerciseId: 'b', order: 2, weight: 200, reps: 8, done: false, planned: true };
    expect([...recordIds([done, planned], 'weight,reps')]).toEqual(['a']);
    expect([...recordIds([done, planned], 'weight,reps', true)]).toEqual(['a']);
    expect(isDone(planned)).toBe(false);
    expect([...recordIds([done, { ...planned, planned: undefined, done: true }], 'weight,reps')]).toEqual(['p']);
  });
  it('an unticked set (done: false, not planned) still counts: done is only a display flag', () => {
    const unticked: WorkoutSet = { id: 'u', date: '2026-01-08', exerciseId: 'b', order: 2, weight: 90, reps: 8, done: false };
    expect(isDone(unticked)).toBe(true);
    expect([...recordIds([done, unticked], 'weight,reps')]).toEqual(['u']);
    const run: WorkoutSet = { id: 'r', date: '2026-01-08', exerciseId: 'r', order: 3, distance: 5, time: 1500, done: false };
    expect([...recordIds([run], 'distance,time')]).toEqual(['r']);
  });
});

describe('plan edge cases', () => {
  const plank: Exercise = { id: 'k', name: 'Plank', categoryId: 'c', type: 'time' };
  it('summarises time-only, missing and differing plans', () => {
    // t() returns the key here: the strings table isn't loaded in this test.
    expect(planSummary([{ time: 60 }], plank, DEFAULT_SETTINGS)).toMatch(/^(1 set|oneSet) · 1:00$/);
    expect(planSummary([{ time: 60 }, { time: 60 }], plank, DEFAULT_SETTINGS)).toMatch(/^(2 sets|nSets) · 1:00$/);
    expect(planSummary([{}, {}, {}], bench, DEFAULT_SETTINGS)).toBe('3 × –');
    expect(planSummary([{ reps: 5 }, { reps: 3 }], pullup, DEFAULT_SETTINGS)).toBe('5 reps, 3 reps');
    expect(planSummary([], bench, DEFAULT_SETTINGS)).toBe('');
  });
  it('plans with no last set leave values empty; an empty day logs nothing', () => {
    const day: RoutineDay = { id: 'd', name: 'A', items: [{ exerciseId: 'k', sets: [{}] }] };
    const [only] = plannedSets(day, '2026-01-08', () => [], () => 1);
    expect([only.time, only.planned, only.done]).toEqual([undefined, true, false]);
    expect(plannedSets({ id: 'e', name: 'E', items: [] }, '2026-01-08', () => [], () => 1)).toEqual([]);
  });
});

describe('saved workouts (from a logged day)', () => {
  const run: Exercise = { id: 'r', name: 'Run', categoryId: 'c', type: 'distance,time' };
  const ex = (id: string) => ({ b: bench, p: pullup, r: run } as Record<string, Exercise>)[id];
  let n = 0;
  const s = (exerciseId: string, x: Partial<WorkoutSet>): WorkoutSet => ({ id: `w${++n}`, date: 'd', exerciseId, order: n, ...x });
  const day = [
    s('b', { weight: 80, reps: 8, group: 'g' }),
    s('p', { reps: 10, group: 'g' }),
    s('b', { weight: 80, reps: 7, group: 'g' }),
    s('r', { distance: 5, time: 1500 }),
    s('gone', { weight: 10, reps: 10 }),
  ];
  it('keeps order, sets × reps (no weights), distance/time and supersets; skips deleted exercises', () => {
    const w = workoutFromDay('Push A', day, ex);
    expect(w.name).toBe('Push A');
    expect(w.items).toEqual([
      { exerciseId: 'b', sets: [{ reps: 8 }, { reps: 7 }], group: 'g' },
      { exerciseId: 'p', sets: [{ reps: 10 }], group: 'g' },
      { exerciseId: 'r', sets: [{ distance: 5, time: 1500 }], group: undefined },
    ]);
  });
  it('gives each logging of a workout its own fresh superset', () => {
    const w = workoutFromDay('Push A', day, ex);
    let o = 0;
    const a = plannedSets(w, '2026-02-01', () => [], () => ++o);
    const b = plannedSets(w, '2026-02-01', () => [], () => ++o);
    const ga = new Set(a.filter((x) => x.exerciseId !== 'r').map((x) => x.group));
    const gb = new Set(b.filter((x) => x.exerciseId !== 'r').map((x) => x.group));
    expect(ga.size).toBe(1);
    expect(gb.size).toBe(1);
    expect([...ga][0]).not.toBe([...gb][0]);
    expect([...ga][0]).not.toBe('g');
    expect(a.find((x) => x.exerciseId === 'r')!.group).toBeUndefined();
  });
});

describe('weights from last time, set by set', () => {
  it('keeps a reverse pyramid: set i from last time’s set i, extra sets from the last one', () => {
    const prev: WorkoutSet[] = [
      { id: 'a', date: '2026-01-01', exerciseId: 'b', order: 1, weight: 100, reps: 6 },
      { id: 'b', date: '2026-01-01', exerciseId: 'b', order: 2, weight: 90, reps: 8 },
    ];
    const day: RoutineDay = { id: 'd', name: 'RPT', items: [{ exerciseId: 'b', sets: [{ reps: 6 }, { reps: 8 }, { reps: 10 }] }] };
    let o = 0;
    expect(plannedSets(day, '2026-01-08', () => prev, () => ++o).map((s) => [s.weight, s.reps])).toEqual([
      [100, 6],
      [90, 8],
      [90, 10],
    ]);
  });
});

describe('saving an empty day', () => {
  it('gives a workout without items (the sheet refuses to save it)', () => {
    expect(workoutFromDay('X', [], () => undefined).items).toEqual([]);
    const gone: WorkoutSet = { id: 'g', date: 'd', exerciseId: 'gone', order: 1, weight: 10, reps: 10 };
    expect(workoutFromDay('X', [gone], () => undefined).items).toEqual([]);
  });
});

describe('Dorian HIT routine days', () => {
  it('last time’s warm-ups stay warm-ups; working sets at the top come one step up', () => {
    const prev: WorkoutSet[] = [
      { id: 'w', date: '2026-01-01', exerciseId: 'b', order: 1, weight: 50, reps: 10, warmup: true },
      { id: 'x', date: '2026-01-01', exerciseId: 'b', order: 2, weight: 100, reps: 12, rir: 0 },
    ];
    const day: RoutineDay = { id: 'd', name: 'D', items: [{ exerciseId: 'b', sets: [{}, {}, {}] }] };
    let n = 0;
    const sets = plannedSets(day, '2026-01-08', () => progressedSets(prev, 2.5), () => ++n, true);
    expect(sets.map((s) => [s.weight, s.reps, s.warmup])).toEqual([
      [50, 10, true],
      [102.5, undefined, undefined],
      [102.5, undefined, undefined], // a third set repeats the last one, as a working set
    ]);
  });

  const history: WorkoutSet[] = [
    { id: 'w', date: '2026-01-01', exerciseId: 'b', order: 1, weight: 50, reps: 10, warmup: true },
    { id: 'x', date: '2026-01-01', exerciseId: 'b', order: 2, weight: 100, reps: 8, rir: 0 },
    { id: 'y', date: '2026-01-01', exerciseId: 'b', order: 3, weight: 90, reps: 9, rir: 0 },
    { id: 'z', date: '2026-01-01', exerciseId: 'b', order: 4, weight: 80, reps: 10, rir: 0 },
  ];
  const three: RoutineDay = { id: 'd', name: 'D', items: [{ exerciseId: 'b', sets: [{}, {}, {}] }] };

  it('a plan with fewer sets than last time keeps every working set (no warm-up takes a slot)', () => {
    let n = 0;
    const sets = plannedSets(three, '2026-01-08', () => history, () => ++n, true);
    expect(sets.map((s) => [s.weight, s.warmup])).toEqual([
      [100, undefined],
      [90, undefined],
      [80, undefined],
    ]);
  });

  it('other modes never plan warm-ups and take weights from the working sets', () => {
    let n = 0;
    const four: RoutineDay = { id: 'd', name: 'D', items: [{ exerciseId: 'b', sets: [{}, {}, {}, {}] }] };
    const sets = plannedSets(four, '2026-01-08', () => history, () => ++n);
    expect(sets.map((s) => [s.weight, s.warmup])).toEqual([
      [100, undefined],
      [90, undefined],
      [80, undefined],
      [80, undefined],
    ]);
  });
});


describe('editPlan', () => {
  const mixed = [{ reps: 8, weight: 80 }, { reps: 6, weight: 85 }];
  it('keeps each set its own values when only the count changes; an added set copies the last', () => {
    expect(editPlan(mixed, 3, {})).toEqual([...mixed, { reps: 6, weight: 85 }]);
    expect(editPlan(mixed, 1, {})).toEqual([mixed[0]]);
  });
  it('a count passed through on the way loses no set: 3 → 1 → 4 from the plan as opened', () => {
    const base = [...mixed, { reps: 4, weight: 90 }];
    expect(editPlan(base, 1, {})).toEqual([base[0]]);
    expect(editPlan(base, 4, {})).toEqual([...base, base[2]]);
  });
  it('changes only the edited field; emptied means open', () => {
    expect(editPlan(mixed, 2, { reps: 5 })).toEqual([{ reps: 5, weight: 80 }, { reps: 5, weight: 85 }]);
    expect(editPlan(mixed, 2, { weight: undefined })).toEqual([{ reps: 8 }, { reps: 6 }]);
    expect(editPlan([], 1, {})).toEqual([{}]);
  });
});

describe('nextPlanned', () => {
  const p = (id: string, weight: number, extra: Partial<WorkoutSet> = {}): WorkoutSet => ({ id, date: '2026-01-08', exerciseId: 'b', order: 1, weight, reps: 5, planned: true, ...extra });
  it('is the next planned set only when it is planned differently', () => {
    expect(nextPlanned(p('a', 100), [p('a', 100), p('b', 80)])?.id).toBe('b');
    expect(nextPlanned(p('a', 100), [p('a', 100), p('b', 100)])).toBeUndefined();
    expect(nextPlanned(p('a', 100, { warmup: true }), [p('b', 100)])?.id).toBe('b');
    expect(nextPlanned(p('a', 100), [p('a', 100), p('b', 80, { planned: undefined })])).toBeUndefined();
  });
});
