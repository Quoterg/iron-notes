package io.github.quoterg.ironnotes.next

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.quoterg.ironnotes.core.Exercise
import io.github.quoterg.ironnotes.core.ExerciseGuide
import io.github.quoterg.ironnotes.core.ExerciseLog
import io.github.quoterg.ironnotes.core.PlatesHint
import io.github.quoterg.ironnotes.core.SetEffort
import io.github.quoterg.ironnotes.core.SupersetInfo
import io.github.quoterg.ironnotes.core.stampAt
import io.github.quoterg.ironnotes.core.TrainingMode
import io.github.quoterg.ironnotes.core.WarmupHint
import io.github.quoterg.ironnotes.core.LoadType
import io.github.quoterg.ironnotes.core.Settings
import io.github.quoterg.ironnotes.core.WorkoutSet
import io.github.quoterg.ironnotes.core.dFromUser
import io.github.quoterg.ironnotes.core.dToUser
import io.github.quoterg.ironnotes.core.defaultIncrement
import io.github.quoterg.ironnotes.core.fmtTime
import io.github.quoterg.ironnotes.core.newId
import io.github.quoterg.ironnotes.core.nextOrder
import io.github.quoterg.ironnotes.core.wFromUser
import io.github.quoterg.ironnotes.core.wToUser
import io.github.quoterg.ironnotes.core.DistUnit
import java.text.SimpleDateFormat
import java.util.Locale

/** The Track tab's inputs as typed (ExerciseScreen.tsx `Form`), in the user's units. */
internal class Form {
    var weight by mutableStateOf("")
    var reps by mutableStateOf("")
    var distance by mutableStateOf("")
    var min by mutableStateOf("")
    var sec by mutableStateOf("")
    var comment by mutableStateOf("")
    /** Lyle mode: "" (not given) or "0"…"5" (5 = 5+). */
    var rir by mutableStateOf("")
    /** Dorian HIT: reps after failure. */
    var after by mutableStateOf("")
    var warmup by mutableStateOf(false)

    /** `own`: the set itself is being edited (its comment too); otherwise it only seeds the next set. */
    fun load(s: WorkoutSet, st: Settings, own: Boolean) {
        weight = s.weight?.let { num(wToUser(it, st.unit)) } ?: ""
        reps = s.reps?.let { num(it) } ?: ""
        distance = s.distance?.let { num(dToUser(it, st.dist), 3) } ?: ""
        // Round the total first, then split: 119.6 s is 2:00, not 1:60.
        val total = s.time?.let { Math.round(it) }
        min = total?.let { (it / 60).toString() } ?: ""
        sec = total?.let { (it % 60).toString() } ?: ""
        if (own) comment = s.comment ?: ""
        // RIR carries over to the next set (remembered per exercise); after-failure reps and warm-up don't.
        rir = s.rir?.takeIf { s.warmup != true }?.let { num(minOf(it, MAX_RIR.toDouble())) } ?: ""
        after = if (own && (s.after ?: 0.0) > 0) num(s.after!!) else ""
        warmup = (own || s.planned == true) && s.warmup == true
    }

    /** Only into empty fields: on a slow phone the user may have typed before the history arrived. */
    fun fillEmpty(s: WorkoutSet, st: Settings, withRir: Boolean = false) {
        val before = listOf(weight, reps, distance, min, sec)
        val seed = Form().also { it.load(s, st, false) }
        if (before[0].isBlank()) weight = seed.weight
        if (before[1].isBlank()) reps = seed.reps
        if (before[2].isBlank()) distance = seed.distance
        if (before[3].isBlank()) min = seed.min
        if (before[4].isBlank()) sec = seed.sec
        if (withRir && rir.isBlank()) rir = seed.rir
    }

    fun clear() { weight = ""; reps = ""; distance = ""; min = ""; sec = ""; comment = ""; rir = ""; after = ""; warmup = false }
    fun snapshot() = arrayListOf(weight, reps, distance, min, sec, rir, after, warmup.toString(), comment)
    fun restore(v: List<String>) {
        weight = v[0]; reps = v[1]; distance = v[2]; min = v[3]; sec = v[4]
        rir = v.getOrElse(5) { "" }; after = v.getOrElse(6) { "" }; warmup = v.getOrNull(7) == "true"
        comment = v.getOrElse(8) { "" }
    }

    /** Whether the form still holds just what `s` filled in: nothing typed over it. */
    fun showsOnly(s: WorkoutSet, st: Settings): Boolean {
        val seed = Form().also { it.load(s, st, false) }
        return comment.isEmpty() && after.isEmpty() && snapshot().take(5) == seed.snapshot().take(5)
    }

    /** After a routine's planned set: the next one's numbers (what its plan leaves open stays as typed). */
    fun loadPlanned(s: WorkoutSet, st: Settings) {
        val before = snapshot()
        load(s, st, false)
        if (weight.isEmpty()) weight = before[0]
        if (reps.isEmpty()) reps = before[1]
        if (distance.isEmpty()) distance = before[2]
        if (min.isEmpty() && sec.isEmpty()) { min = before[3]; sec = before[4] }
    }

