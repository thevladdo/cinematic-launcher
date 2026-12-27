package cinematic.launcher.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import cinematic.launcher.AppEntry
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.locale
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Actions(
    val launch: (AppEntry, Rect?) -> Boolean, val link: (String) -> Unit, val allNews: () -> Unit, val weather: () -> Unit,
    val askUsage: () -> Unit, val askLocation: () -> Unit, val askHome: () -> Unit, val askRedirect: () -> Unit,
    val appInfo: (AppEntry) -> Unit, val leave: () -> Unit,
)

private class Launching(val app: AppEntry, val from: Rect)

@Composable
fun Home(m: Model, active: Boolean, arrivals: Int, fromLock: Boolean, homePresses: Int, act: Actions) {
    val scope = rememberCoroutineScope()
    val unit = LocalDensity.current.density
    val row = remember { RowState() }
    val drawer = remember { DrawerState(scope) }
    val settings = remember { Animatable(0f) }
    val history = remember { Animatable(0f) }
    val clock = remember { Animatable(0f) }
    val back = remember { Animatable(1f) }
    val zoom = remember { Animatable(0f) }
    var launching by remember { mutableStateOf<Launching?>(null) }
    var opening by remember { mutableStateOf<Job?>(null) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val e = remember { Entrance { clock.value } }
    val waves = rememberGraphicsLayer()
    val cards = rememberGraphicsLayer()

    fun show(panel: Animatable<Float, *>, open: Boolean) = scope.launch {
        if (open) panel.animateTo(1f, spring(.8f, 320f, .001f)) else panel.animateTo(0f, spring(1f, 520f, .001f))
    }

    fun goHome() {
        drawer.go(false); show(settings, false); show(history, false); row.edit = false
        scope.launch { row.pos.animateTo(0f, spring(.9f, 160f)) }
    }

    fun free() = !row.edit && settings.value == 0f && history.value == 0f

    // The full entrance only follows an unlock. Coming back from an app gets a shorter one.
    LaunchedEffect(arrivals) {
        opening?.cancel(); launching = null; zoom.snapTo(0f)
        // Settings stay open, since granting a permission leads back to them.
        drawer.reset(); history.snapTo(0f); row.edit = false
        if (fromLock || clock.value < 3.4f) {
            back.snapTo(1f); clock.snapTo(0f)
            clock.animateTo(3.4f, tween(3400, easing = LinearEasing))
        } else { back.snapTo(0f); back.animateTo(1f, tween(620, easing = ExpoOut)) }
    }
    LaunchedEffect(active) {
        while (active) {
            now = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L) + 20)
            m.refresh()
        }
    }
    LaunchedEffect(homePresses) {
        if (homePresses == 0) return@LaunchedEffect
        goHome()
        opening?.cancel()
        opening = scope.launch { zoom.animateTo(0f, tween(300, easing = ExpoOut)); launching = null }
    }
    BackHandler {
        when {
            m.asking -> m.asking = false
            settings.value > 0f -> show(settings, false)
            history.value > 0f -> show(history, false)
            drawer.p.value > 0f -> drawer.go(false)
            row.edit -> row.edit = false
        }
    }

    val moment = Moment.at(now.hour)
    val apps = m.row.mapNotNull(m::app)
    val at by remember { derivedStateOf { row.pos.value.roundToInt() } }
    val covered by remember { derivedStateOf { drawer.p.value > 0f || history.value > 0f } }
    val focus = apps.getOrNull(at.coerceIn(0, (apps.size - 1).coerceAtLeast(0)))

    fun open(a: AppEntry) {
        if (launching != null) return
        val i = m.row.indexOf(a.pkg) - row.pos.value
        val w = if (i > .5f) CARD_W * .875f else CARD_W
        val h = w / CARD_W * CARD_H
        val x = if (i < .5f) X0 else X0 + CARD_W + 24 + (i - 1) * 444
        launching = Launching(a, Rect(Offset(x, CARD_Y + (CARD_H - h) / 2), Size(w, h)))
        opening = scope.launch {
            launch { zoom.animateTo(1f, tween(620, easing = CubicBezierEasing(.76f, 0f, .24f, 1f))) }
            delay(440)
            // If the app never takes the screen, the card goes back to its place.
            if (act.launch(a, null)) delay(2_500)
            zoom.animateTo(0f, tween(300, easing = ExpoOut)); launching = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.capture(waves)) { Backdrop(m.scene, moment, focus?.let(::toneOf), e, { row.pos.value }, { drawer.p.value }) }
        Box(
            Modifier.align(Alignment.Center).size(1920.dp, 1200.dp)
                .draggable(
                    rememberDraggableState { if (free()) drawer.drag(it / unit * 1.25f) }, Orientation.Vertical,
                    onDragStopped = { if (free()) drawer.settle(-it / unit / SHEET_TRAVEL) },
                ),
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val away = maxOf(drawer.p.value, zoom.value, history.value.coerceAtMost(1f))
                    val z = 1 - .07f * drawer.p.value + .06f * zoom.value + .05f * (1 - back.value)
                    scaleX = z; scaleY = z; alpha = back.value
                    translationY = -20.dp.toPx() * drawer.p.value
                    val r = (away * 16).roundToInt().dp.toPx()
                    renderEffect = if (r > 0f) BlurEffect(r, r) else null
                },
            ) {
                Header(now, moment, e)
                NewsPanel(
                    m, e, Modifier.offset(640.dp, 104.dp).size(784.dp, 356.dp).enter(e, .75f, 1f, dy = 46.dp, from = .97f),
                    act.link, act.allNews,
                )
                WeatherPanel(
                    m.weather, m.located, m.weatherLost, e,
                    Modifier.offset(1452.dp, 104.dp).size(424.dp, 356.dp).enter(e, .87f, 1f, dy = 46.dp, from = .97f),
                    act.askLocation, act.weather,
                )
                val editing by animateFloatAsState(if (row.edit) 1f else 0f, tween(if (row.edit) 520 else 360, easing = ExpoOut), label = "edit")
                if (editing < 1f) HoursPanel(
                    apps, m.months, m.days, focus, now.toLocalDate(), e,
                    Modifier.offset(200.dp, 842.dp).size(1676.dp, 280.dp)
                        .graphicsLayer { alpha = 1 - editing; translationY = 24.dp.toPx() * editing },
                    act.askUsage, { show(history, true) },
                )
                Box(Modifier.fillMaxSize().capture(cards)) {
                    AppRow(m, row, e, active && !covered, ::open) { drawer.picking = true; drawer.go(true) }
                }
                // Drawn after AppRow, which is as wide as the screen and would take its touches.
                Rail(e, moment, m, act, { row.under(m.row) }, listOf(waves, cards), ::goHome, { drawer.go(true) }) { show(settings, true) }
                if (editing > 0f) Row(
                    Modifier.offset(200.dp, 880.dp).width(1676.dp).graphicsLayer { alpha = editing; translationY = 26.dp.toPx() * (1 - editing) },
                    Arrangement.spacedBy(24.dp), Alignment.CenterVertically,
                ) {
                    T(
                        stringResource(if (m.auto) R.string.edit_auto else R.string.edit_manual),
                        28.sp, Modifier.weight(1f), Color(0xFFDFE3F2), lines = 2, lineHeight = 36.sp,
                    )
                    Pill(stringResource(R.string.add_app)) { drawer.picking = true; drawer.go(true) }
                    Pill(stringResource(R.string.done), solid = true) { row.edit = false }
                }
            }
            if (covered) Box(
                // Larger than the canvas, to cover the edges of screens that are not 16:10.
                Modifier.requiredSize(3000.dp, 2000.dp).graphicsLayer { alpha = .45f * maxOf(drawer.p.value, history.value).coerceAtMost(1f) }
                    .background(Color(0xFF04050B))
                    .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); drawer.go(false); show(history, false) } },
            )
            HistoryPanel({ history.value }, apps, m.months.orEmpty()) { show(history, false) }
            Drawer(m, drawer, { a, r -> act.launch(a, r) }, act.appInfo)
            SettingsPanel({ settings.value }, m, settingsList(m, act) { show(settings, false) }, moment, focus?.let(::toneOf)) { show(settings, false) }
            WhichHome(m, act)
        }
        launching?.let { Curtain(it, zoom::value) }
    }
}

