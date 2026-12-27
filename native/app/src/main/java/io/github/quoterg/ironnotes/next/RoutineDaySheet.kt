package io.github.quoterg.ironnotes.next

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.quoterg.ironnotes.core.Exercise
import io.github.quoterg.ironnotes.core.LoadType
import io.github.quoterg.ironnotes.core.PlannedSet
import io.github.quoterg.ironnotes.core.Routine
import io.github.quoterg.ironnotes.core.RoutineDay
import io.github.quoterg.ironnotes.core.RoutineItem
import io.github.quoterg.ironnotes.core.Settings
import io.github.quoterg.ironnotes.core.dFromUser
import io.github.quoterg.ironnotes.core.dToUser
import io.github.quoterg.ironnotes.core.fmtTime
import io.github.quoterg.ironnotes.core.newId
import io.github.quoterg.ironnotes.core.wFromUser
import io.github.quoterg.ironnotes.core.wToUser
import kotlinx.coroutines.delay
import java.text.Normalizer

/** routines.ts `defaultPlan`: 3 sets of 8 (weighted) or 10 (body weight) reps, or one set for cardio/time work. */
fun defaultPlan(ex: Exercise): List<PlannedSet> {
    val f = fieldsOf(ex.kind)
    val load = ex.load ?: LoadType.TOTAL
    val weighted = Field.WEIGHT in f && load != LoadType.BODYWEIGHT && load != LoadType.ASSISTED
    return if (Field.REPS in f) List(3) { PlannedSet(null, if (weighted) 8.0 else 10.0, null, null) } else listOf(PlannedSet(null, null, null, null))
}

/** routines.ts `planSummary`: "3 × 8", "3 × 8 · 80 kg", "1 set · 5 km"; differing sets are listed one by one. */
fun I18n.planSummary(sets: List<PlannedSet>, ex: Exercise, st: Settings): String {
    if (sets.isEmpty()) return ""
    val f = fieldsOf(ex.kind)
    val p = sets[0]
    val dash = "–"
    val same = sets.all { it == p }
    if (!same) {
        val load = ex.load ?: LoadType.TOTAL
        return sets.joinToString(", ") { s ->
            if (ex.kind == io.github.quoterg.ironnotes.core.ExerciseType.WEIGHT_REPS) {
                val r = s.reps?.let { num(it) } ?: dash
                val w = s.weight
                when (load) {
                    LoadType.BODYWEIGHT -> "${t("bwShort")}${if (w != null && w != 0.0) " + ${weight(w, st)}" else ""} × $r"
                    LoadType.ASSISTED -> "${t("bwShort")}${if (w != null && w != 0.0) " − ${weight(w, st)}" else ""} × $r"
                    LoadType.PER_HAND -> "${if (w != null) weight(w, st) + t("perHandShort") else dash} × $r"
                    LoadType.TOTAL -> "${if (w != null) weight(w, st) else dash} × $r"
                }
            } else {
                f.joinToString(" · ") { k ->
                    when (k) {
                        Field.WEIGHT -> s.weight?.let { weight(it, st) } ?: dash
                        Field.REPS -> s.reps?.let { "${num(it)} reps" } ?: dash
                        Field.DISTANCE -> s.distance?.let { distance(it, st) } ?: dash
                        Field.TIME -> s.time?.let { fmtTime(it) } ?: dash
                    }
                }
            }
        }
    }
    val parts = mutableListOf(
        if (Field.REPS in f) "${sets.size} × ${p.reps?.let { num(it) } ?: dash}" else t(if (sets.size == 1) "oneSet" else "nSets", "n" to sets.size),
    )
    if (Field.WEIGHT in f && p.weight != null) parts += weight(p.weight!!, st)
    if (Field.DISTANCE in f && p.distance != null) parts += distance(p.distance!!, st)
    if (Field.TIME in f && p.time != null) parts += fmtTime(p.time!!)
    return parts.joinToString(" · ")
}

/**
 * routines.ts `editPlan`: the plan with `n` sets and only the edited fields changed, so sets planned with different
 * values ("80 kg × 8, 85 kg × 6") keep them; an added set copies the last one.
 */
