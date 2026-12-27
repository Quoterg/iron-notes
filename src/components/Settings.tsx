import { useEffect, useState } from 'preact/hooks';
import { exportAll, importAll, validateBackup } from '../lib/backup';
import { isoDate, parseIso } from '../lib/calc';
import { inLight, lightEnd } from '../lib/cycle';
import { allSets, clearAll, importRows } from '../lib/db';
import { detectLang, type Key, lang, locale, setLang, t } from '../lib/i18n';
import { CYCLE_WEEKS, cycleWeek, DEFAULT_CYCLE, RUN_UP } from '../lib/lyle';
import type { DistUnit, TrainingMode, WeightUnit } from '../lib/model';
import { isIos, needsIosInstallHint } from '../lib/ios';
import { setTheme, themeChoice, type ThemeChoice } from '../lib/theme';
import { open } from '../nav';
import { categories, catById, exById, exercises, reloadAll, reserveOrders, saveSettings, settings, toast } from '../state';

function Choice<T extends string>(p: { label: string; options: [T, string][]; value: T; onPick: (v: T) => void; hideLabel?: boolean }) {
  const { label, options, value, onPick } = p;
  return (
    <>
      {!p.hideLabel && <p class="muted small">{label}</p>}
      <div class="chips" role="group" aria-label={label}>
        {options.map(([v, l]) => (
          <button key={v} class={v === value ? 'chip on' : 'chip'} aria-pressed={v === value} onClick={() => onPick(v)}>
            {l}
          </button>
        ))}
      </div>
    </>
  );
}

/** Lyle mode's cycle: week n of N, its length, and starting the next one. */
function Cycle() {
  const c = settings.value.cycle;
  const today = isoDate(new Date());
  const week = c ? cycleWeek(c.start, today) : 0;
  return (
    <div class="cycle">
      <p class="small">
        <strong>{t('cycle')}:</strong>{' '}
        {!c ? t('cycleNone') : week > c.weeks ? t('cycleDone') : t('cycleWeek', { n: week, N: c.weeks, phase: t(week <= RUN_UP.length ? 'runUp' : 'push') })}
      </p>
      {c && (
        // Changeable mid-cycle: the start stays, only the push weeks get longer or shorter.
        <Choice<'6' | '8'>
          label={t('cycleLength')}
          options={CYCLE_WEEKS.map((w) => [String(w) as '6' | '8', t('weeksN', { n: w })])}
          value={String(c.weeks) as '6' | '8'}
          onPick={(v) => void saveSettings({ cycle: { start: c.start, weeks: Number(v) } })}
        />
      )}
      <button
        class="btn wide"
        onClick={() => {
          if (c && week <= c.weeks && !confirm(t('startCycleQ', { n: week, N: c.weeks }))) return;
          void saveSettings({ cycle: { start: today, weeks: c?.weeks ?? DEFAULT_CYCLE } });
        }}
      >
        {t('startCycle')}
      </button>
    </div>
  );
}

/** Dorian HIT's lighter week: for real fatigue, one week ~10 % lighter and short of failure. */
function LightWeek() {
  const l = settings.value.light;
  const today = isoDate(new Date());
  const on = inLight(l, today);
  return (
    <div class="cycle">
      <p class="muted small">{on ? t('lightUntil', { date: parseIso(lightEnd(l!)).toLocaleDateString(locale(), { weekday: 'short', day: 'numeric', month: 'short' }) }) : t('lightHint')}</p>
      <button class="btn wide" onClick={() => void saveSettings({ light: on ? undefined : { start: today } })}>
        {t(on ? 'endLight' : 'startLight')}
      </button>
    </div>
  );
}

function Check({ label, checked, onChange }: { label: Key; checked: boolean; onChange: (v: boolean) => void }) {
  return (
    <label class="check">
      <input type="checkbox" checked={checked} onChange={(e) => onChange(e.currentTarget.checked)} />
      {t(label)}
    </label>
  );
}

