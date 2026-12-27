package cinematic.launcher.ui

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.Lang
import java.util.Locale
import kotlinx.coroutines.delay

/** The greeting in every language of the app, one after the other, starting from the one of the tablet. A tap goes on. */
@Composable
fun Greeting(own: Lang, next: () -> Unit) = Box(Modifier.fillMaxSize().press(stringResource(R.string.next), 1f, next), Alignment.Center) {
    val context = LocalContext.current
    val words = remember {
        (listOf(own) + (Lang.APP - own)).map {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(it.code)) }
            context.createConfigurationContext(config).getString(R.string.welcome)
        }
    }
    var at by remember { mutableIntStateOf(0) }
    val sharp = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(350)
        while (true) {
            sharp.animateTo(1f, tween(1500, easing = LinearEasing))
            delay(1300)
            sharp.animateTo(2f, tween(800, easing = LinearEasing))
            at = (at + 1) % words.size
            sharp.snapTo(0f)
        }
    }
    val word = words[at]
    Row(Modifier.offset(y = (-40).dp).clearAndSetSemantics { contentDescription = word }) {
        word.forEachIndexed { i, c ->
            T(
                c.toString(),
                Modifier.graphicsLayer {
                    // Each letter comes into focus a little after the one before, and leaves in the same order.
                    val wait = .5f * i / word.length
                    val focus = ExpoOut.transform(((sharp.value - wait) * 2).coerceIn(0f, 1f))
                    val gone = PowerInOut.transform(((sharp.value - 1 - wait) * 2).coerceIn(0f, 1f))
                    alpha = focus * (1 - gone)
                    translationY = (70 * (1 - focus) - 50 * gone).dp.toPx()
                    val r = (44 * (1 - focus) + 36 * gone).dp.toPx()
                    renderEffect = if (r > .5f) BlurEffect(r, r, TileMode.Decal) else null
                },
            )
        }
    }
    val name = stringResource(R.string.next)
    Box(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 130.dp).press(depth = .9f, onClick = next).semantics { contentDescription = name }
            .size(96.dp).background(Ink.copy(alpha = .14f), CircleShape),
        Alignment.Center,
    ) { Glyph(Icons.NEXT, 40.dp) }
}

@Composable
private fun T(letter: String, modifier: Modifier) = T(letter, 330.sp, modifier, weight = FontWeight.Medium, lineHeight = 400.sp, spacing = (-12).sp)

/** The languages of the app, each in its own words, so that nobody has to read the wrong one to find theirs. */
@Composable
fun Languages(own: Lang, e: Entrance, pick: (Lang) -> Unit) = Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
    Column(Modifier.padding(start = 180.dp), Arrangement.spacedBy(6.dp)) {
        Lang.APP.forEachIndexed { i, l ->
            val on = l == own
            Row(
                Modifier.enter(e, .1f + i * .07f, .9f, dy = 50.dp).press(depth = .97f) { pick(l) }.semantics { selected = on }.padding(vertical = 12.dp),
                Arrangement.spacedBy(30.dp), Alignment.CenterVertically,
            ) {
                T(l.label(), 92.sp, color = if (on) Ink else Ink.copy(alpha = .55f), weight = FontWeight.Medium, lineHeight = 112.sp, spacing = (-3).sp)
                if (on) Glyph(Icons.CHECK, 60.dp)
            }
        }
    }
}
