# Training modes and effective reps — design

**Names in the app** (owner 2026-11-15): the modes are called **HIT** (Dorian HIT below) and **Volume** /
"Volym" (Lyle effective reps below). This design keeps the source names, crediting Dorian Yates and Lyle
McDonald; code, stored settings and backups keep `dorian` / `lyle`.

Status: **owner's direction set 2026-10-28**, answers to the first questions folded in the same day;
details marked *open* are still to confirm. Phase 2 milestones in [ROADMAP.md](ROADMAP.md).

## Goal: better than the RP Hypertrophy app, fast on old phones

RP Hypertrophy (the reference) runs 4–6-week mesocycles with an automatic deload week; after a session
you rate pump, soreness, joint pain, effort and performance, and next week's sets and weights are
adjusted from that. Reviews praise the feedback-driven volume and deloads and criticise: web-only (no
offline), ~$35/month, an opaque algorithm, sets added on a fixed schedule rather than from performance,
no allowance for missed sessions or faster recovery, mesocycle length fixed once started, and volume
that tends to run too high. Iron Notes aims to do what it does, better:

| | RP Hypertrophy | Iron Notes |
|---|---|---|
| Runs | Web app, online, subscription | Offline PWA, free, no account, fast on old phones |
| Volume | Sets per muscle, fixed add-a-set schedule | **Effective reps per muscle** against the mode's goal; sets follow from it |
| Effort model | One generic scheme | Two coherent modes: **Dorian HIT** (failure) and **Lyle effective reps** (RIR) |
| Progression | Algorithm, not shown | Per-mode rules, every suggestion says *why* ("12 reps last time → +2.5 kg") |
| Feedback | Pump, soreness, joints, workload | Same quick ratings per muscle, used visibly (shown what it changed) |
| Readiness | Ignores missed sessions | Missed session / long gap / slow recovery adjust the next targets |
| Mesocycles | Fixed length once started | Length changeable mid-cycle; deload when due or on request |

## The two modes

### Dorian HIT (Dorian Yates' "Blood and Guts")

- Each muscle about **once a week**; 1–2 warm-ups (≈50 % / 75 %, far from failure), then **one all-out
  set per exercise** (or the owner's reverse pyramid), taken to failure and beyond (forced reps,
  rest-pause, drop sets).
