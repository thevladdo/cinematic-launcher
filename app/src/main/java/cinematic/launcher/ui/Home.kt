package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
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
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import cinematic.launcher.AppEntry
import cinematic.launcher.Model
import cinematic.launcher.R
import java.time.LocalDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class Actions(
    val launch: (AppEntry, Rect?) -> Boolean, val link: (String) -> Unit, val allNews: () -> Unit, val weather: () -> Unit,
    val askPhoto: () -> Unit, val askUsage: () -> Unit, val askLocation: () -> Unit, val askHome: () -> Unit, val askRedirect: () -> Unit,
    val accessibility: () -> Unit, val appInfo: (AppEntry) -> Unit, val ownInfo: () -> Unit, val leave: () -> Unit,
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
    val behind = remember { listOf(waves, cards) }

    fun show(panel: Animatable<Float, *>, open: Boolean) = scope.launch {
        if (open) panel.animateTo(1f, if (panel === history) spring(1f, 170f, .001f) else spring(.8f, 320f, .001f)) else panel.animateTo(0f, spring(1f, 520f, .001f))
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
    // Preparing the panels takes long enough to drop frames, so it waits for the entrance to end.
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { snapshotFlow { clock.value >= 3.4f && m.apps.isNotEmpty() }.first { it }; ready = true }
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
            m.denied -> m.denied = false
            settings.value > 0f -> show(settings, false)
            history.value > 0f -> show(history, false)
            drawer.p.value > 0f -> drawer.go(false)
            row.edit -> row.edit = false
        }
    }

    val moment = m.fixed ?: Moment.at(now.hour)
    val deck = deck(m)
    val canvas = canvas()
    drawer.travel = if (tall()) 1790f else 1180f
    val apps = m.row.mapNotNull(m::app)
    val at by remember { derivedStateOf { row.pos.value.roundToInt() } }
    val covered by remember { derivedStateOf { drawer.p.value > 0f || history.value > 0f } }
    val resting by remember { derivedStateOf { !covered && settings.value == 0f } }
    /** Apps to rate and track films are on Home too, but nobody watches anything there. */
    val watched = remember(apps) { apps.filter { brandOf(it.pkg)?.diary != true } }
    val focus = apps.getOrNull(at.coerceIn(0, (apps.size - 1).coerceAtLeast(0)))

    fun open(a: AppEntry) {
        if (launching != null) return
        launching = Launching(a, deck.rect(m.row.indexOf(a.pkg) - row.pos.value, row.pos.value))
        opening = scope.launch {
            launch { zoom.animateTo(1f, tween(620, easing = CubicBezierEasing(.76f, 0f, .24f, 1f))) }
            delay(440)
            // If the app never takes the screen, the card goes back to its place.
            if (act.launch(a, null)) delay(2_500)
            zoom.animateTo(0f, tween(300, easing = ExpoOut)); launching = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.capture(waves)) { Backdrop(m.scene, m.photo, moment, focus?.let(::toneOf), active && resting && !m.welcoming, e, { row.pos.value }, { drawer.p.value }) }
        Box(
            Modifier.align(Alignment.Center).size(canvas)
                .draggable(
                    rememberDraggableState { if (free()) drawer.drag(it / unit * 1.25f) }, Orientation.Vertical,
                    onDragStopped = { if (free()) drawer.settle(-it / unit / drawer.travel) },
                ),
        ) {
            // A layer that fades or blurs cuts what goes past its edge. This one is larger than the screen, so it still covers it when it shrinks.
            val margin = margin() + DpSize(110.dp, 110.dp)
            val whole = Modifier.requiredSize(canvas.width + margin.width * 2, canvas.height + margin.height * 2)
            Box(
                whole.graphicsLayer {
                    val away = maxOf(drawer.p.value, zoom.value, history.value.coerceAtMost(1f))
                    val z = if (Ease.fades) 1f else 1 - .07f * drawer.p.value + .06f * zoom.value + .05f * (1 - back.value)
                    scaleX = z; scaleY = z; alpha = back.value
                    translationY = if (Ease.fades) 0f else -20.dp.toPx() * drawer.p.value
                    // Scaled as a picture: otherwise every letter is drawn again at each new size.
                    compositingStrategy = if (z != 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                    val r = (away * 16).roundToInt().dp.toPx()
                    renderEffect = if (r > 0f) BlurEffect(r, r) else null
                }.padding(margin.width, margin.height).then(if (covered || m.welcoming) Modifier.clearAndSetSemantics { } else Modifier),
            ) {
                val editing by animateFloatAsState(if (row.edit) 1f else 0f, tween(if (row.edit) 520 else 360, easing = ExpoOut), label = "edit")
                Box(whole.graphicsLayer { alpha = 1 - settings.value.coerceIn(0f, 1f) }.padding(margin.width, margin.height)) {
                    Header(m, now, e, act, deck, margin)
                    if (editing < 1f) HoursPanel(
                        deck, m.bottom, watched, m.months, m.days, focus, now.toLocalDate(), e,
                        Modifier.offset(deck.hours.left.dp, deck.hours.top.dp).size(deck.hours.width.dp, deck.hours.height.dp)
                            .graphicsLayer { alpha = 1 - editing; translationY = 24.dp.toPx() * editing },
                        act.askUsage, { show(history, true) },
                    )
                    Box(Modifier.fillMaxSize().capture(cards)) {
                        AppRow(m, row, deck, e, active && resting, ::open) { drawer.picking = true; drawer.go(true) }
                    }
                    if (editing > 0f) {
                        val place = Modifier.offset(deck.hours.left.dp, (deck.hours.top + 38).dp).width(deck.hours.width.dp).graphicsLayer { alpha = editing; translationY = 26.dp.toPx() * (1 - editing) }
                        val what = stringResource(if (m.auto) R.string.edit_auto else R.string.edit_manual)

                        @Composable
                        fun Buttons() {
                            Pill(stringResource(R.string.add_app)) { drawer.picking = true; drawer.go(true) }
                            Pill(stringResource(R.string.done), solid = true) { row.edit = false }
                        }
                        if (deck.down) Column(place, Arrangement.spacedBy(20.dp)) { T(what, 28.sp, Modifier.padding(bottom = 10.dp), Soft, lines = 10, lineHeight = 36.sp); Buttons() }
                        else Row(place, Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                            T(what, 28.sp, Modifier.weight(1f), Soft, lines = if (deck == Deck.WIDE) 2 else 4, lineHeight = 36.sp)
                            Buttons()
                        }
                    }
                }
                // Drawn after AppRow, which is as wide as the screen and would take its touches.
                Rail(
                    deck, e, moment, m, act, settings.targetValue > 0f, { row.under(m.row) * (1 - settings.value.coerceIn(0f, 1f)) }, behind, ::goHome,
                    { show(settings, false); drawer.go(true) },
                ) { show(settings, settings.value == 0f) }
            }
            if (covered) Box(
                Modifier.requiredSize(beyond()).graphicsLayer { alpha = .45f * maxOf(drawer.p.value, history.value).coerceAtMost(1f) }
                    .background(Color(0xFF04050B))
                    .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); drawer.go(false); show(history, false) } },
            )
            HistoryPanel({ history.value }, deck, ready, watched, m.months.orEmpty(), m.days, now.toLocalDate()) { show(history, false) }
            Drawer(m, drawer, ready, { a, r -> act.launch(a, r) }, act.appInfo)
            SettingsPanel({ settings.value }, m, permissions(m, act), { show(settings, false); act.leave() }, now, focus?.let(::toneOf), act) { show(settings, false) }
            AnimatedVisibility(m.welcoming, enter = EnterTransition.None, exit = fadeOut(tween(700)), label = "welcome") {
                Welcome(m, now, focus?.let(::toneOf), act, permissions(m, act)) {
                    m.welcomed()
                    scope.launch { clock.snapTo(0f); clock.animateTo(3.4f, tween(3400, easing = LinearEasing)) }
                }
            }
            Ask(m.asking, stringResource(R.string.which_home), stringResource(R.string.which_home_why), { m.asking = false }) {
                Pill(stringResource(R.string.app_name), solid = true) { m.asking = false; act.askRedirect() }
                Pill(stringResource(R.string.which_home_other)) { m.asking = false; act.leave() }
            }
            Ask(m.denied, stringResource(R.string.refused), stringResource(R.string.refused_why), { m.denied = false }) {
                Pill(stringResource(R.string.refused_open), solid = true) { m.denied = false; act.ownInfo() }
                Pill(stringResource(R.string.close)) { m.denied = false }
            }
        }
        launching?.let { Curtain(it, zoom::value) }
    }
}