internal fun editPlan(sets: List<PlannedSet>, n: Int, edited: Set<Field>, one: PlannedSet): List<PlannedSet> = List(n) { i ->
    val s = sets.getOrNull(i) ?: sets.lastOrNull() ?: PlannedSet(null, null, null, null)
    PlannedSet(
        weight = if (Field.WEIGHT in edited) one.weight else s.weight,
        reps = if (Field.REPS in edited) one.reps else s.reps,
        distance = if (Field.DISTANCE in edited) one.distance else s.distance,
        time = if (Field.TIME in edited) one.time else s.time,
    )
}

private fun parseNum(v: String): Double? = v.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }

private fun fold(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/**
 * One routine day: its exercises with planned sets (count, reps, weight/distance/time for all sets),
 * reorder/remove them, add exercises, rename or delete the day, log it into the shown date.
 * `dayId == null`: a new day, stored with its first change.
 */
@Composable
fun RoutineDayScreen(state: AppState, routineId: String, dayId: String?) {
    LaunchedEffect(Unit) { if (RoutineStore.list == null) RoutineStore.load(state) }
    val r = RoutineStore.list?.firstOrNull { it.id == routineId }
    val newDayId = rememberSaveable { newId() }
    val id = dayId ?: newDayId
    val day: RoutineDay? = r?.let { rr -> rr.days.firstOrNull { it.id == id } ?: if (dayId == null) RoutineDay(id, state.t("dayN", "n" to rr.days.size + 1), emptyList()) else null }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var name by rememberSaveable(day?.id) { mutableStateOf(day?.name ?: "") }
    var deleted by remember { mutableStateOf(false) }

    if (r == null || day == null) {
        Sheet(state.t("routines"), { state.back() }, state.t("back")) { SheetBody { } }
        return
    }
    val st = state.settings
    /** Changes the day as it is now, not as it was drawn: a value typed just before a move or a tap still lands. */
    fun change(f: (RoutineDay) -> RoutineDay) {
        val now = RoutineStore.list?.firstOrNull { it.id == routineId } ?: return
        if (deleted) return
        val at = now.days.firstOrNull { it.id == id }
        if (at == null && dayId != null) return
        val next = f(at ?: day)
        if (next == at) return
        RoutineStore.save(state, now.copy(days = if (at != null) now.days.map { if (it.id == id) next else it } else now.days + next))
    }
    fun setItems(f: (List<RoutineItem>) -> List<RoutineItem>) = change { it.copy(items = f(it.items)) }
    fun move(exerciseId: String, by: Int) = setItems { list ->
        val i = list.indexOfFirst { it.exerciseId == exerciseId }
        if (i < 0 || i + by !in list.indices) list else list.toMutableList().also { java.util.Collections.swap(it, i, i + by) }
    }
    // The name saves itself shortly after typing and when leaving, as the sets do.
    val saveName by rememberUpdatedState { if (name.isNotBlank() && name.trim() != day.name) change { it.copy(name = name.trim()) } }
    LaunchedEffect(name) { delay(600); saveName() }
    DisposableEffect(Unit) { onDispose { saveName() } }

    if (picking) {
        // Back from the list goes to the routine day, not out of it.
        BackHandler(enabled = state.incomingBackup == null) { picking = false }
        ExercisePickList(state, onBack = { picking = false }) { ex ->
            picking = false
            if (day.items.none { it.exerciseId == ex.id }) {
                setItems { it + RoutineItem(ex.id, defaultPlan(ex), null) }
                editing = ex.id
            }
        }
        return
    }

    Sheet("${r.name} · ${day.name}", { state.back() }, state.t("back")) {
        SheetBody {
            Txt(state.t("dayName"), muted = true, small = true)
            Field(name, { name = it }, state.t("dayName"), Modifier.fillMaxWidth())

            if (day.items.isEmpty()) Txt(state.t("emptyRoutineDay"), Modifier.fillMaxWidth().padding(vertical = 12.dp), muted = true)
            day.items.forEachIndexed { i, item ->
                val ex = state.exById[item.exerciseId] ?: return@forEachIndexed
                val open = editing == item.exerciseId
                val exName = state.i18n.shown("exercises", ex.name)
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.weight(1f).heightIn(min = 44.dp)
                                .clickable(role = Role.Button) { editing = if (open) null else item.exerciseId }
                                .semantics { stateDescription = if (open) "expanded" else "collapsed" },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Dot(state.catById[ex.categoryId]?.color)
                            Txt(exName, Modifier.weight(1f).semantics { heading() }, bold = true, size = 17.sp)
                        }
                        IconBtn("↑", "${state.t("moveUp")}: $exName", { move(item.exerciseId, -1) }, small = true, enabled = i > 0)
                        IconBtn("↓", "${state.t("moveDown")}: $exName", { move(item.exerciseId, 1) }, small = true, enabled = i < day.items.size - 1)
                    }
                    Txt(remember(item.sets, ex, st, state.i18n.lang) { state.i18n.planSummary(item.sets, ex, st) }, muted = true, small = true)
                    if (open) {
                        PlanEditor(
                            state, ex, item.sets,
                            onChange = { f -> setItems { list -> list.map { if (it.exerciseId == item.exerciseId) it.copy(sets = f(it.sets)) else it } } },
                            onRemove = {
                                editing = null
                                setItems { list -> list.filter { it.exerciseId != item.exerciseId } }
                            },
                        )
                    }
                }
            }

            if (confirmDelete) {
                ConfirmCard(state, state.t("deleteDayQ"), state.t("deleteDay"), {
                    RoutineStore.list?.firstOrNull { it.id == routineId }?.let { now ->
                        RoutineStore.save(state, now.copy(days = now.days.filter { it.id != id }))
                    }
                    deleted = true
                    state.back()
                }, { confirmDelete = false })
            } else {
                Actions {
                    Btn("+ ${state.t("addExercise")}", { picking = true })
                    if (r.days.size > 1 && r.days.any { it.id == id }) Btn(state.t("deleteDay"), { confirmDelete = true }, kind = BtnKind.DANGER)
                }
            }
            if (day.items.isNotEmpty() && r.days.any { it.id == id }) {
                Btn(
                    state.t("logTo", "day" to state.i18n.logDayLabel(state.date)),
                    { logRoutineDay(state, r.id, id) },
                    Modifier.fillMaxWidth(),
                    kind = BtnKind.PRIMARY,
                )
            }
        }
    }
}

