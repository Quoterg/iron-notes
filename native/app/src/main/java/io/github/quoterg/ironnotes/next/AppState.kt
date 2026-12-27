package io.github.quoterg.ironnotes.next

import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.quoterg.ironnotes.core.Category
import io.github.quoterg.ironnotes.core.DayData
import io.github.quoterg.ironnotes.core.Exercise
import io.github.quoterg.ironnotes.core.IronCore
import io.github.quoterg.ironnotes.core.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The bottom tabs (app.tsx TABS). */
enum class Tab(val key: String) { LOG("log"), CALENDAR("calendar"), ROUTINES("routines"), BODY("body"), SETTINGS("settings") }

/** A screen stacked over the tabs (nav.ts `Screen`); more kinds arrive with later milestones. */
sealed interface Screen : java.io.Serializable {
    /** Add an exercise to `date` (the picker: categories → exercises, search). */
    data class Pick(val date: String) : Screen
    /** Log sets of one exercise on one day. */
    data class Exercise(val id: String, val date: String) : Screen
    /** The day's workout comment. */
    data class Comment(val date: String) : Screen
    /** Copy a previous workout into `date`. */
    data class Copy(val date: String) : Screen
    /** Save `date`'s workout as a routine day. */
    data class SaveWorkout(val date: String) : Screen
    /** A routine (null = new). */
    data class Routine(val id: String?) : Screen
    /** One day of a routine (dayId null = new). */
    data class RoutineDay(val routineId: String, val dayId: String?) : Screen
    /** Training programs. */
    data object Programs : Screen
    /** Effective reps per muscle group: body map, bars, last weeks. */
    data object Muscles : Screen
    /** Statistics for a period. */
    data object Analysis : Screen
    /** The cycle / block review. */
    data object Review : Screen
    /** One body measure (id null: none, closes itself). */
    data class Metric(val id: String?) : Screen
    /** Create or edit an exercise (id null = new; `date`: a new one from "Add exercise" goes on to log it; `name`: what was searched for). */
    data class EditExercise(val id: String?, val categoryId: String?, val date: String? = null, val name: String? = null) : Screen
    /** Create or edit a category (id null = new). */
    data class Category(val id: String?) : Screen
    /** Exercises and categories: the picker in manage mode (tap = edit, new exercise / category). */
    data object ManageExercises : Screen
    /** The calculators; `weight` in kg and `reps` prefill (from the set being entered). */
    data class Tools(val weight: Double?, val reps: Double?) : Screen
    /** A day's workout summary, shared as text or an image. */
    data class Summary(val date: String) : Screen
}

/** Screens that log to (or read) one day: they close when the app comes back on a new day. */
internal fun Screen.isDated(): Boolean = when (this) {
    is Screen.Pick, is Screen.Exercise, is Screen.Comment, is Screen.Copy, is Screen.SaveWorkout, is Screen.Summary -> true
    is Screen.EditExercise -> date != null
    else -> false
}

/** Away at least this long, coming back on another day starts at today (shorter: a workout past midnight goes on). */
internal const val NEW_DAY_AFTER_MS = 3 * 3_600_000L

/** Whether coming back to the app should show today: the day changed since it was left, and that was a while ago. */
internal fun startsNewDay(leftDay: String, today: String, awayMs: Long): Boolean = leftDay != today && awayMs >= NEW_DAY_AFTER_MS

