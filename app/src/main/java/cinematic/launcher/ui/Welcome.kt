package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import java.time.LocalDateTime
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/** What the setup asks. Accessibility starts from the tablet’s own settings, so it can wait. The Home with the reel has no bottom to choose. */
private val Model.steps get() = Look.entries.filter { it != Look.ACCESS && !(reeling && it == Look.BOTTOM) }

const val GREETING = -4
private const val LANGUAGE = -3
private const val ORIENTATION = -2
const val START = -1

@Composable
fun Welcome(m: Model, now: LocalDateTime, accent: Color?, act: Actions, permissions: List<Setting>, done: () -> Unit) {
    val steps = m.steps
    val last = steps.size
    val tall = tall()
    val step = m.step
    var scene by remember { mutableStateOf<Scene?>(null) }
    var upright by rememberSaveable { mutableStateOf(m.tall) }
    fun back() { if (scene != null) scene = null else m.goTo(step - 1) }
    BackHandler { if (step > GREETING) back() }
    Box(
        Modifier.requiredSize(beyond()).background(SHEET).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } },
        Alignment.Center,
    ) {
        val clock = remember { Animatable(0f) }
        LaunchedEffect(Unit) { clock.animateTo(3.4f, tween(3400, easing = LinearEasing)) }
        // On the page that asks the orientation the background becomes the screen of the tablet, then fills everything again.
        // It waits for the page to be drawn, or the first frames of the move are lost.
        var framed by remember { mutableStateOf(step == ORIENTATION) }
        LaunchedEffect(step) { if (step == ORIENTATION) repeat(2) { withFrameNanos { } }; framed = step == ORIENTATION }
        val small = if (tall) .21f else .325f
        val place = if (tall) TransformOrigin(.5f, .46f) else TransformOrigin(.343f, .534f)
        AnimatedVisibility(
            !framed, Modifier.requiredSize(if (tall) DpSize(1875.dp, 3000.dp) else DpSize(3000.dp, 1875.dp)),
            if (Ease.fades) fadeIn(tween(420)) else scaleIn(tween(650, easing = PowerInOut), small, place),
            if (Ease.fades) fadeOut(tween(420)) else scaleOut(tween(650, easing = PowerInOut), small, place), label = "backdrop",
        ) {
            Box(Modifier.clip(RoundedCornerShape(110.dp))) {
                Backdrop(m.scene, m.photo, Moment.at(now.hour), accent, step < 0, remember { Entrance { clock.value } }, { 0f }, { 0f })
                val veil by animateFloatAsState(if (step < 0) 0f else .5f, tween(620), label = "veil")
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = veil }.background(SHEET))
            }
        }
        CompositionLocalProvider(LocalFramed provides true) { AnimatedContent(
            step, Modifier.size(canvas()),
            {
                val way = if (targetState > initialState) 1 else -1
                if (Ease.fades) FADE
                else if (targetState == ORIENTATION) fadeIn(tween(360, 520)) togetherWith fadeOut(tween(200))
                else if (initialState == ORIENTATION) (fadeIn(tween(420, 320)) + slideInHorizontally(tween(760, 260, ExpoOut)) { it / 9 * way }) togetherWith fadeOut(tween(200))
                else (fadeIn(tween(420, 120)) + slideInHorizontally(tween(760, 60, ExpoOut)) { it / 9 * way }) togetherWith
                    (fadeOut(tween(200)) + slideOutHorizontally(tween(320)) { -it / 12 * way })
            }, label = "step",
        ) { at ->
            when (at) {
                GREETING -> Greeting(m.own) { m.goTo(LANGUAGE) }
                LANGUAGE -> Languages(m.own, entrance()) { if (it != m.own) m.speak(it); m.goTo(ORIENTATION) }
                ORIENTATION -> Turning(m, now, act, upright) { upright = it }
                START -> Hello({ m.goTo(0) }) { m.goTo(last) }
                last -> Page(R.string.welcome_last, R.string.welcome_last_why) { Section(stringResource(R.string.permissions)) { Permissions(permissions) } }
                else -> steps[at].let { Page(it.label, it.why) { Chooser(it, m, now, accent, act, scene) { s -> scene = s } } }
            }
        } }
        if (step >= 0 || step == ORIENTATION) Row(Modifier.align(Alignment.Center).offset(y = (if (tall) 850.dp else 520.dp) - lift()).width(if (tall) 1072.dp else 1676.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            if (step >= 0) for (i in 0..last) {
                val w by animateDpAsState(if (i == step) 64.dp else 12.dp, spring(.8f, 420f), label = "step")
                val c by animateColorAsState(if (i <= step) Ink else Ink.copy(alpha = .25f), tween(320), label = "step")
                Box(Modifier.size(w, 12.dp).background(c, CircleShape))
            }
            Box(Modifier.weight(1f))
            Pill(stringResource(R.string.back)) { back() }
            if (scene == null) Pill(stringResource(if (step == last) R.string.done else R.string.next), solid = true) {
                if (step == ORIENTATION) m.stand(upright)
                if (step == last) done() else m.goTo(step + 1)
            }
        }
    }
}

