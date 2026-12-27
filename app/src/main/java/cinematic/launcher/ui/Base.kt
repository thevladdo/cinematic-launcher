package cinematic.launcher.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Every size is in units of a 1920x1200 canvas. MainActivity sets the density that fits it to the screen.

val ExpoOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
val PowerInOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

val Ink = Color(0xFFF5F6FB)
val Soft = Color(0xFFC3C8DC)
val Dim = Color(0xFFAAB0C8)

/** Hanken Grotesk, one variable file for every weight. Its license is in licenses/. */
@OptIn(ExperimentalTextApi::class)
private val Hanken = FontFamily(listOf(300, 400, 500, 600).map {
    Font(R.font.hanken_grotesk, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

@Composable
fun T(
    text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
    lines: Int = 1, lineHeight: TextUnit = TextUnit.Unspecified, spacing: TextUnit = TextUnit.Unspecified,
) = BasicText(
    text, modifier, style(size, color, weight).copy(lineHeight = lineHeight, letterSpacing = spacing),
    maxLines = lines, overflow = TextOverflow.Ellipsis,
)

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
                    modifier = Modifier.graphicsLayer { if (e != null) translationY = (1 - e.p(start + i * 0.05f, 0.95f)) * size.height },
                    transitionSpec = {
                        (slideInVertically(tween(620, 40 + i * 35, ExpoOut)) { it } togetherWith
                            slideOutVertically(tween(300, i * 22, CubicBezierEasing(0.5f, 0f, 0.75f, 0f))) { -it }) using SizeTransform(clip = false)
                    },
                ) { c -> BasicText(c.toString(), style = styles(c).copy(lineHeightStyle = height)) }
            }
        }
    }
}

@Composable
fun rememberImage(file: File?): ImageBitmap? {
    val img by produceState<ImageBitmap?>(null, file) {
        value = file?.let { withContext(Dispatchers.IO) { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    return img
}

fun Modifier.glass(radius: Dp = 40.dp) = this
    .clip(RoundedCornerShape(radius))
    .background(Brush.linearGradient(listOf(Color(0x664A547A), Color(0x851A1D2E), Color(0x751E2034))))
    .border(1.5.dp, Color(0x17FFFFFF), RoundedCornerShape(radius))

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, solid: Boolean = false, onClick: () -> Unit) = Box(
    modifier.press(onClick = onClick).clip(RoundedCornerShape(40.dp))
        .background(if (solid) Color(0xFFF1F2FB) else Color(0x24FFFFFF)).padding(34.dp, 20.dp),
) { T(text, 24.sp, color = if (solid) Color(0xFF11131F) else Ink, weight = FontWeight.Medium) }