export default function Settings() {
  const s = settings.value;
  // iPhone/iPad: the install hint (Safari, not yet on the Home Screen); the Android-app move doesn't apply.
  const ua = navigator.userAgent;
  const standalone = (navigator as Navigator & { standalone?: boolean }).standalone === true || matchMedia('(display-mode: standalone)').matches;
  const ios = isIos(ua);
  return (
    <div class="form">
      {needsIosInstallHint(ua, standalone) && (
        <section class="card">
          <p>{t('iosInstall')}</p>
        </section>
      )}

      <section class="card">
        <h2>{t('units')}</h2>
        <Choice<WeightUnit> label={t('weightUnit')} options={[['kg', 'kg'], ['lb', 'lb']]} value={s.unit} onPick={(unit) => void saveSettings({ unit })} />
        <Choice<DistUnit> label={t('distanceUnit')} options={[['km', 'km'], ['mi', 'mi'], ['m', 'm']]} value={s.dist} onPick={(dist) => void saveSettings({ dist })} />
      </section>

      <section class="card">
        <h2>{t('appearance')}</h2>
        <Choice<ThemeChoice>
          label={t('appearance')}
          hideLabel
          options={[['auto', t('themeAuto')], ['day', t('themeDay')], ['night', t('themeNight')]]}
          value={themeChoice.value}
          onPick={setTheme}
        />
      </section>

      <section class="card">
        <h2>{t('timer')}</h2>
        <label>
          {t('defaultRest')}
          <input
            type="number"
            min="5"
            step="5"
            inputMode="numeric"
            value={s.rest}
            onChange={(e) => {
              const v = parseInt(e.currentTarget.value, 10);
              if (v > 0) void saveSettings({ rest: v });
            }}
          />
        </label>
        <Check label="autoTimer" checked={s.autoTimer} onChange={(autoTimer) => void saveSettings({ autoTimer })} />
        <Check label="timerSound" checked={s.timerSound} onChange={(timerSound) => void saveSettings({ timerSound })} />
        {typeof Notification !== 'undefined' && (
          <Check
            label="restNotify"
            checked={!!s.restNotify}
            onChange={async (on) => {
              // Asked only when turned on, from the tap; refused → stays off and says so.
              if (on && Notification.permission !== 'granted' && (await Notification.requestPermission()) !== 'granted') return toast(t('notifyDenied'));
              void saveSettings({ restNotify: on });
            }}
          />
        )}
      </section>

      <section class="card">
        <h2>{t('language')}</h2>
        <Choice<'auto' | 'en' | 'sv'>
          label={t('language')}
          hideLabel
          options={[['auto', t('langAuto')], ['en', 'English'], ['sv', 'Svenska']]}
          value={s.lang ?? 'auto'}
          onPick={(v) => {
            void saveSettings({ lang: v === 'auto' ? undefined : v });
            void setLang(v === 'auto' ? detectLang() : v);
          }}
        />
        {lang.value === 'sv' && (
          <>
            <Check label="gymEnglish" checked={!!s.gymEnglish} onChange={(gymEnglish) => void saveSettings({ gymEnglish })} />
            <p class="muted small">{t('gymEnglishHint')}</p>
          </>
        )}
      </section>

      <section class="card">
        <h2>{t('trainingMode')}</h2>
        <Choice<TrainingMode>
          label={t('trainingMode')}
          hideLabel
          options={[['standard', t('modeStandard')], ['dorian', t('modeDorian')], ['lyle', t('modeLyle')]]}
          value={s.mode}
          onPick={(mode) => void saveSettings({ mode })}
        />
        {/* Every mode in one plain line, so it can be understood before it is chosen; then how to log in the chosen one. */}
        <ul class="mode-lines small">
          {(['standard', 'dorian', 'lyle'] as const).map((m) => {
            const k = m === 'dorian' ? 'modeDorian' : m === 'lyle' ? 'modeLyle' : 'modeStandard';
            return (
              <li key={m} class={m === s.mode ? 'on' : 'muted'}>
                {t(k)}: {t(`${k}Line` as Key)}
              </li>
            );
          })}
        </ul>
        <p class="muted small">{t(s.mode === 'dorian' ? 'modeDorianHint' : s.mode === 'lyle' ? 'modeLyleHint' : 'modeStandardHint')}</p>
        {s.mode !== 'standard' && (
          <Choice<'build' | 'maintain' | 'cut'>
            label={t('dietPhase')}
            options={[['build', t('dietBuild')], ['maintain', t('dietMaintain')], ['cut', t('dietCut')]]}
            value={s.diet ?? 'maintain'}
            onPick={(diet) => void saveSettings({ diet })}
          />
        )}
        {s.mode === 'lyle' && <Cycle />}
        {s.mode === 'dorian' && <LightWeek />}
        <button class="btn wide" onClick={() => open({ kind: 'programs' })}>
          {t('programs')}
        </button>
        {s.mode !== 'standard' && (
          <button class="btn wide" onClick={() => open({ kind: 'review' })}>
            {t(s.mode === 'lyle' ? 'reviewCycle' : 'reviewWeeks')}
          </button>
        )}
        <button class="btn wide" onClick={() => open({ kind: 'muscles' })}>
          {t('muscles')}
        </button>
      </section>

      <section class="card">
        <h2>{t('logging')}</h2>
        <Check label="markDone" checked={s.markDone} onChange={(markDone) => void saveSettings({ markDone })} />
        <Check label="keepScreenOn" checked={s.keepScreenOn} onChange={(keepScreenOn) => void saveSettings({ keepScreenOn })} />
        <Check label="roundPlates" checked={!!s.roundPlates} onChange={(roundPlates) => void saveSettings({ roundPlates })} />
        <Choice<'1' | '0'>
          label={t('weekStart')}
          options={[['1', t('monday')], ['0', t('sunday')]]}
          value={String(s.weekStart) as '1' | '0'}
          onPick={(v) => void saveSettings({ weekStart: v === '0' ? 0 : 1 })}
        />
        <Choice<'epley' | 'brzycki'>
          label={t('formula')}
          options={[['epley', 'Epley'], ['brzycki', 'Brzycki']]}
          value={s.formula}
          onPick={(formula) => void saveSettings({ formula })}
        />
        <button class="btn wide" onClick={() => open({ kind: 'library' })}>
          {t('manageExercises')}
        </button>
        <button class="btn wide" onClick={() => open({ kind: 'tools' })}>
          {t('tools')}
        </button>
      </section>

      <section class="card">
        <h2>{t('syncTitle')}</h2>
        <p class="muted small">{t('syncCardIntro')}</p>
        <button class="btn wide" onClick={() => open({ kind: 'sync' })}>
          {t('syncStart')}
        </button>
      </section>

      <section class="card">
        <h2>{t('yourData')}</h2>
        <p class="muted small">{t('storedOnDevice')}</p>
        <Persistence />
        <div class="actions">
          <button class="btn" onClick={() => void backup()}>
            {t('exportBackup')}
          </button>
          <label class="btn file">
            {t('importBackup')}
            <input type="file" accept="application/json,.json" onChange={(e) => void restore(e.currentTarget)} />
          </label>
        </div>
        {!ios && (
          <>
            <div class="actions">
              <button class="btn" onClick={() => void moveToApp()}>
                {t('moveToApp')}
              </button>
            </div>
            <p class="muted small">{t('moveToAppHint')}</p>
          </>
        )}
        <div class="actions">
          <button class="btn" onClick={() => void exportCsv()}>
            {t('exportCsv')}
          </button>
          <label class="btn file">
            {t('importFitNotes')}
            <input type="file" accept="text/csv,.csv" onChange={(e) => void importCsv(e.currentTarget)} />
          </label>
        </div>
        <p class="muted small">{t('fitNotesHint')}</p>
        <div class="actions">
          <label class="btn file">
            {t('importIronLog')}
            <input type="file" accept="application/json,.json" onChange={(e) => void importIronLogFile(e.currentTarget)} />
          </label>
        </div>
        <p class="muted small">{t('ironLogHint')}</p>
        <button class="btn danger wide" onClick={() => void deleteAll()}>
          {t('deleteAll')}
        </button>
      </section>

      <section class="card">
        <h2>{t('about')}</h2>
        <p class="muted small">{t('aboutText')}</p>
      </section>
    </div>
  );
}

