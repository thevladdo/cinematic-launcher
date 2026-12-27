package cinematic.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.R
import cinematic.launcher.duration
import cinematic.launcher.locale
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** The surface of the settings and of the history, which leaves only the rail in sight. */
val SHEET = Color(0xFF0E1020)

fun Modifier.sheet(p: () -> Float, origin: TransformOrigin) = offset(168.dp, 36.dp).size(1716.dp, 1128.dp).graphicsLayer {
    alpha = (p() * 1.6f).coerceIn(0f, 1f); transformOrigin = origin; scaleX = .9f + .1f * p(); scaleY = scaleX
}.clip(RoundedCornerShape(44.dp)).background(SHEET)
    .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }

private const val ROWS = 8
private val BEND = 24.dp

private fun YearMonth.name(locale: Locale) = label(locale) + if (year == YearMonth.now().year) "" else " $year"

/** Every month is a cinema with a seat for each half hour. The one picked is on stage, the others wait below. */
@Composable
fun HistoryPanel(p: () -> Float, row: List<AppEntry>, months: Map<YearMonth, Map<String, Long>>, days: Map<LocalDate, Map<String, Long>>, close: () -> Unit) {
    val visible by remember { derivedStateOf { p() > 0f } }
    if (!visible) return
    val now = YearMonth.now()
    val res = LocalResources.current
    val locale = res.locale
    var picked by remember { mutableStateOf(now) }
    val totals = remember(row, months, now) {
        val some = months.keys.filter { it <= now && seen(row, months[it]).total() > 0 }
        generateSequence(some.minOrNull() ?: now) { it.plusMonths(1) }.takeWhile { it <= now }.map { it to seen(row, months[it]).total() }.toList()
    }
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) { clock.animateTo(3f, tween(3000, easing = LinearEasing)) }
    val e = remember { Entrance { clock.value } }

    @Composable
    fun chart(month: YearMonth, e: Entrance) =
        Chart(days, bands(seen(row, months[month]).filter { it.second > 0 }), null, if (month == now) LocalDate.now() else month.atEndOfMonth(), e, .25f, month == now)

    Box(Modifier.sheet(p, TransformOrigin(.1f, .85f))) {
        Pill(stringResource(R.string.close), Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 32.dp), onClick = close)
        AnimatedContent(picked, Modifier.fillMaxSize(), { fadeIn(tween(420, 120)) togetherWith fadeOut(tween(200)) }, label = "month") { month ->
            val seats = remember { Animatable(0f) }
            LaunchedEffect(Unit) { seats.animateTo(3f, tween(3000, easing = LinearEasing)) }
            val c = chart(month, remember { Entrance { seats.value } })
            val total = totals.firstOrNull { it.first == month }?.second ?: 0L
            val before = totals.firstOrNull { it.first == month.minusMonths(1) }?.second ?: 0L
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().padding(start = 60.dp, top = 28.dp)) {
                    // Months saved without their days have no seats on screen, so the hours say how many.
                    val seats = c.seats().takeIf { it > 0 }
                        ?: ((total + HALF_HOUR / 2) / HALF_HOUR).toInt().coerceAtLeast(if (total > 0) 1 else 0)
                    val name = month.name(locale)
                    val text = res.seats(seats, name)
                    val at = text.lastIndexOf(name)
                    BasicText(
                        AnnotatedString(text, listOf(AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.SemiBold), at, at + name.length))),
                        Modifier.width(1400.dp).height(92.dp).wrapContentHeight(), style(68.sp, weight = FontWeight.Light).copy(letterSpacing = (-.03).em), maxLines = 1,
                        autoSize = TextAutoSize.StepBased(32.sp, 68.sp),
                    )
                    // Next to the exact time a rounded difference is enough.
                    val change = if (before > 0) res.versus(total, before, month.minusMonths(1)) { res.spell(if (it < 3_600_000) it else (it + 1_800_000) / 3_600_000 * 3_600_000) } else null
                    T(
                        listOfNotNull(if (total > 0) res.spell(total) else null, change?.replaceFirstChar { it.lowercase(locale) }).joinToString(", ").replaceFirstChar { it.titlecase(locale) },
                        28.sp, Modifier.padding(start = 4.dp, top = 4.dp), Soft,
                    )
                }
                Screen(e, Modifier.padding(top = 88.dp).size(1240.dp, 74.dp))
                Box(Modifier.width(1500.dp)) { Seats(c, ROWS, 39.dp, 9.dp, BEND) }
                Row(Modifier.width(1500.dp).height(52.dp).padding(top = 8.dp).clearAndSetSemantics { }) {
                    for (d in 1..c.count) {
                        val side = (d - (c.count + 1) / 2f) / (c.count / 2f)
                        Box(Modifier.weight(1f).wrapContentWidth(unbounded = true).offset(y = BEND * -(side * side)), Alignment.Center) { DateLabel(c, d) }
                    }
                }
                Legend(c.bands, c.e, Modifier.padding(horizontal = 60.dp), Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally), .7f)
            }
        }
        if (totals.size == 1) T(
            stringResource(R.string.history_one_month), 24.sp, Modifier.align(Alignment.BottomStart).padding(64.dp, 56.dp).width(1100.dp).enter(e, .6f, .6f),
            Soft, lines = 2, lineHeight = 34.sp,
        ) else Row(
            Modifier.align(Alignment.BottomStart).padding(horizontal = 44.dp, vertical = 26.dp).fillMaxWidth().horizontalScroll(rememberScrollState(Int.MAX_VALUE)),
            Arrangement.spacedBy(8.dp),
        ) {
            totals.forEachIndexed { i, (month, ms) ->
                val on = month == picked
                val lit by animateFloatAsState(if (on) 1f else .62f, tween(320), label = "month")
                Column(
                    Modifier.enter(e, .5f + (totals.lastIndex - i) * .05f, .7f, dy = 24.dp).press(stringResource(R.string.show_month), .96f) { picked = month }
                        .semantics { selected = on }.clearAndSetSemantics { contentDescription = "${month.label(locale)} ${month.year}, ${duration(ms)}" }
                        .background(Color(0x14FFFFFF).copy(alpha = .08f * (lit - .62f) / .38f), RoundedCornerShape(24.dp)).padding(16.dp, 14.dp),
                    Arrangement.spacedBy(3.dp),
                ) {
                    Crowd(chart(month, e), lit)
                    T(month.name(locale).replaceFirstChar { it.titlecase(locale) }, 23.sp, Modifier.padding(top = 10.dp), if (on) Ink else Soft, FontWeight.Medium)
                    T(duration(ms), 20.sp, color = Dim)
                }
            }
        }
    }
}