class Toast(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

/**
 * The app's state (state.ts): settings, the exercise library, the shown day and its sets, the screen
 * stack and the toast. Reads and writes go to the Rust core on Core.queue; Compose state is only
 * changed on the main thread. Screens call `run { core -> … }` for writes and then reload what changed.
 */
class AppState(context: Context, val scope: CoroutineScope) {
    private val app = context.applicationContext
    val i18n: I18n = I18n.load(app)

    var ready by mutableStateOf(false); private set
    var settings by mutableStateOf(defaultSettings()); private set
    var categories by mutableStateOf<List<Category>>(emptyList()); private set
    var exercises by mutableStateOf<List<Exercise>>(emptyList()); private set

    // Lookups rebuilt only when the lists change (they are read for every row on every recomposition).
    val exById: Map<String, Exercise> by derivedStateOf { exercises.associateBy { it.id } }
    val catById: Map<String, Category> by derivedStateOf { categories.associateBy { it.id } }

    /** The theme choice (per device, like the web's localStorage key). */
    var theme by mutableStateOf(ThemeChoice.load(app)); private set
    fun chooseTheme(c: ThemeChoice) {
        theme = c
        ThemeChoice.save(app, c)
    }

    var tab by mutableStateOf(Tab.LOG)
    var date by mutableStateOf(today()); private set
    /** The shown day's data once loaded (null while another day loads: show nothing, as the web does). */
    var day by mutableStateOf<DayData?>(null); private set

    val stack = mutableStateListOf<Screen>()
    var toast by mutableStateOf<Toast?>(null); private set
    private var toastJob: Job? = null

    private fun core(): IronCore = Core.get(app)

    // ---- Leaving and coming back ----

    /** Today as last seen: read by the date header, so "Today" turns into "Yesterday" after midnight. */
    var todaySeen by mutableStateOf(today()); private set
    private var leftAt = 0L

    /** Whether the app is on screen (between onStart and onStop). */
    var onScreen = true; private set

    /** The app goes to the background. */
    fun left(now: Long = System.currentTimeMillis()) {
        onScreen = false
        leftAt = now
        todaySeen = today()
    }

    /** The app comes back: on a new day it shows today, not the day (or the exercise) left open yesterday. */
    fun returned(now: Long = System.currentTimeMillis()) {
        onScreen = true
        val t = today()
        if (leftAt > 0 && startsNewDay(todaySeen, t, now - leftAt)) {
            if (stack.any { it.isDated() }) stack.clear()
            if (ready) loadDay(t) else date = t
        }
        todaySeen = t
    }

    /** What is open, kept by Android while it closes the app for memory (typical during a long rest on an old phone). */
    fun save(out: android.os.Bundle) {
        out.putString("tab", tab.name)
        out.putString("date", date)
        // Saved while leaving, before onStop on older Androids: the time is now, not the last time it was left.
        out.putString("today", today())
        out.putLong("leftAt", System.currentTimeMillis())
        out.putSerializable("stack", ArrayList(stack))
    }

    fun restore(from: android.os.Bundle) {
        // An app update in between may have changed the screens: then it just starts at the log.
        runCatching {
            @Suppress("DEPRECATION", "UNCHECKED_CAST")
            val screens = from.getSerializable("stack") as? ArrayList<Screen> ?: return
            tab = Tab.valueOf(from.getString("tab") ?: return)
            date = from.getString("date") ?: return
            todaySeen = from.getString("today") ?: return
            leftAt = from.getLong("leftAt")
            stack.clear()
            stack.addAll(screens)
        }
    }

    /** A backup handed over by the web app's "Move to the Android app" (or opened as a file), awaiting the confirm. */
    var incomingBackup by mutableStateOf<String?>(null)

    /** Bumped when a backup or safety copy was written, so Settings reads the dates again. */
    var backupTick by mutableIntStateOf(0)

    /** A term being explained (Explain.kt), shown over everything. */
    var explaining by mutableStateOf<Topic?>(null)

    /**
     * Reads a shared / opened backup file (off the main thread, at most [MAX_BACKUP_BYTES] — any app can send
     * one) and asks before restoring it.
     */
    fun receiveBackup(uri: android.net.Uri) = scope.launch {
        val text = withContext(Dispatchers.IO) {
            runCatching { app.contentResolver.openInputStream(uri)?.use { readTextCapped(it) } }.getOrNull()
        }
        if (text.isNullOrBlank()) showToast(t("notBackup")) else incomingBackup = text
    }

    /** Restores the incoming backup (replacing this app's data), then reloads everything. */
    fun restoreIncoming() {
        val text = incomingBackup ?: return
        incomingBackup = null
        scope.launch {
            try {
                // A copy of the data as it is first, kept only if the restore works (Q5).
                withContext(Dispatchers.IO) { AutoBackup.restoreWithSafety(app, text) }
                backupTick++
                RoutineStore.load(this@AppState)
                BodyStore.load(this@AppState)
                stack.clear()
                tab = Tab.LOG
                start().join()
                showToast(t("restoredSafety"))
            } catch (e: AutoBackup.SafetyFailed) {
                showToast(t("safetyFailed"))
                incomingBackup = text // still there to try again
            } catch (e: io.github.quoterg.ironnotes.core.CoreException.InvalidBackup) {
                showToast(t("notBackup"))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("IronNotes", "restore failed", e)
                showToast(t("notBackup"))
            }
        }
    }

    private var startJob: Job? = null

    /**
     * Opens the database, loads settings, the library and today. A new call cancels a running one, so an
     * older load can't finish last and put stale data back on screen (after a restore).
     */
    fun start(): Job {
        startJob?.cancel()
        return scope.launch {
            val (s, lib) = withContext(Core.queue) { core().settings() to core().library() }
            applySettings(s)
            categories = lib.categories.sortedBy { it.order }
            exercises = lib.exercises
            // An existing user (an update, a restore): the first-run card was never seen but isn't for them.
            if (!seen(HINT_SETUP) && withContext(Core.queue) { core().hasAnySets() }) markSeen(HINT_SETUP)
            ready = true
            loadDay(date).join()
        }.also { startJob = it }
    }

    internal fun applySettings(s: Settings) {
        settings = s
        i18n.lang = s.lang?.name?.lowercase() ?: I18n.detect()
        i18n.gymEnglish = s.gymEnglish == true
    }

    fun loadDay(d: String) = scope.launch {
        date = d
        if (day?.date != d) day = null
        val data = withContext(Core.queue) { core().day(d) }
        if (date == d) day = data
        // Something is logged (by any route — a set, a copied workout, a routine): no first-run card again.
        if (data.sets.isNotEmpty()) markSeen(HINT_SETUP)
    }

    fun reloadLibrary() = scope.launch {
        val lib = withContext(Core.queue) { core().library() }
        categories = lib.categories.sortedBy { it.order }
        exercises = lib.exercises
    }

    /** Shown at once, then written: the next change builds on this one, however slow the phone is. */
    fun putSettings(s: Settings) {
        applySettings(s)
        run({ it.putSettings(s) }, { reloadSettings() })
    }

    /** After the core changed the settings itself (a program moved on, its routine was deleted). */
    fun reloadSettings() = run({ it.settings() }) { applySettings(it) }

    /** A write (or read) on the core, off the main thread and in order; then `after` on the main thread. Errors → toast. */
    fun <T> run(work: (IronCore) -> T, onError: () -> Unit = {}, after: (T) -> Unit = {}) = runOn(Core.queue, work, onError, after)

    /** As [run], for slow file work (a backup to a cloud folder): it doesn't hold up the screens' reads. */
    fun <T> runFile(work: (IronCore) -> T, onError: () -> Unit = {}, after: (T) -> Unit = {}) = runOn(Dispatchers.IO, work, onError, after)

    private fun <T> runOn(on: kotlinx.coroutines.CoroutineDispatcher, work: (IronCore) -> T, onError: () -> Unit, after: (T) -> Unit) = scope.launch {
        try {
            val r = withContext(on) { work(core()) }
            after(r)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            onError()
            showToast(e.message ?: e.toString())
        }
    }

    private var adding = false

    /**
     * Adds a whole workout to `d` (a routine day, a copy) and shows it. Ignored while one is being added, so a
     * double tap doesn't log it twice. Logging a program's workout moves the program on: the settings are read again.
     */
    fun addToDay(d: String, work: (IronCore) -> Unit, after: () -> Unit) {
        if (adding) return
        adding = true
        scope.launch {
            try {
                applySettings(withContext(Core.queue) { core().let { work(it); it.settings() } })
                after()
                loadDay(d).join()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(e.message ?: e.toString())
            } finally {
                adding = false
            }
        }
    }

    fun open(screen: Screen) {
        if (stack.lastOrNull() != screen) stack.add(screen) // a double tap opens it once
    }

    /** `to` instead of `from`, if that is still the open screen (the user may have gone back meanwhile). */
    fun replaceTop(from: Screen, to: Screen) {
        if (stack.lastOrNull() == from) stack[stack.lastIndex] = to
    }

    /** Closes `screen` after its work is done, if it is still the open one. */
    fun close(screen: Screen?) {
        if (screen != null && stack.lastOrNull() == screen) back()
    }

    /** Back: the top screen, else false (the system closes the app). */
    fun back(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun showToast(text: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
        toastJob?.cancel()
        toast = Toast(text, actionLabel, action)
        toastJob = scope.launch {
            delay(if (action != null) 5000 else 2500)
            toast = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        toast = null
    }

    /** One-time hints already shown and closed (per device, like the theme). */
    private val seenHints = mutableStateListOf<String>().apply {
        addAll(app.getSharedPreferences(HINTS, Context.MODE_PRIVATE).getStringSet(HINTS, emptySet()).orEmpty())
    }

    fun seen(hint: String) = hint in seenHints

    @android.annotation.SuppressLint("UseKtx") // no core-ktx dependency
    fun markSeen(hint: String) {
        if (hint in seenHints) return
        seenHints.add(hint)
        app.getSharedPreferences(HINTS, Context.MODE_PRIVATE).edit().putStringSet(HINTS, seenHints.toSet()).apply()
    }

    fun t(key: String, vararg vars: Pair<String, Any>) = i18n.t(key, *vars)
    fun tn(one: String, many: String, n: Int) = i18n.tn(one, many, n)

    private companion object {
        const val HINTS = "hints"
    }
}

/** model.ts DEFAULT_SETTINGS (the core's `Settings::default()`). */
fun defaultSettings() = Settings(
    mode = io.github.quoterg.ironnotes.core.TrainingMode.STANDARD,
    unit = io.github.quoterg.ironnotes.core.WeightUnit.KG,
    dist = io.github.quoterg.ironnotes.core.DistUnit.KM,
    rest = 90.0,
    autoTimer = true,
    timerSound = true,
    markDone = false,
    formula = io.github.quoterg.ironnotes.core.Formula.EPLEY,
    weekStart = 1u,
    keepScreenOn = false,
    plates = null, cycle = null, light = null, program = null, diet = null,
    restNotify = null, roundPlates = null, gymEnglish = null, lang = null,
)
