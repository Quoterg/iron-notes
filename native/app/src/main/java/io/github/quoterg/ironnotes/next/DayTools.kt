package io.github.quoterg.ironnotes.next

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.quoterg.ironnotes.core.DayData
import io.github.quoterg.ironnotes.core.Exercise
import io.github.quoterg.ironnotes.core.LoadType
import io.github.quoterg.ironnotes.core.WorkoutSet

/** The log's reorder / superset / remove modes (Log.tsx state), shared by the exercise cards and the tools bar. */
class DayToolsState {
    var reordering by mutableStateOf(false)
    var grouping by mutableStateOf(false)
    var removing by mutableStateOf(false)
    var picked by mutableStateOf<Set<String>>(emptySet())

    fun reset() {
        reordering = false
        grouping = false
        removing = false
        picked = emptySet()
    }
}

/**
 * workout.ts `removeWithUndo`: takes one exercise out of `date`'s workout (all its sets that day), then the
 * "Removed. Undo" toast. A superset partner left alone counts as ungrouped, so the undo puts it all back.
 */
fun removeFromDay(state: AppState, date: String, ex: Exercise, sets: List<WorkoutSet>, after: () -> Unit = {}) {
    val gone = sets.filter { it.exerciseId == ex.id && it.date == date }
    if (gone.isEmpty()) return
    // Only what is still there: a double tap must not replace the Undo with one that has nothing to undo.
    state.run({ c -> c.day(date).sets.any { d -> d.id == gone[0].id }.also { if (it) c.deleteSets(gone.map { s -> s.id }) } }) { did ->
        if (!did) return@run
        if (state.date == date) state.loadDay(date)
        after()
        state.showToast(state.t("exRemoved", "name" to state.i18n.shown("exercises", ex.name)), state.t("undo")) {
            state.run({ it.putSets(gone) }) { if (state.date == date) state.loadDay(date) }
        }
    }
}

/** share.ts `workoutText`: title, comment, then each exercise with its sets. */
fun workoutText(state: AppState, title: String, groups: List<Pair<Exercise, List<WorkoutSet>>>, comment: String): String {
    val lines = arrayListOf(title)
    if (comment.isNotEmpty()) lines.add(comment)
    for ((ex, sets) in groups) {
        lines.add("")
        lines.add(state.i18n.shown("exercises", ex.name))
        for (s in sets) {
            val note = s.comment.orEmpty()
            lines.add("  " + state.i18n.setText(s, ex.kind, state.settings, ex.load ?: LoadType.TOTAL) + if (note.isNotEmpty()) " ($note)" else "")
        }
    }
    return lines.joinToString("\n")
}

/**
 * The day's workout tools under the log (DayTools.tsx): save as workout, copy, reorder, superset,
 * share (the Android share sheet) and delete (undoable).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayTools(state: AppState, day: DayData, groups: List<Pair<Exercise, List<WorkoutSet>>>, tools: DayToolsState) {
    val date = day.date
    var confirmDelete by remember(date) { mutableStateOf(false) }

    if (tools.grouping && tools.picked.size >= 2) {
        Btn(
            state.t("makeSuperset", "n" to tools.picked.size),
            {
                val ids = tools.picked.toList()
                state.run({ it.groupExercises(date, ids) }) {
                    tools.picked = emptySet()
                    tools.grouping = false
                    state.loadDay(date)
                }
            },
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            kind = BtnKind.PRIMARY,
        )
    }
    if (confirmDelete) {
        Card {
            Txt(state.t("deleteWorkoutQ", "sets" to state.tn("oneSet", "nSets", day.sets.size)))
            Actions {
                Btn(state.t("deleteWorkout"), {
                    confirmDelete = false
                    tools.reset()
                    state.run({ it.deleteWorkout(date) }) { deleted ->
                        state.loadDay(date)
                        state.showToast(state.t("workoutDeleted"), state.t("undo")) {
                            state.run({ it.putSets(deleted) }) { state.loadDay(date) }
                        }
                    }
                }, kind = BtnKind.DANGER)
                Btn(state.t("cancel"), { confirmDelete = false })
            }
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(state.t("saveAsWorkout"), false, { state.open(Screen.SaveWorkout(date)) })
        Chip(state.t("copyWorkout"), false, { state.open(Screen.Copy(date)) })
        if (!tools.grouping && !tools.reordering) {
            Chip(
                if (tools.removing) state.t("done") else state.t("removeExercises"), tools.removing,
                { tools.removing = !tools.removing },
                Modifier.semantics { stateDescription = if (tools.removing) "on" else "off" },
            )
        }
        if (groups.size > 1 && !tools.grouping && !tools.removing) {
            Chip(
                if (tools.reordering) state.t("done") else state.t("reorder"), tools.reordering,
                { tools.reordering = !tools.reordering },
                Modifier.semantics { stateDescription = if (tools.reordering) "on" else "off" },
            )
        }
        if (groups.size > 1 && !tools.reordering && !tools.removing) {
            Chip(
                if (tools.grouping) state.t("done") else state.t("superset"), tools.grouping,
                { tools.grouping = !tools.grouping; tools.picked = emptySet() },
                Modifier.semantics { stateDescription = if (tools.grouping) "on" else "off" },
            )
        }
        Chip(state.t("share"), false, { state.open(Screen.Summary(date)) })
        Chip(state.t("deleteWorkout"), false, { confirmDelete = true })
    }
}