@Composable
private fun BoxScope.WhichHome(m: Model, act: Actions) = AnimatedVisibility(
    m.asking, Modifier.requiredSize(3000.dp, 2000.dp), fadeIn(tween(320)), fadeOut(tween(220)), label = "which home",
) {
    Box(Modifier.background(Color(0x9904050B)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); m.asking = false } }, Alignment.Center) {
        Column(
            Modifier.animateEnterExit(scaleIn(spring(.8f, 320f), .9f), ExitTransition.None).width(860.dp)
                .clip(RoundedCornerShape(44.dp)).background(Color(0xFF1B1E33)).border(1.5.dp, Color(0x21FFFFFF), RoundedCornerShape(44.dp))
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.padding(52.dp, 46.dp),
        ) {
            T(stringResource(R.string.which_home), 36.sp, weight = FontWeight.Medium, lines = 2, lineHeight = 44.sp)
            T(stringResource(R.string.which_home_why), 24.sp, Modifier.padding(top = 12.dp, bottom = 36.dp), Dim, lines = 3, lineHeight = 33.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Pill(stringResource(R.string.app_name), solid = true) { m.asking = false; act.askRedirect() }
                Pill(stringResource(R.string.which_home_other)) { m.asking = false; act.leave() }
            }
        }
    }
}