@Composable
private fun BoxScope.Ask(shown: Boolean, title: String, why: String, close: () -> Unit, answers: @Composable () -> Unit) = AnimatedVisibility(
    shown, Modifier.requiredSize(beyond()), fadeIn(tween(320)), fadeOut(tween(220)), label = "ask",
) {
    Box(Modifier.background(Color(0x9904050B)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); close() } }, Alignment.Center) {
        Column(
            Modifier.animateEnterExit(if (Ease.fades) EnterTransition.None else scaleIn(spring(.8f, 320f), .9f), ExitTransition.None).width(860.dp).semantics { paneTitle = title }
                .clip(RoundedCornerShape(44.dp)).background(Color(0xFF1B1E33)).border(1.5.dp, Color(0x21FFFFFF), RoundedCornerShape(44.dp))
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.padding(52.dp, 46.dp),
        ) {
            T(title, 36.sp, weight = FontWeight.Medium, lines = 2, lineHeight = 44.sp)
            T(why, 24.sp, Modifier.padding(top = 12.dp, bottom = 36.dp), Dim, lines = 6, lineHeight = 33.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { answers() }
        }
    }
}

@Composable
private fun Curtain(l: Launching, p: () -> Float) {
    val unit = LocalDensity.current.density
    val canvas = canvas()
    val brand = brandOf(l.app.pkg)
    val from = brand?.from ?: lerp(l.app.tint, Color.Black, .86f)
    val to = brand?.to ?: lerp(l.app.tint, Color.Black, .45f)
    Box(
        // Stops touches here, or they would reach the Home hidden below.
        Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }.graphicsLayer { alpha = if (Ease.fades) p() else 1f }.drawBehind {
            val k = if (Ease.fades) 1f else p()
            val ox = (size.width - canvas.width.toPx()) / 2; val oy = (size.height - canvas.height.toPx()) / 2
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
            val k = if (Ease.fades) 1f else p()
            translationX = (1 - k) * (l.from.left + 158 * l.from.width / CARD_W - canvas.width.value / 2) * unit
            translationY = (1 - k) * (l.from.center.y - canvas.height.value / 2) * unit
            val z = lerp(l.from.width / CARD_W, 1.7f, k); scaleX = z; scaleY = z
        }) {
            if (brand != null) brand.logo() else Image(l.app.icon, null, Modifier.size(104.dp))
        }
    }
}
