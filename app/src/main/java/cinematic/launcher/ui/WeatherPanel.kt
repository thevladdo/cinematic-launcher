package cinematic.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.R
import cinematic.launcher.data.Weather
import cinematic.launcher.data.describe
import cinematic.launcher.locale
import java.time.format.TextStyle

@Composable
fun WeatherPanel(
    w: Weather?, located: Boolean, lost: Boolean, e: Entrance, modifier: Modifier, ask: () -> Unit, open: () -> Unit,
) =
    Box(modifier.press(if (located) stringResource(R.string.weather) else null, 0.98f) { if (located) open() else ask() }) {
        if (w == null) {
            Column(Modifier.align(Alignment.Center).padding(34.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                Sky(2, true, 110.dp) { 1f }
                T(
                    stringResource(if (!located) R.string.weather_where else if (lost) R.string.weather_lost else R.string.weather_wait),
                    22.sp, color = Soft, lines = 3, lineHeight = 30.sp,
                )
            }
            return@Box
        }
        Row(Modifier.offset(34.dp, 28.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Glyph(Icons.PIN, 28.dp)
            T(w.city.ifEmpty { stringResource(R.string.weather_here) }, 25.sp, Modifier.width(316.dp), weight = FontWeight.Medium)
        }
        T("${w.temp}°", 92.sp, Modifier.offset(30.dp, 66.dp), weight = FontWeight.Light)
        Box(Modifier.align(Alignment.TopEnd).offset((-26).dp, 52.dp)) { Sky(w.code, w.day, 160.dp) { e.p(1.1f, 1.3f) } }
        T(stringResource(describe(w.code)), 22.sp, Modifier.offset(34.dp, 180.dp))
        Box(Modifier.offset(34.dp, 222.dp).size(356.dp, 1.5.dp).background(Ink.copy(alpha = .16f)))
        val locale = LocalResources.current.locale
        Tight(1.2f) { Row(Modifier.offset(34.dp, 236.dp).width(356.dp), Arrangement.SpaceBetween) {
            w.days.forEachIndexed { i, d ->
                Column(Modifier.enter(e, 1.3f + i * .06f, .5f, dy = 16.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                    T(d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).trimEnd('.').replaceFirstChar(Char::uppercase), 19.sp, color = Soft)
                    val sky = stringResource(describe(d.code))
                    Box(Modifier.semantics { contentDescription = sky }) { Sky(d.code, true, 38.dp) { 1f } }
                    Row { T("${d.max}°", 20.sp, weight = FontWeight.Medium); T(" ${d.min}°", 20.sp, color = Dim) }
                }
            }
        } }
    }

@Composable
fun Sky(code: Int, day: Boolean, size: Dp, p: () -> Float) {
    val cloud = remember { PathParser().parsePathString("M34 92a24 24 0 0 1-2-48 33 33 0 0 1 63-6 27 27 0 0 1 3 54z").toPath() }
    val moon = remember { PathParser().parsePathString("M62 22a34 34 0 1 0 36 48a28 28 0 0 1-36-48z").toPath() }
    val bolt = remember { PathParser().parsePathString("M68 88l-16 24h12l-6 20 22-28h-13l7-16z").toPath() }
    val gold = Brush.verticalGradient(listOf(Color(0xFFFFD84D), Color(0xFFFFAB1F)), 0f, 100f)
    Canvas(Modifier.size(size)) {
        val k = p()
        scale(this.size.width / 140f, Offset.Zero) {
            val clear = code <= 1
            val cx = if (clear) 70f else 50f
            val cy = (if (clear) 66f else 48f) + (1 - k) * 44f
            fun DrawScope.orb() {
                if (day) {
                    repeat(10) {
                        rotate(it * 36f + k * 90f, Offset(cx, cy)) {
                            drawLine(Color(0xFFFFC53D), Offset(cx, cy - 42f), Offset(cx, cy - 34f), 4.5f, StrokeCap.Round, alpha = k)
                        }
                    }
                    drawCircle(gold, 26f, Offset(cx, cy), alpha = k)
                } else scale(if (clear) 1f else 0.8f, Offset(cx, cy)) { drawPath(moon, Color(0xFFF3E9C0), alpha = k) }
            }
            if (code <= 2) orb()
            if (code >= 2) drawContext.canvas.run {
                save(); translate(10f + (1 - k) * 34f, if (code == 2) 14f else 4f)
                val gray = if (code >= 51) listOf(Color(0xFFDDE1EF), Color(0xFF8F97B5)) else listOf(Color.White, Color(0xFFC4C9E2))
                drawPath(cloud, Brush.verticalGradient(gray, 10f, 95f), alpha = k)
                when (code) {
                    in 51..67, in 80..82 -> repeat(3) {
                        drawLine(Color(0xFF5DB8FF), Offset(42f + it * 22f, 102f), Offset(36f + it * 22f, 118f), 5f, StrokeCap.Round, alpha = k)
                    }
                    in 71..77, 85, 86 -> repeat(3) { drawCircle(Color.White, 4.5f, Offset(40f + it * 22f, 110f), alpha = k) }
                    45, 48 -> repeat(2) {
                        drawLine(Color(0xFFC4C9E2), Offset(30f, 104f + it * 12f), Offset(96f, 104f + it * 12f), 5f, StrokeCap.Round, alpha = k)
                    }
                    in 95..99 -> drawPath(bolt, Color(0xFFFFC53D), alpha = k)
                }
                restore()
            }
        }
    }
}