@Composable
private fun Header(now: LocalDateTime, moment: Moment, e: Entrance) = Column(Modifier.offset(200.dp, 116.dp).width(430.dp)) {
    val locale = LocalResources.current.locale
    val day = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale) }
    val hour = DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm")
    T(now.format(day).replaceFirstChar(Char::uppercase), 30.sp, Modifier.enter(e, .55f, .6f, dy = 14.dp), Color(0xFFB9BFD6))
    val big = style(148.sp, weight = FontWeight.Light).copy(lineHeight = 156.sp)
    Rolling(now.format(hour), { big }, Modifier.offset(x = (-6).dp), e, .45f)
    Spacer(Modifier.height(30.dp))
    Crossfade(moment.greeting, Modifier.enter(e, 1.1f, .6f, dy = 14.dp), tween(600), label = "greeting") { T(stringResource(it), 46.sp) }
}

@Composable
private fun Curtain(l: Launching, p: () -> Float) {
    val unit = LocalDensity.current.density
    val brand = brandOf(l.app.pkg)
    val from = brand?.from ?: lerp(l.app.tint, Color.Black, .86f)
    val to = brand?.to ?: lerp(l.app.tint, Color.Black, .45f)
    Box(
        // Stops touches here, or they would reach the Home hidden below.
        Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }.drawBehind {
            val k = p()
            val ox = (size.width - 1920 * unit) / 2; val oy = (size.height - 1200 * unit) / 2
            val left = lerp(ox + l.from.left * unit, 0f, k); val top = lerp(oy + l.from.top * unit, 0f, k)
            val right = lerp(ox + l.from.right * unit, size.width, k); val bottom = lerp(oy + l.from.bottom * unit, size.height, k)
            drawRoundRect(
                Brush.linearGradient(
                    listOf(lerp(from, Color.Black, k * .5f), lerp(to, Color.Black, k * .6f)), Offset(left, top), Offset(right, bottom),
                ),
                Offset(left, top), Size(right - left, bottom - top), CornerRadius(38 * unit),
            )
        },
        Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer {
            val k = p()
            translationX = (1 - k) * (l.from.left + 158 * l.from.width / CARD_W - 960) * unit
            translationY = (1 - k) * (l.from.center.y - 600) * unit
            val z = lerp(l.from.width / CARD_W, 1.7f, k); scaleX = z; scaleY = z
        }) {
            if (brand != null) brand.logo() else Image(l.app.icon, null, Modifier.size(104.dp))
        }
    }
}
