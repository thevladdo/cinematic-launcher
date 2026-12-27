package cinematic.launcher.ui

import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.R
import cinematic.launcher.duration
import cinematic.launcher.locale
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as DateStyle
import java.util.Locale
import kotlin.math.abs

/** Apps that fit in the chart before its rows overlap. */
const val MAX_BARS = 7

/** Counts whole minutes only, so the total matches the sum of the times on screen. */
fun seen(row: List<AppEntry>, hours: Map<String, Long>?) =
    row.map { it to (hours?.get(it.pkg) ?: 0L) / 60_000 * 60_000 }.sortedByDescending { it.second }

fun List<Pair<AppEntry, Long>>.total() = sumOf { it.second }

fun YearMonth.label(locale: Locale): String = month.getDisplayName(DateStyle.FULL, locale)

/** A sentence with the name of a month. In Italian “a” becomes “ad” before aprile and agosto. */
private fun Resources.phrase(id: Int, vararg words: String): String =
    getString(id, *words).let { if (getString(R.string.language) == "it") it.replace(Regex("\\b([Aa]) (?=a)"), "$1d ") else it }

fun Resources.versus(now: Long, before: Long, month: YearMonth): String {
    val d = now / 60_000 - before / 60_000
    val name = month.label(locale)
    return if (d == 0L) phrase(R.string.hours_same, name)
    else phrase(if (d > 0) R.string.hours_more else R.string.hours_less, duration(abs(d) * 60_000), name)
}

@Composable
fun BigHours(ms: Long, modifier: Modifier, e: Entrance, start: Float) {
    val digits = style(104.sp, weight = FontWeight.Light).copy(letterSpacing = (-2).sp, lineHeight = 128.sp)
    val units = style(46.sp, Soft, FontWeight.Light).copy(lineHeight = 84.sp)
    Rolling(duration(ms), { if (it.isDigit()) digits else units }, modifier, e, start)
}

@Composable
fun HoursPanel(
    row: List<AppEntry>, months: Map<YearMonth, Map<String, Long>>?, days: Map<Int, Map<String, Long>>, focus: AppEntry?, today: LocalDate, e: Entrance,
    modifier: Modifier, ask: () -> Unit, history: () -> Unit,
) = Box(modifier) {
    val res = LocalResources.current
    if (months == null) {
        Column(Modifier.enter(e, 1.7f, .6f, dy = 20.dp), Arrangement.spacedBy(26.dp)) {
            T(stringResource(R.string.hours_question), 40.sp, weight = FontWeight.Light)
            T(
                stringResource(R.string.hours_why),
                24.sp, Modifier.width(1400.dp), Soft, lines = 2, lineHeight = 34.sp,
            )
            Pill(stringResource(R.string.hours_start), solid = true, onClick = ask)
        }
        return@Box
    }
    val month = YearMonth.from(today)
    val apps = seen(row, months[month]).filter { it.second > 0 }
    val total = apps.total()
    val before = seen(row, months[month.minusMonths(1)]).total()
    val past = months.any { (m, _) -> m < month && seen(row, months[m]).total() > 0 }
    val name = month.label(res.locale)
    Column(Modifier.width(540.dp).then(if (past) Modifier.press(stringResource(R.string.hours_history), .97f, history) else Modifier)) {
        if (total == 0L) T(
            res.phrase(R.string.hours_none, name), 40.sp, Modifier.enter(e, 1.7f, .6f, dy = 20.dp), Soft, FontWeight.Light,
            lines = 2, lineHeight = 52.sp,
        ) else {
            T(res.phrase(R.string.hours_month, name), 28.sp, Modifier.enter(e, 1.7f, .4f), Soft)
            BigHours(total, Modifier.padding(top = 6.dp), e, 1.75f)
        }
        if (past) Row(Modifier.padding(top = 18.dp).enter(e, 2.1f, .5f), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            T(if (total > 0 && before > 0) res.versus(total, before, month.minusMonths(1)) else stringResource(R.string.hours_history), 23.sp, color = Soft)
            Glyph(Icons.NEXT, 20.dp, color = Soft)
        }
    }
    // Past the first few, apps share one entry: more colours would be hard to tell apart.
    val shown = apps.take(if (apps.size > MAX_COLORS) MAX_COLORS - 1 else MAX_COLORS)
    val rest = apps.drop(shown.size)
    val bands = shown.map { (app, ms) -> Band(app.label, toneOf(app), setOf(app.pkg), ms) } +
        if (rest.isEmpty()) emptyList() else listOf(Band(stringResource(R.string.others, rest.size), Color(0xFF7C819B), rest.map { it.first.pkg }.toSet(), rest.total()))
    Column(Modifier.offset(600.dp).width(1076.dp)) {
        Days(today, days, bands, focus?.pkg, e, 1.75f)
        FlowRow(Modifier.padding(top = 22.dp), Arrangement.spacedBy(30.dp), Arrangement.spacedBy(8.dp)) {
            bands.forEachIndexed { i, b ->
                Row(Modifier.enter(e, 2.1f + i * .06f, .5f, dy = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).background(b.color, RoundedCornerShape(4.dp)))
                    T(b.label, 23.sp, color = Soft)
                    T(duration(b.ms), 23.sp, weight = FontWeight.Medium)
                }
            }
        }
    }
}