/** The number of sets, and reps, weight / distance / time (whatever the type records) for all of them. Saved shortly after typing. */
@Composable
private fun PlanEditor(state: AppState, ex: Exercise, sets: List<PlannedSet>, onChange: ((List<PlannedSet>) -> List<PlannedSet>) -> Unit, onRemove: () -> Unit) {
    val st = state.settings
    val f = fieldsOf(ex.kind)
    val p = sets.firstOrNull()
    var count by remember { mutableStateOf((sets.size.takeIf { it > 0 } ?: 1).toString()) }
    var reps by remember { mutableStateOf(p?.reps?.let { num(it, 0) } ?: "") }
    var w by remember { mutableStateOf(p?.weight?.let { num(wToUser(it, st.unit)) } ?: "") }
    var dist by remember { mutableStateOf(p?.distance?.let { num(dToUser(it, st.dist), 3) } ?: "") }
    var min by remember { mutableStateOf(p?.time?.let { num(it / 60, 2) } ?: "") }
    var rev by remember { mutableStateOf(0) }
    var pending by remember { mutableStateOf(false) }
    val edited = remember { mutableSetOf<Field>() }
    var base by remember { mutableStateOf(sets.ifEmpty { listOf(PlannedSet(null, null, null, null)) }) }
    fun touch(k: Field?) { rev++; pending = true; if (k != null) edited += k }

    val commit by rememberUpdatedState {
        pending = false
        // An empty count is one being typed: the number of sets stays until there is a new one.
        val n = parseNum(count)?.let { Math.min(20, Math.max(1, Math.round(it).toInt())) }
        val one = PlannedSet(
            weight = if (Field.WEIGHT in f) parseNum(w)?.let { wFromUser(it, st.unit) } else null,
            reps = if (Field.REPS in f) parseNum(reps)?.let { Math.round(it).toDouble() } else null,
            distance = if (Field.DISTANCE in f) parseNum(dist)?.let { dFromUser(it, st.dist) } else null,
            time = if (Field.TIME in f) parseNum(min)?.let { Math.round(it * 60).toDouble() } else null,
        )
        val fields = edited.toSet()
        edited.clear()
        // From the sets as they were when the editor opened: a count passed through on the way (3, 1, 12) loses none.
        base = editPlan(base, base.size, fields, one)
        val from = base
        onChange { editPlan(from, n ?: it.size, emptySet(), one) }
    }
    LaunchedEffect(rev) {
        if (rev > 0) {
            delay(400)
            commit()
        }
    }
    DisposableEffect(Unit) { onDispose { if (pending) commit() } }

    @Composable
    fun labelled(label: String, value: String, k: Field?, onValue: (String) -> Unit) {
        androidx.compose.foundation.layout.Column(Modifier.padding(top = 8.dp)) {
            Txt(label, muted = true, small = true)
            Field(value, { onValue(it); touch(k) }, label, Modifier.fillMaxWidth(), number = true)
        }
    }
    labelled(state.t("setsCount"), count, null) { count = it }
    if (Field.REPS in f) labelled(state.t("repsPlan"), reps, Field.REPS) { reps = it }
    if (Field.WEIGHT in f) labelled(state.t("weightPlan", "unit" to unitLabel(st.unit)), w, Field.WEIGHT) { w = it }
    if (Field.DISTANCE in f) labelled(state.t("distancePlan", "unit" to distLabel(st.dist)), dist, Field.DISTANCE) { dist = it }
    if (Field.TIME in f) labelled(state.t("timePlan"), min, Field.TIME) { min = it }
    Actions { Btn(state.t("removeFromDay"), { pending = false; onRemove() }, kind = BtnKind.DANGER, small = true) }
}

