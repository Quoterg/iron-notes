package io.github.quoterg.ironnotes.next

import io.github.quoterg.ironnotes.core.LoadType
import io.github.quoterg.ironnotes.core.PlannedSet
import io.github.quoterg.ironnotes.core.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Locale

/** What happens around a set: leaving and coming back, the next planned set, rest, editing a plan. */
class LogFlowTest {
    private fun set(id: String, weight: Double, reps: Double = 5.0, planned: Boolean? = true, warmup: Boolean? = null) = WorkoutSet(
        id = id, date = "2026-12-27", exerciseId = "e", order = 1.0, weight = weight, reps = reps, distance = null,
        time = null, comment = null, group = null, done = null, planned = planned, rir = null, after = null, warmup = warmup,
        deload = null, sore = null, at = null,
    )

    @Test fun aNewDayStartsAfterALongBreakOnly() {
        val h = 3_600_000L
        assertTrue(startsNewDay("2026-12-26", "2026-12-27", 9 * h))
        assertFalse("a workout past midnight goes on", startsNewDay("2026-12-26", "2026-12-27", h / 10))
        assertFalse(startsNewDay("2026-12-27", "2026-12-27", 9 * h))
    }

    @Test fun datedScreensCloseOnANewDay() {
        assertTrue(Screen.Exercise("e", "2026-12-26").isDated())
        assertTrue(Screen.EditExercise(null, null, "2026-12-26").isDated())
        assertFalse(Screen.EditExercise("e", null).isDated())
        assertFalse(Screen.Routine("r").isDated())
    }

    @Test fun openScreensSurviveBeingSaved() {
        val screens = arrayListOf<Screen>(Screen.Pick("2026-12-27"), Screen.EditExercise(null, "c", "2026-12-27", "Sled"), Screen.Muscles, Screen.Tools(80.0, 5.0))
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(screens) }.toByteArray()
        val back = ObjectInputStream(ByteArrayInputStream(bytes)).readObject() as ArrayList<*>
        assertEquals(screens[0], back[0])
        assertEquals(screens[1], back[1])
        assertEquals(screens[3], back[3])
        // An object screen too: `when` and the double-tap guard compare it.
        assertEquals(Screen.Muscles, back[2])
    }

    @Test fun theFormComesBackAsTyped() {
        val f = Form().also { it.weight = "82,5"; it.reps = "8"; it.comment = "slow"; it.warmup = true }
        val g = Form().also { it.restore(f.snapshot()) }
        assertEquals(f.snapshot(), g.snapshot())
        assertTrue(g.warmup)
        assertEquals("slow", g.comment)
    }

    @Test fun theNextPlannedSetShowsWhenItDiffers() {
        assertEquals("b", nextPlanned(set("a", 100.0), listOf(set("a", 100.0), set("b", 80.0)))?.id)
        assertNull(nextPlanned(set("a", 100.0), listOf(set("a", 100.0), set("b", 100.0))))
        assertEquals("b", nextPlanned(set("a", 100.0, warmup = true), listOf(set("b", 100.0)))?.id)
        assertNull(nextPlanned(set("a", 100.0), listOf(set("b", 80.0, planned = null))))
    }

    @Test fun restStartsForSetsDoneNow() {
        assertTrue(restsAfter("2026-12-27", "2026-12-27", 18))
        assertFalse(restsAfter("2026-12-20", "2026-12-27", 1))
        assertFalse(restsAfter("2026-12-26", "2026-12-27", 9))
    }

    @Test fun editingAPlanKeepsWhatWasNotEdited() {
        val a = PlannedSet(80.0, 8.0, null, null)
        val b = PlannedSet(85.0, 6.0, null, null)
        val none = PlannedSet(null, null, null, null)
        assertEquals(listOf(a, b, b), editPlan(listOf(a, b), 3, emptySet(), none))
        assertEquals(listOf(a.copy(reps = 5.0), b.copy(reps = 5.0)), editPlan(listOf(a, b), 2, setOf(Field.REPS), none.copy(reps = 5.0)))
        assertEquals(listOf(a.copy(weight = null)), editPlan(listOf(a, b), 1, setOf(Field.WEIGHT), none))
    }

    @Test fun anUntouchedFormIsRecognised() {
        val st = defaultSettings()
        val s = set("a", 100.0)
        val f = Form().also { it.load(s, st, false) }
        assertTrue(f.showsOnly(s, st))
        f.reps = "4"
        assertFalse(f.showsOnly(s, st))
    }

    @Test fun theBestSetOnAnAssistanceMachineHasTheLeastHelp() {
        val sets = listOf(set("a", 20.0, 8.0), set("b", 30.0), set("c", 20.0, 10.0))
        assertEquals("b", bestSet(sets, LoadType.TOTAL)?.id)
        assertEquals("c", bestSet(sets, LoadType.ASSISTED)?.id)
    }

    @Test fun englishTextGetsEnglishDates() {
        val was = Locale.getDefault()
        val i = I18n(emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap())
        try {
            Locale.setDefault(Locale("sv", "SE"))
            i.lang = "en"
            assertEquals("en", i.locale.language)
            Locale.setDefault(Locale.US)
            assertEquals(Locale.US, i.locale)
            i.lang = "sv"
            assertEquals("sv", i.locale.language)
        } finally {
            Locale.setDefault(was)
        }
    }
}