private const val MAX_COLORS = 6
private const val COLUMN = 150f

/** A column is only full from two hours up, so a short film does not look like a marathon. */
private const val FULL_DAY = 2 * 3_600_000L

private class Band(val label: String, val color: Color, val apps: Set<String>, val ms: Long) {
    fun on(day: Map<String, Long>?) = apps.sumOf { day?.get(it) ?: 0L }
}

/** One column per day of the month, stacked by app. */
@Composable
private fun Days(date: LocalDate, days: Map<Int, Map<String, Long>>, bands: List<Band>, focus: String?, e: Entrance, start: Float) {
    val month = YearMonth.from(date)
    val name = month.label(LocalResources.current.locale)
    val today = date.dayOfMonth
    val top = (1..31).maxOf { d -> bands.sumOf { it.on(days[d]) } }.coerceAtLeast(FULL_DAY).toFloat()
    val picked = bands.any { focus in it.apps }
    val light = bands.map { b -> animateFloatAsState(if (!picked || focus in b.apps) 1f else .55f, tween(400), label = "light") }
    val spoken = (1..today).mapNotNull { d ->
        bands.sumOf { it.on(days[d]) }.takeIf { it >= 60_000 }?.let { "$d $name ${duration(it)}" }
    }.joinToString().ifEmpty { stringResource(R.string.hours_no_days) }
    val count = month.lengthOfMonth()
    Canvas(Modifier.fillMaxWidth().height(COLUMN.dp).semantics { contentDescription = spoken }) {
        val step = (size.width + 8.dp.toPx()) / count
        val column = Size(step - 8.dp.toPx(), size.height)
        val gap = 3.dp.toPx()
        for (d in 1..count) {
            val x = (d - 1) * step
            val grow = e.p(start + d * .018f, .8f)
            val track = Color(0xFFC9CEF0).copy(alpha = (if (d == today) .2f else if (d < today) .09f else .045f) * grow)
            drawRoundRect(track, Offset(x, 0f), column, CornerRadius(7.dp.toPx()))
            var y = size.height
            bands.forEachIndexed { i, b ->
                val ms = b.on(days[d])
                if (ms > 0) {
                    val h = (ms / top * size.height * grow).coerceAtLeast(7.dp.toPx()).coerceAtMost(y)
                    drawRoundRect(b.color, Offset(x, y - h), Size(column.width, h), CornerRadius(5.dp.toPx()), alpha = light[i].value * grow)
                    y = (y - h - gap).coerceAtLeast(0f)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).enter(e, start + .3f, .5f, dy = 0.dp).clearAndSetSemantics { }) {
        for (d in 1..count) Box(Modifier.weight(1f).wrapContentWidth(unbounded = true), Alignment.Center) {
            if (d == today) T(stringResource(R.string.today), 20.sp, weight = FontWeight.Medium)
            else if (d % 7 == 1 && abs(d - today) > 1) T("$d", 20.sp, color = Dim)
        }
    }
}

@Composable
fun Bars(apps: List<Pair<AppEntry, Long>>, focus: String?, step: Float, e: Entrance, start: Float, modifier: Modifier) = Box(modifier) {
    val top = apps.maxOf { it.second }.coerceAtLeast(1L)
    apps.forEachIndexed { i, (app, ms) ->
        key(app.pkg) {
            val y by animateFloatAsState(i * step, spring(0.85f, 220f), label = "row")
            val light by animateFloatAsState(if (ms == 0L) 0f else if (focus == null || app.pkg == focus) 1f else .62f, tween(400), label = "light")
            val part by animateFloatAsState(ms / top.toFloat(), tween(900, easing = ExpoOut), label = "bar")
            val color = toneOf(app)
            Row(
                Modifier.offset { IntOffset(0, y.dp.roundToPx()) }.fillMaxWidth().height(44.dp)
                    .graphicsLayer { alpha = light * e.p(start + i * .06f, .5f) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T(app.label, 24.sp, Modifier.width(196.dp).padding(end = 16.dp))
                Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x14FFFFFF))) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            transformOrigin = TransformOrigin(0f, .5f)
                            scaleX = part.coerceAtLeast(.012f) * e.p(start + .1f + i * .07f, 1.2f)
                        }.background(color),
                    )
                }
                Box(Modifier.width(176.dp), Alignment.CenterEnd) { T(duration(ms), 24.sp, weight = FontWeight.Medium) }
            }
        }
    }
}