    companion object {
        /** Kept while another screen is open over it (the calculators) and when Android closes the app. */
        val SAVER = androidx.compose.runtime.saveable.Saver<Form, ArrayList<String>>(
            save = { it.snapshot() }, restore = { v -> Form().also { it.restore(v) } },
        )
    }
}

/**
 * routines.ts `nextPlanned`: the planned set to show after `done` (as it was planned) was logged. Only one that is
 * planned differently (a lighter back-off set, the first set after warm-ups): otherwise what was just lifted
 * is the better start, also when it wasn't what the plan said.
 */
internal fun nextPlanned(done: WorkoutSet, sets: List<WorkoutSet>): WorkoutSet? {
    val next = sets.firstOrNull { it.planned == true && it.id != done.id } ?: return null
    val same = next.weight == done.weight && next.reps == done.reps && next.distance == done.distance && next.time == done.time &&
        (next.warmup == true) == (done.warmup == true)
    return if (same) null else next
}

/** The set values a form holds (stored units), as ExerciseScreen.tsx `fromForm`. */
internal class Values(val weight: Double?, val reps: Double?, val distance: Double?, val time: Double?)

/** Accepts "82,5" as well as "82.5". Empty or invalid → null. */
internal fun parse(v: String): Double? =
    v.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

/** Null if a field the type needs is missing, or nothing is above zero (0 kg × 10 is fine, 0 × 0 isn't a set). */
internal fun fromForm(f: Form, ex: Exercise, st: Settings): Values? {
    var weight: Double? = null
    var reps: Double? = null
    var distance: Double? = null
    var time: Double? = null
    for (field in fieldsOf(ex.kind)) {
        // Body weight + load: an empty weight is body weight alone.
        if (field == Field.WEIGHT && f.weight.isBlank() && ex.load == LoadType.BODYWEIGHT) continue
        if (field == Field.TIME) {
            if (f.min.isEmpty() && f.sec.isEmpty()) return null
            time = Math.round((parse(f.min) ?: 0.0) * 60 + (parse(f.sec) ?: 0.0)).toDouble()
        } else {
            val v = parse(
                when (field) { Field.WEIGHT -> f.weight; Field.REPS -> f.reps; else -> f.distance },
            ) ?: return null
            // Rounded so lb/mi entries don't store float noise (61.235 kg, not 61.23496…).
            when (field) {
                Field.WEIGHT -> weight = roundTo(wFromUser(v, st.unit), 3)
                Field.DISTANCE -> distance = roundTo(dFromUser(v, st.dist), 4)
                else -> reps = Math.round(v).toDouble()
            }
        }
    }
    return if (listOfNotNull(weight, reps, distance, time).any { it > 0 }) Values(weight, reps, distance, time) else null
}

/** The one-time "tap a set to change or delete it" hint (AppState.seen). */
private const val HINT_TAP_SET = "tapSet"

/** The weight field's label by load type. */
private fun weightLabelKey(load: LoadType?) = when (load) {
    LoadType.PER_HAND -> "weightPerHand"
    LoadType.BODYWEIGHT -> "addedWeight"
    LoadType.ASSISTED -> "assistance"
    else -> "weight"
}

/**
 * Log sets of one exercise on one day (ExerciseScreen.tsx, Track tab): the type's fields with −/+
 * steppers, Save/Clear (Update/Delete with a set selected), the day's sets with record marks, and last
 * time's sets. History/Graph/Records tabs come with N4: they slot in below the header as another
 * `when (tab)` branch around `Track`.
 */
