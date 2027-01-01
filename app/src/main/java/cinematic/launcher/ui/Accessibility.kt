package cinematic.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.locale
import java.text.NumberFormat
import java.time.LocalDateTime

enum class TextSize(val label: Int, val scale: Float) { AUTO(R.string.language_auto, 0f), LARGE(R.string.text_large, 1.3f), LARGER(R.string.text_larger, 1.5f) }

/** How much black goes over the background. */
enum class Shade(val amount: Float) { AUTO(0f), SOME(.3f), HALF(.5f), DARK(.7f), DARKEST(.9f) }

enum class Aid(val label: Int) {
    LIGHT(R.string.access_light), SOLID(R.string.access_solid), STILL(R.string.access_still), FADES(R.string.access_fades)
}

/** What is in force now, from the choices made here and the tablet’s own. Global because colours and drawing code read it too. */
object Ease {
    var shade by mutableFloatStateOf(0f)
    var aids by mutableStateOf(emptySet<Aid>())
    val light get() = Aid.LIGHT in aids
    val solid get() = Aid.SOLID in aids
    val still get() = Aid.STILL in aids
    val fades get() = Aid.FADES in aids
}

private enum class Fold(val label: Int) { TEXT(R.string.access_text), CONTRAST(R.string.access_contrast), MOTION(R.string.access_motion) }

@Composable
fun Accessibility(m: Model, now: LocalDateTime, accent: Color?, act: Actions) = Row(Modifier.fillMaxSize(), Arrangement.spacedBy(48.dp)) {
    val locale = LocalResources.current.locale
    val auto = stringResource(R.string.language_auto)
    val on = stringResource(R.string.state_on)
    val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
    val shades = Shade.entries.map { if (it == Shade.AUTO) auto else percent.format(it.amount) }
    var open by remember { mutableStateOf<Fold?>(null) }

    @Composable
    fun Switch(aid: Aid) = Group(stringResource(aid.label)) { Choice(Modifier.width(290.dp), listOf(auto, on), if (aid in m.aids) 1 else 0) { m.aid(aid, it == 1) } }

    @Composable
    fun Part(part: Fold, state: String, content: @Composable ColumnScope.() -> Unit) =
        Foldable(stringResource(part.label), state, open == part, { open = part.takeIf { open != part } }, content)

    MiniHome(m, now, m.fixed ?: Moment.at(now.hour), accent, act, Modifier.width(900.dp), live = true)
    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 32.dp), Arrangement.spacedBy(14.dp)) {
        Part(Fold.TEXT, stringResource(m.size.label)) {
            Choice(Modifier.fillMaxWidth(), TextSize.entries.map { stringResource(it.label) }, m.size.ordinal) { m.write(TextSize.entries[it]) }
        }
        Part(Fold.CONTRAST, if (m.shade != Shade.AUTO) shades[m.shade.ordinal] else if (Aid.LIGHT in m.aids || Aid.SOLID in m.aids) on else auto) {
            Group(stringResource(R.string.access_dark))
            Choice(Modifier.fillMaxWidth(), shades, m.shade.ordinal) { m.darken(Shade.entries[it]) }
            Switch(Aid.LIGHT)
            Switch(Aid.SOLID)
        }
        Part(Fold.MOTION, if (Aid.STILL in m.aids || Aid.FADES in m.aids) on else auto) {
            Switch(Aid.STILL)
            Switch(Aid.FADES)
        }
        Row(
            Modifier.fillMaxWidth().press(depth = .98f, onClick = act.accessibility).background(CARD, RoundedCornerShape(30.dp)).padding(28.dp, 22.dp),
            Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
        ) {
            Titled(stringResource(R.string.access_tablet), stringResource(R.string.access_tablet_why), Modifier.weight(1f))
            Glyph(Icons.NEXT, 26.dp, color = Dim)
        }
        T(stringResource(R.string.access_auto), 21.sp, Modifier.padding(horizontal = 28.dp, vertical = 8.dp), Dim, lines = 4, lineHeight = 28.sp)
    }
}

@Composable
private fun Foldable(title: String, state: String, open: Boolean, toggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(30.dp))) {
        val turn by animateFloatAsState(if (open) -90f else 90f, spring(.8f, 420f), label = "arrow")
        Row(
            Modifier.fillMaxWidth().press(depth = .98f, onClick = toggle).semantics { if (open) collapse { toggle(); true } else expand { toggle(); true } }.padding(28.dp, 26.dp),
            Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
        ) {
            T(title, 27.sp, Modifier.weight(1f), weight = FontWeight.Medium)
            T(state, 21.sp, color = Soft)
            Glyph(Icons.NEXT, 26.dp, Modifier.graphicsLayer { rotationZ = turn }, Dim)
        }
        AnimatedVisibility(open, enter = fadeIn(tween(320, 60)) + expandVertically(tween(420, easing = ExpoOut)), exit = fadeOut(tween(140)) + shrinkVertically(tween(300, easing = ExpoOut)), label = "fold") {
            Column(Modifier.padding(start = 28.dp, end = 28.dp, bottom = 26.dp), Arrangement.spacedBy(18.dp), content = content)
        }
    }
