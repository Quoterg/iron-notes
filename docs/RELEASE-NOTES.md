# Iron Notes — Android release notes

Paste the newest section into the GitHub release.

## 2.3.0 (versionCode 103)

**New**
- A new look, day and night: Iron Log's pink clouds. The day log has a small sunset: the sun goes down as the planned
  sets get done. The tabs have icons.
- Effective reps follow newer research. A hard set counts 5 whether it is heavy or light, each rep in reserve takes off
  about 6 %, and reps after failure count half. Old workouts are recounted, and the HIT goal is 15 instead of 20:
  still three hard sets.

**Fixed**
- Old sets without RIR no longer lose their effective reps as you get stronger.

Includes everything in 2.2.0 below.

## 2.2.0 (versionCode 102)

**Fixed**
- What you typed for the next set stays: after opening Calculators, turning the phone, the evening's dark theme, or
  Android closing the app during a long rest.
- Correcting a logged set no longer changes the next one. Before, fixing a warm-up made the next set a warm-up too.
- A program could offer the same workout twice after a setting was changed.
- The app left open overnight opens on the new day, instead of logging today's sets to yesterday.
- A double tap logs a workout once.
- "Sound when rest is over" also works with notifications switched off. No rest timer when an old workout is filled in.
- Routines: changing the number of sets keeps each set's own weight and reps; the day's name saves itself.
- English text shows English dates on a Swedish phone.
- Quick changes in a row are saved in the order you made them.
- A workout comment is kept when you leave with Back (with Undo).
- A file far too big to be a backup or export is refused instead of crashing the import.
- Summary: the best set on an assistance machine is the one with the least help.

**Better**
- Tapping a logged set scrolls to the form. Clear, and deleting a routine, can be undone. Ticking off a planned set starts the rest.
- Back goes from a category to the categories, and from a routine's exercise list to the routine.
- Tapping Log on another day goes to today.
- A new exercise starts with the name you searched for.

## 2.1.0 (versionCode 101)

**New**
- Remove one exercise from a workout: **Remove exercise** in the day's tools (a Remove button on every card), or
  **Remove from workout** on the exercise's own screen. Undo puts it back.
- Automatic backups to a folder you choose (Settings), with the date of the last one. Restoring a backup first
  keeps a safety copy of your current data.
- Tap "≈ eff.", the trophy, e1RM or RIR for a short explanation. The guided modes are now called **HIT** and
  **Volume**.
- First start: language and units are offered right away.

**Better**
- The rest timer never covers the set you just logged or the day's buttons.
- Keyboard: Enter on weight moves to reps, Enter on reps saves.
- Deleting a set can be undone.
- Planned sets from a routine can be ticked off on the day screen and stay together when added to a day that
  already has sets. "Log to <date>" says which day when it isn't today.
- Plain words: "1 exercise" / "1 set", no trophy on an exercise's very first set, a unit on the graph.
- Importing the app's own CSV export no longer loses the set effort. For a full copy, use Restore backup.

## 2.0.0 (versionCode 100)

The native app replaces the web wrapper (same signing key, installs as an update).
