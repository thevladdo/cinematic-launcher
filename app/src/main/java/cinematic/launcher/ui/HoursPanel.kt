package cinematic.launcher.ui

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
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
import kotlin.math.exp
import kotlin.math.roundToInt

/** Counts whole minutes only, so the total matches the sum of the times on screen. */
fun seen(row: List<AppEntry>, hours: Map<String, Long>?) =
    row.map { it to (hours?.get(it.pkg) ?: 0L) / 60_000 * 60_000 }.sortedByDescending { it.second }

fun List<Pair<AppEntry, Long>>.total() = sumOf { it.second }

fun YearMonth.label(locale: Locale): String = month.getDisplayName(DateStyle.FULL, locale)

/** A sentence with the name of a month. In Italian “a” becomes “ad” before aprile and agosto. */
fun Resources.phrase(id: Int, vararg words: String): String = euphonic(getString(id, *words))

private fun Resources.euphonic(text: String) = if (getString(R.string.language) == "it") text.replace(Regex("\\b([Aa]) (?=a)"), "$1d ") else text

fun Resources.seats(n: Int, month: String) = euphonic(if (n == 0) getString(R.string.seats_none, month) else getQuantityString(R.plurals.seats, n, n, month))

fun Resources.spell(ms: Long): String {
    val m = ms / 60_000
    val parts = listOfNotNull(Measure(m / 60, MeasureUnit.HOUR).takeIf { m >= 60 }, Measure(m % 60, MeasureUnit.MINUTE).takeIf { m % 60 > 0 || m < 60 })
    return MeasureFormat.getInstance(ULocale.forLocale(locale), MeasureFormat.FormatWidth.WIDE).formatMeasures(*parts.toTypedArray())
}

fun Resources.versus(now: Long, before: Long, month: YearMonth, say: (Long) -> String = ::duration): String {
    val d = now / 60_000 - before / 60_000
    val name = month.label(locale)
    return if (d == 0L) phrase(R.string.hours_same, name)
    else phrase(if (d > 0) R.string.hours_more else R.string.hours_less, say(abs(d) * 60_000), name)
}

@Composable
fun BigHours(ms: Long, modifier: Modifier, e: Entrance, start: Float, size: Float = 104f) {
    val digits = style(size.sp, weight = FontWeight.Light).copy(letterSpacing = (-size / 52).sp, lineHeight = (size * 1.23f).sp)
    val units = style((size * .442f).sp, Soft, FontWeight.Light).copy(lineHeight = (size * .808f).sp)
    Rolling(duration(ms), { if (it.isDigit()) digits else units }, modifier, e, start)
}

@Composable
fun HoursPanel(
    deck: Deck, look: Bottom, row: List<AppEntry>, months: Map<YearMonth, Map<String, Long>>?, days: Map<LocalDate, Map<String, Long>>, focus: AppEntry?,
    today: LocalDate, e: Entrance, modifier: Modifier, ask: () -> Unit, history: () -> Unit,
) = Box(modifier) {
    if (months == null) {
        Column(Modifier.enter(e, 1.7f, .6f, dy = 20.dp), Arrangement.spacedBy(26.dp)) {
            T(stringResource(R.string.hours_question), 40.sp, weight = FontWeight.Light, lines = if (deck == Deck.WIDE) 1 else 6, lineHeight = 50.sp)
            T(
                stringResource(R.string.hours_why),
                24.sp, Modifier.width(1400.dp), Soft, lines = if (deck == Deck.WIDE) 2 else 20, lineHeight = 34.sp,
            )
            Pill(stringResource(R.string.hours_start), solid = true, onClick = ask)
        }
        return@Box
    }
    val month = YearMonth.from(today)
    val apps = seen(row, months[month]).filter { it.second > 0 }
    val total = apps.total()
    val before = seen(row, months[month.minusMonths(1)]).total()
    val any = months.any { (m, _) -> m <= month && seen(row, months[m]).total() > 0 }
    val open = if (any) Modifier.press(stringResource(R.string.hours_history), .97f, history) else Modifier
    val bands = bands(apps)
    val chart = Chart(days, bands, focus?.pkg, today, e, 1.75f)
    if (deck.down) return@Box Strip(chart, total, any, open)
    Crossfade(look, Modifier.fillMaxSize(), tween(420), label = "hours") {
        Box(Modifier.fillMaxSize()) {
            if (deck != Deck.WIDE) Upright(it, deck == Deck.LINE, chart, total, before, any, open)
            else if (it == Bottom.REEL) Reel(chart, total, before, any, open)
            else {
                Number(month, total, before, any, e, Modifier.width(560.dp).then(open))
                Column(Modifier.offset(600.dp).width(1076.dp).wrapContentHeight(Alignment.Top, unbounded = true)) {
                    when (it) { Bottom.WAVE -> Wave(chart); Bottom.SEATS -> Seats(chart); else -> Days(chart) }
                    Dates(chart)
                    Legend(bands, e, Modifier.padding(top = 18.dp), Arrangement.spacedBy(30.dp))
                }
            }
        }
    }
}