- Goal ≈ **15 effective reps per muscle group per session** (the session that trains it directly;
  see [Per muscle group](#per-muscle-group)): three all-out sets — which is what Dorian did per body
  part. (20 on the scale used until 2026-12, for the same three sets.)
- **Progression: dynamic double progression.** Each working set has its own target; reps go up until
  the set reaches **12**, then *that set's* weight goes up one step (exercise increment). After a weight increase there is
  no rep target — the set goes to failure anyway, and whatever it got becomes the target to beat next
  time. Sets progress independently (a reverse pyramid's top set and back-off sets move at their own
  pace).

### Lyle effective reps (Lyle McDonald)

- Each muscle about **twice a week**; sets stopped **0–4 reps short of failure**, logged as RIR.
  Goal **20–40 effective reps per muscle group per session** (Lyle: "24 to 30 or so" per workout).
- **Progression: Lyle's cycle** (Generic Bulking Routine FAQ). Cycle length **6 weeks by default**
  (2 run-up + 4 push, confirmed), changeable; Lyle's own GBR is 8 (2 + 6). The coaches Lyle puts in the same
  "progressive tension overload" family use similar blocks: DC Training (Dante Trudel) 6 weeks
  "blast" + 2 "cruise", HST (Bryan Haycock) ~8 weeks of 2-week steps.
  - **Run-up** (weeks 1–2): start submaximal — about 80–85 % of the best weight for the rep range in
    week 1, 90–95 % in week 2 — sets well short of failure.
  - **Push** (weeks 3+): add weight when the **first set reaches the top of the rep range with 1–2
    reps to spare** (RIR ≥ 1); if those reps were a grind (RIR 0), keep the weight; with no RIR logged,
    keep it and ask for one. Progress is anchored to the last session, not the previous best: week 3
    starts one step above week 2's ~92.5 % and climbs back past the old best during the push weeks. Steps: 2.5–5 lb
    (≈1–2.5 kg) big lifts, 1–2.5 lb (≈0.5–1 kg) small ones — the exercise's increment.
  - **Between cycles**: the next cycle's run-up *is* the recovery (Lyle rejects separate
    "deconditioning" weeks and 3-on/1-off as relics); change exercises and/or rep ranges here if wanted,
    never within a cycle. Typical ranges: "tension" sets 6–8 and "fatigue" sets 12–15 (GBR: 6–8 sets,
    40–70 total reps per muscle per workout), main lifts 6–8, secondary 10–12, isolation 12–15.

## Effective reps (both modes)

Besides plain logging (FitNotes-style "Standard" mode), Iron Notes tracks **effective reps** — how
much each set does for growth, given how near failure it was, with a hard set as 5 — per **muscle
group**, against a goal per session.

| | **Dorian HIT** | **Lyle effective reps** |
|---|---|---|
| Effort | Every working set to failure (and beyond: forced reps, rest-pause, drop sets) | Sets stopped 0–4 reps short of failure, logged as RIR |
| Effective-rep goal per muscle per session | **~15** (3 hard sets; was 20 on the old scale) | **20–40** (about 5–9 sets at 2 RIR) |
| Volume | 1 all-out set per exercise, 2–4 exercises per muscle | 6–8 sets per muscle (4–6 to failure *or* 8–10 at ~2 RIR) |
| Warm-ups | 1–2 per first exercise (≈50 % and 75 %, far from failure), count 0 | Normal warm-ups, count 0 |
| Reps | Upper body 6–10, legs 10–15, calves 10–12 | Tension 6–8, fatigue 12–15 |
| Frequency | Each muscle once every ~7 days (4-day split) | Each muscle about twice a week |

## Effective reps per set

Revised 2026-12 (E1). The first version followed Lyle McDonald's description literally: every rep of a
≤ 8RM set counted, only the last 5 of a lighter one, and 5+ RIR counted 0. That made 8 reps to failure
worth 60 % more than 12, and 10 reps at 4 RIR worth 1. Trials don't show either, so the unit is now
**"a hard set is 5"** and the rest follows from measured differences.

```
effective = min(reps, 5) × max(0, 1 − 0.06 × RIR)  +  0.5 × reps after failure      (to one decimal)
```

| Set | Effective reps | Before |
|---|---|---|
| 5, 8, 12 or 30 to failure | **5** | 5, 8, 5, 5 |
| 3 to failure | 3 | 3 |
| 8 reps, 1 RIR | 4.7 | 6 |
| 8 reps, 2 RIR | 4.4 | 3 |
| 10 reps, 4 RIR | 3.8 | 1 |
| 10 reps, "5+" RIR | 2.6 | 0 |
| 10 reps, 17+ RIR (estimated) | 0 | 0 |
| warm-up set | 0 | 0 |
| 8 to failure + 3 rest-pause + 2 forced | 7.5 | 13 |

Why each number:

- **The same for heavy and light.** Sets to failure with ≤ 8, 9–15 and > 15RM gave no detectable
  difference in growth ([Lopez 2021](https://doi.org/10.1249/mss.0000000000002585), 28 studies). Sets of
  fewer than 5 reps count their reps: our cautious assumption, not a measured slope. Extremely light
  loads (~20 % of 1RM) did worse ([Lasevicius 2018](https://doi.org/10.1080/17461391.2018.1450898));
  not modelled, since nobody logs 70-rep sets.
- **6 % per rep in reserve.** [Robinson 2024](https://link.springer.com/article/10.1007/s40279-024-02069-2):
  growth falls in a straight line with distance from failure, 0.54 percentage points per RIR (95 % CI
  0.16–0.93) within 10 RIR, from about 9 % at failure (read off their figure 9): 0.54 / 9 = 6 % (CI
  roughly 2–10 %). It agrees with the direct trials, where 1–2 RIR grew about as much as failure
  ([Refalo 2024](https://pubmed.ncbi.nlm.nih.gov/38393985/)). A straight line also has no cliffs, so an
  RIR that is off by one changes little; people misjudge it by about one
  ([Halperin 2021](https://pubmed.ncbi.nlm.nih.gov/34542869/)).
- **"5+" = 8 RIR.** The chip means "5 to about 10"; the middle of that is ≈ half a hard set.
- **After failure = half.** Rest-pause and drop sets grow muscle like normal sets when the volume is
  equal ([2026 meta-analysis](https://pmc.ncbi.nlm.nih.gov/articles/PMC12922048/)). A hard set of 10
  is 0.5 per rep, so an extra rep counts the same. **Negatives are not tracked.**
- **Secondary = half** is kept: of three ways to count, "fractional" sets fit the growth data best
  ([Pelland](https://sportrxiv.org/index.php/server/preprint/view/460)).
- **Estimated effort** (no RIR logged; shown with "≈"): RIR = the weight's rep max (the inverse of the
  app's e1RM formula) − the reps done, not rounded. The 1RM is the exercise's best of the **6 weeks up to
  the set**; the best of all time made every set from before the lifter got stronger count 0. The best
  set of its time is therefore taken as failure. Body-weight sets with no body weight known, and cardio,
  count 0 unless an RIR is given.
- **HIT:** working sets are RIR 0 (no input); a Warm-up toggle makes a set count 0. **Volume mode:** RIR
  chips (0 · 1 · 2 · 3 · 4 · 5+) chosen for every set, never prefilled, since RIR decides progression.
- The constants live in `lib/effective.ts` and `native/core-rs/src/effective.rs`, held equal by golden
  fixtures.

**Considered and left out:** adding a rep to logged RIR for underestimation (≈ 6 % either way, inside
the noise); a separate reps-at-%1RM table for legs ([Nuzzo 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC10933212/):
only clear below ~50 % of 1RM); a weight-dependent 1RM formula
([Marzagão 2026](https://arxiv.org/pdf/2603.17495): no measured maxima, and it would change records);
shrinking each further set of a session (real, but the total could no longer be added up by hand; the
top of the goal range does that job).

**What it is not.** The effects are averages with wide individual spread, and a hard "last 5 reps" rule
[lacks experimental support](https://www.strongerbyscience.com/effective-reps/). Read the number as
"hard sets × 5", good for comparing weeks.

## Per muscle group

Each exercise maps to muscle groups: **primary 1.0, secondary 0.5** (confirmed). E.g. bench press:
chest 1, triceps 0.5, front delts 0.5.

**Goal per session** (confirmed). A muscle's session total is checked against the goal only in a
session that trains it **directly** (at least one exercise with it as primary). Indirect work — triceps
on chest day — is shown as "+n indirect" and counts toward the weekly picture, not toward that day's
goal. Status per directly trained muscle: under (keep going), in range (done), over (enough — more
costs recovery, not growth).

- **Days aren't labelled.** Which muscles a session trains comes from the exercises actually logged,
  never from a "push"/"pull" name — dips on pull day train chest and triceps that day.
- **How the goals compare with studies.** Counted as fractional sets, growth becomes detectable at about
  4 a week and keeps rising with shrinking returns (Pelland), and past ~11 in one session more is no
  longer detectably better ([Remmert](https://sportrxiv.org/index.php/server/preprint/view/537)). HIT's 15
  (3 hard sets plus indirect work) is near that minimum by design: it trades growth for time and recovery.
  Volume's 20–40 twice a week is roughly 9–18 sets, and its top stays under the per-session limit.
- **Main session vs extra work.** A direct session is a muscle's **main session** when it reaches at
  least half the mode's goal (HIT ≥ 7.5, i.e. two hard sets; Volume ≥ 10 effective reps). Below that it is **extra work**
  (e.g. one set of dips on pull day = `Chest +5 extra`): it counts toward the week and is shown, but the
  day gets no "under goal" status for that muscle.
- **Dorian HIT:** one main session per muscle per ~7 days, so session ≈ week; the day log shows
  `Chest 18/15`. **Too soon:** a main session less than **5 days** after the muscle's previous main
  session gets a hint (confirmed). Extra work neither triggers it nor resets the clock — dips on pull
  day don't nag on push day.
- **Lyle mode:** two main sessions a week, each against 20–40; the weekly view shows both, plus extra
  work.
- **Reordering the split** (still sore → do another workout today) also looks at each saved workout's
  real muscles, so a pull day with dips counts as hitting chest.

## Screens (sketch)

- **Settings → Training mode:** Standard · Dorian HIT · Lyle effective reps, and the goal range per mode.
- **Logging a set:** Dorian HIT — Warm-up / Working toggle; for working sets, one optional "+ reps after failure"
  counter (forced, rest-pause, drop). Lyle mode — RIR chips. Each saved set shows its
  effective reps.
- **Day log:** per muscle chips with today's effective reps vs goal, e.g. `Chest 13/15`.
- **Muscles tab:** bars per muscle group for the week (or per session), history by week; a body
  map later.
- **Logging screen:** the next target per set with its reason (Dorian: "11 × 100 kg last time → 12 today";
  Lyle: "run-up week 2: 92.5 kg × 8, stop at 2–3 RIR").
- **After a muscle's last set:** quick ratings (pump, soreness since last time, joints, performance).

## Feedback and autoregulation (M19) — proposal, revised with the owner

RP asks after every session about pump, soreness, joints and workload, and adds sets from that on a
schedule. Soreness rated *after* a session says little about recovery, adding sets is its only lever,
and it doesn't ask *why* performance changed. Iron Notes: measure first, ask little, find the cause
before suggesting anything, and use each mode's own lever. Every suggestion is shown with its reason
and can be dismissed.

### Signals

1. **Performance (measured):** per exercise, beat / matched / below last time (reps at the same weight,
   else e1RM).
2. **Consistency (measured):** days since the muscle's last direct session, sessions missed against
   the plan.
3. **Diet phase (one setting):** Building · Maintaining · Cutting, plus the body-weight trend from the
   Body screen (falling ≥ ~0.5 %/week counts as cutting even if not set).
4. **Readiness (one tap, before training):** when a muscle's first set of the day is logged — fresh ·
   a bit sore · still sore.
5. **Joint pain (flag on an exercise, when needed).**

### Still sore (before training)

- **Dorian HIT:** suggest doing the **next workout of the split whose muscles are recovered** instead
  and moving the sore muscle's workout one slot later — e.g. chest still sore on chest day → do legs
  today, chest next session. If every remaining workout hits a sore muscle: a rest day.
- **Lyle mode:** the session goes ahead; that muscle gets −1 set (not below 20 effective reps).

### Joint pain

- Stop progressing the load on that exercise (no weight increase while flagged).
- Offer a **swap to another exercise for the same primary muscle**. The new exercise starts from its
  **own** history — its last weights — never the old exercise's weight. Never done before: the first
  session is a baseline (Dorian: to failure with a weight you choose, the result becomes the target;
  Lyle: a feeler session at ~2–3 RIR, the cycle continues from there).
- Lyle mode keeps exercise changes for the next cycle unless the joint flag is on (pain overrides).

### Getting weaker (below last time for 2 sessions)

Find the cause first — days off are rarely the answer:

| Cause (how the app sees it) | Suggestion |
|---|---|
| **Inconsistent** — long gap or missed sessions | Not a recovery problem: no rest. Restart one step lower (Lyle: run-up week 2 weights; Dorian: last weight that was beaten) and build back. |
| **Cutting** — phase set, or body weight falling | Expected. The goal becomes holding strength: holding the weight counts as success, weight increases aren't pushed. Lyle: volume down toward 20 effective reps, intensity kept (Lyle: on a diet cut volume up to ~⅔, keep the load). Dorian: unchanged — one heavy set already is the low-volume, high-intensity setup. |
| **One exercise only**, the rest progress | Exercise-specific: check the joint flag; suggest a variation at the next opportunity (Lyle: next cycle). |
| **Consistent, not cutting, several muscles down** — real fatigue | Lyle: start the next cycle's run-up now (his built-in reset). Dorian: one lighter week (confirmed) — same workouts, ~10 % less weight, stop 1–2 reps short of failure — then back to all-out. Days off only if chosen. |

### Stalled (matched, not beaten, 2 sessions)

- **Lyle mode:** fresh → +1 set (up to 40); still sore → leave the volume, it's recovery.
- **Dorian HIT:** check ≥ 7 days between direct sessions (if less, suggest spacing); otherwise add one
  rep after failure (forced or rest-pause) on the last set for a session or two.

## Questions to settle together

None open (2026-10-28). New ones go here as milestones raise them.

## Sources

- Lyle McDonald, [Muscular tension and muscle growth](https://bodyrecomposition.com/training/muscular-tension-and-muscle-growth) — effective reps, recruitment by load, rest-pause ≈ 8–9 effective reps.
- Lyle McDonald, [Reps per set for muscle growth](https://bodyrecomposition.com/muscle-gain/reps-per-set-for-muscle-growth) — 5–8 reps to/near failure (≤ 1 RIR); at ~70 % only the last 3–4 reps fully recruit.
- Lyle McDonald, [The hypertrophy zone](https://bodyrecomposition.com/training/hypertrophy-zone) — 6–15 reps as the practical zone; 40–70 total reps per body part (Wernbom).
- Lyle McDonald on [Muscle for Life ep. 1136](https://legionathletics.com/muscle-for-life-episode-1136-lyle-mcdonald-interview/) — sets of 8 at 2 RIR ≈ 3 effective reps; 4–6 sets to failure or 8–10 sets at 2 RIR per workout; "24 to 30 or so" effective reps; less volume closer to failure.
- Dorian Yates' warm-ups: [Fitness Volt](https://fitnessvolt.com/dorian-yates-warm-up-set-approach-that-won-him-6-mr-olympia/) (2 warm-ups at 50 % / 75 %, 8–12 reps, nowhere near failure; one set to failure and beyond); [cutting from 2 working sets to 1](https://fitnessvolt.com/dorian-yates-working-sets/).
- Dorian Yates' 1995–97 Olympia split and per-exercise sets/reps: [Set For Set](https://www.setforset.com/blogs/news/dorian-yates-workout-plan-4-programs) (secondary source).
- RP Hypertrophy app and its criticisms: reviews on alphaprogression.com, physiquecollective.com, dr-muscle.com, mesostrength.com and medium.com (secondary sources).
- Lyle McDonald's progression: Generic Bulking Routine FAQ (jcdfitness.com; summary on liftvault.com) — run-up 80–85 % / 90–95 %, add weight when the first set hits the top of the range with 1–2 reps to spare, 6–8 week cycles, change exercises only between cycles.
- Lyle McDonald, [Hypertrophy program comparison: DC, HST and GBR](https://bodyrecomposition.com/?p=472) — frequency/volume/intensity trade-offs, cycles (DC 6 + 2 cruise, HST ~8 weeks, GBR 2 + 6), his view on "strategic deconditioning".
- Lyle McDonald with Solomon Nelson, ["The truth about effective reps and periodization"](https://sozai.app/transcript/truth-effective-reps-periodization-lyle-mcdonald/) (transcript) — 80–85 % / 5–8RM full recruitment from the first rep, 15RM ≈ 5, 20–40 per workout, 3-on/1-off as a relic.
- Chris Beardsley's stimulating-reps model (≈ 5RM threshold) and its critique: [Barbell Medicine forum](https://forum.barbellmedicine.com/t/stimulating-reps/4958).
