//! Effective reps — as src/lib/effective.ts: how much of a growth stimulus a set is, on a scale where a
//! hard set is 5 (docs/TRAINING-MODES.md, "Effective reps per set", has the studies behind each number).

use crate::calc::{add_days, js_max, js_min, js_round, Formula};
use crate::model::{MuscleId, Muscles, WorkoutSet};
use serde::{Deserialize, Serialize};

/// What a set to failure is worth, whatever its weight; sets of fewer reps count the reps they have.
pub const HARD_SET: f64 = 5.0;
/// Share of a set lost per rep left in reserve.
pub const PER_RIR: f64 = 0.06;
/// What each rep after failure (forced, rest-pause, drop) counts.
pub const AFTER_FAILURE: f64 = 0.5;
/// The highest RIR that can be logged: the "5+" chip.
pub const MAX_RIR: f64 = 5.0;
/// What "5+" is taken as: somewhere from 5 to about 10 (≈ half a hard set).
pub const EASY_RIR: f64 = 8.0;
/// How much a secondary muscle gets of an exercise's effective reps.
pub const SECONDARY: f64 = 0.5;
/// Effort is estimated against the best lift of this many days up to the set's own.
pub const BEST_DAYS: i32 = 42;

/// Effective reps of one set, to one decimal: `reps` done with `rir` reps left in reserve (0 = failure),
/// plus the reps after failure.
pub fn effective_reps(reps: f64, rir: f64, after_failure: f64) -> f64 {
    if !(reps > 0.0) {
        return 0.0;
    }
    let hard = js_min(reps, HARD_SET) * js_max(0.0, 1.0 - PER_RIR * js_max(0.0, rir));
    let after = if after_failure.is_nan() { 0.0 } else { after_failure }; // `afterFailure || 0`
    let extra = AFTER_FAILURE * js_max(0.0, js_round(after));
    js_round((hard + extra) * 10.0) / 10.0
}

/// Reps in reserve estimated from the exercise's best e1RM at the time (no effort logged): the reps this
/// weight would allow to failure by the inverse of the 1RM formula, minus the reps done. Not rounded.
pub fn estimate_rir(weight: f64, reps: f64, e1rm: f64, formula: Formula) -> f64 {
    if !(weight > 0.0) || !(reps > 0.0) || !(e1rm > 0.0) {
        return 2.0;
    }
    if weight >= e1rm {
        return 0.0;
    }
    let rm = match formula {
        Formula::Brzycki => 37.0 - (36.0 * weight) / e1rm,
        Formula::Epley => 30.0 * (e1rm / weight - 1.0),
    };
    js_max(0.0, rm - reps)
}

/// The best e1RM of the BEST_DAYS up to and including `date`, from (date, e1RM) pairs: how strong the
/// lifter was then. The best of all time would make every set from before they got stronger look easy.
pub fn best_around<'a>(history: impl IntoIterator<Item = (&'a str, f64)>, date: &str) -> f64 {
    let from = add_days(date.to_string(), -BEST_DAYS);
    history.into_iter().filter(|(d, _)| *d > from.as_str() && *d <= date).fold(0.0, |b, (_, e)| js_max(b, e))
}

#[derive(Debug, Clone, Copy, PartialEq, Serialize, Deserialize)]
pub struct SetEffective {
    pub n: f64,
    pub est: bool,
}

/// Effective reps of a logged set, whatever mode is on now: the effort stored with the set (RIR, reps
/// after failure, warm-up) when there is one, else estimated from `e1rm` (`best_around` its date).
/// Sets without reps, and body-weight sets without an RIR, count 0.
pub fn set_effective(s: &WorkoutSet, e1rm: f64, formula: Formula) -> SetEffective {
    let none = SetEffective { n: 0.0, est: false };
    let reps = match s.reps {
        Some(r) if !s.is_warmup() && r > 0.0 => r,
        _ => return none,
    };
    let after = s.after.unwrap_or(0.0);
    if let Some(rir) = s.rir {
        return SetEffective { n: effective_reps(reps, if rir >= MAX_RIR { EASY_RIR } else { rir }, after), est: false };
    }
    match s.weight {
        Some(w) if w > 0.0 => SetEffective { n: effective_reps(reps, estimate_rir(w, reps, e1rm, formula), after), est: true },
        _ => none,
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Default, Serialize, Deserialize)]
pub struct MuscleTotal {
    /// Effective reps from exercises with this muscle as primary.
    pub direct: f64,
    /// Secondary share from other exercises (SECONDARY × their effective reps).
    pub indirect: f64,
}

/// Effective reps per muscle of a session, from (muscles, effective reps) per set; in order of first
/// appearance (a JS Map's iteration order).
pub fn muscle_totals<I>(sets: I) -> Vec<(MuscleId, MuscleTotal)>
where
    I: IntoIterator<Item = (Option<Muscles>, f64)>,
{
    let mut out: Vec<(MuscleId, MuscleTotal)> = Vec::new();
    fn get(out: &mut Vec<(MuscleId, MuscleTotal)>, m: MuscleId) -> &mut MuscleTotal {
        let i = match out.iter().position(|(k, _)| *k == m) {
            Some(i) => i,
            None => {
                out.push((m, MuscleTotal::default()));
                out.len() - 1
            }
        };
        &mut out[i].1
    }
    for (muscles, effective) in sets {
        let Some(ms) = muscles else { continue };
        if !(effective > 0.0) {
            continue;
        }
        for &m in &ms.primary {
            get(&mut out, m).direct += effective;
        }
        for &m in &ms.secondary {
            if !ms.primary.contains(&m) {
                get(&mut out, m).indirect += effective * SECONDARY;
            }
        }
    }
    out
}

/// The entry of a `muscle_totals` result for a muscle.
pub fn total_of(totals: &[(MuscleId, MuscleTotal)], m: MuscleId) -> Option<MuscleTotal> {
    totals.iter().find(|(k, _)| *k == m).map(|(_, t)| *t)
}

/// A session is a muscle's main session when its direct work reaches half the goal; less is extra work.
pub fn is_main_session(direct: f64, goal_min: f64) -> bool {
    direct >= goal_min / 2.0
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn table() {
        for (reps, rir, extra, want) in [(8.0, 0.0, 0.0, 5.0), (30.0, 0.0, 0.0, 5.0), (3.0, 0.0, 0.0, 3.0), (10.0, 2.0, 0.0, 4.4), (10.0, 20.0, 0.0, 0.0), (8.0, 0.0, 5.0, 7.5)] {
            assert_eq!(effective_reps(reps, rir, extra), want);
        }
        assert!(effective_reps(8.0, f64::NAN, 0.0).is_nan());
    }

    #[test]
    fn best_of_the_time() {
        let h = [("2024-01-10", 100.0), ("2024-02-20", 110.0), ("2026-01-10", 180.0)];
        assert_eq!(best_around(h, "2024-02-20"), 110.0); // 41 days on, not the later 180
        assert_eq!(best_around(h, "2024-02-19"), 100.0);
        assert_eq!(best_around(h, "2024-02-21"), 110.0); // the first is 42 days old: out
        assert_eq!(best_around(h, "2025-01-01"), 0.0);
    }
}