/** At most three apps in a column, and two columns as even as they can be. */
fun <A> columns(apps: List<A>) = if (apps.size <= 3) listOf(apps) else apps.chunked((apps.size + 1) / 2)

@Composable
private fun Apps(c: Chart, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(44.dp)) {
    columns(c.bands).forEachIndexed { x, some ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { some.forEachIndexed { y, b -> Entry(b, Modifier.enter(c.e, 2f + (x * 3 + y) * .06f, .5f, dy = 10.dp)) } }
    }
}

/** The hours of the upright Home, one thing above the other. [roomy] is for the layout that leaves them more space. */
@Composable
private fun Upright(look: Bottom, roomy: Boolean, c: Chart, total: Long, before: Long, any: Boolean, open: Modifier) {
    val res = LocalResources.current
    val name = c.month.label(res.locale)
    val more = if (total > 0 && before > 0) res.versus(total, before, c.month.minusMonths(1)) else stringResource(R.string.hours_history)
    if (look == Bottom.REEL) return Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(56.dp), Alignment.CenterVertically) {
        Wheel(c, total, if (roomy) 420.dp else 350.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(if (roomy) 40.dp else 26.dp)) {
            Column(open) {
                T(
                    if (total == 0L) res.phrase(R.string.hours_none, name) else "${res.phrase(R.string.hours_month, name)} ${duration(total).replace(' ', '\u00A0')}",
                    38.sp, Modifier.enter(c.e, 1.8f, .7f, dy = 16.dp), weight = FontWeight.Light, lines = 3, lineHeight = 48.sp,
                )
                if (any && roomy) More(more, c.e)
            }
            Tight(1.12f) { Apps(c, Modifier) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(if (roomy) 20.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(40.dp), if (roomy) Alignment.Bottom else Alignment.CenterVertically) {
            Column(Modifier.weight(1f).then(open)) {
                if (total == 0L) T(res.phrase(R.string.hours_none, name), 40.sp, Modifier.enter(c.e, 1.7f, .6f, dy = 20.dp), Soft, FontWeight.Light, lines = 3, lineHeight = 52.sp)
                else {
                    Caption(c, any && !roomy)
                    BigHours(total, Modifier.padding(top = 6.dp), c.e, 1.75f)
                }
            }
            if (!roomy) Tight(1.12f) { Apps(c, Modifier) }
            else if (any) Box(open.padding(bottom = 22.dp)) { More(more, c.e) }
        }
        Column {
            when (look) {
                Bottom.WAVE -> Wave(c, if (roomy) 220.dp else 150.dp)
                Bottom.SEATS -> Seats(c, tall = if (roomy) 29.dp else 20.dp, gap = if (roomy) 8.dp else 6.dp)
                else -> Days(c, if (roomy) 220.dp else COLUMN.dp)
            }
            Dates(c)
        }
        if (roomy) Legend(c.bands, c.e, Modifier.fillMaxWidth(), Arrangement.SpaceBetween)
    }
}

@Composable
private fun Caption(c: Chart, arrow: Boolean, lines: Int = 1, size: TextUnit = 28.sp) = Row(Modifier.enter(c.e, 1.7f, .4f), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    val res = LocalResources.current
    T(res.phrase(R.string.hours_month, c.month.label(res.locale)), size, Modifier.weight(1f, false), Soft, lines = lines, lineHeight = size * 1.25f)
    if (arrow) Glyph(Icons.NEXT, 20.dp, color = Soft)
}

/** The month as a strip of film next to the reel, a day to a frame. The numbers stay out, so the strip lines up with the text above it. */
@Composable
private fun Strip(c: Chart, total: Long, any: Boolean, open: Modifier) = Column(Modifier.fillMaxSize().then(open)) {
    val light = c.light()
    Column(Modifier.height(176.dp)) {
        val res = LocalResources.current
        if (total == 0L) T(res.phrase(R.string.hours_none, c.month.label(res.locale)), 28.sp, Modifier.enter(c.e, 1.7f, .6f, dy = 20.dp), Soft, lines = 4, lineHeight = 36.sp)
        else {
            Caption(c, any, 3, 25.sp)
            Tight(1f) { BigHours(total, Modifier.padding(top = 4.dp), c.e, 1.75f, if (total < 100 * 3_600_000L) 66f else 56f) }
        }
    }
    val top = c.top.coerceAtLeast(FULL_DAY).toFloat()
    Box(Modifier.fillMaxWidth().weight(1f)) {
        Canvas(Modifier.fillMaxSize().then(c.spoken())) {
            val step = (size.height + 8.dp.toPx()) / c.count
            val frame = Size(size.width, step - 8.dp.toPx())
            val gap = 3.dp.toPx()
            val round = CornerRadius(7.dp.toPx())
            for (d in 1..c.count) {
                val y = (d - 1) * step
                val grow = c.grow(d)
                drawRoundRect(Ink.copy(alpha = (if (d == c.last) .2f else if (d < c.last) .09f else .05f) * grow), Offset(0f, y), frame, round)
                var x = 0f
                c.bands.forEachIndexed { i, b ->
                    val ms = c.on(b, d)
                    if (ms > 0) {
                        val w = (ms / top * size.width * grow - gap).coerceAtLeast(7.dp.toPx()).coerceAtMost(size.width - x)
                        if (w > 0) drawRoundRect(b.color, Offset(x, y), Size(w, frame.height), round, alpha = light[i].value * grow)
                        x += w + gap
                    }
                }
            }
        }
        Column(Modifier.offset((-62).dp).fillMaxHeight().width(50.dp).enter(c.e, c.start + .3f, .5f).clearAndSetSemantics { }) {
            for (d in 1..c.count) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.CenterEnd) {
                if (d == c.last || d % 7 == 1 && abs(d - c.last) > 1) T("$d", 20.sp, color = if (d == c.last) Ink else Soft, weight = if (d == c.last) FontWeight.Medium else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun More(text: String, e: Entrance) = Row(Modifier.padding(top = 18.dp).enter(e, 2.1f, .5f), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    T(text, 23.sp, color = Soft)
    Glyph(Icons.NEXT, 20.dp, color = Soft)
}

@Composable
private fun Number(month: YearMonth, total: Long, before: Long, any: Boolean, e: Entrance, modifier: Modifier) = Column(modifier) {
    val res = LocalResources.current
    val name = month.label(res.locale)
    if (total == 0L) T(
        res.phrase(R.string.hours_none, name), 40.sp, Modifier.enter(e, 1.7f, .6f, dy = 20.dp), Soft, FontWeight.Light,
        lines = 2, lineHeight = 52.sp,
    ) else {
        T(res.phrase(R.string.hours_month, name), 28.sp, Modifier.enter(e, 1.7f, .4f), Soft)
        BigHours(total, Modifier.padding(top = 6.dp), e, 1.75f)
    }
    if (any) More(if (total > 0 && before > 0) res.versus(total, before, month.minusMonths(1)) else stringResource(R.string.hours_history), e)
}

private const val MAX_COLORS = 6
private const val COLUMN = 150f

/** A column is only full from two hours up, so a short film does not look like a marathon. */
private const val FULL_DAY = 2 * 3_600_000L
const val HALF_HOUR = 30 * 60_000L

class Band(val label: String, val color: Color, val apps: Set<String>, val ms: Long) {
    fun on(day: Map<String, Long>?) = apps.sumOf { day?.get(it) ?: 0L }
}

/** Past the first few, apps share one entry: more colours would be hard to tell apart. */
@Composable
fun bands(apps: List<Pair<AppEntry, Long>>): List<Band> {
    val shown = apps.take(if (apps.size > MAX_COLORS) MAX_COLORS - 1 else MAX_COLORS)
    val rest = apps.drop(shown.size)
    return shown.map { (app, ms) -> Band(app.label, toneOf(app), setOf(app.pkg), ms) } +
        if (rest.isEmpty()) emptyList() else listOf(Band(stringResource(R.string.others, rest.size), Color(0xFF7C819B), rest.map { it.first.pkg }.toSet(), rest.total()))
}

/** What the charts of a month have in common. [today] is the last day when the month is over. */
class Chart(
    val days: Map<LocalDate, Map<String, Long>>, val bands: List<Band>, private val focus: String?, val today: LocalDate,
    val e: Entrance, val start: Float, val current: Boolean = true,
) {
    val month: YearMonth = YearMonth.from(today)
    val count = month.lengthOfMonth()
    val last = today.dayOfMonth
    fun on(b: Band, d: Int) = b.on(days[month.atDay(d)])
    fun of(d: Int) = bands.sumOf { on(it, d) }
    val top = (1..count).maxOf(::of)
    fun grow(d: Int) = e.p(start + d * .018f, .8f)

    @Composable
    fun light() = bands.map { b ->
        animateFloatAsState(if (bands.none { focus in it.apps } || focus in b.apps) 1f else .5f, tween(400), label = "light")
    }

    @Composable
    fun spoken(): Modifier {
        val name = month.label(LocalResources.current.locale)
        val text = (1..last).mapNotNull { d -> of(d).takeIf { it >= 60_000 }?.let { "$d $name ${duration(it)}" } }
            .joinToString().ifEmpty { stringResource(R.string.hours_no_days) }
        return Modifier.semantics { contentDescription = text }
    }
}

@Composable
fun Legend(bands: List<Band>, e: Entrance, modifier: Modifier, gap: Arrangement.Horizontal, start: Float = 2.1f) = FlowRow(modifier, gap, Arrangement.spacedBy(8.dp)) {
    bands.forEachIndexed { i, b ->
        Entry(b, Modifier.enter(e, start + i * .06f, .5f, dy = 10.dp))
    }
}

@Composable
private fun Entry(b: Band, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Box(Modifier.size(14.dp).background(b.color, CircleShape))
    T(b.label, 23.sp, color = Soft)
    T(duration(b.ms), 23.sp, weight = FontWeight.Medium)
}

@Composable
private fun Dates(c: Chart) = Row(Modifier.fillMaxWidth().padding(top = 10.dp).enter(c.e, c.start + .3f, .5f, dy = 0.dp).clearAndSetSemantics { }) {
    for (d in 1..c.count) Box(Modifier.weight(1f).wrapContentWidth(unbounded = true), Alignment.Center) { DateLabel(c, d) }
}

@Composable
fun DateLabel(c: Chart, d: Int) {
    if (c.current && d == c.last) T(stringResource(R.string.today), 20.sp, weight = FontWeight.Medium)
    else if (d % 7 == 1 && (!c.current || abs(d - c.last) > 1)) T("$d", 20.sp, color = Soft)
}

@Composable
private fun Days(c: Chart, tall: Dp = COLUMN.dp) {
    val light = c.light()
    val top = c.top.coerceAtLeast(FULL_DAY).toFloat()
    Canvas(Modifier.fillMaxWidth().height(tall).then(c.spoken())) {
        val step = (size.width + 8.dp.toPx()) / c.count
        val column = Size(step - 8.dp.toPx(), size.height)
        val gap = 3.dp.toPx()
        for (d in 1..c.count) {
            val x = (d - 1) * step
            val grow = c.grow(d)
            drawRoundRect(Ink.copy(alpha = (if (d == c.last) .24f else if (d < c.last) .12f else .06f) * grow), Offset(x, 0f), column, CornerRadius(7.dp.toPx()))
            var y = size.height
            c.bands.forEachIndexed { i, b ->
                val ms = c.on(b, d)
                if (ms > 0) {
                    val h = (ms / top * size.height * grow).coerceAtLeast(7.dp.toPx()).coerceAtMost(y)
                    drawRoundRect(b.color, Offset(x, y - h), Size(column.width, h), CornerRadius(5.dp.toPx()), alpha = light[i].value * grow)
                    y = (y - h - gap).coerceAtLeast(0f)
                }
            }
        }
    }
}

/** Seats for the time spent in an app on a day, half an hour each. Even a short episode takes one. */
private fun seats(ms: Long, worth: Long = HALF_HOUR) = if (ms < 60_000) 0 else (ms.toFloat() / worth).roundToInt().coerceAtLeast(1)

fun Chart.seats() = (1..count).sumOf { d -> bands.sumOf { seats(on(it, d)) } }

/** Colours of the seats taken on a day, from the lowest. If the day does not fit in [rows], only its own seats are worth more. */
fun taken(ms: List<Long>, rows: Int): List<Int> {
    val worth = ((ms.sum() + rows * HALF_HOUR - 1) / (rows * HALF_HOUR)).coerceAtLeast(1) * HALF_HOUR
    return ms.flatMapIndexed { i, t -> List(seats(t, worth)) { i } }.take(rows)
}

private fun seat(w: Float, h: Float) = Path().apply {
    val back = CornerRadius(h * .42f); val foot = CornerRadius(h * .18f)
    addRoundRect(RoundRect(0f, 0f, w, h, back, back, foot, foot))
}

@Composable
fun Seats(c: Chart, rows: Int = 6, tall: Dp = 25.dp, gap: Dp = 6.dp, bend: Dp = 0.dp) {
    val light = c.light()
    val spots = remember(c.days, c.bands, rows) { List(c.count) { d -> taken(c.bands.map { c.on(it, d + 1) }, rows) } }
    Canvas(Modifier.fillMaxWidth().height((tall + gap) * rows + bend).then(c.spoken())) {
        val step = size.width / c.count
        val h = tall.toPx()
        val w = step - step * .24f
        val shape = seat(w, h)
        for (d in 1..c.count) {
            val grow = c.grow(d)
            val side = (d - (c.count + 1) / 2f) / (c.count / 2f)
            for (r in 0 until rows) {
                val who = spots[d - 1].getOrNull(r)
                val p = c.e.p(c.start + .1f + d * .018f + r * .05f, .7f)
                translate((d - 1) * step + (step - w) / 2, (rows - 1 - r) * (h + gap.toPx()) + bend.toPx() * (1 - side * side)) {
                    rotate(if (bend > 0.dp) -side * 4 else 0f, Offset(w / 2, h / 2)) {
                        drawPath(shape, Ink, (if (c.current && d == c.last) .22f else if (d <= c.last) .12f else .055f) * grow)
                        if (who != null) scale(.6f + .4f * p, Offset(w / 2, h)) { drawPath(shape, c.bands[who].color, light[who].value * p) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Wave(c: Chart, tall: Dp = 170.dp) {
    val light = c.light()
    // Each day also counts a little for the ones beside it, otherwise the wave would be all peaks.
    val flow = remember(c.days, c.bands) {
        c.bands.map { b ->
            FloatArray(c.last) { i ->
                var sum = 0f; var weight = 0f
                for (j in -4..4) {
                    if (i + j !in 0 until c.last) continue
                    val k = exp(-j * j / 3.4f)
                    sum += k * c.on(b, i + j + 1); weight += k
                }
                sum / weight
            }
        }
    }
    val top = remember(flow) { (0 until c.last).maxOf { i -> flow.sumOf { it[i].toDouble() } }.toFloat().coerceAtLeast(HALF_HOUR.toFloat()) }
    Canvas(Modifier.fillMaxWidth().height(tall).then(c.spoken())) {
        val step = size.width / c.count
        fun x(i: Int) = (i + .5f) * step
        val shown = c.e.p(c.start, 1.6f)
        // Never thinner than a line, so an empty month still has its river.
        val edge = FloatArray(c.last) { i -> size.height / 2 - (flow.sumOf { it[i].toDouble() }.toFloat() / top * (size.height - 6.dp.toPx()) / 2 + 1.5.dp.toPx()) }
        drawLine(Ink, Offset(x(0), size.height / 2), Offset(x(c.count - 1), size.height / 2), 2.dp.toPx(), alpha = .16f * shown)
        clipRect(right = x(c.last - 1) * shown) {
            flow.forEachIndexed { k, band ->
                val next = FloatArray(c.last) { edge[it] + band[it] / top * (size.height - 6.dp.toPx()) }
                val path = Path().apply {
                    moveTo(x(0), edge[0])
                    for (i in 1 until c.last) { val mid = x(i) - step / 2; cubicTo(mid, edge[i - 1], mid, edge[i], x(i), edge[i]) }
                    lineTo(x(c.last - 1), next[c.last - 1])
                    for (i in c.last - 2 downTo 0) { val mid = x(i) + step / 2; cubicTo(mid, next[i + 1], mid, next[i], x(i), next[i]) }
                    close()
                }
                val color = c.bands[k].color
                drawPath(path, Brush.horizontalGradient(listOf(color.copy(alpha = .4f), color), 0f, x(c.last - 1)), light[k].value)
                next.copyInto(edge)
            }
        }
        drawLine(Ink, Offset(x(c.last - 1), 0f), Offset(x(c.last - 1), size.height), 2.dp.toPx(), alpha = .9f * shown)
    }
}

@Composable
private fun Wheel(c: Chart, total: Long, across: Dp = 284.dp) {
    val light = c.light()
    val top = c.top.coerceAtLeast(FULL_DAY).toFloat()
    Box(Modifier.size(across).then(c.spoken()), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val inner = 66.dp.toPx(); val outer = size.width / 2
            for (d in 1..c.count) rotate((d - 1) * 360f / c.count) {
                val grow = c.grow(d)
                fun frame(from: Float, to: Float, color: Color, alpha: Float) =
                    drawLine(color, Offset(center.x, center.y - from), Offset(center.x, center.y - to), 10.dp.toPx(), alpha = alpha * grow)
                var r = inner
                if (c.of(d) < 60_000) frame(r, r + 5.dp.toPx(), Ink, if (d == c.last) 1f else if (d < c.last) .38f else .16f)
                else c.bands.forEachIndexed { i, b ->
                    val ms = c.on(b, d)
                    if (ms > 0) {
                        val long = (ms / top * (outer - inner) * grow).coerceAtLeast(6.dp.toPx())
                        frame(r, r + long - 2.dp.toPx(), b.color, light[i].value); r += long
                    }
                }
            }
        }
        T(if (total >= 3_600_000) "${total / 3_600_000} h" else "${total / 60_000} min", 34.sp, Modifier.enter(c.e, 1.9f, .6f), weight = FontWeight.Medium, spacing = (-1).sp)
    }
}

@Composable
private fun Reel(c: Chart, total: Long, before: Long, any: Boolean, open: Modifier) {
    val res = LocalResources.current
    val name = c.month.label(res.locale)
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Wheel(c, total)
        Column(Modifier.padding(start = 56.dp).width(620.dp).then(open)) {
            T(
                if (total == 0L) res.phrase(R.string.hours_none, name) else "${res.phrase(R.string.hours_month, name)} ${duration(total).replace(' ', '\u00A0')}",
                38.sp, Modifier.enter(c.e, 1.8f, .7f, dy = 16.dp), weight = FontWeight.Light, lines = 3, lineHeight = 48.sp,
            )
            if (any) More(if (total > 0 && before > 0) res.versus(total, before, c.month.minusMonths(1)) else stringResource(R.string.hours_history), c.e)
        }
        FlowRow(Modifier.padding(start = 60.dp).weight(1f), Arrangement.spacedBy(36.dp), Arrangement.spacedBy(22.dp), maxItemsInEachRow = 2) {
            c.bands.forEachIndexed { i, b ->
                Column(Modifier.weight(1f).enter(c.e, 2f + i * .06f, .5f, dy = 10.dp), Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).background(b.color, CircleShape)); T(b.label, 22.sp, color = Soft)
                    }
                    T(duration(b.ms), 34.sp, spacing = (-.6).sp)
                }
            }
            if (c.bands.size % 2 == 1) Box(Modifier.weight(1f))
        }
    }
}
