// Workout operations that run after a tap or on later screens (copy, reorder, supersets, delete, routines):
// a lazy chunk, not part of the first paint. Builds on state.ts (cache, records, day reload).
import { byOrder, previousWorkout, uid } from './lib/calc';
import { snapperFor } from './lib/tools';
import * as db from './lib/db';
import { t } from './lib/i18n';
import type { RoutineDay, Routine, WorkoutSet } from './lib/model';
import { afterWrite, allSetsOf, applyToCache, date, dayComment, daySets, exById, loadDay, nextOrder, routines, saveSettings, settings, setsVersion, toast } from './state';

/** Copies sets to `to` (new ids, in their order, after anything already logged there; comments not copied). */
export async function copySets(sets: readonly WorkoutSet[], to: string): Promise<void> {
  const { redated } = await import('./lib/cycle');
  const copies = [...sets].sort(byOrder).map(
    (s): WorkoutSet => ({ ...redated(s, to, settings.value.light), id: uid(), order: nextOrder(), comment: undefined, done: settings.value.markDone ? false : undefined, at: undefined }),
  );
  await db.putSets(copies);
  await afterWrite(copies);
}

/** Moves an exercise (with its whole superset) of the shown day up (-1) or down (+1). */
export async function moveExercise(exerciseId: string, dir: -1 | 1): Promise<void> {
  const { dayOrder, moveUnit } = await import('./lib/groups');
  const current = dayOrder(daySets.value);
  const order = moveUnit(current, exerciseId, dir);
  if (order.every((id, i) => id === current[i].exerciseId)) return;
  const groupOf = new Map(current.map((o) => [o.exerciseId, o.group]));
  await rewriteDay(order, (id) => groupOf.get(id));
}

/** Writes the day's sets in a new exercise order (and group ids), keeping each exercise's set order. */
async function rewriteDay(order: string[], groupOf: (exerciseId: string) => string | undefined) {
  const groups = new Map<string, WorkoutSet[]>();
  for (const s of daySets.value) groups.get(s.exerciseId)?.push(s) ?? groups.set(s.exerciseId, [s]);
  const base = daySets.value[0].order; // the day's own key range: other days are unaffected
  const next = order.flatMap((id) => groups.get(id) ?? []).map((s, k) => ({ ...s, order: base + k, group: groupOf(s.exerciseId) }));
  // Only sets whose order or group changed are written.
  const before = new Map(daySets.value.map((s) => [s.id, s]));
  const changed = next.filter((s) => before.get(s.id)!.order !== s.order || before.get(s.id)!.group !== s.group);
  await db.putSets(changed);
  applyToCache(changed, false); // order within each exercise is unchanged: records stay as they are
  setsVersion.value++;
  await loadDay(date.value);
}

/** Groups exercises of the shown day into a superset (pulled next to each other at the first one). */
export async function groupExercises(ids: string[]): Promise<void> {
  const { dayOrder, pullTogether } = await import('./lib/groups');
  if (ids.length < 2) return;
  const members = new Set(ids);
  const current = dayOrder(daySets.value);
  const g = uid();
  // Joining a group takes an exercise out of its old one; a group left with one member dissolves.
  const left = new Map<string, number>();
  for (const o of current) if (o.group && !members.has(o.exerciseId)) left.set(o.group, (left.get(o.group) ?? 0) + 1);
  const groupOf = new Map(current.map((o) => [o.exerciseId, members.has(o.exerciseId) ? g : o.group && (left.get(o.group) ?? 0) > 1 ? o.group : undefined]));
  await rewriteDay(pullTogether(current.map((o) => o.exerciseId), members), (id) => groupOf.get(id));
}