@Composable
fun ExerciseScreen(state: AppState, id: String, date: String) {
    val ex = state.exercises.firstOrNull { it.id == id }
    val context = LocalContext.current
    val timer = remember { RestTimer.get(context) }
    // Settings "keep the screen on": while this screen is open.
    val keepOn = state.settings.keepScreenOn
    androidx.compose.runtime.DisposableEffect(keepOn) {
        val window = (context as? android.app.Activity)?.window
        if (keepOn) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    var log by remember(id, date) { mutableStateOf<ExerciseLog?>(null) }
    // Saveable: only the top screen is composed, so what was typed must outlive a look at the calculators.
    val form = rememberSaveable(id, date, saver = Form.SAVER) { Form() }
    var sel by rememberSaveable(id, date) { mutableStateOf<String?>(null) }
    /** What was typed for the next set, put aside while a logged one is edited. */
    var aside by rememberSaveable(id, date) { mutableStateOf<ArrayList<String>?>(null) }
    var showComment by rememberSaveable(id, date) { mutableStateOf(false) }
    var filled by rememberSaveable(id, date) { mutableStateOf(false) }
    val screen = Screen.Exercise(id, date)
    var tab by rememberSaveable(id) { mutableStateOf("track") }
    // The training-mode guide (targets, readiness, effort badges …) is read beside the log; a slower,
    // older answer never replaces a newer one.
    var guide by remember(id, date) { mutableStateOf<ExerciseGuide?>(null) }
    var guideDone by remember(id, date) { mutableStateOf(false) }
    val guideReq = remember(id, date) { Latest() }
    var sore by rememberSaveable(id, date) { mutableStateOf<Int?>(null) }
    var warmups by remember(id, date) { mutableStateOf<List<WarmupHint>>(emptyList()) }
    val warmReq = remember(id, date) { Latest() }
    var plates by remember(id, date) { mutableStateOf<PlatesHint?>(null) }
    val platesReq = remember(id, date) { Latest() }
    var superset by remember(id, date) { mutableStateOf<SupersetInfo?>(null) }

    fun reloadGuide() {
        val rid = guideReq.next()
        state.run({ it.exerciseGuide(id, date) }, { guideDone = true }) { g ->
            if (guideReq.isLatest(rid)) { guide = g; guideDone = true }
        }
    }

    /** Reads the log (and the guide) again, after every write. */
    fun reload(then: (ExerciseLog) -> Unit = {}) {
        reloadGuide()
        state.run({ it.supersetOf(id, date) }) { superset = it }
        state.run({ it.exerciseLog(id, date) }) { l ->
            log = l
            then(l)
        }
    }
    LaunchedEffect(id, date) { reload() }

    val st = state.settings
    val fields = ex?.let { fieldsOf(it.kind) } ?: emptyList()
    val hasReps = Field.REPS in fields
    val dorian = st.mode == TrainingMode.DORIAN && hasReps
    val lyle = st.mode == TrainingMode.LYLE && hasReps
    val current = log
    val todays = current?.sets ?: emptyList()
    val selected = sel?.let { s -> todays.firstOrNull { it.id == s } }
    val done = workingDone(todays)
    val dTarget = if (dorian) guide?.dorianTargets?.getOrNull(done) else null
    val lTarget = if (lyle) guide?.lyleTarget else null

    // Start from the target (Dorian: this working set's; Lyle: the exercise's), else the last set logged
    // (today, else last time), like a paper log. Runs once, when the log and the guide have arrived.
    LaunchedEffect(current, guideDone, ex != null) {
        if (filled || current == null || !guideDone || ex == null) return@LaunchedEffect
        filled = true
        val last = current.sets.firstOrNull { it.planned == true }
            ?: dTarget?.let { seedOf(it, id, date) }
            // Lyle mode: the target's reps, and RIR is never prefilled (it is the progression signal).
            ?: lTarget?.takeIf { current.sets.none { it.planned != true } }
                ?.let { (it.prev ?: blankSet(id, date)).copy(weight = it.weight, reps = it.reps, rir = null) }
            ?: current.sets.lastOrNull() ?: current.previous.firstOrNull()
        last?.let { form.fillEmpty(it, st, withRir = !lyle) }
    }

    // Warm-ups before the first working set of a Dorian exercise, and plates for the target weight.
    val warmKg = dTarget?.weight?.takeIf { dorian && done == 0 && selected == null && it > 0 }
    LaunchedEffect(id, warmKg) {
        val kg = warmKg
        if (kg == null) { warmups = emptyList(); return@LaunchedEffect }
        val rid = warmReq.next()
        state.run({ it.warmupsFor(id, kg) }) { if (warmReq.isLatest(rid)) warmups = distinctWarmups(it) }
    }
    val plateKg = if (guide?.showsPlates == true && selected == null) (dTarget ?: lTarget)?.weight else null
    LaunchedEffect(id, plateKg) {
        val kg = plateKg
        if (kg == null) { plates = null; return@LaunchedEffect }
        val rid = platesReq.next()
        state.run({ it.platesFor(id, kg) }) { if (platesReq.isLatest(rid)) plates = it }
    }

    if (ex == null) {
        Sheet("", { state.back() }, state.t("back")) {}
        return
    }
    val load = ex.load ?: LoadType.TOTAL
    val cat = state.categories.firstOrNull { it.id == ex.categoryId }
    val light = dorian && guide?.light == true
    val asking = guide?.askReadiness == true && st.mode != TrainingMode.STANDARD
    val eff = remember(guide) { guide?.effort?.associateBy { it.setId } ?: emptyMap() }
    val records = remember(current) { current?.records?.toHashSet() ?: HashSet() }
    // Validity is recomputed only when a field (or the exercise/settings) changes, not on every recomposition.
    val values by remember(ex, st) { derivedStateOf { fromForm(form, ex, st) } }
    var saving by remember(id, date) { mutableStateOf(false) }
    // The set just logged is scrolled into view (only as far as needed), clear of the timer's strip.
    var justSaved by remember(id, date) { mutableStateOf<String?>(null) }
    val savedRow = remember(id, date) { BringIntoViewRequester() }
    // A set tapped further down opens in the form: scrolled to, or nothing seemed to happen.
    val formTop = remember(id, date) { BringIntoViewRequester() }
    LaunchedEffect(sel) {
        if (sel == null) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { } // laid out without the hints hidden while editing
        formTop.bringIntoView()
    }
    LaunchedEffect(justSaved, current) {
        if (justSaved == null || current?.sets?.none { it.id == justSaved } != false) return@LaunchedEffect
        withFrameNanos { } // laid out first (the timer's strip may just have appeared)
        withFrameNanos { }
        savedRow.bringIntoView()
        justSaved = null
    }

    fun afterWrite() {
        state.loadDay(state.date)
    }

    /**
     * The set being edited is done with (updated, deleted or tapped again): the form shows the next set again.
     * Leaving the edited set's values there logged the next set as, say, a warm-up with its reps after failure.
     */
    fun endEdit() {
        sel = null
        aside?.let { form.restore(it) }
        aside = null
        showComment = form.comment.isNotEmpty()
    }

    /** Undo of Clear and of a copied set. A logged set opened meanwhile keeps its own values: these are the next set's. */
    fun putBack(before: ArrayList<String>) {
        if (sel != null) aside = before
        else {
            form.restore(before)
            showComment = form.comment.isNotEmpty()
        }
    }

    /** Rest starts after a set done now, not when an earlier workout is filled in afterwards. */
    fun rest() {
        if (st.autoTimer && restsAfter(date)) timer.start(restFor(ex, cat, st), state)
    }

    fun save() {
        if (saving) return
        val v = values ?: return
        val l = current ?: return
        val comment = form.comment.trim().ifEmpty { null }
        // The mode's effort (RIR, reps after failure, warm-up); null = leave the set's as it is.
        val effort = effortOf(form, hasReps, st.mode, light)
        fun WorkoutSet.withEffort() = if (effort == null) this else copy(warmup = effort.warmup, rir = effort.rir, after = effort.after, deload = effort.deload)
        val now = System.currentTimeMillis().toDouble()
        if (selected != null) {
            var s = selected.copy(weight = v.weight, reps = v.reps, distance = v.distance, time = v.time, comment = comment).withEffort()
            // Editing a planned set means it was done.
            if (selected.planned == true) s = s.copy(planned = null, done = true, at = selected.at ?: now)
            saving = true
            state.run({ it.putSet(s) }, { saving = false }) {
                saving = false
                endEdit()
                reload { afterWrite() }
            }
            return
        }
        // Readiness is saved with the muscle's first set of the day.
        val readiness = if (asking) sore?.toDouble() else null
        val planned = l.sets.firstOrNull { it.planned == true }
        // A routine's next planned set is filled in (and done); otherwise a new set.
        val s = (
            planned?.copy(weight = v.weight, reps = v.reps, distance = v.distance, time = v.time, comment = comment, planned = null, done = true, sore = readiness, at = now)
                ?: WorkoutSet(
                    id = newId(), date = date, exerciseId = id, order = nextOrder(),
                    weight = v.weight, reps = v.reps, distance = v.distance, time = v.time,
                    comment = comment, group = superset?.group, done = if (st.markDone) true else null, planned = null,
                    rir = null, after = null, warmup = null, deload = null, sore = readiness, at = now,
                )
            ).withEffort()
        // A record only counts as "new" when it beats earlier sets (the first ever set always holds one).
        val hadOthers = l.sets.isNotEmpty() || l.previous.isNotEmpty()
        // Dorian HIT: after a working set the form moves on to the next set's target (a reverse pyramid's
        // back-off set is lighter); reps after failure never carry over.
        val next = if (dorian && s.warmup != true) guide?.dorianTargets?.getOrNull(done + 1) else null
        // A routine's next set, when it is planned differently from this one.
        val nextPlan = if (next == null && planned != null) nextPlanned(planned, l.sets) else null
        saving = true
        state.run({ it.putSet(s) }, { saving = false }) {
            saving = false
            if (nextPlan != null) { form.loadPlanned(nextPlan, st); form.after = ""; if (lyle) form.rir = "" }
            else if (next != null) form.load(seedOf(next, id, date), st, false)
            else { form.after = ""; if (lyle) form.rir = "" }
            form.comment = ""
            showComment = false
            // A first set logged: the first-run setup card has done its job.
            state.markSeen(HINT_SETUP)
            reload { nl ->
                afterWrite()
                justSaved = s.id
                if (hadOthers && s.id in nl.records) state.showToast(state.t("newRecord"))
            }
            // In a superset: on to the next exercise; rest only after the round's last one.
            if ((superset?.members?.size ?: 0) > 1) {
                state.run({ it.nextInSuperset(id, date) }, { rest() }) { step ->
                    if (step == null || step.endOfRound) rest()
                    if (step != null) state.replaceTop(screen, Screen.Exercise(step.next, date))
                }
            } else rest()
        }
    }

    /** The set's "done" box: shown at once, then written (a tick clears `planned`, and stamps the time). */
    fun tick(s: WorkoutSet, checked: Boolean) {
        val first = log?.sets?.firstOrNull { it.planned == true }?.id == s.id
        val next = s.copy(
            done = checked, planned = if (checked) null else s.planned,
            at = stampAt(s.at, s.done == true, checked, System.currentTimeMillis().toDouble()),
        )
        log = log?.let { l -> l.copy(sets = l.sets.map { if (it.id == s.id) next else it }) }
        // Ticking off a planned set is doing it: rest starts as after Save, in a superset after the round's last one.
        val did = checked && s.planned == true
        // And an untouched form moves on to the next planned set, or Save would log this one's numbers again.
        if (did && selected == null && first && form.showsOnly(s, st)) {
            log?.sets?.let { nextPlanned(s, it) }?.let { form.loadPlanned(it, st); if (lyle) form.rir = "" }
        }
        val inSuperset = (superset?.members?.size ?: 0) > 1
        if (did && !inSuperset) rest()
        state.run({ c -> c.putSet(next); if (did && inSuperset) c.nextInSuperset(id, date) else null }, { reload() }) { step ->
            if (did && inSuperset && (step == null || step.endOfRound)) rest()
            reload { afterWrite() }
        }
    }

    fun clearOrDelete() {
        if (selected == null) {
            // Clear sits right beside Save: what was typed comes back with Undo.
            val before = form.snapshot()
            form.clear()
            showComment = false
            if (before.any { it.isNotEmpty() && it != "false" }) state.showToast(state.t("cleared"), state.t("undo")) { putBack(before) }
            return
        }
        val gone = selected
        state.run({ it.deleteSet(gone.id) }) {
            endEdit()
            reload { afterWrite() }
            // As deleting a workout: the set comes back as it was stored (same id, so records and order hold).
            state.showToast(state.t("setDeleted"), state.t("undo")) {
                state.run({ it.putSet(gone) }) { reload { afterWrite() } }
            }
        }
    }

    fun select(s: WorkoutSet) {
        state.markSeen(HINT_TAP_SET)
        if (sel == s.id) endEdit()
        else {
            if (selected == null) aside = form.snapshot() // from one edited set to another: still the first one's
            sel = s.id
            form.load(s, state.settings, true)
            showComment = !s.comment.isNullOrEmpty()
        }
    }

    Sheet(
        state.i18n.shown("exercises", ex.name), { state.back() }, state.t("back"),
        actions = {
            IconBtn("⏱", state.t("startTimer"), { timer.start(restFor(ex, cat, st), state) }, small = true)
            Btn(state.t("edit"), { state.open(Screen.EditExercise(id, null)) }, small = true)
        },
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 160.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Dot(cat?.color)
                val catText = cat?.let { state.i18n.shown("categories", it.name) } ?: ""
                Txt(if (date != today()) "$catText · ${longDate(date, state.i18n.locale)}" else catText, muted = true, small = true)
            }
            val mu = ex.muscles
            if (mu != null && mu.primary.size + mu.secondary.size > 0) {
                val primary = mu.primary.joinToString(", ") { state.t(muscleKey(it)) }
                val secondary = if (mu.secondary.isEmpty()) "" else
                    "${if (mu.primary.isNotEmpty()) " " else ""}(+ ${mu.secondary.joinToString(", ") { state.t(muscleKey(it)) }})"
                Txt(primary + secondary, Modifier.padding(top = 4.dp), muted = true, small = true)
            }
            if (!ex.notes.isNullOrBlank()) Txt(ex.notes!!, Modifier.padding(top = 4.dp), muted = true, small = true)
            if (dorian) guide?.let { Column(Modifier.padding(top = 8.dp)) { TooSoon(state, it) } }

            val members = superset?.members.orEmpty()
            if (members.size > 1) {
                Chips(
                    Modifier.padding(top = 12.dp).border(2.dp, parseColor(superset?.color) ?: LocalPalette.current.cardBorder, RoundedCornerShape(18.dp))
                        .padding(6.dp).semantics { contentDescription = state.t("superset") },
                ) {
                    members.forEach { m ->
                        Chip(
                            state.exById[m]?.let { state.i18n.shown("exercises", it.name) } ?: m, m == id,
                            { if (m != id) state.replaceTop(screen, Screen.Exercise(m, date)) },
                            Modifier.semantics { this.selected = m == id },
                        )
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("track", "history", "graph", "records").forEach { k ->
                    Chip(
                        state.t(k), tab == k, { tab = k },
                        Modifier.weight(1f).semantics { this.selected = tab == k },
                    )
                }
            }

            when (tab) {
                "history" -> HistoryTab(state, ex)
                "graph" -> GraphTab(state, ex)
                "records" -> RecordsTab(state, ex)
            }

            if (tab == "track") {
                val g = guide
                Column(Modifier.padding(top = 12.dp)) {
                    if (g != null && asking && selected == null) Readiness(state, ex, g, dorian, date, sore) { sore = it }
                    FeedbackCard(state, ex, date, (dorian || lyle) && selected == null, current)
                    if (dorian || lyle) {
                        JointRow(
                            state, ex,
                            onToggle = {
                                state.run({ it.putExercise(ex.copy(joint = if (ex.joint == true) null else true)) }) {
                                    state.reloadLibrary()
                                    reloadGuide()
                                }
                            },
                            onSwap = { next -> state.replaceTop(screen, Screen.Exercise(next, date)) },
                        )
                    }
                    val cycle = st.cycle
                    if (g != null && lyle && selected == null && cycle != null && (lTarget?.week ?: 0.0) > cycle.weeks) {
                        Hint {
                            Txt(state.t("cycleDone"), small = true)
                            Btn(state.t("reviewCycle"), { state.open(Screen.Review) }, small = true)
                        }
                    }
                    val shown = plates
                    if (plateKg != null && shown != null) PlatesLine(state, shown)
                    if (g != null && selected == null) {
                        if (lTarget != null) LyleTarget(state, lTarget, cycle?.weeks?.toInt(), g.gapDays)
                        if (dTarget != null) DorianTarget(state, ex, dTarget, done + 1, g.gapDays)
                        if (warmKg != null) WarmupChips(state, warmups) { form.pickWarmup(it, st) }
                    }
                }
                Box(Modifier.bringIntoViewRequester(formTop)) {
                    Track(
                        state, ex, form, fields, load, values != null && !saving && superset != null, selected != null, showComment, { showComment = true },
                        ::save, ::clearOrDelete,
                        onWorking = { w ->
                            // Back to working sets after warm-ups: the form takes the set's target again.
                            if (!w && form.warmup && dTarget != null && selected == null) {
                                val c = form.comment
                                form.load(seedOf(dTarget, id, date), st, false)
                                form.comment = c
                            }
                            form.warmup = w
                        },
                    )
                }
            }

            if (tab == "track" && current != null) {
                if (todays.isNotEmpty()) {
                    Card(Modifier.padding(top = 12.dp), padding = 8.dp) {
                        // Once, until a set is tapped or the hint is closed.
                        if (!state.seen(HINT_TAP_SET)) {
                            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Txt(state.t("tapSetHint"), Modifier.weight(1f), small = true, color = LocalPalette.current.accent)
                                Btn(state.t("ok"), { state.markSeen(HINT_TAP_SET) }, small = true)
                            }
                        }
                        val total = guide?.effectiveToday ?: 0.0
                        if (hasReps && total > 0) {
                            Txt(state.t("effToday", "n" to state.i18n.dnum(total, 1)), Modifier.padding(start = 4.dp, bottom = 4.dp), muted = true, small = true)
                        }
                        todays.forEachIndexed { i, s ->
                            Box(if (s.id == justSaved) Modifier.bringIntoViewRequester(savedRow) else Modifier) {
                                SetRow(state, ex, load, i + 1, s, sel == s.id, s.id in records, if (hasReps) effortText(state, s) else "", if (hasReps) eff[s.id] else null, st.markDone || s.planned == true, { tick(s, it) }) { select(s) }
                            }
                        }
                        // The whole exercise out of this workout (undoable): back to the day.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Btn(state.t("removeFromWorkout"), { removeFromDay(state, date, ex, todays) { state.close(screen) } }, kind = BtnKind.DANGER, small = true)
                        }
                    }
                } else {
                    Txt(state.t("noSetsYet"), Modifier.fillMaxWidth().padding(vertical = 12.dp), muted = true, align = TextAlign.Center)
                }
                if (current.previous.isNotEmpty()) {
                    Card(Modifier.padding(top = 4.dp)) {
                        Txt(
                            "${state.t("lastTime")} · ${longDate(current.previous[0].date, state.i18n.locale, true)}",
                            Modifier.padding(bottom = 4.dp), muted = true, small = true, bold = true,
                        )
                        current.previous.forEach { s ->
                            PrevRow(state, ex, load, s, s.id in records, if (hasReps) effortText(state, s) else "") {
                                // Copies the set into the form to log it again; what was typed comes back with Undo.
                                // As a seed: a warm-up copies as a working set, and Lyle mode never prefills RIR.
                                val before = aside ?: form.snapshot()
                                sel = null
                                aside = null
                                form.load(s, state.settings, false)
                                if (lyle) form.rir = ""
                                form.comment = before[8] // the next set's, not an edited set's
                                showComment = form.comment.isNotEmpty()
                                state.showToast(state.t("setCopied"), state.t("undo")) { putBack(before) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The number inputs in the order Enter moves through them (weight → reps → distance → min → sec). */
internal enum class Slot { WEIGHT, REPS, DISTANCE, MIN, SEC }

internal fun slotsOf(fields: List<Field>): List<Slot> = buildList {
    if (Field.WEIGHT in fields) add(Slot.WEIGHT)
    if (Field.REPS in fields) add(Slot.REPS)
    if (Field.DISTANCE in fields) add(Slot.DISTANCE)
    if (Field.TIME in fields) { add(Slot.MIN); add(Slot.SEC) }
}

/** Where Enter goes from an input: the next input, or null for the last one (Enter saves). */
internal fun nextSlot(slots: List<Slot>, s: Slot): Slot? = slots.getOrNull(slots.indexOf(s) + 1)

/** The Enter key of an input: the action the keyboard shows, and what it does. */
private class Enter(val action: ImeAction, val run: () -> Unit)

/**
 * The input card: fields, Save/Clear right under them (reachable with the keyboard open), then the
 * comment and calculator links. Enter moves weight → reps (→ distance → time) and saves from the last input.
 */
@Composable
private fun Track(
    state: AppState, ex: Exercise, form: Form, fields: List<Field>, load: LoadType,
    canSave: Boolean, editing: Boolean, showComment: Boolean, openComment: () -> Unit,
    save: () -> Unit, clearOrDelete: () -> Unit, onWorking: (Boolean) -> Unit,
) {
    val st = state.settings
    val hasReps = Field.REPS in fields
    val slots = slotsOf(fields)
    val focus = remember { Slot.entries.associateWith { FocusRequester() } }
    val keyboard = LocalSoftwareKeyboardController.current
    // Saved: the keyboard goes so the set and the timer show, and focus moves to the card (no highlight),
    // so the next tap on an input selects its value again. (Clearing focus instead moved it to the Back
    // button, which then showed as highlighted.)
    val sink = remember { FocusRequester() }
    val submit = Enter(ImeAction.Done) {
        if (canSave) {
            save()
            sink.requestFocus()
            keyboard?.hide()
        }
    }
    fun enter(s: Slot): Enter = nextSlot(slots, s)?.let { n -> Enter(ImeAction.Next) { focus.getValue(n).requestFocus() } } ?: submit
    Card(Modifier.padding(top = 2.dp).focusRequester(sink).focusable()) {
        if (Field.WEIGHT in fields) {
            val unit = unitLabel(st.unit)
            Stepper(
                "${state.t(weightLabelKey(load))} ($unit)", form.weight, { form.weight = it }, ex.increment ?: defaultIncrement(st.unit),
                focus = focus.getValue(Slot.WEIGHT), enter = enter(Slot.WEIGHT), placeholder = unit,
            )
        }
        if (Field.REPS in fields) Stepper(
            state.t("reps"), form.reps, { form.reps = it }, 1.0, integer = true, focus = focus.getValue(Slot.REPS), enter = enter(Slot.REPS),
            placeholder = state.t("reps").lowercase(),
        )
        if (Field.DISTANCE in fields) {
            Stepper(
                "${state.t("distance")} (${distLabel(st.dist)})", form.distance, { form.distance = it }, if (st.dist == DistUnit.M) 100.0 else 0.1,
                focus = focus.getValue(Slot.DISTANCE), enter = enter(Slot.DISTANCE), placeholder = distLabel(st.dist),
            )
        }
        if (Field.TIME in fields) TimeField(state, form, focus.getValue(Slot.MIN), focus.getValue(Slot.SEC), enter(Slot.MIN), enter(Slot.SEC))
        if (hasReps && st.mode == TrainingMode.DORIAN) {
            Chips(Modifier.padding(bottom = 10.dp)) {
                listOf(false, true).forEach { w ->
                    Chip(state.t(if (w) "warmup" else "working"), form.warmup == w, { onWorking(w) }, Modifier.semantics { this.selected = form.warmup == w })
                }
            }
            if (!form.warmup) Stepper(state.t("afterFailure"), form.after, { form.after = it }, 1.0, integer = true, enter = submit, placeholder = "0")
        }
        if (hasReps && st.mode == TrainingMode.LYLE) RirChips(state, form)
        if (showComment) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Txt(state.t("setComment"), muted = true, small = true, modifier = Modifier.padding(bottom = 4.dp))
                Field(form.comment, { form.comment = it }, state.t("setComment"), Modifier.fillMaxWidth(), imeAction = submit.action, onImeAction = submit.run)
            }
        }
        Actions {
            Btn(state.t(if (editing) "update" else "save"), save, kind = BtnKind.PRIMARY, enabled = canSave)
            Btn(state.t(if (editing) "delete" else "clear"), clearOrDelete, kind = if (editing) BtnKind.DANGER else BtnKind.NORMAL)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (!showComment) LinkBtn("+ ${state.t("addComment")}", openComment)
            if (Field.WEIGHT in fields) {
                val v = fromForm(form, ex, state.settings)
                LinkBtn(state.t("tools"), { state.open(Screen.Tools(v?.weight, v?.reps)) })
            }
        }
    }
}

/** A labelled number input with −/+ buttons (ExerciseScreen.tsx `Stepper`); `enter` = the keyboard's Enter key. */
@Composable
private fun Stepper(
    label: String, value: String, onChange: (String) -> Unit, step: Double, integer: Boolean = false,
    focus: FocusRequester? = null, enter: Enter? = null, placeholder: String? = null,
) {
    fun bump(dir: Int) {
        val next = maxOf(0.0, (parse(value) ?: 0.0) + dir * step)
        onChange(if (integer) Math.round(next).toString() else num(next, 3))
    }
    Column(Modifier.padding(bottom = 10.dp)) {
        Txt(label, Modifier.padding(bottom = 4.dp), muted = true, small = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("−", "$label −${num(step, 3)}", { bump(-1) })
            Field(
                value, onChange, label, Modifier.weight(1f).then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
                number = true, imeAction = enter?.action ?: ImeAction.Default, onImeAction = enter?.run, selectOnFocus = true,
                placeholder = placeholder,
            )
            IconBtn("+", "$label +${num(step, 3)}", { bump(1) })
        }
    }
}

/** Minutes and seconds, with ±15 s buttons (ExerciseScreen.tsx `TimeField`). */
@Composable
private fun TimeField(state: AppState, form: Form, minFocus: FocusRequester, secFocus: FocusRequester, minEnter: Enter, secEnter: Enter) {
    val time = state.t("time")
    fun bump(d: Int) {
        val total = maxOf(0.0, (parse(form.min) ?: 0.0) * 60 + (parse(form.sec) ?: 0.0) + d)
        form.min = Math.floor(total / 60).toLong().toString()
        form.sec = Math.round(total % 60).toString()
    }
    val total = (parse(form.min) ?: 0.0) * 60 + (parse(form.sec) ?: 0.0)
    Column(Modifier.padding(bottom = 10.dp)) {
        Txt(if (total > 0) "$time (${fmtTime(total)})" else time, Modifier.padding(bottom = 4.dp), muted = true, small = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("−", "$time −15 s", { bump(-15) })
            Field(
                form.min, { form.min = it }, "$time (${state.t("min")})", Modifier.weight(1f).focusRequester(minFocus),
                number = true, imeAction = minEnter.action, onImeAction = minEnter.run, selectOnFocus = true, placeholder = state.t("min"),
            )
            Txt(":", bold = true, size = 22.sp)
            Field(
                form.sec, { form.sec = it }, "$time (${state.t("sec")})", Modifier.weight(1f).focusRequester(secFocus),
                number = true, imeAction = secEnter.action, onImeAction = secEnter.run, selectOnFocus = true, placeholder = state.t("sec"),
            )
            IconBtn("+", "$time +15 s", { bump(15) })
        }
    }
}

/** One of today's sets (`.set-row`): number, text, comment, record mark; the selected one is highlighted. */
@Composable
private fun SetRow(
    state: AppState, ex: Exercise, load: LoadType, n: Int, s: WorkoutSet, selected: Boolean, record: Boolean,
    effort: String, effective: SetEffort?, showTick: Boolean, onTick: (Boolean) -> Unit, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    val fg = if (selected) p.activeText else p.text
    val dim = s.planned == true || (state.settings.markDone && s.done != true)
    Row(
        Modifier.fillMaxWidth().alpha(if (dim) 0.55f else 1f)
            .background(if (selected) p.active else androidx.compose.ui.graphics.Color.Transparent, shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Txt(n.toString(), Modifier.padding(start = 4.dp), color = if (selected) p.activeText else p.muted)
        Column(Modifier.weight(1f)) {
            Txt(state.i18n.setText(s, ex.kind, state.settings, load) + effort, bold = true, color = fg)
            if (!s.comment.isNullOrEmpty()) Txt(s.comment!!, small = true, color = if (selected) p.activeText else p.muted)
        }
        if (effective != null) EffBadge(state, effective)
        if (record) Trophy(state.t("record"), Modifier.explains(state, Topic.RECORD).padding(8.dp))
        if (showTick) {
            val on = s.done == true
            Box(
                Modifier.size(44.dp).toggleable(on, role = Role.Checkbox, onValueChange = onTick)
                    .semantics { contentDescription = "${state.t("setDone")} $n" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(24.dp).background(if (on) p.primary else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(6.dp))
                        .border(2.dp, if (on) p.primary else p.muted, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) { if (on) Txt("✓", color = p.primaryText, bold = true, small = true) }
            }
        }
    }
}

/** One of last time's sets: tap to copy it into the form. */
@Composable
private fun PrevRow(state: AppState, ex: Exercise, load: LoadType, s: WorkoutSet, record: Boolean, effort: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Txt(state.i18n.setText(s, ex.kind, state.settings, load) + effort, size = 15.sp)
            if (!s.comment.isNullOrEmpty()) Txt(s.comment!!, small = true, muted = true)
        }
        if (record) Trophy(state.t("record"))
    }
}

/** "Thu 12 Nov 2026" (with the weekday) or "12 Nov 2026", in the language's format. */
private fun longDate(d: String, locale: Locale, short: Boolean = false): String =
    SimpleDateFormat(if (short) "d MMM yyyy" else "EEE d MMM yyyy", locale).format(parseIso(d).time)