/** Whether the browser keeps the data even when space runs low (it can evict "best effort" storage). */
function Persistence() {
  const [kept, setKept] = useState<boolean | null>(null);
  useEffect(() => {
    void navigator.storage?.persisted?.().then(setKept, () => setKept(null));
  }, []);
  if (kept == null) return null;
  return (
    <p class="muted small">
      {kept ? t('storageKept') : t('storageBestEffort')}{' '}
      {!kept && (
        <button
          class="link inline"
          onClick={() =>
            void navigator.storage.persist().then(
              (ok) => (setKept(ok), ok || toast(t('persistDenied'))),
              () => toast(t('persistDenied')),
            )
          }
        >
          {t('keepData')}
        </button>
      )}
    </p>
  );
}

function download(name: string, text: string, type: string) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([text], { type }));
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 60_000); // slow phones may start the download late
}

async function exportCsv() {
  const [{ toCsv }, sets] = await Promise.all([import('../lib/csv'), allSets()]);
  const text = toCsv(sets, (id) => exById.value.get(id), (id) => catById.value.get(id), settings.value);
  download(`iron-notes-${isoDate(new Date())}.csv`, text, 'text/csv');
}

/** Years of training are a few MB: a far bigger file is the wrong one, and reading it could crash an old phone. */
const MAX_IMPORT_MB = 64;
function tooBig(file: File): boolean {
  const big = file.size > MAX_IMPORT_MB * 1024 * 1024;
  if (big) toast(t('fileTooBig', { max: MAX_IMPORT_MB }));
  return big;
}