@Composable
private fun entrance(): Entrance {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) { clock.animateTo(3f, tween(3000, easing = LinearEasing)) }
    return remember { Entrance { clock.value } }
}

/** One tablet that turns as the choice changes. Lying down is recommended: it comes first and is already chosen. */
@Composable
private fun Turning(m: Model, now: LocalDateTime, act: Actions, upright: Boolean, pick: (Boolean) -> Unit) = Page(R.string.orientation_ask, R.string.orientation_ask_why) {
    val apps = m.row.mapNotNull(m::app).take(4)
    var front by remember { mutableIntStateOf(0) }
    LaunchedEffect(apps.size) {
        if (apps.size < 2 || Ease.still || currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        while (true) { delay(2_600); front = (front + 1) % apps.size }
    }
    val accent = apps.getOrNull(front)?.let(::toneOf)
    val light by animateColorAsState(accent ?: Color.Transparent, tween(1100, easing = PowerInOut), label = "light")
    val turn = animateFloatAsState(if (upright) 1f else 0f, tween(760, easing = PowerInOut), label = "turn")
    val wide by remember { derivedStateOf { turn.value < .5f } }
    val stage = if (tall()) DpSize(1072.dp, 900.dp) else DpSize(1040.dp, 650.dp)
    Beside({
        Box(
            Modifier.size(stage).drawBehind { drawCircle(Brush.radialGradient(listOf(light.copy(alpha = .32f), Color.Transparent), radius = size.maxDimension * .6f), size.maxDimension * .6f) },
            Alignment.Center,
        ) {
            @Composable
            fun Side(up: Boolean) = MiniHome(
                m, now, m.fixed ?: Moment.at(now.hour), accent, act,
                Modifier.graphicsLayer {
                    val t = turn.value
                    val long = minOf(stage.width / TABLET.width, stage.height / TABLET.height)
                    val short = minOf(stage.width / TABLET.height, stage.height / TABLET.width)
                    scaleX = long + (short - long) * t; scaleY = scaleX
                    rotationZ = if (up) 90 * (1 - t) else -90 * t
                    alpha = (((if (up) t else 1 - t) - .35f) / .3f).coerceIn(0f, 1f)
                }.requiredSize(if (up) DpSize(TABLET.height, TABLET.width) else TABLET),
                live = up != wide, upright = up, front = front,
            )
            // The side that is not in view is made once the page is at rest.
            var rest by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(1_400); rest = true }
            if (rest || !upright) Side(false)
            if (rest || upright) Side(true)
        }
    }) {
        Column(it, Arrangement.spacedBy(14.dp)) {
            Option(R.string.orientation_wide, R.string.orientation_wide_why, !upright, stringResource(R.string.orientation_best)) { pick(false) }
            Option(R.string.orientation_tall, R.string.orientation_tall_why, upright) { pick(true) }
        }
    }
}

@Composable
private fun Hello(start: () -> Unit, skip: () -> Unit) = Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
    val e = entrance()
    Column(if (tall()) Modifier.padding(start = 96.dp).width(1020.dp) else Modifier.padding(start = 180.dp).width(1300.dp)) {
        T(stringResource(R.string.welcome), 168.sp, Modifier.enter(e, .1f, 1.2f, dy = 60.dp), weight = FontWeight.Medium, lineHeight = 184.sp, spacing = (-7).sp)
        T(stringResource(R.string.welcome_why), 38.sp, Modifier.padding(top = 26.dp).enter(e, .3f, 1f, dy = 40.dp), Soft, FontWeight.Light, lines = 4, lineHeight = 56.sp)
        Row(Modifier.padding(top = 56.dp).enter(e, .5f, .9f, dy = 30.dp), Arrangement.spacedBy(18.dp)) {
            Pill(stringResource(R.string.welcome_start), solid = true, onClick = start)
            Pill(stringResource(R.string.welcome_skip), onClick = skip)
        }
    }
}

/** How much the buttons at the bottom move up to stay clear of those of Android. */
@Composable
private fun lift(): Dp = (if (tall()) 74.dp else 44.dp).let { dockGap(it) - it }

@Composable
private fun Page(title: Int, why: Int, content: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) {
    val tall = tall()
    Column(if (tall) Modifier.offset(64.dp, 96.dp).size(1072.dp, 1678.dp - lift()) else Modifier.offset(122.dp, 76.dp).size(1676.dp, 1008.dp - lift())) {
        T(stringResource(title), 72.sp, weight = FontWeight.Medium, lineHeight = 84.sp, spacing = (-2.4).sp)
        T(stringResource(why), 27.sp, Modifier.padding(start = 3.dp, top = 6.dp), Soft, lines = if (tall) 2 else 1, lineHeight = 36.sp)
        // As far from the text above as from the buttons below.
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp), Alignment.Center) { content() }
    }
}
