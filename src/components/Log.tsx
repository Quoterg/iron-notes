// The training log of one day: its exercises with their sets, in the order they were logged. Reorder and
// superset modes change the cards; the tools bar that switches them is DayTools (lazy).
import { durationOf, fmtDuration } from '../lib/summary';
import { loadOf, volumeWeight } from '../lib/load';
import { useEffect, useMemo, useState } from 'preact/hooks';
import { dayTotals } from '../lib/calc';
import { exName, t, tn } from '../lib/i18n';
import type { WorkoutSet } from '../lib/model';
import { setText, weight } from '../lib/units';
import { open } from '../nav';
import { groupColors } from '../lib/groups';
import { catById, date, dayComment, dayLoaded, daySets, exById, records, settings, toast } from '../state';

import { lazyView } from '../lazy';
import { Dot, Trophy } from './icons';
import { Sky } from './Sky';

/**
 * Runs a workout operation from its lazy chunk (loaded on the first tap, prefetched when idle). If the
 * chunk can't load (offline before it was cached, or a new version replaced it), say so.
 */
function withWorkout(run: (w: typeof import('../workout')) => Promise<unknown>) {
  import('../workout').then(run, () => toast(t('loadFailed')));
}
/** The tools bar under the day: not needed to show it, so it loads right after the first paint. */
export const dayTools = lazyView(() => import('./DayTools'), { quiet: true });
const dayMuscles = lazyView(() => import('./DayMuscles'), { quiet: true });
const dayPlan = lazyView(() => import('./DayPlan'), { quiet: true });

export function Log() {
  return (
    <>
      <Sky />
      <Day />
    </>
  );
}