/** Iron Log backup → body measurements (and the diet phase its energy target suggests), after a confirm. */
async function importIronLogFile(input: HTMLInputElement) {
  const file = input.files?.[0];
  input.value = '';
  if (!file || tooBig(file)) return;
  const { parseIronLog, phaseOf } = await import('../lib/ironlog');
  let data: ReturnType<typeof parseIronLog>;
  try {
    data = parseIronLog(JSON.parse(await file.text()));
  } catch {
    return toast(t('notIronLog'));
  }
  if (!data.body.length) return toast(t('ironLogEmpty'));
  const dates = data.body.map((r) => r.date).sort();
  const phase = phaseOf(data);
  const phaseText = phase ? ' ' + t('ironLogPhase', { kcal: data.kcal!, tdee: data.maintenance!, phase: t(phase === 'cut' ? 'dietCut' : phase === 'build' ? 'dietBuild' : 'dietMaintain') }) : '';
  if (!confirm(t('ironLogQ', { n: data.body.length, from: dates[0], to: dates[dates.length - 1] }) + phaseText)) return;
  const { importIronLog } = await import('../body-state');
  const res = await importIronLog(data);
  if (phase) await saveSettings({ diet: phase });
  toast(t('ironLogDone', { n: res.added, dup: res.skipped }) + (res.missing.length ? ' ' + t('ironLogMissing', { list: res.missing.join(', ') }) : ''));
}

async function importCsv(input: HTMLInputElement) {
  const file = input.files?.[0];
  input.value = '';
  if (!file || tooBig(file)) return;
  const { planImport } = await import('../lib/csv');
  const [text, sets] = await Promise.all([file.text(), allSets()]); // a storage error surfaces as such
  let plan;
  try {
    plan = planImport(text, { categories: categories.value, exercises: exercises.value, sets }, reserveOrders(text.split('\n').length));
  } catch {
    toast(t('notFitNotes'));
    return;
  }
  if (!plan.sets.length) {
    toast(t('nothingToImport', { dup: plan.duplicates }));
    return;
  }
  const summary = t('importSummary', {
    n: plan.sets.length, from: plan.first!, to: plan.last!, ex: plan.exercises.length, cat: plan.categories.length, dup: plan.duplicates, bad: plan.skipped,
  }) + (plan.ironNotes ? `\n\n${t('ownCsvHint')}` : '');
  if (!confirm(summary)) return;
  await importRows(plan.categories, plan.exercises, plan.sets);
  await reloadAll();
  toast(t('imported', { n: plan.sets.length }));
}

async function deleteAll() {
  if (!confirm(t('deleteAllQ'))) return;
  await backup(); // the last copy, in case it was a mistake
  // The download can't be verified from here (a browser may block it): ask once more after it started.
  if (!confirm(t('deleteAllAfterBackup'))) return;
  await clearAll();
  (await import('../body-state')).resetBody();
  await reloadAll(); // a first start again: the starter library comes back
  toast(t('deletedAll'));
}

async function backup() {
  const data = await exportAll();
  download(`iron-notes-${data.exported.slice(0, 10)}.json`, JSON.stringify(data), 'application/json');
}

/**
 * Move to the Android app (docs/NATIVE.md, N10): the backup file handed to the share sheet, where the native
 * app (Iron Notes, or Iron Notes Next during the beta) is offered; it restores it after a confirm. Nothing
 * leaves the phone, and the data stays here too. Where files can't be shared (Chrome on Android won't share
 * .json files) the backup downloads instead, and the toast says to restore it in the app (Settings → Restore
 * backup).
 */
async function moveToApp() {
  const data = await exportAll();
  const name = `iron-notes-${data.exported.slice(0, 10)}.json`;
  const json = JSON.stringify(data); // once: it blocks the main thread for long histories
  const file = new File([json], name, { type: 'application/json' });
  if (navigator.canShare?.({ files: [file] })) {
    try {
      await navigator.share({ files: [file], title: name });
      return;
    } catch (e) {
      if ((e as Error).name === 'AbortError') return; // closed the share sheet
    }
  }
  download(name, json, 'application/json');
  toast(t('moveToAppDownloaded'));
}

async function restore(input: HTMLInputElement) {
  const file = input.files?.[0];
  input.value = '';
  if (!file || tooBig(file) || !confirm(t('importQ'))) return;
  let data: unknown;
  try {
    data = validateBackup(JSON.parse(await file.text()));
  } catch {
    toast(t('notBackup'));
    return;
  }
  await backup(); // the current data first: a restore can't be undone otherwise
  try {
    await importAll(data);
  } catch {
    toast(t('notBackup'));
    return;
  }
  await reloadAll();
  (await import('../body-state')).resetBody();
  toast(t('restored'));
}