/** Takes an exercise out of its superset (the group dissolves if one member is left). */
export async function ungroupExercise(exerciseId: string): Promise<void> {
  const { dayOrder } = await import('./lib/groups');
  const current = dayOrder(daySets.value);
  const g = current.find((o) => o.exerciseId === exerciseId)?.group;
  if (!g) return;
  const remaining = current.filter((o) => o.group === g && o.exerciseId !== exerciseId).length;
  const groupOf = new Map(current.map((o) => [o.exerciseId, o.exerciseId === exerciseId || (o.group === g && remaining < 2) ? undefined : o.group]));
  await rewriteDay(current.map((o) => o.exerciseId), (id) => groupOf.get(id));
}

/**
 * Takes one exercise out of the shown day (all its sets that day); returns an undo. Its superset partner
 * left alone counts as ungrouped, so the undo puts everything back exactly as it was. `day`: that day's
 * sets (the exercise screen passes its own day's).
 */
export async function removeFromDay(exerciseId: string, day: readonly WorkoutSet[] = daySets.value): Promise<() => Promise<void>> {
  const gone = day.filter((s) => s.exerciseId === exerciseId);
  if (!gone.length) return async () => {};
  await db.deleteSets(gone.map((s) => s.id));
  await afterWrite(gone, true);
  return async () => {
    await db.putSets(gone);
    await afterWrite(gone);
  };
}

/** `removeFromDay` with the "Removed. Undo" toast (the day log's and the exercise screen's button). */
export async function removeWithUndo(exerciseId: string, name: string, day?: readonly WorkoutSet[]): Promise<void> {
  const undo = await removeFromDay(exerciseId, day);
  toast(t('exRemoved', { name }), { label: t('undo'), run: () => void undo() });
}

/** Deletes a whole day (sets and comment); returns an undo. */
export async function deleteWorkout(d: string): Promise<() => Promise<void>> {
  const gone = await db.deleteDay(d);
  if (d === date.value) dayComment.value = '';
  await afterWrite(gone.sets, true);
  return async () => {
    await db.restoreDay(gone.sets, gone.comment);
    if (d === date.value) dayComment.value = gone.comment?.text ?? '';
    await afterWrite(gone.sets);
  };
}

// ---- Routines (loaded when first needed, not at start) ----
const byRoutineOrder = (a: Routine, b: Routine) => a.order - b.order || a.name.localeCompare(b.name);

export async function loadRoutines(): Promise<Routine[]> {
  if (!routines.value) routines.value = (await db.getRoutines()).sort(byRoutineOrder);
  return routines.value;
}
export async function saveRoutine(r: Routine): Promise<void> {
  await db.putRoutine(r);
  routines.value = [...(routines.value ?? []).filter((x) => x.id !== r.id), r].sort(byRoutineOrder);
}
/** Deletes a routine (and ends the program it was); returns the undo. */
export async function removeRoutine(id: string): Promise<() => Promise<void>> {
  const gone = routines.value?.find((x) => x.id === id);
  const program = settings.value.program;
  await db.deleteRoutine(id);
  routines.value = (routines.value ?? []).filter((x) => x.id !== id);
  if (program?.routineId === id) await saveSettings({ program: undefined });
  return async () => {
    if (gone) await saveRoutine(gone);
    // The program too, unless another one was started meanwhile.
    if (program?.routineId === id && !settings.value.program) await saveSettings({ program });
  };
}

