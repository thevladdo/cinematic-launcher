package cinematic.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.R
import cinematic.launcher.duration
import cinematic.launcher.locale
import java.time.YearMonth
import java.time.format.TextStyle

@Composable
fun HistoryPanel(p: () -> Float, row: List<AppEntry>, months: Map<YearMonth, Map<String, Long>>, close: () -> Unit) {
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
    val top = totals.maxOf { it.second }.coerceAtLeast(1L)
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) { clock.animateTo(2.4f, tween(2400, easing = LinearEasing)) }
    val e = remember { Entrance { clock.value } }
    val shape = RoundedCornerShape(56.dp)

    Box(
        Modifier.offset(120.dp, 110.dp).size(1680.dp, 980.dp).graphicsLayer {
            alpha = (p() * 1.6f).coerceIn(0f, 1f); transformOrigin = TransformOrigin(.1f, .85f); scaleX = .86f + .14f * p(); scaleY = scaleX
        }.clip(shape).background(Color(0xF21B1E33)).border(1.5.dp, Color(0x21FFFFFF), shape)
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } },
    ) {
        Row(Modifier.padding(64.dp, 44.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T(stringResource(R.string.history), 40.sp, weight = FontWeight.Medium)
            Pill(stringResource(R.string.close), onClick = close)
        }

        val total = totals.firstOrNull { it.first == picked }?.second ?: 0L
        val before = totals.firstOrNull { it.first == picked.minusMonths(1) }?.second ?: 0L
        Column(Modifier.offset(64.dp, 170.dp).width(600.dp)) {
            T("${picked.label(locale).replaceFirstChar(Char::uppercase)} ${picked.year}", 28.sp, Modifier.enter(e, .1f, .5f, dy = 14.dp), Soft)
            BigHours(total, Modifier.padding(top = 6.dp), e, .15f)
            T(
                if (before > 0) res.versus(total, before, picked.minusMonths(1)) else stringResource(R.string.history_no_compare),
                23.sp, Modifier.padding(top = 18.dp).enter(e, .4f, .5f), Soft,
            )
        }
        val apps = seen(row.filter { a -> months.values.any { (it[a.pkg] ?: 0L) >= 60_000 } }, months[picked]).take(MAX_BARS)
        if (apps.isNotEmpty()) Bars(apps, null, minOf(54f, 300f / apps.size), e, .2f, Modifier.offset(700.dp, 170.dp).width(916.dp))

        val scroll = rememberScrollState(Int.MAX_VALUE)
        Row(Modifier.offset(64.dp, 540.dp).size(1552.dp, 390.dp).horizontalScroll(scroll), Arrangement.spacedBy(12.dp)) {
            totals.forEachIndexed { i, (month, ms) ->
                val on = month == picked
                val color by animateColorAsState(if (on) Color(0xFFA79CFF) else Color(0xFF6E6AA0), tween(320), label = "column")
                val ink by animateColorAsState(if (on) Ink else Soft, tween(320), label = "text")
                val start = .25f + (totals.lastIndex - i) * .05f
                Column(
                    Modifier.press(stringResource(R.string.show_month), .96f) { picked = month }.semantics { selected = on }
                        .clearAndSetSemantics { contentDescription = "${month.label(locale)} ${month.year}, ${duration(ms)}" }
                        .width(124.dp).fillMaxHeight(),
                    Arrangement.Bottom, Alignment.CenterHorizontally,
                ) {
                    T(duration(ms), 18.sp, Modifier.padding(bottom = 12.dp).enter(e, start + .3f, .5f, dy = 10.dp), ink, FontWeight.Medium)
                    Box(
                        Modifier.size(64.dp, (260f * ms / top).coerceAtLeast(3f).dp)
                            .graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); scaleY = e.p(start, 1f) }
                            .background(color, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)),
                    )
                    Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color(0x33FFFFFF)))
                    T(month.month.getDisplayName(TextStyle.SHORT, locale).trimEnd('.'), 22.sp, Modifier.padding(top = 14.dp), ink, FontWeight.Medium)
                    T(if (i == 0 || month.monthValue == 1) "${month.year}" else "", 18.sp, Modifier.padding(top = 4.dp), Dim)
                }
            }
            if (totals.size == 1) T(
                stringResource(R.string.history_one_month),
                24.sp, Modifier.padding(start = 40.dp).width(620.dp).align(Alignment.CenterVertically).enter(e, .6f, .6f), Soft,
                lines = 2, lineHeight = 34.sp,
            )
        }
    }
}