/** The cinema screen, with the light it throws on the first rows. */
@Composable
private fun Screen(e: Entrance, modifier: Modifier) = Canvas(modifier) {
    val on = e.p(.2f, 1.4f)
    val h = 26.dp.toPx()
    val edge = Path().apply { moveTo(0f, h); quadraticTo(size.width / 2, -h, size.width, h) }
    val beam = Path().apply {
        addPath(edge)
        lineTo(size.width * 1.05f, size.height * 2.6f); quadraticTo(size.width / 2, size.height * 1.9f, -size.width * .05f, size.height * 2.6f); close()
    }
    drawPath(beam, Brush.verticalGradient(0f to Ink, 1f to Color.Transparent, endY = size.height * 2.5f), alpha = .15f * on)
    drawPath(edge, Ink, .9f * on, Stroke(5.dp.toPx(), cap = StrokeCap.Round))
}

/** A cinema from far away: a dot per seat. */
@Composable
private fun Crowd(c: Chart, lit: Float) {
    val spots = remember(c.days, c.bands) { List(c.count) { d -> taken(c.bands.map { c.on(it, d + 1) }, ROWS) } }
    Canvas(Modifier.size(164.dp, 86.dp)) {
        val step = Size(size.width / 31, size.height / ROWS)
        for (d in 0 until c.count) for (r in 0 until ROWS) {
            val who = spots[d].getOrNull(r)
            drawCircle(if (who == null) Ink else c.bands[who].color, 2.dp.toPx(), Offset((d + .5f) * step.width, size.height - (r + .5f) * step.height), if (who == null) .13f else lit)
        }
    }
}
