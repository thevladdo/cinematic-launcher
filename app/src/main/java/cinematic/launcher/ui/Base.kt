package cinematic.launcher.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import cinematic.launcher.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

// Every size is in units of a 1920x1200 canvas, or 1200x1920 upright. MainActivity sets the density that fits it to the screen.

/** Set only around a picture of the Home that has to show one orientation whatever the screen does. */
val LocalTall = compositionLocalOf<Boolean?> { null }

/** From the screen and not from the setting, so the layout is right even on a tablet that refuses to turn. */
@Composable
fun tall() = LocalTall.current ?: LocalWindowInfo.current.containerSize.run { height > width }

fun canvas(tall: Boolean) = if (tall) DpSize(1200.dp, 1920.dp) else DpSize(1920.dp, 1200.dp)

@Composable
fun canvas() = canvas(tall())

/** Larger than the canvas on every side, to also cover screens with other proportions. */
@Composable
fun beyond() = if (tall()) DpSize(2000.dp, 3000.dp) else DpSize(3000.dp, 2000.dp)

val ExpoOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
val PowerInOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

val Ink get() = if (Ease.light) Color.White else Color(0xFFF5F6FB)
val Soft get() = if (Ease.light) Color(0xFFF5F6FB) else Color(0xFFE4E8F5)
val Dim get() = if (Ease.light) Color(0xFFDDE1F0) else Color(0xFFB0B6CE)
val Paper = Color(0xFF11131F)

@OptIn(ExperimentalTextApi::class)
private val Hanken = FontFamily(listOf(300, 400, 500, 600).map {
    Font(R.font.hanken_grotesk, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

@Composable
fun T(
    text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
    lines: Int = 1, lineHeight: TextUnit = TextUnit.Unspecified, spacing: TextUnit = TextUnit.Unspecified, fit: Boolean = false,
) = BasicText(
    // Balanced lines never leave a word alone at the end. The height is in em, or the curve that enlarges the small sizes
    // more would squeeze the lines together.
    text, modifier, style(size, color, weight).copy(lineHeight = if (lineHeight.isSp) (lineHeight.value / size.value).em else lineHeight, letterSpacing = spacing, lineBreak = if (lines > 1) LineBreak.Heading else LineBreak.Simple),
    maxLines = lines, overflow = TextOverflow.Ellipsis,
    autoSize = if (fit && LocalDensity.current.fontScale > 1f) TextAutoSize.StepBased(size * .6f, size) else null,
)

/** Keeps the text from growing past [scale] where there is no room around it. */
@Composable
fun Tight(scale: Float, content: @Composable () -> Unit) {
    val own = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(own.density, own.fontScale.coerceAtMost(scale)), content)
}

/** How far the screen goes past the canvas on each side. It is zero both ways only at 16:10. */
@Composable
fun margin(): DpSize {
    if (LocalTall.current != null) return DpSize.Zero
    val screen = LocalWindowInfo.current.containerSize
    val unit = LocalDensity.current.density
    val canvas = canvas()
    return DpSize(((screen.width / unit - canvas.width.value) / 2).coerceAtLeast(0f).dp, ((screen.height / unit - canvas.height.value) / 2).coerceAtLeast(0f).dp)
}

@Composable
fun style(size: TextUnit, color: Color = Ink, weight: FontWeight = FontWeight.Normal) = TextStyle(
    color = color, fontSize = size, fontWeight = weight, fontFamily = Hanken, fontFeatureSettings = "tnum",
)

/** Entrance animation of the Home. [p] goes from 0 to 1 starting at second `start`, over `dur` seconds. */
class Entrance(private val seconds: () -> Float) {
    fun p(start: Float, dur: Float) = ExpoOut.transform(((seconds() - start) / dur).coerceIn(0f, 1f))
}

fun Modifier.enter(e: Entrance, start: Float, dur: Float, dx: Dp = 0.dp, dy: Dp = 0.dp, from: Float = 1f) = graphicsLayer {
    val p = e.p(start, dur)
    alpha = p
    if (Ease.fades) return@graphicsLayer
    translationX = (1 - p) * dx.toPx()
    translationY = (1 - p) * dy.toPx()
    scaleX = from + (1 - from) * p
    scaleY = scaleX
}

fun Modifier.press(label: String? = null, depth: Float = 0.94f, onClick: () -> Unit) = composed {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) depth else 1f, spring(0.75f, if (down) 1200f else 420f), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }.clickable(source, null, onClickLabel = label, role = Role.Button, onClick = onClick)
}