/** Logs a routine day into `d` as planned (not yet done) sets, after anything already there. */
export async function logRoutineDay(day: RoutineDay, d: string): Promise<void> {
  const { plannedSets } = await import('./lib/routines');
  const items = day.items.filter((i) => exById.value.has(i.exerciseId));
  // Last workout's sets per exercise (two indexed reads each): fill in the weights the plan leaves open, set by set.
  const last = new Map<string, WorkoutSet[]>();
  await Promise.all(items.map(async (i) => last.set(i.exerciseId, await db.lastWorkoutSets(i.exerciseId))));
  // Rounded to the bar and plates as on the logging screen (setting; barbell lifts): an increase rounds up.
  const snapFor = (id: string) => snapperFor(exById.value.get(id), settings.value);
  if (settings.value.mode === 'dorian') {
    // Dorian HIT: from the last normal session (never a lighter week's): sets that reached the top of the
    // range come one weight step up; in a lighter week every working set ~10 % lighter.
    const { DORIAN_TOP, progressedSets } = await import('./lib/targets');
    const { inLight, lightSet, progressing } = await import('./lib/cycle');
    const { defaultIncrement, wFromUser } = await import('./lib/units');
    const u = settings.value.unit;
    const light = inLight(settings.value.light, d);
    await Promise.all(
      [...last].map(async ([id]) => {
        const ex = exById.value.get(id)!;
        const step = wFromUser(ex.increment ?? defaultIncrement(u), u);
        // Last time's sets (one indexed read, done above) unless they are a lighter week's or the day's own.
        const recent = last.get(id) ?? [];
        const base = recent.length && recent[0].date < d && recent.every(progressing) ? recent : previousWorkout((await allSetsOf(id)).filter(progressing), d);
        const next = light ? base.map((s) => lightSet(s, step)) : progressedSets(base, step, ex.repTop ?? DORIAN_TOP);
        const snap = snapFor(id);
        last.set(id, next.map((s, i) => (s.weight != null && !s.warmup ? { ...s, weight: snap(s.weight, s.weight > (base[i]?.weight ?? Infinity)) } : s)));
      }),
    );
  }
  const cycle = settings.value.cycle;
  if (settings.value.mode === 'lyle') {
    // Lyle: every working set of an exercise starts at its target (run-up week or push rule).
    const { bestForRange, cycleWeek, lastFirstSet, lyleTarget, repRange, RUN_UP } = await import('./lib/lyle');
    const { defaultIncrement, wFromUser } = await import('./lib/units');
    const u = settings.value.unit;
    const week = cycle ? cycleWeek(cycle.start, d) : 0;
    const runUp = week >= 1 && week <= RUN_UP.length;
    await Promise.all(
      [...last].map(async ([id, sets]) => {
        const ex = exById.value.get(id)!;
        const range = repRange(ex);
        // Push weeks need only last time's first set (already read); the full history only for a run-up's
        // best, or when the last workout is the day itself.
        let first = lastFirstSet(sets, d);
        const all = runUp || (!first && sets.length) ? (await allSetsOf(id)).filter((s) => !s.planned) : null;
        if (!first && all) first = lastFirstSet(all, d);
        const tg = lyleTarget(runUp ? week : 0, runUp ? bestForRange(all!, range.bottom, cycle!.start) : 0, first, wFromUser(ex.increment ?? defaultIncrement(u), u), range);
        const w = snapFor(id)(tg?.weight ?? 0, tg?.why === 'up');
        if (tg) last.set(id, sets.filter((s) => !s.warmup).map((s) => ({ ...s, weight: w, reps: tg.reps })));
      }),
    );
  }
  const { groupOf } = await import('./lib/groups');
  const sameDay = d === date.value ? daySets.value : await db.setsOn(d);
  // Sets of an exercise already in a superset that day join it.
  const sets = plannedSets({ ...day, items }, d, (id) => last.get(id) ?? [], nextOrder, settings.value.mode === 'dorian').map((s) => ({ ...s, group: groupOf(sameDay, s.exerciseId) ?? s.group }));
  if (!sets.length) return;
  // Added to a day that already has sets: the routine's exercises stay together at the first one's place,
  // supersets moving whole (the core's log_routine_day does the same), in one write.
  const { placeTogether } = await import('./lib/groups');
  const write = placeTogether([...sameDay].sort(byOrder), sets);
  await db.putSets(write);
  if (d !== date.value) date.value = d;
  await afterWrite(write);
  // A workout of the program: the next one comes after it.
  const program = settings.value.program;
  if (program && routines.value?.find((r) => r.id === program.routineId)?.days.some((x) => x.id === day.id)) {
    await saveSettings({ program: { ...program, lastDayId: day.id } });
  }
}

