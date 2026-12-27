package io.github.quoterg.ironnotes.next

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Sky.tsx: the horizon's height, the sun's arc and the clouds, in a drawing 390 wide.
private const val H = 60f
private const val RX = 150f
private const val RY = 36f
private val CLOUDS = listOf(
    "M-60 22C-20 6 30 1 62 13S128 16 150 25C96 34 0 32-60 22Z" to 0.3f,
    "M230 34C276 14 332 9 368 21S440 25 466 35C404 45 300 43 230 34Z" to 0.45f,
    "M-50 50C-8 32 40 27 72 38S134 42 154 51C102 60 8 58-50 50Z" to 0.5f,
)
/** The sun's glitter on the water, from its own x: x, y, width, height, opacity. */
private val GLITTER = listOf(floatArrayOf(-6f, 3f, 12f, 2f, 0.7f), floatArrayOf(-11f, 8f, 21f, 2.2f, 0.55f), floatArrayOf(-16f, 14f, 30f, 2.6f, 0.35f))

/**
 * The day log's sky (Sky.tsx): the sun crosses it as the day's planned sets get done, and is on the horizon
 * when none are left. Decoration only; the sea is drawn past its own height, behind the lines that follow.
 */
@Composable
internal fun Sky(state: AppState) {
    val p = LocalPalette.current
    val sets = state.day?.sets.orEmpty()
    val left = sets.count { it.planned == true || (state.settings.markDone && it.done != true) }
    val share by animateFloatAsState(if (sets.isEmpty()) 0.5f else 1f - left.toFloat() / sets.size, tween(500), label = "sun")
    val clouds = remember { CLOUDS.map { (d, o) -> PathParser().parsePathString(d).toPath() to o } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = min(maxWidth, 460.dp) / 390f
        Canvas(Modifier.fillMaxWidth().height(8.dp + unit * (H + 20f))) {
            val u = unit.toPx()
            val horizon = 8.dp.toPx() + H * u
            val seaH = 120.dp.toPx()
            drawRect(Brush.verticalGradient(*p.sky.toTypedArray(), endY = horizon), size = Size(size.width, horizon))
            drawRect(Brush.verticalGradient(*p.sea.toTypedArray(), startY = horizon, endY = horizon + seaH), Offset(0f, horizon), Size(size.width, seaH))
            val sunX = 195f - RX * cos(PI.toFloat() * share)
            val sun = Offset(sunX, H - RY * sin(PI.toFloat() * share))
            translate((size.width - 390f * u) / 2f, 8.dp.toPx()) {
                scale(u, u, Offset.Zero) {
                    for ((path, o) in clouds) drawPath(path, p.cloud, alpha = o)
                    clipRect(-900f, -300f, 1300f, H) {
                        drawCircle(
                            Brush.radialGradient(0f to p.sunGlow.copy(alpha = 0.85f), 0.35f to p.sunGlow.copy(alpha = 0.35f), 1f to p.sunGlow.copy(alpha = 0f), center = sun, radius = 32f),
                            32f, sun,
                        )
                        drawCircle(p.sun, 12f, sun)
                    }
                    for (g in GLITTER) drawRoundRect(p.shine, Offset(sunX + g[0], H + g[1]), Size(g[2], g[3]), CornerRadius(g[3] / 2f), alpha = g[4])
                }
            }
            drawLine(p.shine, Offset(0f, horizon), Offset(size.width, horizon), 1.2f * u, alpha = 0.75f)
        }
    }
}

private fun lineIcon(name: String, d: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    .addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    .build()

/** The tabs' line icons (icons.tsx TAB_PATHS). */
private val TAB_ICONS = mapOf(
    Tab.LOG to lineIcon("log", "M6.5 4h11A1.5 1.5 0 0 1 19 5.5v13a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 18.5v-13A1.5 1.5 0 0 1 6.5 4ZM8.5 9h7M8.5 13h7M8.5 16.5h4"),
    Tab.CALENDAR to lineIcon("calendar", "M6.5 6h11A1.5 1.5 0 0 1 19 7.5v11a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 18.5v-11A1.5 1.5 0 0 1 6.5 6ZM5 10.5h14M9 4v3.5M15 4v3.5"),
    Tab.ROUTINES to lineIcon("routines", "M7 7v10M4 9.5v5M17 7v10M20 9.5v5M7 12h10"),
    Tab.BODY to lineIcon("body", "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2ZM8 11a4.5 4.5 0 0 1 8 0ZM12 11l1.2-2"),
    Tab.SETTINGS to lineIcon("settings", "M4 7h9M18.5 7H20M4 17h1.5M11 17h9M18.4 7a2.6 2.6 0 1 1-5.2 0 2.6 2.6 0 0 1 5.2 0ZM10.8 17a2.6 2.6 0 1 1-5.2 0 2.6 2.6 0 0 1 5.2 0Z"),
)
internal val Tab.icon: ImageVector get() = TAB_ICONS.getValue(this)
