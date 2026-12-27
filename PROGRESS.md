# Progress

## Next up

- **E1 effective reps** (Phase 8, owner 2026-12-27): and **D1 the Rosa molnen theme** (stacked) + release
  2.3.0 (versionCode 103, includes 2.2.0): in review. After the merge the owner builds and signs (docs/NATIVE.md "Release", step 2).
- 2.1.0 is installed on the owner's phone and published (v2.1.0).
- S1 and S2 (bugs) are merged (#68, #69); not known to be built yet.
- **Phase 5 — quality of life**: all merged (#59–#65).
- To check on a real phone: automatic backup to a Drive / subfolder (the emulator's picker only allowed the
  storage root), and the onStop timing.
- Follow-ups: the web has the mode lines but not the tap-to-explain overlay (review of #61); the keyboard can stay
  up after leaving a screen with a focused text field (seen on the routine day editor, emulator).
- Review nits left from #59 (not done): Dorian after-failure reps could be an Enter stop before Save.
- **Merging:** the "Iron Notes milestone review" routine reviews every milestone PR; fix its Blockers and
  Should-fix items (CLAUDE.md step 0), and the reviewer merges. Never merge yourself.
- Live: https://iron-notes.pages.dev (Cloudflare Pages, deployed after CI on main; secrets set by the owner).
- Android 1.0.0 signed by the owner and on GitHub Releases (v1.0.0); assetlinks.json with the upload-key
  fingerprint deployed from `android/assetlinks` — then check the app opens full screen. Optional Play
  listing (add Play's app-signing fingerprint, `pnpm assetlinks`, deploy).
- Phase 3 done: every milestone merged (last: M21a/M21b device sync, #42/#43).
- **Phase 4 — native Android app** (owner 2026-11-11): plan in docs/NATIVE.md. Owner chose a **Rust core +
  Kotlin/Compose UI** (iPhone later on the same core). The PWA + TWA stay live throughout.
  **Done:** N0–N11 merged (#44–#56). 2026-11-15 the owner built and signed 2.0.0 (`stable`, signer 66:CB:16:… =
  the TWA's), installed it over the TWA, and restored the website's backup (Settings → Restore backup — Chrome on
  Android can't share .json, so the share sheet never opens: #57 fixes the instructions). Data checked by the owner.
  For later releases: docs/NATIVE.md "Release" (raise versionCode/versionName in the `stable` flavour).
  Importing Iron Notes' own CSV export lost the set effort (the owner hit this): fixed in Q6 — the CSV now carries it,
  and the import points to Restore backup for everything a CSV can't hold.
- Owner tests passed 2026-11-15: "Rest over" arrives on time with the screen locked (native 2.0.0, Moto G30).
- Native perf follow-ups (from the #45 review): (1) done 2026-11-11: the owner ran the N1a/N1b release
  APK on their phone — runs well, the Rust library (JNA) doesn't noticeably slow opening; (2) when set-history queries move into the core (N2+), benchmark `opt-level = "z"` vs `"s"` for
  `iron_core`; (3) narrow the R8 keep rule for the UniFFI bindings once records/objects are exported.
- Native known gaps (accepted in review): restore has no safety download first (native restore is all-or-nothing);
  an Iron Log re-import with no new entries still sets the diet phase (as the web does).
- Local native toolchain: JDK 17 at ~/.bubblewrap/jdk, SDK ~/.bubblewrap/android_sdk (NDK r28c, emulator,
  AVD `in24` = Android 7.0 x86_64), Rust in ~/.cargo with cargo-ndk 4.1.2.
- Perf note: initial JS 20.6 KB; `db.ts` helpers used only by lazy screens could move to a lazy module.
- Local folder is still `~/Projects/train-log`; rename to `~/Projects/iron-notes` later.

## 2026-12-27 — D1: Rosa molnen

- Colours are Iron Log's tokens (its M89), at the top of styles.css and in native Theme.kt (`RosaDay`, `RosaNight`). `--top`
  is the status bar's colour: the same value in theme.ts, index.html + csp.ts (hash!) and the manifests.
- `Sky.tsx` / `Sky.kt`: 88 px of sky over the day log, not Iron Log's full hero, since logging needs the room. The sun
  crosses it as planned sets get done; decoration only (aria-hidden).
- The app icon is unchanged (a new one is the owner's call), and so are category colours (user data).
- On Android 7 the system's navigation buttons stay white on the light theme (dark ones need Android 8).

## 2026-12-27 — E1: effective reps from the studies

- A hard set is 5 whatever its weight (was 8 for 8 reps, 5 for 12); each rep in reserve takes off 6 % (was a cliff:
  5 RIR = 0); reps after failure count half. Reasons and sources: docs/TRAINING-MODES.md "Effective reps per set".
- Bug behind it: sets without RIR were compared with the best lift of all time, so getting stronger turned old
  sets into 0. Now the best of the six weeks up to the set.
- HIT's goal is 15 (was 20): the same three hard sets on the new scale. Volume keeps 20–40. Status compares the
  whole numbers shown. Everything is counted when shown, so history follows without a migration.

## 2026-12-27 — S2 The three left over from S1

- Leaving the workout comment in any way saves it, with Undo; its Android screen scrolls above the keyboard.
- Deleting a routine has Undo; the program it ran comes back too, unless another was started meanwhile.
- Imports (FitNotes, Iron Log, restore) refuse files over 64 MB before reading them. Tests: keep.spec.ts.

## 2026-12-27 — S1 Bugs in the logging flow

- **Nothing typed or open is lost** (Android): the form, the selected set and the editors are saveable; the tab, day
  and open screens are kept in the saved state (`AppState.save/restore`); `configChanges` for rotation and dark theme.
- **Editing a set** puts the next set's values aside and brings them back (`endEdit`, both apps). It used to leave
  the edited set's values, warm-up flag included. The form scrolls into view; Clear has Undo.
- **Settings overwritten:** logging a program's workout moved the program on in the core, but the app's copy of the
  settings was stale, so the next settings change moved it back and "Next" repeated. `addToDay` and `reloadSettings`
  read them again; `delete_routine` ends its program in the core.
- **One queue for the core** (`Core.queue`): writes land in the order they were made. File work stays on IO.
- **New day:** back after 3 h or more on another date shows today and closes screens of the old day; a shorter
  break doesn't, so a workout can run past midnight.
- **Double taps:** `open` ignores the screen already on top, `addToDay` runs once, `close`/`replaceTop` act only on
  their own screen.
- **Rest:** sound and vibration also without the notification; none for an earlier day's sets (`restsAfter`, both
  apps); ticking off a planned set starts it.
- **Plans:** `editPlan` changes only the edited field (both apps); `nextPlanned` fills in a differently planned next set.
- Dates follow the app's language (`I18n.locale`); best set with assistance (`heaviestSet`, both apps).
- Checked on the emulator (Android 7): calculators, rotation, process kill, edit, double tap, program order,
  overnight, rest end without notification. Tests: LogFlowTest, log-form.spec.ts, routines/timer/load tests.

## 2026-12-03 — R1 Remove one exercise from a workout

- Owner feedback: removing a single exercise meant deleting its sets one by one. Two ways now, web and Android:
  a **Remove exercise** chip in the day tools (a mode like Reorder / Superset: a Remove button on every card) and
  **Remove from workout** under today's sets on the exercise screen (goes back to the day). Both are instant with
  an Undo toast. `workout.ts` `removeFromDay` / `removeWithUndo` + `db.deleteSets`; native `removeFromDay` in
  DayTools.kt over the core's `delete_sets` / `put_sets` (no core change).
- The web day log now leaves reorder / superset / remove mode when another day is shown (native already did).
- Tests: state-groups.test.ts (only that day's sets go, partner ungrouped, undo restores the superset), e2e
  workout.spec.ts (both routes + undo + reload). Emulator (next debug, x86_64): remove + undo from the day, remove
  from the exercise screen — screenshots checked. Initial JS 23.6 KB.

## 2026-11-15 — Q6 The CSV trap

- What the CSV round trip lost (found by exporting and importing into an empty app): per set the effort — RIR,
  reps after failure, the warm-up flag (warm-ups came back as working sets, so effective reps and progression
  changed) — and also deload marks, readiness, supersets, done ticks and times (duration); per exercise the load
  type (body weight / per hand / assisted: added load came back as total load), muscles, increment, rest, rep
  range, notes; and everything that isn't a set: routines, body measures, day comments, settings. A CSV can't
  carry all that and stay a FitNotes-style spreadsheet.
- Done both ways the roadmap allowed: the export gains three columns after FitNotes' ones — RIR, After failure,
  Warm-up — and the import reads them (both apps, Rust core with golden fixtures), so the effort effective reps
  are counted from survives a CSV round trip. FitNotes never writes these columns, so they mark our own export:
  the import confirm then says what a CSV doesn't bring back and points to Restore backup (JSON). The button is
  now "Export CSV (spreadsheet)".
- Tests: csv.test (round trip, own-export detection), golden csv fixtures (effort cases), Rust
  `own_csv_round_trip_keeps_the_effort_and_says_what_it_is`, e2e data.spec (own CSV into an emptied app → hint).
- Native: built and gated; the import confirm wasn't driven on the emulator (its file picker ignores taps), the
  logic is covered by the core test.

## 2026-11-15 — Q5 Automatic backups (native)

- Settings → Automatic backup: Choose folder (system folder picker, `OpenDocumentTree`, persisted grant — no
  permission), then the folder ("Phone storage/…" on the phone's own storage, the provider's name elsewhere), the
  last backup's date and time, Back up now, Stop. A manual export counts as the last backup too.
- When: the data only changes while the app is in use, so `MainActivity.onStop` writes a backup if the last one
  is 30+ minutes old — one file a day (`iron-notes-auto-<date>.json`, rewritten that day), the newest 7 kept
  (AutoBackup.kt, DocumentsContract only; no WorkManager, no new library). Choice: no background alarm, since
  nothing changes while the app isn't used.
- Restore (Settings, and a backup shared/opened from outside) first saves the current data — in the app's storage
  and, with a folder, as `iron-notes-before-restore-<date>.json`; if that copy can't be saved nothing is restored.
  Settings then offers "Undo the last restore" (itself a restore, so it can be undone too).
- `Actions` rows wrap (FlowRow): long Swedish buttons ("Återställ säkerhetskopia", confirm buttons) no longer squeeze.
- Verified on the emulator (Swedish): folder chosen (this emulator's picker ignores taps on subfolders, so the
  storage root), backup written at once, label "Telefonens lagring", date shown; a backup opened through the app's
  VIEW intent → confirm → "Återställt. Din data från innan finns kvar …", the before-restore file in the folder,
  "Ångra senaste återställningen" → confirm → restored. Not verifiable here: the onStop timing (unit-tested `due`)
  and a cloud folder (Drive) — worth a check on the owner's phone.
- Web: unchanged (a browser can't write to a folder on a schedule; it has Export backup).

## 2026-11-15 — Q4 First run for a friend

- Native: on the empty first screen (today, nothing logged yet) a "Before you start" card with language
  (Auto / English / Svenska), weight unit and distance unit, "You can change these later in Settings." and Done.
  It goes for good on Done or when the first set is saved (`AppState.seen("setup")`, per device). No tutorial.
- The first exercise search: a placeholder in the search box (native) and "Type a name above, or pick a muscle
  group below." while there are no favourites, recents or saved workouts (both apps).
- Web: no setup card (the day log is in the 30 KB first-paint bundle and the web isn't the app friends get).
- Verified on the emulator (fresh install): the card in English, Svenska chosen from it, the Swedish picker hint
  and placeholder, card gone after the first set.

## 2026-11-15 — Q3 Routines that read right

- The toast no longer promises ticking on the day screen: "Routine day added: open an exercise to log its sets,
  or tick the planned ones off there." (planned sets have their tick box on the exercise screen). Choice: change
  the words rather than add ticks to the day log, which keeps the day log a read-only summary.
- "Log to …" names the day: "Log to today", "Log to tomorrow, Mon 16 Nov", "Log to Thu 19 Nov" (both apps).
- Routine day cards say "Edit ›" at the right of the title (both apps): the card opens the day's editor.
- A routine day logged into a day that already has sets keeps its exercises together at the first one's place
  (core `log_routine_day` and web `logRoutineDay`, with `pull_together`): before, a routine exercise already
  logged that day stayed where it was and the others landed after everything else. Tests in both.
- Review of #61 nits: the explanation is a compose-ui `Dialog` (TalkBack stays inside, Back / outside close it)
  with an opaque panel; the records-cache read uses a local instead of `stored!`.
- Verified on the emulator: a day with pushdown + squat, routine "Push" (bench, pushdown) logged to tomorrow →
  pushdown, bench, squat; the new toast; "Edit ›"; "Log to tomorrow, Mon 16 Nov"; the dialog.

## 2026-11-15 — Q2b Explanations and mode names

- Mode names (owner): "Dorian HIT" → **HIT**, "Lyle effective reps" → **Volume** / **Volym** — the plain word
  for what it does (more sets, stopped short of failure, in cycles) and the counterpart to HIT's one all-out set.
  Every user-visible string in both apps (settings, hints, programs, What's new, muscles text), the store listing
  in docs/ANDROID.md and a naming note in docs/TRAINING-MODES.md (which keeps crediting Dorian Yates and Lyle
  McDonald). Keys, stored settings (`dorian`/`lyle`), backups, fixtures and code names unchanged. Program
  templates: "HIT 4-day split", "Upper/lower (GBR)"; routines already started keep the name they were given.
- Native explanations: one overlay (Explain.kt, `AppState.explaining`; tap anywhere, OK or Back closes it). Tap
  a set's "≈ eff." or a trophy (exercise screen, history, day log); a "?" by the day's muscle chips (the chips
  still open Muscles), on Muscles and Statistics (effective reps per muscle), by Records' estimated 1RM and by
  the RIR chips. The effective-reps text explains 8 at failure ≈8 vs 10 of a possible 12 ≈3 (effective.ts).
- Settings: all three modes in one plain line each, before one is chosen (both apps), then the chosen mode's
  logging hint.
- Web: the explanations are not ported (no modal component there; native is the app in use).
- Verified on the emulator: Swedish Night (mode lines, "?" by muscle chips, RIR, badge, trophy), English Day
  (mode names, Records e1RM).

## 2026-11-15 — Q2a Small words (both apps)

- Counts say "1 exercise · 1 set" / "1 övning · 1 set": `tn(one, many, n)` in both apps (day summary, share
  summary, statistics, saved workouts, copy list, routines' days, delete-workout and save-workout texts).
- No trophy on an exercise's first-ever set (the first that isn't planned or a warm-up): it beat nothing. Done
  where trophies are shown — core `records_of` (`records::without_first`) and web `shownRecords` — so `recordIds`
  and the golden fixtures keep FitNotes' rule. The web's stored record cache got a version (`RECORDS_V` = 2):
  older entries are recomputed once. Record counts in the summary follow (a first-ever workout of equal sets
  shows no record).
- Graph: the measure and unit ("Estimated 1RM (kg)") over the y-axis labels, both apps.
- Placeholders in empty inputs: weight unit, "reps", distance unit, min / sec, "0" for after-failure reps.
- Found on the way: the app never showed starter categories / body measures in Swedish (`I18n.shown` looked up
  the exact name; the tables are lower case). Fixed for categories and measures; exercise names stay English
  (owner's choice), so the app's "gym English" checkbox is hidden (the setting stays stored).
- Review of #59: the keyboard inset is read through `derivedStateOf` (no App recomposition per animation frame).
- Verified on the emulator (English Day, Swedish Night): placeholders, "1 exercise · 1 set" / "1 övning · 1 set",
  no trophy on the first-ever set but on a heavier later one, graph caption "Estimated 1RM (kg)".

## 2026-11-15 — Q1 Gym-floor fixes (native; web: set Undo)

- Rest timer: while it runs it gets its own strip at the bottom — the content (tabs and stacked screens) ends
  above it instead of under it. Over a stacked screen (no tab bar) the pill moved down to 8 dp above the
  navigation bar; over the tabs it stays above the tab bar. No strip while the keyboard is up. After a save the
  new set is scrolled into view (only as far as needed), so it is never under the pill or below the fold.
- Keyboard: Enter on weight → reps (→ distance → min → sec), Enter on the last input (or after-failure reps,
  or the set comment) saves and hides the keyboard. Save/Clear moved right under the inputs (above "+ Add
  comment" · "Calculators", now one row), so Save shows with the keyboard open. The number inputs select their
  value on focus (as a browser does): Enter onto a prefilled reps box replaced, not prepended (the walkthrough
  test typed "9" into "12" → 912). After an Enter-save focus parks on the input card: `clearFocus()` moved it to
  the Back button, which then showed highlighted.
- Deleting a set shows "Set deleted. Undo" (puts the stored set back, same id). One-time hint above today's
  sets, "Tip: tap a set to change or delete it." (OK, or tapping a set, hides it for good; per device).
- Web: deleting a set shows Undo too (+ e2e). Not changed on the web: the timer pill (a fixed overlay over a
  scrolling page — the same reserve isn't a cheap change); the web form already saves on Enter.
- Verified on the Android 7.0 emulator (release build), English Day and Swedish Night: screenshots in the
  session's ux-notes/q folder (pill under the saved set; day buttons clear; Enter → reps → save; Undo).
- Gates: Kotlin 35 tests, lint 0 errors; APKs 3.6 / 4.2 MB, universal 7.1 MB; web 293 tests, initial JS
  23.0 KB, e2e 43/43, Lighthouse passed.

## 2026-11-12 — N4 Exercise screen (native)

- Core: `progress.rs` = progress.ts (metrics per type, daily series with load-mapped volume, ranges, rep-max
  table, best e1RM, bests incl. pace, workouts, niceScale with time steps) — Sonnet agent, 1,492 golden cases
  (src/lib/golden-progress.test.ts → progress.json). `exercise_progress(id)` (History + Records, by the real
  load) and `exercise_series(id, metric, range, today)`; `real_load` factored out of `records_of`.
- App: tabs Track | History | Graph | Records on the exercise screen; ExerciseProgress.kt (History: workouts
  newest first, trophies, open a day; Records: best e1RM, rep maxes, best values incl. pace); Graph.kt (Canvas
  port of LineChart.tsx: metric + range chips, niceScale axis, decimation, tap/drag readout, a11y summary).
  Two Sonnet agents for the UI. Fixed: Graph used java.time (Android 8+) — would crash on 7.x; now a civil-date
  function. Picker list padded above the navigation bar.
- Verified on the Android 7.0 emulator (release build): 3 days of bench → graph 114 / 114 / 117 e1RM, history
  with the right trophies, rep maxes 1–8, best e1RM 117 kg (97.5 × 6). APKs 3.0–3.6 MB, universal 8.2 MB.

## 2026-11-14 — N11 Cut-over (prepared; the owner signs and releases)

- Two build flavours: `next` (io.github.quoterg.ironnotes.next, "Iron Notes Next", the beta beside the TWA) and
  `stable` (io.github.quoterg.ironnotes, "Iron Notes", versionCode 100 / 2.0.0 — above the TWA's 2, so it installs
  as an update when signed with the TWA's key). The flavour can't be called `main` (clashes with the source set).
  `app_name` is a flavour resValue; the res strings files are gone.
- Release signing from `native/keystore.properties` (gitignored, never committed); without it (CI) release builds
  stay debug-signed for the size budget.
- Web move strings no longer name "Iron Notes Next" ("the Iron Notes app" / "the app"), so they hold after the
  cut-over; strings.json regenerated; e2e updated.
- CI: `assembleNextDebug assembleRelease lintNextRelease`, `testNextDebugUnitTest`; check-size.sh checks both
  flavours' APKs. CLAUDE.md / NATIVE.md commands updated; release steps in docs/NATIVE.md "Release".
- Review fixes (#56): a `stable` release build fails without the upload key (except CI or `-PdebugSignedStable`),
  and a missing keystore.properties key or store file gives a clear error — tested: no key → refused; missing
  keyPassword → named; a throwaway key → the APK is signed with it. Nits: check-size glob loop, namespace note in
  NATIVE.md, coldstart usage, comment wrap.
- Verified: both flavours build (arm64 4186 KB, v7a 3626 KB, universal 7067 KB each, in budget); aapt2 shows the
  packages, labels and version codes above; both install side by side on the Android 7 emulator and start
  (stable ~1.0 s cold, day log shown, no crash). Web: 293 unit, 43 e2e, build 23.0 KB, Lighthouse passing.

## 2026-11-14 — N10 Move data (web → native)

- Web: Settings → "Move to the Android app" (+ hint): the backup file (same as Export) handed to the share sheet with
  the Web Share API (files), where Iron Notes Next is offered; where files can't be shared it downloads with a toast
  to open it in the app. Strings en + sv; e2e (data.spec: the download fallback, file name and content).
- Native: MainActivity accepts ACTION_SEND (application/json) and ACTION_VIEW (content:// JSON), singleTop
  (onNewIntent when open); the file is read off the main thread; a confirm over everything ("moveIncomingQ": replaces
  this app's data, the browser's stays) → importBackupJson → routines/body/library/day reloaded, toast. Invalid →
  "notBackup".
- CI: all workflows pinned to ubuntu-24.04 (Playwright has no Chromium for ubuntu 26.04) — on #52, merged up.
- Review notes: #53 summary image off the main thread + share cache cleared; #54 Save waits for the superset info,
  Recent ordered by date then set order.
- Verified: emulator — a backup sent with ACTION_SEND while the app is open → confirm → restored (Imported Lift
  50 kg × 12 on the day). Web: 293 unit, 43 e2e, build 23.0 KB, Lighthouse passing.
- Review fixes (#55): the confirm swallows every touch and Back dismisses it (no Compose UI tests in the app:
  checked on the emulator — a tab tap under it does nothing); incoming files read with a 64 MB cap
  (`readTextCapped`, unit-tested; also Settings → Restore); `start()` cancels a running load and is awaited
  before a handed-over backup is read and before the "restored" toast; unexpected restore errors show
  `notBackup` (logged); web `moveToApp` stringifies once.
- Known gaps: a pending confirm is dropped on rotation / process death (the share has to be repeated);
  "Open with" from Downloads offers the app only when the file comes as `application/json` (some file
  managers say `application/octet-stream` — then use Share instead).

## 2026-11-14 — N9 Parity sweep (native)

- Audit (Sonnet, read-only): every e2e/*.spec.ts test against the native code → all OK except five gaps, closed by
  four parallel Sonnet agents: picker favourite star + Recent (core `recent_exercise_ids`) + saved workouts
  ("Add workout", `logRoutineDay`); supersets on the exercise screen (new sets join the day's group, Save jumps to
  the next member, rest only at the end of a round, chip bar; core `superset_of`, `next_in_superset`); per-set done
  tick (markDone / planned, `stampAt`); Delete all data (backup first via SAF, two confirms, core `delete_all` =
  fresh install); "Show as table" under the exercise and body charts. Extras: calendar cycle phases + legend (core
  `month_phases`), Statistics custom range (framework DatePickerDialog, to ≤ today).
- #52 review notes: `effective_of_with` reuses the caller's library/formula/body weights and skips planned sets;
  review groups by map; swaps only to existing exercises; custom ranges normalised; Latest guard on Muscles/DayMuscles.
- Baseline profile: not generated (needs an Android 9+ device/AVD with Macrobenchmark); Compose/AndroidX ship their
  own profiles via profileinstaller, and the owner's phone test showed fast cold starts. Budgets hold (below).
- Verified on the Android 7.0 emulator (release): bench + row grouped → saving bench jumps to Barbell Row under the
  superset bar, no rest timer mid-round. 103 Rust unit tests + all golden suites; app unit tests 29.

## 2026-11-14 — N8 Settings, body, imports, editors, tools, summary (native)

Four Sonnet agents in parallel (vertical slices, each with its own `api_*.rs`):
- Settings tab: every setting of the web (units, theme Auto/Day/Night in prefs, rest timer + notification, language +
  gym English, mode, diet, Lyle cycle, lighter week, plates editor, mark done, keep screen on, week start, formula),
  backup export/restore through the Storage Access Framework (web file names and texts), links (Programs, Review,
  Muscles, Manage exercises, Tools). api_settings.rs (clean plates, default plates).
- Imports: csv.rs + ironlog.rs ported (183 golden cases), api_import.rs (FitNotes CSV preview/import in one
  transaction, CSV export, Iron Log preview/import with diet phase), Imports.kt section in Settings.
- Body tab: body.rs ported (316 golden cases), api_body.rs (overview, detail with trend, add/rename/move measures,
  entries in user units), Body.kt + MetricSheet.kt (entries, Canvas chart with 7-day trend, undo).
- Editors/tools/summary: exercise editor (all fields, muscles, delete), category editor + manage mode in the picker,
  Tools (1RM + percent table, plate calculator, warm-ups; api_tools.rs), summary.rs ported (golden) + Summary screen
  (text and a PNG card shared via a FileProvider), workout duration on the day log.
- Fixed: tab labels shrink to fit ("Inställningar" broke mid-word); a duplicate RUN_UP_WEEKS between two agents.
- Verified on the Android 7.0 emulator: Settings renders; Svenska + Night → whole app in Swedish, Hologram theme;
  Body tab lists the measures and the add-measure form. 99 Rust unit tests + all golden suites, 26 app unit tests.

## 2026-11-14 — N7 Muscles, body map, statistics, review (native)

- Core: `effective_of` (effort.ts) shared; analysis.rs + review.rs ported (130 golden cases, golden-stats.test.ts);
  api_muscles.rs (`day_muscles`, `muscles_overview`: weeks, states, sessions, history, drill-down contributions +
  suggestions) and api_stats.rs (`stats_summary` per period incl. custom range, `review_data`, `swap_in_program`) —
  separate `impl IronCore` blocks so two Sonnet agents (vertical slices) didn't collide. #51 notes: the guide reads
  the last days/routines only in Dorian (with a program); push weeks start after RUN_UP weeks.
- App: DayMuscles strip on the day log (tap → Muscles), Muscles screen (goal line, body map on Canvas with tap
  regions + accessibility actions, bars with sessions, last weeks, drill-down with suggestions), Statistics (from
  the Calendar tab: periods, tiles, week bars, categories by sets/volume, effective reps per muscle, top exercises),
  Review (span chips, strength changes, soreness, swap chips → program) from the cycle-done hint.
- Verified on the Android 7.0 emulator (release): bench 100×8, 100×7, 90×9 → strip "Chest ≈17", body map
  chest/front delts/triceps, Statistics 1 workout · 3 sets · 24 reps · 2310 kg · ≈17 effective.

## 2026-11-12 — N6 Training modes on the logging screen (native)

- Core (Sonnet agents): `exercise_guide(id, date)` — Dorian targets per working set (gap/joint adjusted,
  snapped to plates, lighter week), Lyle target (run-up/push/gap/joint), readiness (first set of a muscle),
  too soon, swap day for "still sore", effective reps of the day's sets; `warmups_for`, `plates_for`;
  `exercise_feedback(id, date)` — trend, advice key + n, cause, lighter-week/new-cycle action, needs body weight.
- App: effort inputs (Dorian working/warm-up + reps after failure, lighter week RIR 1 + deload; Lyle RIR chips
  never prefilled), target line with the web's hints and plates per side, prefill from the target, next set's
  target after saving, warm-up chips, readiness chips (+ swap day), too-soon hint, joint-pain toggle with swap
  chips, effective-reps badges and day total, feedback card with its one-tap action, body-weight hint. JVM tests
  GuideTest (effortOf). Fixed: trophy label "Personal record" (was "New personal record!").
- Verified on the Android 7.0 emulator (release; mode set in the database — Settings come in N8): Dorian → "Set 1
  target: 100 kg × 9+ · 8 reps last time: beat it", warm-ups 50 × 10 / 75 × 6, save → "Set 2 target: 80 kg ×
  11+", effective reps 6; Lyle → "Week 1 of 6 (run-up) · Target: 100 kg × 9+", RIR chips; Pull Up without a
  weigh-in → body-weight hint. APKs arm64 3.8 MB, armeabi-v7a 3.3 MB, universal 6.4 MB.

## 2026-11-12 — N5 Calendar, routines, saved workouts, programs, day tools (native)

- Core (Sonnet agent): calendar.rs, groups.rs, routines.rs, programs.rs ported with 754 golden cases
  (src/lib/golden-plan.test.ts); IronCore: calendar_month, copy_sets, move_exercise, group/ungroup, delete_workout
  (+ undo via put_sets, comment restored), log_routine_day (full logRoutineDay: last time, Dorian progression and
  lighter week, Lyle run-up/push, plate snapping, supersets, program moves on), save_workout (new folder name
  from the app: t("myWorkouts")), program_templates / start_program (today from the app, Lyle cycle) /
  next_program_day. Record cache kept right through every write.
- App (two Sonnet agents): Calendar tab (dots per category, week start, month nav, tap → day), Copy sheet, day
  tools (save as workout, copy, reorder, superset/ungroup, share via ACTION_SEND, delete + undo), Routines tab,
  routine and routine-day editors (planned sets in user units, autosave), Save workout, Programs, DayPlan (cycle
  phase, the program's next day). Fixed: java.time in DayPlan/Programs (Android 8+) → Format.kt epochDay,
  daysBetween, weekdayOf (DatesTest).
- Default build = phone CPUs only (arm64, 32-bit ARM); x86_64 with -PrustAbis=x86_64; the Rust build clears old
  libraries first. Universal APK 8.7 → 6.3 MB; per-CPU 3.2–3.7 MB.
- Verified on the Android 7.0 emulator (release): log bench + squat → calendar dots; save as workout → "My
  workouts" / PushLegs; log it into tomorrow → planned 100 × 8, 140 × 5; delete workout → undo restores it.

## 2026-11-12 — #48 review fixes (N3)

- Core: record ids cached per exercise in `IronCore` (cleared on that exercise's set/exercise writes; all on
  body entries, measures, imports); body weights read once per call; `exercise_log` reuses its history.
- App (Sonnet agent): rest timer persisted (wall-clock end) and restored after process death (checked with
  kill -9 on the emulator: bar back, still counting); `setAlarmClock` when exact alarms aren't allowed (14+);
  JVM unit tests app/src/test FormTest (10, against the real core via JNA, CI step "App unit tests");
  derived exById/catById; Save guard; saveable state per stacked screen; channel names per language.

## 2026-11-12 — N3 Day log & logging (native)

- Core: `day()` adds record ids (real load via body weight, as state.ts `loadedSetsOf`), set count and volume
  (both dumbbells, no body weight); `exercise_log(id, date)` (the day's sets, last time, records); `next_order()`.
- App shell (App.kt, AppState.kt): top bar with the date nav (‹ Today ›, tap = today), swipe between days,
  floating tab bar (other tabs empty until their milestones), stacked screens with system back, toast with
  action; component kit (Ui.kt) mirroring styles.css; Format.kt (setText, weight, dayLabel, decimal comma).
- Screens by three parallel Sonnet agents: DayLog (cards, trophies, superset colours, summary), CommentScreen,
  Picker (search as the web's index incl. Swedish names and muscles, favourites, categories), ExerciseScreen
  Track (all 10 types, steppers, units, prefill, save/update/delete/clear, set comments, last time with copy +
  undo, record toast) and RestTimer (auto/ manual, ±15 s, bar; exact alarm → "Rest over" notification with
  sound/vibration, channels per timerSound; SCHEDULE_EXACT_ALARM — not USE_EXACT_ALARM, which Play reserves for
  alarm/calendar apps; inexact fallback).
- Verified on the Android 7.0 emulator (debug and shrunk release): start a workout → Chest → bench 100 × 8 →
  trophy, rest timer 1:30, notification fired (also with the screen off); squat 120 × 5 then 122.5 × 5 → "New
  personal record!" and the trophy moves. APKs 3.0–3.5 MB per CPU type, universal 8.1 MB (budget 9 MB; drop
  x86_64 from the universal build if it gets tight).
- Left for later milestones: day tools (reorder, supersets, share, delete, copy), DayPlan/DayMuscles, duration,
  targets/RIR/readiness/warm-ups/plates (N6), routines' planned sets (N5), new/edit exercise (N8), wake lock.

## 2026-11-12 — N2 Storage & backup (Rust)

- `store.rs` (Sonnet agent): SQLite via rusqlite (bundled), WAL; document-style tables (record JSON + indexed
  key columns, so backups round-trip losslessly and new optional fields need no migration); `meta` change log
  with tombstones (keys as db.ts `metaKey`, strictly increasing change time) for sync later; `user_version`
  migrations (refuses a newer database). Deletes cascade as db.ts (exercise → its sets, measure → its entries;
  category alone). 10k-set import 211 ms, `sets_of` 1.4 ms (debug build).
- `backup.rs` (Sonnet agent): validateBackup + cleanSettings + per-store validators (for sync), error messages
  as the web's; `muscles.rs` default/normalize; `seed.rs` starter library, DEFAULT_LOADS, default measures,
  `uid()`. Golden: src/lib/golden-backup.test.ts → backup/muscles/seed.json (1,039 cases).
- `api.rs`: the UniFFI surface — `IronCore` object (open/in_memory, seeds once like the web, settings, library,
  day, sets, routines, body, comments, backup JSON both ways) and `CoreError`. tests/roundtrip.rs: every valid
  web backup in the fixtures imports and exports equal (numbers by value), awkward floats bit-exact
  (serde_json `float_roundtrip`, which the backup agent flagged).
- Android: `Core` opens the database (app-private, no cloud backup); `I18n` = the web's `t()` over
  assets/strings.json, generated from the web tables by src/lib/native-strings.test.ts (fails when stale).
  lint.xml ignores NewApi in UniFFI's generated code only (it checks for java.lang.ref.Cleaner at run time and
  falls back to JNA's — verified on the Android 7.0 emulator).
- Sizes: release APK 2.6–3.1 MB per CPU type (SQLite + serde_json), universal 7.6 MB (budgets 6 / 9 MB).
  Emulator cold start unchanged (~510 ms).

## 2026-11-11 — N1b Logic port (Rust)

- Ported with two parallel Sonnet agents, each in its own files: effective, targets, lyle, cycle, volume, MUSCLES
  (training logic) and records (calc.ts remainder), load, tools (plates), feedback (weights & records).
  `model.rs` (serde types matching the web JSON) and the shared golden helpers were set up first.
- Golden fixtures: src/lib/golden-training.test.ts and golden-weights.test.ts (helpers in golden-fixtures.ts)
  → 9 new JSON files (~7,600 cases, 1.85 MB in all); tests/golden_training.rs and golden_weights.rs. Each agent
  mutation-checked its harness (8 deliberate breaks, all caught).
- JS semantics replicated: `Math.max/min` NaN and ±0 (`calc::js_max/js_min`, deduplicated), `|| 0` / `||`
  fallbacks, `slice(-0)`, Map insertion order, stable sorts with NaN comparators, strict `Date.parse` in
  targets' `daysBetween` vs lenient elsewhere (each as in its TS source).
- Known gaps: NaN inside set fields isn't covered (JSON turns it into null); minimal `Routine` types live in
  cycle.rs until routines are ported (N5). Nothing is exported over UniFFI yet (N3 adds what screens call),
  so the APKs are unchanged in size (1.2–1.4 MB per CPU type).

## 2026-11-11 — N1a Rust core & bridge

- `native/core-rs` (crate `iron_core`, UniFFI 0.32 proc macros): `calc` (oneRM, fmtTime, addDays with a
  civil-date algorithm, JS rounding) and `units` ported; replaces the N0 Kotlin `core` module.
- Golden fixtures: `src/lib/golden.test.ts` writes/checks `native/core-rs/tests/golden/*.json` from the web
  logic (`UPDATE_GOLDEN=1`); `tests/golden.rs` checks Rust against them (a deliberately wrong Epley fails it).
- Gradle: `cargoNdk` (arm64-v8a, armeabi-v7a, x86_64, NDK r28c, platform 24) → jniLibs; `rustHostLib` +
  `uniffiBindings` → Kotlin in build/generated/uniffi (bindings come from the host build: the Android libs
  are stripped and lose UniFFI's metadata). JNA 5.19.1 aar; R8 keep rules. ABI splits + universal APK.
- Sizes: release APKs 1.1–1.3 MB per CPU type, universal 2.8 MB (core 389 KB arm64, JNA 166 KB).
  Shrunk build verified on an Android 7.0 emulator: the first screen shows "100 kg × 8 ≈ 126.67 kg" from Rust.
- CI `native.yml`: rustup targets, cargo-ndk, NDK, `cargo test --locked`, build, lint, size; also runs on
  `src/lib/**` changes (golden fixtures).

## 2026-11-11 — N0 Native plan

- docs/NATIVE.md: what a native app buys Iron Notes (cold start, exact rest alarms, Health Connect; the
  food-database/SIMD/wasm points from the Iron Log review don't apply), Kotlin + Compose + SQLite with a
  pure-Kotlin core and golden fixtures shared with the TS tests, budgets, and the never-offline switch
  (side-by-side "Iron Notes Next", then an update over the TWA with the same key at parity).
- `native/`: Gradle project (AGP 8.11, Kotlin 2.2, Compose foundation only — no Material), `app`
  (`io.github.quoterg.ironnotes.next`, minSdk 24, no INTERNET permission, no cloud backup, Hologram/Daylight
  palette, first screen) + `core` (pure Kotlin; units ported with tests). Release APK 717 KB (budget 6 MB).
  `scripts/coldstart.sh` (median of `am start -W`), `scripts/check-size.sh`; CI workflow `native.yml`.

## 2026-11-05 — M21b Device sync

- `lib/pair.ts` ported from Iron Log (codes `IN1.`: compressed session descriptions; framing into ≤ 16 KB
  parts; `runSync` in 500-change batches; WebRTC data channel `iron-notes-sync`, no STUN/TURN, no server;
  `allowLocalAddresses`). Tests ported (pair.test.ts: codes, framing limits, batches, version, protocol abuse).
- Sync sheet (Settings → Sync): show a code / scan a code, answer, progress, result, errors; QR drawn with
  `uqr` 0.1.2 (lazy chunk); scanning with the browser's `BarcodeDetector` (Chrome on Android) — no
  zxing/WASM (the CSP stays strict) — else paste the code as text. "OK" reloads to show the merged data.
- Each device seeded its own starter library: incoming categories / exercises / measures with another id
  but the same name (and type) become per-device aliases (kv `syncAliases`, never synced) instead of
  duplicates; sets, routine items, body entries and exercises' categories are mapped to local ids; library
  stores are sent first. Deleting an aliased record elsewhere never deletes the local one.
- Sync-only database code in a lazy `lib/db-sync.ts` (initial JS 22.5 KB; db.ts keeps only the stamping).
- Checks: 255 unit tests, 39 e2e (new sync.spec: two contexts over real WebRTC, 1 500-set history,
  one bench press after sync; garbled/wrong-step codes refused), Lighthouse passes.

## 2026-11-05 — M21a Sync engine

- DB v5: `meta` store (`store:key` → `{ mt, del? }`); the upgrade gives every existing record (and the
  settings row) change time 1, so any real edit wins and records one device lacks still travel. Every
  write path in `db.ts` stamps its change in the same transaction (`stamp`, strictly increasing times);
  deletions leave tombstones; backup restore and CSV import stamp what they write; "Delete all" clears the
  log too (another device brings its data back at the next sync).
- `lib/sync.ts` (Iron Log's protocol): `summarize` (prunes tombstones older than 90 days), `changesFor`,
  `applyChanges` — newest wins, ties keep the local copy, incoming times capped 5 min ahead, every record
  through `SYNC_VALIDATORS` (the backup rules; `cleanSettings` factored out of `validateBackup`) and keyed
  correctly, else the whole batch is refused; unknown stores from a newer version skipped. Settings sync
  except device-local `lang`, `gymEnglish`, `keepScreenOn`, `restNotify`. Records cache cleared when sets
  or exercises change.
- Tests: two simulated devices (fresh modules + own IndexedDB): union, newer edit wins, deletions, settings,
  invalid/mis-keyed refused, clock cap, a real v4 database upgraded and synced.
- Checks: 245 unit tests, 37 e2e, initial JS 22.4 KB (+0.3: stamping in db.ts). Next: M21b pairing + UI.

## 2026-11-05 — M26 Session duration & workout summary

- Sets get `at` (ms) when logged as done (new set, planned set filled in, ticked); copies and imports
  carry none. `lib/summary.ts`: duration from the first to the last `at`, `fmtDuration`, `summaryOf`
  (sets, volume, effective reps, records of the day, muscles whose main session met the goal).
- Day log summary line: "· 52 min". Day tools → Share opens the Workout summary sheet: stats, goals met,
  exercises (best set); "Share as text" (share sheet, else clipboard) and "Share as image": a 1080 × 1350
  PNG drawn on a canvas with the theme's colours (share sheet with files, else a download). Canvas, not
  SVG: no `blob:`/`data:` in `img-src` needed, and PNG shares in every messenger.
- Checks: 242 unit tests, 38 e2e (new summary.spec), initial JS 22.3 KB, Lighthouse passes.

## 2026-11-05 — M23 Muscle body map & drill-down

- `BodyMap.tsx`: hand-drawn SVG, front and back (ellipses/rects, theme colours, no images); each muscle a
  focusable button "Chest: 24", coloured by `weekStatus` — the week's total against the session goal ×
  the mode's sessions a week (Dorian 1, Lyle 2): under / in / over; "trained" without a goal.
- Muscles screen: the map above the bars (also shown with nothing trained yet), a legend; tapping a muscle
  on the map or its bar opens a drill-down: `contributions` (per exercise, direct or half as secondary)
  and "Train it today" — exercises with it as the main muscle, favourites first, opening for today.
- Checks: 241 unit tests, 38 e2e (new bodymap.spec), initial JS 22.0 KB, CSS 4.8 KB, Lighthouse passes.

## 2026-11-05 — Update check on resume (owner's request)

- The "A new version is ready. Restart" bar (as in Iron Log) was there, but only a start noticed a new
  version — an installed app is usually resumed, not reloaded. Now coming back to the foreground (at most
  every 30 minutes) asks the worker to `check`: it fetches the app page, stores a new one with all its
  assets (`storeAppPage`, as at a start) and the bar appears; `registration.update()` checks sw.js too.

## 2026-11-05 — M30 Iron Log bridge (backup import)

- `lib/ironlog.ts`: reads an Iron Log backup (`format: 'iron-log-backup'`): body rows (weight 20–400 kg,
  body fat 2–75 %, waist 30–250 cm; others dropped), the profile's energy target and a maintenance
  estimate (Mifflin–St Jeor × activity, as Iron Log offers); `phaseOf` (< 90 % cut, > 105 % build);
  `planBodyImport` into Body weight / Body fat / Waist (by starter name, else the first of the kind),
  skipping dates already there; a missing measure is reported, not created.
- Settings → Your data → "Import from Iron Log (backup)": confirm with days, dates and the suggested
  diet phase; body entries written (`body-state.importIronLog`), body-weight cache and records refreshed,
  diet phase set. Energy intake itself isn't imported (it would need Iron Log's food data); live sync
  waits for M21 on both sides.
- Checks: 239 unit tests, 37 e2e (new ironlog.spec: import, phase → Cutting, re-import adds nothing),
  initial JS 22.0 KB, Lighthouse passes.

## 2026-11-05 — M28 Rest timer in the background & category defaults

- Spike (docs/REST-TIMER.md): no server-free way to schedule an alert ahead (Notification Triggers gone,
  service-worker timers stopped, silent audio steals music); shipped the page-side notification, native
  fallback (TWA intent → AlarmManager) written up for if the owner's phone test shows misses.
- Settings: "Notify when rest is over (also with the screen off)" asks for permission on the tap that
  turns it on. `timer.ts`: when rest ends and the page is hidden → `showNotification` via the service
  worker (tag `rest`, vibrate); `sw.js` focuses or opens the app on tap.
- Category editor: default rest; `restFor` = exercise's own → category's → setting. Validated in backups.
- Checks: 233 unit tests, 36 e2e (new rest.spec), initial JS 21.9 KB, Lighthouse passes.

## 2026-11-05 — M29 Swedish starter library & decimal comma

- Display-only translation instead of stable keys: stored names stay gym English (programs, FitNotes
  import/export, backups and duplicates checks all keep working, no migration); `exName`, `catName`,
  `metricName` (i18n.ts) show a starter exercise / category / body measure in Swedish from the pack's
  tables (lower-case English name → Swedish). A renamed or own exercise shows as stored. Setting (in
  Swedish): "Gym-English names for the starter exercises" (`gymEnglish` signal + `settings.gymEnglish`).
- Search matches the stored and the shown name ("flat barbell" and "bänkpress" both find it).
- `dnum` (units.ts): displayed numbers with a decimal comma in Swedish — weights and distances everywhere
  through `weight()` / `distance()`; inputs and CSV keep `num()` (dot).
- Checks: 229 unit tests (every starter name has a Swedish one), 35 e2e (language.spec: Swedish exercise
  name, "82,5 kg × 5"), initial JS 21.8 KB, Lighthouse passes.

## 2026-11-05 — M27 Cycle & block review

- `lib/review.ts`: per exercise first vs last session's best e1RM in the period (real load) with the trend
  over its sessions; readiness answers per muscle; `toSwap` (stalled, weaker, no progress over ≥ 3
  sessions, joint pain); `alternatives` (same main muscle and type, not in use, favourites first);
  `swapInRoutine`.
- Review sheet (`kind: 'review'`; Settings → "Review the cycle" / "Review the last weeks", and the "cycle
  finished" hint): This cycle (Lyle) or 4/6/8 weeks; Strength (first → last, ±%, sessions), effective
  reps per muscle per week with main sessions and "still sore n of m", and "Swap before the next cycle" —
  in the program's routine with one tap (every day), else the alternative opens.
- Checks: 225 unit tests, 35 e2e (new review.spec), initial JS 21.6 KB, Lighthouse passes.

## 2026-11-05 — M24 Plate badges & loadable targets

- `lib/tools.ts`: `snapToPlates` (closest loadable weight with the bar and plates, ties lighter, the bar for
  anything lighter; `up` = lightest loadable at or above — a weight increase never rounds back to the
  same weight), `plateConfig`, `roundsToPlates`, `snapperFor(ex, st)`.
- Setting "Round targets and warm-ups to my bar and plates" (Logging). Exercises round when they use the
  bar and plates: editor checkbox, default by name (barbell / squat / deadlift / hip thrust / close grip
  bench), total load only — no migration needed.
- Logging screen: Dorian and Lyle targets (increase → up; lighter week, gap, hold → nearest) and warm-up
  chips rounded; "Plates per side: 25 + 20" under the target. Routine days round the same way per mode.
- Checks: 220 unit tests, 34 e2e (new plates.spec), initial JS 21.5 KB, Lighthouse passes.

## 2026-11-05 — Statistics: effective reps (owner's question)

- `periodMuscles` (lib/volume.ts): per muscle over the period (direct + half the secondary share), main
  sessions, total effective reps, weeks in the period ("All" starts at the first workout).
- Statistics: "Effective reps" tile (≈ in Standard mode) and an "Effective reps per muscle" card (bars,
  per-week average, main sessions; button to the Muscles screen). Same numbers as the day log and Muscles
  (`effectiveOf`, load types included).
- Checks: 214 unit tests, 33 e2e, initial JS 21.4 KB, Lighthouse passes.

## 2026-11-05 — M25 Load types

- `lib/load.ts`: load type per exercise (total · per hand · body weight + added load · assisted), real
  load (body weight ± from the latest Body weigh-in on or before the day; the first one for earlier days;
  body weight + load without one = the added load, assisted = unknown), volume weight (both dumbbells; the
  added load only; assisted 0), `withRealLoad` read-only copies (`weight` = real load, `vol`) for
  calculations — the stored sets never change. `lib/load-defaults.ts` (lazy): starter defaults.
- Owner's picks: dumbbell 1RM/records per hand, volume × 2; without a body weight the added load counts and
  the logging screen says so; starter exercises switch only where no load type is stored (one-time flag
  `loadsMapped`). Dips/Pull Up/Chin Up/Push Up become weight-and-reps (old sets read as + 0 kg).
- Uses: records (state), day-log volume, Statistics volume and 1RM, graphs/records tabs, effective-reps
  estimates (logging screen, day log, Muscles), feedback trend. History and set rows show what was typed:
  "15 kg/hand × 10", "BW + 20 kg × 8", "BW × 12", "BW − 25 kg × 8". Targets step the entered number.
- Editor: Load select (for weight types, and reps-only exercises → body weight/assisted adds the weight
  field). Backups validate `load`. Body entries reset the body-weight cache. Body-weight routines keep
  3 × 10 as their default plan.
- Records of body-weight exercises are re-ranked after the migration and rebuilt after any weigh-in.
- CSV (FitNotes format) has no load column: export writes the typed weight and import reads it as total,
  so per-hand and body-weight work round-trips as typed but with a total load type (backups keep it).
- Checks: 212 unit tests, 32 e2e (new load.spec), initial JS 21.4 KB (+0.8: load helpers the day log
  needs, set text, migration hook, body-weight cache), Lighthouse passes.

## 2026-11-05 — Gym QoL (PR #27)

- Exercise search also matches category and muscles (primary before secondary), in every loaded language
  (`allLabels`: English always, Swedish when its pack is loaded — no extra download); the folded index is
  built once per library/language change (`searchIndex`), a keystroke only matches (`searchIndexed`).
- "Last time" sets show their effort and copy into the form on a tap (Undo restores what was typed).
- Calculators get the set's reps too (1–15; longer sets keep the default 5).
- Statistics: "Most trained exercises" rows open the exercise (for today).

## 2026-11-05 — M11 Languages (Swedish)

- `src/lib/lang/sv.ts`: every string (first screen and later screens) and the exercise-type names in
  Swedish; a lazy chunk (7.2 KB gzip). `sv.test.ts`: same keys as English, same placeholders.
- `i18n.ts`: `lang` signal, `setLang` (loads the pack, sets `<html lang>`, remembers the last language as a
  startup hint), `detectLang` (sv, and Norwegian, → Swedish; else English), `locale()` → sv-SE for dates.
  `t()` reads the pack first, then English.
- Startup loads the hinted pack alongside the database, before the first render; `settings.lang` (Auto ·
  English · Svenska, validated in backups) wins. All 17 `toLocale…String(undefined…)` dates follow it.
- Exercise and category names are the user's data and stay as stored (starter library in gym English).
- Checks: 199 unit tests, 30 e2e (new language.spec), initial JS 20.6 KB, Lighthouse passes.

## 2026-10-29 — M12a Android project

- `android/twa-manifest.json` (package `io.github.quoterg.ironnotes`, host iron-notes.pages.dev, start `/`,
  Hologram colours, maskable icon, "Add exercise" shortcut, minSdk 24, key alias `ironnotes`) and the
  project generated by `bubblewrap update`; `./gradlew assembleRelease` builds an unsigned APK here.
  Keys and build outputs are git-ignored.
- `pnpm assetlinks` (scripts/assetlinks.mjs) writes `public/.well-known/assetlinks.json` from the
  manifest's fingerprints (refuses without one); Vite copies `.well-known` into dist (checked).
- docs/ANDROID.md: upload key, build, Digital Asset Links check, Play App Signing, store listing, data
  safety (no data collected or shared: no server, no analytics, no third-party requests).
- No app code changed: checks as M20.

## 2026-10-29 — M20 Programs

- `lib/programs.ts`: templates as data — Dorian 4-day split (Chest & biceps, Legs, Delts/traps/triceps,
  Back & rear delts; one all-out set per exercise) and Lyle's GBR (Lower/Upper; 3 × 6–8 main, 2 × 10–12
  secondary, 2 × 12–15 arms), both Mon/Tue/Thu/Fri. `buildProgram` matches the library by name, sets Lyle's
  rep ranges only on exercises without one, reports missing exercises; `isTrainingDay` by weekday.
- Programs sheet (Settings → Programs): start a template (confirm if a program exists) → routine folder,
  mode, program with its weekdays, and for Lyle a cycle unless one is running; "Your program": routine
  folder + training-day chips. The program select moved here from Settings.
- Day log: on a rest day of the schedule "Rest day in your program." with the next workout as a secondary
  button; the rotation continues after missed days (next after the last one logged).
- Checks: 195 unit tests, 28 e2e (new programs.spec), initial JS 20.3 KB, Lighthouse passes.

## 2026-10-29 — M19 Feedback & readiness

- `lib/feedback.ts`: sessions per exercise (best working-set e1RM per date; no warm-ups, lighter week,
  plans; readiness kept), trend (weaker = down twice; stalled = no new best in two; tolerance 0.5 %),
  cause of getting weaker in the design's order (gap > 10 days → inconsistent; cutting by setting or body
  weight falling ≥ 0.5 %/week; only this exercise; else real fatigue), body-weight weekly rate.
- Logging screen (Dorian/Lyle): "Recovered?" chips before a muscle's first set of the day (saved on that
  set as `sore`); still sore → Dorian: the program's next workout without those muscles ("Log … instead"),
  else train other muscles; Lyle: one set fewer. Joint-pain chip on the exercise (`joint`): no weight
  increase while flagged, "Swap: …" chips for exercises with the same main muscle (they start from their
  own history). Long gap (> 10 days): Dorian last weight, no rep target; Lyle a run-up week 2 session.
- `Feedback.tsx`: card when weaker or stalled (Lyle compares only push weeks): the cause and the mode's
  lever, with "Start a lighter week" / "Start a new cycle today" for real fatigue. Reads body weight and 4
  weeks of other exercises only when there is something to say.
- Settings: diet phase (Building · Maintaining · Cutting). `sore`, `joint`, `diet` validated in backups.
- Checks: 190 unit tests, 27 e2e (new feedback.spec), initial JS 20.2 KB, Lighthouse passes.

## 2026-10-29 — M18 Mesocycles

- `lib/cycle.ts`: phase of any day (Lyle run-up / push by cycle week; Dorian lighter week of 7 days),
  lighter-week sets and targets (90 % rounded down to the step, same reps to aim for), `progressing`
  (not planned, not `deload`), next program workout (after the last one logged from it, wrapping).
- Dorian lighter week (Settings): sets are saved with RIR 1 and `deload: true`; targets and routine days
  use the last normal session (never a lighter week's), so progression resumes where it was.
- Program (Settings, any mode): a routine folder whose workouts rotate; `logRoutineDay` records the last
  one; the day log's quiet lazy `DayPlan` shows the phase ("Week 2 of 6 (run-up)", "Lighter week") and, on
  an empty day, "Next: Push A (My workouts)".
- Calendar: a coloured line under days in the cycle (run-up / push / lighter week) and a legend.
- Lyle cycle length was already changeable mid-cycle (M17); its deload is the next cycle's run-up.
- Checks: 181 unit tests, 25 e2e (new cycles.spec), initial JS 20.2 KB, CSS 4.6 KB, Lighthouse passes.

## 2026-10-29 — M17 Lyle progression

- `lib/lyle.ts`: cycle week from the start date; rep range per exercise (top default 12, bottom top − 4);
  best weight for the range from working sets before the cycle; targets for the whole exercise: run-up
  weeks 1–2 at 82.5 % / 92.5 % of that best (rounded down to the step) × top, stop 2–3 / 1–2 short; push:
  last session's first working set at the top with RIR ≥ 1 → + one step, reps from the bottom; at the top
  with RIR 0 or unknown → hold; below the top → same weight, one more rep. No cycle → push rules.
- Settings (Lyle): "Cycle: Week n of N (run-up/push)", length 6/8 (changeable mid-cycle, start kept),
  "Start a new cycle today"; finished cycle → hint on the logging screen. `settings.cycle` in backups.
- Logging screen (Lyle): target line with week and reason, form prefilled for the first set. Routine days
  in Lyle mode: working sets at the target, warm-ups dropped.
- Exercise editor: bottom of rep range (`repBottom`, integer ≥ 1 in backups).
- Checks: 175 unit tests, 23 e2e (new lyle.spec), initial JS 20.1 KB, Lighthouse passes.

## 2026-10-29 — M15 Effective reps per muscle

- `lib/volume.ts`: goals per mode (Dorian 20, in range to 30; Lyle 20–40; Standard none), per-session
  muscle totals (direct, indirect at 0.5, main session ≥ half the goal), week starts by setting, per-week
  totals with main sessions.
- `effort.ts` (lazy): effective reps of any sets, estimates from each exercise's best e1RM over its cached
  history (warm-ups excluded) — same numbers as the logging screen.
- Day log: quiet lazy `DayMuscles` under the summary — `Chest 26/20` (status colour), `Triceps +8 extra`;
  tap → Muscles. Indirect-only muscles only on the Muscles screen.
- Muscles sheet (Settings → Training mode → Muscles, or the day chips): this week's bars per muscle with
  main sessions (weekday + reps, coloured vs goal), last 8 weeks as mini bars. One `setsBetween` read.
- Checks: 166 unit tests, 22 e2e (new volume.spec), initial JS 20.1 KB, CSS 4.4 KB, Lighthouse passes.

## 2026-10-29 — M16 Dorian progression

- `lib/targets.ts`: dynamic double progression per working set (n-th working set against last time's
  n-th; reps + 1 to beat until the top, then that set's weight + the exercise's step and no rep target;
  body-weight sets keep adding reps), warm-ups 50 % × 10 / 75 % × 6 rounded down to the step, too-soon
  check (main session — direct effective reps ≥ 10 — less than 5 days earlier; extra work ignored).
- Logging screen (Dorian HIT): "Set n target: 102.5 kg" / "80 kg × 11+" with the reason; the form is
  prefilled with the target and moves to the next set's target after each working set (reverse pyramids);
  warm-up chips until the first working set; "Working set" after warm-ups restores the target; hint card
  when a primary muscle had a main session in the last 4 days (one `setsBetween` read per screen).
- Routine/saved-workout days in Dorian HIT start from progressed sets; last time's warm-ups stay warm-ups.
- Exercise editor: "Top of rep range" (default 12; e.g. 15 for legs). Validated in backups.
- Checks: 160 unit tests, 21 e2e (new dorian.spec), initial JS 20.0 KB, Lighthouse passes.

## 2026-10-28 — M14 Modes & effort input

- Plan (PR #16): Phase 2 rewritten — goal "better than RP Hypertrophy"; Dorian HIT (dynamic double
  progression) and Lyle (GBR cycles, 6 weeks = 2 run-up + 4 push); load-based effective reps; feedback
  that finds the cause first. M5d folded into M16/M17.
- `lib/effective.ts`: effective reps per set (R = reps + RIR; R ≤ 8 every rep, 9 → last 6, ≥ 10 → last 5;
  reps after failure count fully), RIR estimated from the best e1RM (Standard mode, shown "≈"),
  per-muscle totals (secondary 0.5, direct vs indirect), main session ≥ half the goal.
- Settings → Training mode. Sets store their effort (`rir`, `after`, `warmup`), so switching modes never
  changes what old sets count. Dorian: Warm-up / Working set + "Reps after failure" (working sets RIR 0).
  Lyle: RIR chips 0–5+, remembered from the last set. Each set shows "n eff.", the day's total above.
- Checks: 151 unit tests, 20 e2e (new modes.spec), initial JS 19.9 KB, Lighthouse passes.

## 2026-10-28 — M5c Saved workouts

- Day tools → **Save as workout**: name + folder (the routines are the folders; "My workouts" is created
  when there are none). Stores the day's exercises in order with sets × reps (distance/time for those
  types) and supersets — no weights (owner's choice).
- **Add exercise** shows **Workouts** at the top (and in search results); one tap puts the whole workout
  on the day as planned sets. Weights come from the exercise's last workout **set by set** (set 1 from
  last time's set 1 …), so a reverse pyramid keeps its shape (`lastWorkoutSets`: two indexed reads).
- A workout's supersets become fresh groups each time it's logged (or join the exercise's superset of
  that day). Item groups validated in backups.
- Checks: 128 unit tests, 18 e2e (new: save → add from the picker), Lighthouse 100/100/100, initial JS 19.9 KB.

## 2026-10-22 — M13 Muscle map

- 15 muscle groups (chest, front/side/rear delts, lats/upper back, traps, lower back, biceps, triceps,
  forearms, quads, hamstrings, glutes, calves, abs). Each exercise: primary (target) and secondary
  (helping) muscles. How much a secondary muscle counts is a Phase 2 decision (owner's question 2).
- Starter library mapped; existing installs get the same mapping once by exercise name (never over an
  exercise that already has muscles). Editor: tap a muscle to cycle none → primary → secondary.
  Exercise screen shows "Chest (+ Front delts, Triceps)". Validated in backups.
- Checks: 113 unit tests, 17 e2e, initial JS 20.0 KB.

## 2026-10-22 — M10b Picker & polish

- Picker: ★ on every exercise row; Favourites and Recent (last 8 exercises logged, one bounded reverse walk
  of the date index) at the top of the start view.
- What's new: `src/changelog.ts`; after an update the entries newer than the last one this device saw are
  shown once; a first install just records the latest (nothing was missed).
- Checks: 109 unit tests, 16 e2e (new: favourites/recent; what's new once after an update, never on a
  first install), initial JS 19.9 KB.

## 2026-10-22 — M10a Calculators

- Calculators (exercise screen → Calculators with the weight prefilled, or Settings): estimated 1RM with a
  % table for 1–12 reps (Epley/Brzycki setting); plates per side drawn as blocks, with what can't be loaded;
  warm-up sets (bar, ~40/60/80 %) rounded down to what the plates can load.
- Own bar and plate sizes per unit (Settings stores them with their unit; kg and lb defaults otherwise),
  validated in backups.
- Keep the screen on while an exercise is open (Wake Lock; setting; re-taken when the app returns).
- `lib/tools.ts` (tested); the Tools sheet is a lazy chunk.
- Checks: 107 unit tests, 14 e2e (new calculators flow), initial JS 19.2 KB.

## 2026-10-22 — M9 Data

- **FitNotes CSV import** (Settings → Your data): FitNotes' columns (Date, Exercise, Category, Weight,
  Weight Unit, Reps, Distance, Distance Unit, Time, Comment — taken from a FitNotes CSV parser, since
  FitNotes documents none) and the older "Weight (kgs)" header form; kgs/lbs, km/mi/m/ft/yd, h:mm:ss.
  Exercises/categories matched by name, new ones created with a type inferred from the columns used.
  A summary to confirm first; sets already stored are skipped (re-importing is safe); one transaction.
- **CSV export** in the same layout, in the user's units (round-trips with the importer, tested).
- Storage status ("persistent" or "may be cleared") with "Keep my data" (`navigator.storage.persist`).
- **Delete all data**: a backup downloads first; then a first start again (starter library, measures).
- Checks: 101 unit tests, 13 e2e (new: import, re-import, export, delete all), initial JS 19.1 KB.

## 2026-10-22 — M8 Analysis

- Statistics (Calendar → Statistics): week / month / 3 months / year / all / custom range. Totals
  (workouts, sets, reps, volume, time, distance), workouts per week (hand-written SVG bars, average),
  categories by sets or volume (bars in category colours), most trained exercises with the best
  estimated 1RM and its change from the period's first to last workout day.
- One index-range read of the period's sets; `lib/analysis.ts` summarises in one pass (tested), skipping
  planned sets and sets of deleted exercises.
- Bug fix: switching day showed the previous day's buttons until the new day loaded, so a quick tap could
  land on what replaced them (found by a screenshot script hitting "Copy a previous workout"). The log
  now shows nothing until the shown day's sets are loaded (`dayLoaded`).
- Checks: 94 unit tests, 12 e2e (new statistics flow), initial JS 18.9 KB, Lighthouse 100/100/100.

## 2026-10-22 — M7 Body tracker

- Body tab: body weight, body fat, waist, chest, arms, thighs, neck (seeded once; deleting them keeps
  them deleted) and the user's own measures (weight / percent / length / number). Each shows its latest
  value, the change since the entry before and its date.
- Measure screen: add a value for any date (decimal comma ok; the last entry of a date counts), graph
  with a 7-entry trailing trend for body weight (the chart gained an optional trend line), entries list
  (30 at a time) with delete, rename, delete the measure with its entries.
- Units follow the setting: kg/lb, cm/in (with lb), %.
- DB v4: `metrics` and `body` (index `metric`) stores; lazy `body-state.ts`; included in backups
  (optional, validated per row).
- Checks: 88 unit tests, 11 e2e (new body flow), initial JS 18.9 KB (+0.4: the Body tab label and lazy view).

## 2026-10-21 — M6b Lean start

- Later screens' strings are a lazy chunk (`lib/strings-later.ts`, 1.9 KB) loaded with any lazy screen
  (`lazy.tsx`); `i18n.test.ts` fails if first-paint code uses a string that isn't in the core table.
- Workout operations (copy, reorder, supersets, delete, routines) moved from `state.ts` to a lazy
  `workout.ts`; the log loads it on the first tap (it's also prefetched with the screens that use it).
- The day's tools bar is a quiet lazy part (`DayTools.tsx`; `lazyView(…, { quiet: true })` renders
  nothing until loaded).
- Initial JS 20.9 → 18.3 KB gzip. Lighthouse 100/100/100.

## 2026-10-21 — M6 Supersets

- Day tools → "Superset": pick exercises, "Make superset" pulls them together at the first one's place;
  grouped cards get a coloured edge and label; "Ungroup" (a group with one member left dissolves).
  Reorder moves a superset as one unit.
- Exercise screen: a rotation bar of the superset's exercises; Save goes on to the next exercise
  without a rest timer, the round's last one starts the timer and returns to the first.
- Data: optional `group` id on the sets (all sets of an exercise on that day); new sets inherit it;
  copies keep it; validated in backups. Pure helpers in `lib/groups.ts` (tested).
- Checks: 66 unit tests, 9 e2e (new superset flow). Initial JS 20.9 KB → M6b to slim it.

## 2026-10-21 — M5b Routines

- Routines tab: routines with days; each day lists exercises with a plan (sets × reps, optional
  weight/distance/time for all sets), reorder/remove exercises, rename/reorder/delete days.
- "Log to <day>": the day's exercises become **planned sets** (`done: false`) after anything already
  logged; open weights come from the exercise's last done set. Planned sets show greyed with a tick box,
  "Save" fills the next planned set (marks it done), and they're left out of records, history, graphs and
  "last time" until done.
- DB v3 `routines` store (loaded only when the Routines tab opens); routines included in backups
  (optional field: older backups still restore; validated per row).
- Checks: 59 unit tests, 8 e2e (new: routine build → log → fill), initial JS 19.3 KB.

## 2026-10-21 — M5a Workout tools

- Copy a previous workout (or chosen exercises) into the shown day: recent workout dates from one
  `prevunique` key cursor, their sets from one range read; copies get new ids and order, no comments.
- Reorder exercises in a day (↑ ↓): the day's sets get new order keys in the day's own key range,
  each exercise keeps its set order, so records don't change.
- Delete a whole workout (sets + comment, one transaction, set count in the confirm).
- Share a workout as text (`navigator.share`, else clipboard).
- Performance (open since the M1 review): DB v2 `records` store caches record-holding set ids per
  exercise; opening a day reads those instead of each exercise's whole history. Recomputed after every
  write, cleared by restores, deleted with the exercise; filled lazily for older installs.
- Checks: 54 unit tests (incl. a v1 → v2 upgrade test), 7 e2e, initial JS 18.5 KB.

## 2026-10-21 — M4 Calendar

- Calendar tab: month grid (Monday or Sunday first — new setting), up to 4 category-coloured dots per
  day, today outlined, tap a day to open it in the log, ‹ › months, "This month", workouts count.
  One IndexedDB index-range read per month (`setsBetween`); lazy chunk 1.3 KB.
- PR #3 review nits: whole-second steps for time/pace axes (`TIME_STEPS`), Set for drawn dots,
  indentation. Toasts moved above the rest timer (they covered titles).
- Checks: 49 unit tests, 6 e2e (new calendar test), initial JS 17.4 KB.

## 2026-10-21 — M3 Exercise history, graphs & records

- Exercise screen tabs Track · History · Graph · Records (segmented control, Iron Log style).
- History: workouts newest first (20 at a time), trophies and comments, tap a day to open it.
- Graph: 10 measures by type (est. 1RM, max weight/reps, workout volume/reps, max/total distance and
  time, best pace) × 1 m / 3 m / 6 m / 1 y / all; hand-written SVG like Iron Log's LineChart
  (≤ 120 dots drawn, nearest-point readout on touch/keyboard, table view).
- Records: best estimated 1RM (Epley/Brzycki — new setting), rep maxes 1–15, best values per field
  incl. fastest pace.
- `src/lib/progress.ts`: single-pass functions over the cached, sorted history; 11 unit tests.
- Bug fix (from M1): the late "start from last time" prefill overwrote what the user had already typed
  when the history loaded slowly — it now fills only empty fields (`fillEmpty`, tested). Found via
  screenshots: 90 × 5 was saved as 80 × 5.
- Checks: 44 unit tests, 5 e2e (new: history/graph/records), Lighthouse 100/100/100, initial JS
  17.2 KB (new strings; tab code is in the lazy exercise chunk, 6.3 KB).
- Still open (perf, from the M1 review): persist per-exercise rep maxes so a heavy day doesn't read
  every exercise's full history on open.

## 2026-10-21 — M2 CI & hosting

- Repo `Quoterg/iron-notes` (private; creating a public repo was blocked by the permission check —
  the owner can switch: `gh repo edit Quoterg/iron-notes --visibility public --accept-visibility-change-consequences`).
- CI (`.github/workflows/ci.yml`) green on PR #1. Deploy workflow for Cloudflare Pages after CI on main.
- `_headers` generated from `src/csp.ts` at build (tested): CSP as a real header with `frame-ancestors 'none'`.
- Research + design draft for the HIT modes: docs/TRAINING-MODES.md.

## 2026-10-21 — M1 Foundation

Done (see ROADMAP M1 for the feature list).

Checks (all passing locally):
- `pnpm test`: 25 unit tests (records/rep-max rule, 1RM, dates, units, IndexedDB, backup, CSP hash).
- `pnpm build`: initial JS 16.6 KB gzip (budget 30), CSS 2.9 KB (budget 8).
- `pnpm e2e`: 4 tests on emulated Moto G4 with 4× CPU throttle (log + records + edit + reload +
  offline; new exercise of another type + search; theme + units; no CSP violations).
- `pnpm lighthouse`: performance 100, accessibility 100, best practices 100 (3 runs).

Review fixes (PR #1): seed the starter library only once (`kv.seeded`); per-row backup validation
before anything is written (version, ids, ISO dates, numbers, known types/units) with tests; set count
in the delete confirm; the current data is downloaded before a restore; the exercise history cache is
updated in place after a save (no re-read/re-sort); backup code moved out of the first-paint bundle.
Deferred performance items (for M3): persist per-exercise rep maxes so opening a heavy day doesn't
read every exercise's full history; `Log` re-renders all groups on any signal change.

Notes:
- Stack, CSS tokens, service worker, nav stack, lazy screens and CSP setup are taken from Iron Log
  so both apps look and behave alike.
- Records: a set holds a record when it is the first set with the heaviest weight for its rep count
  and no set with more reps was at least as heavy (so 110×5 removes the trophy from 110×4 and 100×5).
- CI workflow is in `.github/workflows/ci.yml` but there is no GitHub repo yet.
