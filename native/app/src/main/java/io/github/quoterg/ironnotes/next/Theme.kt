package io.github.quoterg.ironnotes.next

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The colours of styles.css (Iron Log's "Rosa molnen"): the same names, day and night. */
data class Palette(
    /** The top of the page, behind the status bar. */
    val top: Color,
    val bg: Color,
    val card: Color,
    val cardBorder: Color,
    /** Plain buttons and unselected chips. */
    val btn: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    /** Primary buttons, the toast, links. */
    val accent: Color,
    val accentText: Color,
    /** What is selected (a tab, a chip, a set). */
    val active: Color,
    val activeText: Color,
    val nav: Color,
    /** Inputs. */
    val inner: Color,
    /** Behind a bar's fill. */
    val track: Color,
    /** Danger / over target. */
    val over: Color,
    /** Record trophies. */
    val gold: Color,
    val chartTrend: Color,
    val chartPoint: Color,
    /** The day log's sky (Sky.kt); `sky` and `sea` are gradient stops. */
    val dusk: Color,
    val sun: Color,
    val sunGlow: Color,
    val cloud: Color,
    val shine: Color,
    val sky: List<Pair<Float, Color>>,
    /** Stops over 120 dp. */
    val sea: List<Pair<Float, Color>>,
    /** The page's glows: top right, top left, and the colour it fades to at the bottom. */
    val glowA: Color,
    val glowB: Color,
    val foot: Color,
    val dark: Boolean,
)

/** A pink evening sky. */
val RosaDay = Palette(
    top = Color(0xFFD5D0F6),
    bg = Color(0xFFEAE5F8),
    card = Color(0xB8FFFFFF),
    cardBorder = Color(0x99FFFFFF),
    btn = Color(0x143C1E50),
    text = Color(0xFF2C1740),
    muted = Color(0xFF5D4670),
    line = Color(0x212C1740),
    accent = Color(0xFF96285C),
    accentText = Color(0xFFFFFFFF),
    active = Color(0x1F96285C),
    activeText = Color(0xFF8A2354),
    nav = Color(0xFFFEFCFF),
    inner = Color(0xFFFFFFFF),
    track = Color(0x1A2C1740),
    over = Color(0xFFB3361C),
    gold = Color(0xFFA06400),
    chartTrend = Color(0xFFC2416A),
    chartPoint = Color(0xFF2467BD),
    dusk = Color(0xFFE2CFEE),
    sun = Color(0xFFF2577F),
    sunGlow = Color(0xFFFF8FA3),
    cloud = Color(0xFFF58FB5),
    shine = Color(0xFFEE6F90),
    sky = listOf(0f to Color(0xFFE2CFEE), 0.27f to Color(0xFFF1CFE6), 0.8f to Color(0xFFFFC4CF), 1f to Color(0xFFFFCFB0)),
    sea = listOf(0f to Color(0xFFFBC3C0), 0.23f to Color(0xFFE6C9E2), 0.75f to Color(0xFFD9D0F0), 1f to Color(0x00EAE5F8)),
    glowA = Color(0x4DFF8FA3),
    glowB = Color(0x66FFC4CF),
    foot = Color(0xFFF7F4FC),
    dark = false,
)

/** Dusk. */
val RosaNight = Palette(
    top = Color(0xFF1A1340),
    bg = Color(0xFF1B1843),
    card = Color(0x14FFF0E6),
    cardBorder = Color(0x1AFFEBDC),
    btn = Color(0x1FFFEBDC),
    text = Color(0xFFFBF7F2),
    muted = Color(0xFFCFC3E4),
    line = Color(0x24FFEBDC),
    accent = Color(0xFFFFAEBF),
    accentText = Color(0xFF2A1206),
    active = Color(0x2EFFAEBF),
    activeText = Color(0xFFFFD3DC),
    nav = Color(0xFF221D4B),
    inner = Color(0x12FFF0E6),
    track = Color(0x24FFEBDC),
    over = Color(0xFFFFA566),
    gold = Color(0xFFFFD9A0),
    chartTrend = Color(0xFFFFAEBF),
    chartPoint = Color(0xFFA5CEFF),
    dusk = Color(0xFF342055),
    sun = Color(0xFFFFF0E2),
    sunGlow = Color(0xFFFF8D9A),
    cloud = Color(0xFFFF93B4),
    shine = Color(0xFFFFB8B4),
    sky = listOf(0f to Color(0xFF342055), 0.31f to Color(0xFF54306F), 0.84f to Color(0xFFAE4A80), 1f to Color(0xFFFFA79A)),
    sea = listOf(0f to Color(0xFFD9728F), 0.19f to Color(0xFF7A4480), 0.67f to Color(0xFF3B2C66), 1f to Color(0x001B1843)),
    glowA = Color(0x38FF8D9A),
    glowB = Color(0x38B94F86),
    foot = Color(0xFF0B0A22),
    dark = true,
)

val LocalPalette = staticCompositionLocalOf { RosaNight }

/** Theme setting: null = Auto (follows the system), true = Night, false = Day. */
@Composable
fun IronTheme(night: Boolean? = null, content: @Composable () -> Unit) {
    val dark = night ?: isSystemInDarkTheme()
    CompositionLocalProvider(LocalPalette provides if (dark) RosaNight else RosaDay, content = content)
}