function Day() {
  const d = date.value;
  const sets = daySets.value;
  const s = settings.value;
  const [reordering, setReordering] = useState(false);
  const [grouping, setGrouping] = useState(false);
  const [removing, setRemoving] = useState(false);
  const [picked, setPicked] = useState<Set<string>>(new Set());
  // Another day: leave reorder / superset / remove mode (a Remove tap must never land on the wrong day).
  useEffect(() => {
    setReordering(false);
    setGrouping(false);
    setRemoving(false);
    setPicked(new Set());
  }, [d]);
  const colors = useMemo(() => groupColors(sets), [sets]);
  const groups = new Map<string, WorkoutSet[]>();
  for (const set of sets) {
    if (!exById.value.has(set.exerciseId)) continue;
    const g = groups.get(set.exerciseId);
    if (g) g.push(set);
    else groups.set(set.exerciseId, [set]);
  }
  // Only sets of exercises that still exist; volume counts both dumbbells and no body weight.
  const duration = useMemo(() => durationOf(daySets.value), [daySets.value]);
  const totals = dayTotals([...groups.values()].flat(), (x) => volumeWeight(x.weight, loadOf(exById.value.get(x.exerciseId))));
  const addExercise = () => open({ kind: 'pick', date: d });
  const copy = () => open({ kind: 'copy', date: d });
  const ids = [...groups.keys()];

  // Another day is loading: show nothing rather than the previous day's buttons (a tap would land on
  // whatever replaces them a moment later). Usually a few milliseconds.
  if (dayLoaded.value !== d) return <div class="day-loading" aria-busy="true" />;

  return (
    <>
      {settings.value.mode !== 'standard' || settings.value.program ? <dayPlan.Lazy /> : null}
      {dayComment.value && (
        <button class="card comment-card" onClick={() => open({ kind: 'comment', date: d })} aria-label={t('editComment')}>
          <span class="muted small">{t('workoutComment')}</span>
          <p>{dayComment.value}</p>
        </button>
      )}
      {groups.size === 0 ? (
        <div class="card center">
          <p class="muted">{t('emptyDay')}</p>
          <div class="actions">
            <button class="btn primary" onClick={addExercise}>
              {t('startWorkout')}
            </button>
          </div>
          <button class="link" onClick={copy}>
            {t('copyPrevious')}
          </button>
        </div>
      ) : (
        <>
          <p class="summary muted small num">
            {tn('oneExercise', 'nExercises', groups.size)} · {tn('oneSet', 'nSets', totals.sets)}
            {totals.volume > 0 && ` · ${weight(totals.volume, s)} ${t('volume')}`}
            {duration != null && ` · ${fmtDuration(duration)}`}
          </p>
          <dayMuscles.Lazy />
          {grouping && <p class="muted small center">{t('pickForSuperset')}</p>}
          {removing && <p class="muted small center">{t('pickToRemove')}</p>}
          {ids.map((id, i) => {
            const ex = exById.value.get(id)!;
            const rec = records.value.get(id);
            const g = groups.get(id)![0].group;
            const color = g ? colors.get(g) : undefined;
            return (
              <section class={color ? 'card ex-card grouped' : 'card ex-card'} key={id} style={color ? { borderLeftColor: color } : undefined}>
                {color && (
                  <span class="group-tag" style={{ color }}>
                    {t('superset')}
                  </span>
                )}
                <div class="ex-row">
                  {grouping && (
                    <input
                      type="checkbox"
                      class="tick"
                      aria-label={`${t('selectExercise')}: ${exName(ex)}`}
                      checked={picked.has(id)}
                      onChange={(e) => {
                        const p = new Set(picked);
                        if (e.currentTarget.checked) p.add(id);
                        else p.delete(id);
                        setPicked(p);
                      }}
                    />
                  )}
                  <button class="ex-head" onClick={() => open({ kind: 'exercise', id, date: d })}>
                    <Dot color={catById.value.get(ex.categoryId)?.color} />
                    <h2>{exName(ex)}</h2>
                  </button>
                  {grouping && g && (
                    <button class="btn small" onClick={() => withWorkout((w) => w.ungroupExercise(id))}>
                      {t('ungroup')}
                    </button>
                  )}
                  {removing && (
                    <button
                      class="btn small danger"
                      aria-label={`${t('removeEx')}: ${exName(ex)}`}
                      onClick={() =>
                        withWorkout(async (w) => {
                          if (groups.size < 2) setRemoving(false); // that was the last one
                          await w.removeWithUndo(id, exName(ex));
                        })
                      }
                    >
                      {t('removeEx')}
                    </button>
                  )}
                  {reordering && (
                    <span class="move">
                      <button class="btn icon small" aria-label={`${t('moveUp')}: ${exName(ex)}`} disabled={i === 0} onClick={() => withWorkout((w) => w.moveExercise(id, -1))}>
                        ↑
                      </button>
                      <button class="btn icon small" aria-label={`${t('moveDown')}: ${exName(ex)}`} disabled={i === ids.length - 1} onClick={() => withWorkout((w) => w.moveExercise(id, 1))}>
                        ↓
                      </button>
                    </span>
                  )}
                </div>
                <ol class="setlist">
                  {groups.get(id)!.map((set) => (
                    <li key={set.id} class={set.planned || (s.markDone && !set.done) ? 'undone' : undefined}>
                      <span>{setText(set, ex.type, s, loadOf(ex))}</span>
                      {rec?.has(set.id) && <Trophy />}
                      {set.comment && <span class="note-line">{set.comment}</span>}
                    </li>
                  ))}
                </ol>
              </section>
            );
          })}
        </>
      )}
      <div class="actions">
        {groups.size > 0 && (
          <button class="btn primary" onClick={addExercise}>
            + {t('addExercise')}
          </button>
        )}
        {!dayComment.value && (
          <button class="btn" onClick={() => open({ kind: 'comment', date: d })}>
            {t('comment')}
          </button>
        )}
      </div>
      {groups.size > 0 && (
        <div class="day-tools-slot">
          <dayTools.Lazy
          groups={groups}
          reordering={reordering}
          setReordering={setReordering}
          grouping={grouping}
          setGrouping={setGrouping}
          removing={removing}
          setRemoving={setRemoving}
          picked={picked}
          setPicked={setPicked}
          />
        </div>
      )}
    </>
  );
}