@Composable
fun Rolling(text: String, styles: (Char) -> TextStyle, modifier: Modifier = Modifier, e: Entrance? = null, start: Float = 0f) {
    val height = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    Row(modifier.clearAndSetSemantics { contentDescription = text }, verticalAlignment = Alignment.Bottom) {
        text.forEachIndexed { i, ch ->
            Box(Modifier.clipToBounds()) {
                AnimatedContent(
                    ch, label = "digit",
                    modifier = Modifier.graphicsLayer { if (e != null) { val p = e.p(start + i * 0.05f, 0.95f); if (Ease.fades) alpha = p else translationY = (1 - p) * size.height } },
                    transitionSpec = {
                        if (Ease.fades) FADE else (slideInVertically(tween(620, 40 + i * 35, ExpoOut)) { it } togetherWith
                            slideOutVertically(tween(300, i * 22, CubicBezierEasing(0.5f, 0f, 0.75f, 0f))) { -it }) using SizeTransform(clip = false)
                    },
                ) { c -> BasicText(c.toString(), style = styles(c).copy(lineHeightStyle = height)) }
            }
        }
    }
}

/** Takes the place of slides and zooms when only fades are wanted. */
val FADE = fadeIn(tween(320, 90)) togetherWith fadeOut(tween(200))

/** Holds a closed panel composed and measured, so the tap that opens it only has to draw it. */
@Composable
fun Kept(shown: Boolean, content: @Composable () -> Unit) = Layout(content, if (shown) Modifier else Modifier.clearAndSetSemantics { }) { parts, c ->
    val all = parts.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
    layout(c.maxWidth, c.maxHeight) { if (shown) all.forEach { it.place(0, 0) } }
}

/** For panels inside [Kept]. Takes [shown] as a function, because a parameter would compose the whole panel again on the tap. */
@Composable
fun OnShown(shown: () -> Boolean, run: suspend (Boolean) -> Unit) {
    val latest by rememberUpdatedState(run)
    LaunchedEffect(Unit) { snapshotFlow(shown).collectLatest { latest(it) } }
}

/** [cover] is the space the picture fills. A file with more pixels than that is read at a half, a quarter and so on. */
@Composable
fun rememberImage(file: File?, cover: DpSize? = null): ImageBitmap? {
    val density = LocalDensity.current
    val img by produceState<ImageBitmap?>(null, file) {
        value = file?.let {
            withContext(Dispatchers.IO) {
                val o = BitmapFactory.Options()
                if (cover != null) with(density) {
                    o.inJustDecodeBounds = true
                    BitmapFactory.decodeFile(it.path, o)
                    o.inJustDecodeBounds = false
                    o.inSampleSize = minOf(o.outWidth / cover.width.toPx(), o.outHeight / cover.height.toPx()).toInt()
                }
                BitmapFactory.decodeFile(it.path, o)?.asImageBitmap()?.apply { prepareToDraw() }
            }
        }
    }
    return img
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, solid: Boolean = false, onClick: () -> Unit) = Box(
    modifier.press(onClick = onClick).clip(RoundedCornerShape(40.dp))
        .background(if (solid) Ink else Ink.copy(alpha = .14f)).padding(34.dp, 20.dp),
) { T(text, 24.sp, color = if (solid) Paper else Ink, weight = FontWeight.Medium) }