private sealed interface PickRow {
    val key: String
    data class Head(val text: String, val color: String?) : PickRow { override val key get() = "h:$text" }
    data class Ex(val e: Exercise) : PickRow { override val key get() = "e:${e.id}" }
}

/** A plain searchable list of the library by category, to add an exercise to a routine day. */
@Composable
private fun ExercisePickList(state: AppState, onBack: () -> Unit, onPick: (Exercise) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    val lang = state.i18n.lang
    val rows = remember(state.exercises, state.categories, lang, q) {
        val query = fold(q.trim()).split(Regex("\\s+")).filter { it.isNotEmpty() }
        val collator = java.text.Collator.getInstance(state.i18n.locale)
        val byCat = state.exercises.groupBy { it.categoryId }
        buildList<PickRow> {
            for (c in state.categories) {
                val list = (byCat[c.id] ?: continue)
                    .map { it to state.i18n.shown("exercises", it.name) }
                    .filter { (e, shown) -> query.all { w -> fold("${e.name} $shown").contains(w) } }
                    .sortedWith { a, b -> collator.compare(a.second, b.second) }
                if (list.isEmpty()) continue
                add(PickRow.Head(state.i18n.shown("categories", c.name), c.color))
                list.forEach { add(PickRow.Ex(it.first)) }
            }
        }
    }
    Sheet(state.t("addExercise"), onBack, state.t("back")) {
        Field(q, { q = it }, state.t("searchExercises"), Modifier.fillMaxWidth().padding(16.dp, 12.dp))
        if (rows.isEmpty()) Txt(state.t("noMatches"), Modifier.padding(16.dp), muted = true)
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 96.dp)) {
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is PickRow.Head -> Row(
                        Modifier.fillMaxWidth().padding(16.dp, 16.dp, 16.dp, 4.dp).semantics { heading() },
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(row.color)
                        Txt(row.text.uppercase(), muted = true, size = 13.sp)
                    }
                    is PickRow.Ex -> Txt(
                        state.i18n.shown("exercises", row.e.name),
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { onPick(row.e) }.padding(16.dp, 12.dp),
                    )
                }
            }
        }
    }
}
