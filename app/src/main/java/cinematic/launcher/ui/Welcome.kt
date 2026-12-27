package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import java.time.LocalDateTime

/** The pages before the numbered ones. */
const val GREETING = -3
private const val LANGUAGE = -2
private const val START = -1

/** The first start: the language, the four choices about the look, one at a time, then the permissions. All of them stay in the settings. */
@Composable
fun Welcome(m: Model, now: LocalDateTime, accent: Color?, act: Actions, permissions: List<Setting>, done: () -> Unit) {
    val last = Look.entries.size
    val step = m.step
    var scene by remember { mutableStateOf<Scene?>(null) }
    fun back() { if (scene != null) scene = null else m.goTo(step - 1) }
    BackHandler { if (step > GREETING) back() }
    Box(
        Modifier.requiredSize(3000.dp, 2000.dp).background(SHEET).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } },
        Alignment.Center,
    ) {
        val clock = remember { Animatable(0f) }
        LaunchedEffect(Unit) { clock.animateTo(3.4f, tween(3400, easing = LinearEasing)) }
        AnimatedVisibility(step < 0, Modifier.requiredSize(3000.dp, 1875.dp), fadeIn(tween(420)), fadeOut(tween(420)), label = "backdrop") {
            Backdrop(m.scene, m.photo, Moment.at(now.hour), accent, true, remember { Entrance { clock.value } }, { 0f }, { 0f })
        }
        AnimatedContent(
            step, Modifier.size(1920.dp, 1200.dp),
            {
                val way = if (targetState > initialState) 1 else -1
                (fadeIn(tween(420, 120)) + slideInHorizontally(tween(760, 60, ExpoOut)) { it / 9 * way }) togetherWith
                    (fadeOut(tween(200)) + slideOutHorizontally(tween(320)) { -it / 12 * way })
            }, label = "step",
        ) { at ->
            when (at) {
                GREETING -> Greeting(m.own) { m.goTo(LANGUAGE) }
                LANGUAGE -> Languages(m.own, entrance()) { if (it != m.own) m.speak(it); m.goTo(START) }
                START -> Hello({ m.goTo(0) }) { m.goTo(last) }
                last -> Page(R.string.welcome_last, R.string.welcome_last_why) { Section(stringResource(R.string.permissions)) { Permissions(permissions) } }
                else -> Look.entries[at].let { Page(it.label, it.why) { Chooser(it, m, now, accent, act, scene) { s -> scene = s } } }
            }
        }
        if (step >= 0) Row(Modifier.align(Alignment.Center).offset(y = 520.dp).width(1676.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            for (i in 0..last) {
                val w by animateDpAsState(if (i == step) 64.dp else 12.dp, spring(.8f, 420f), label = "step")
                val c by animateColorAsState(if (i <= step) Ink else Ink.copy(alpha = .25f), tween(320), label = "step")
                Box(Modifier.size(w, 12.dp).background(c, CircleShape))
            }
            Box(Modifier.weight(1f))
            Pill(stringResource(R.string.back)) { back() }
            // With a background open, the way on is to use it or to go back.
            if (scene == null) Pill(stringResource(if (step == last) R.string.done else R.string.next), solid = true) {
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

@Composable
private fun Hello(start: () -> Unit, skip: () -> Unit) = Box(Modifier.fillMaxSize()) {
    val e = entrance()
    Column(Modifier.offset(180.dp, 330.dp).width(1300.dp)) {
        T(stringResource(R.string.welcome), 168.sp, Modifier.enter(e, .1f, 1.2f, dy = 60.dp), weight = FontWeight.Medium, lineHeight = 184.sp, spacing = (-7).sp)
        T(stringResource(R.string.welcome_why), 38.sp, Modifier.padding(top = 26.dp).enter(e, .3f, 1f, dy = 40.dp), Soft, FontWeight.Light, lines = 4, lineHeight = 56.sp)
        Row(Modifier.padding(top = 56.dp).enter(e, .5f, .9f, dy = 30.dp), Arrangement.spacedBy(18.dp)) {
            Pill(stringResource(R.string.welcome_start), solid = true, onClick = start)
            Pill(stringResource(R.string.welcome_skip), onClick = skip)
        }
    }
}

@Composable
private fun Page(title: Int, why: Int, content: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) {
    Column(Modifier.offset(122.dp, 76.dp).width(1676.dp)) {
        T(stringResource(title), 72.sp, weight = FontWeight.Medium, lineHeight = 84.sp, spacing = (-2.4).sp)
        T(stringResource(why), 27.sp, Modifier.padding(start = 3.dp, top = 6.dp, bottom = 34.dp), Soft)
        Box(Modifier.height(830.dp)) { content() }
    }
}
