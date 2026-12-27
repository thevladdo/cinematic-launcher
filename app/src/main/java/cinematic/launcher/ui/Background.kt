package cinematic.launcher.ui

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import cinematic.launcher.R
import kotlin.random.Random

enum class Moment(val greeting: Int, val base: Long, val c1: Long, val c2: Long, val c3: Long) {
    MORNING(R.string.morning, 0xFF0A1220, 0xFFFF9A5A, 0xFFD9835F, 0xFFFFD0A0),
    AFTERNOON(R.string.afternoon, 0xFF051525, 0xFF2A93E6, 0xFF2A86C9, 0xFF8FDCF2),
    EVENING(R.string.evening, 0xFF05060C, 0xFF6D4BFF, 0xFF2F6FD0, 0xFF5FA9E6),
    NIGHT(R.string.night, 0xFF020309, 0xFF343A96, 0xFF1D2C62, 0xFF3C4A86);

    companion object {
        fun at(hour: Int) = when (hour) { in 5..12 -> MORNING; in 13..17 -> AFTERNOON; in 18..22 -> EVENING; else -> NIGHT }
    }
}

enum class Scene(val label: Int) {
    WAVES(R.string.waves), RIBBON(R.string.ribbon), SILK(R.string.silk), GLASS(R.string.glass), FLUID(R.string.fluid)
}

/**
 * Colours of the moment. The app in front mostly tints [c1]: spread over all three, red on blue turns grey.
 * They are read only while drawing, so a transition does not recompose anything.
 */
private class Light(private val base: State<Color>, private val c: List<State<Color>>, private val accent: State<Color>) {
    val night get() = lerp(base.value, accent.value, .03f)
    val c1 get() = lerp(c[0].value, accent.value, .7f)
    val c2 get() = lerp(c[1].value, accent.value, .06f)
    val c3 get() = lerp(c[2].value, accent.value, .1f)
}

/** Brings a colour down to the brightness of [like], so a bright red still looks like night at night. */
private fun Color.dimmedTo(like: Color): Color {
    val k = maxOf(like.red, like.green, like.blue) / maxOf(red, green, blue, .01f)
    return if (k >= 1) this else Color(red * k, green * k, blue * k)
}

/** [accent] is the colour of the app in front, null when the row is empty. */
@Composable
fun Backdrop(scene: Scene, m: Moment, accent: Color?, e: Entrance, scroll: () -> Float, drawer: () -> Float) {
    val slow = tween<Color>(2600, easing = PowerInOut)
    val base = animateColorAsState(Color(m.base), slow, label = "base")
    val c = listOf(m.c1, m.c2, m.c3).map { animateColorAsState(Color(it), slow, label = "light") }
    val tone = animateColorAsState((accent ?: Color(m.c1)).dimmedTo(Color(m.c1)), tween(1100, easing = PowerInOut), label = "accent")
    val light = remember { Light(base, c, tone) }
    Box(Modifier.fillMaxSize().drawBehind { drawRect(light.night) }) {
        Crossfade(scene, animationSpec = tween(900, easing = PowerInOut), label = "background") {
            Box(Modifier.fillMaxSize()) {
                when (it) {
                    Scene.WAVES -> Waves(light, e, scroll, drawer)
                    Scene.RIBBON -> Painted(RIBBON, light, e, scroll, drawer)
                    Scene.SILK -> Painted(SILK, light, e, scroll, drawer)
                    Scene.GLASS -> Painted(GLASS, light, e, scroll, drawer)
                    Scene.FLUID -> Painted(FLUID, light, e, scroll, drawer)
                }
            }
        }
    }
}

/** A background layer on a 1920x1200 canvas. It enters from ([dx], [dy]) and follows the row by [par] units per card. */
@Composable
private fun Fold(
    e: Entrance, scroll: () -> Float, drawer: () -> Float, dx: Float, dy: Float, par: Float, masked: Boolean = false, draw: DrawScope.() -> Unit,
) = Canvas(
    // Offscreen clips at the edges of the layer. Moving it right keeps the cut off screen, even while scrolling.
    Modifier.fillMaxSize().offset(if (masked) 100.dp else 0.dp).graphicsLayer {
        val p = e.p(0f, 2.6f)
        alpha = p
        translationX = (1 - p) * dx.dp.toPx() - scroll().coerceIn(0f, 8f) * par.dp.toPx()
        translationY = (1 - p) * dy.dp.toPx() - drawer() * par.dp.toPx() * 5
        compositingStrategy = if (masked) CompositingStrategy.Offscreen else CompositingStrategy.ModulateAlpha
    },
) { scale(size.width / 1920f, size.height / 1200f, Offset.Zero) { translate(if (masked) -100f else 0f) { draw() } } }

private fun shape(d: String) = PathParser().parsePathString(d).toPath()

private fun line(x1: Int, y1: Int, x2: Int, y2: Int, vararg s: Pair<Float, Color>) =
    Brush.linearGradient(*s, start = Offset(x1.toFloat(), y1.toFloat()), end = Offset(x2.toFloat(), y2.toFloat()))

@Composable
private fun Waves(l: Light, e: Entrance, scroll: () -> Float, drawer: () -> Float) {
    val w1 = remember { shape("M-80 1020C140 760 420 600 690 440C980 270 1330 330 1640 -80L2140 -80L2140 1400L-80 1400z") }
    val w2 = remember { shape("M1000 470C1300 360 1530 180 1610 -80L2140 -80L2140 1400L1000 1400z") }
    val w3 = remember { shape("M1000 -80C1000 180 930 420 700 640C600 735 470 820 330 900L200 900L200 -80z") }
    val w4 = remember { shape("M226 -80C232 120 190 260 -80 420L-80 -80z") }
    val w5 = remember { shape("M-80 1010C60 850 180 790 330 740C260 900 240 1080 330 1400L-80 1400z") }

    Fold(e, scroll, drawer, -220f, 0f, 8f) {
        drawPath(w3, line(1000, 160, 620, 60, 0f to l.c3.copy(alpha = .42f), .5f to l.c2.copy(alpha = .12f), 1f to l.c2.copy(alpha = 0f)))
    }
    Fold(e, scroll, drawer, -160f, 0f, 4f) { drawPath(w4, line(230, 60, 0, 20, 0f to l.c3.copy(alpha = .45f), 1f to l.c2.copy(alpha = .12f))) }
    Fold(e, scroll, drawer, -260f, 170f, 14f) {
        drawPath(w1, line(560, 420, 860, 900, 0f to l.c1.copy(alpha = .85f), .22f to l.c1.copy(alpha = .34f), 1f to l.c2.copy(alpha = 0f)))
    }
    Fold(e, scroll, drawer, 240f, -140f, 10f, masked = true) {
        drawPath(w2, line(1500, 40, 1800, 420, 0f to l.c3.copy(alpha = .75f), .3f to l.c2.copy(alpha = .4f), 1f to l.c2.copy(alpha = 0f)))
        val mask = line(1180, 0, 1560, 0, 0f to Color.Transparent, 1f to Color.Black)
        drawRect(mask, Offset(-200f, -200f), size * 1.6f, blendMode = BlendMode.DstIn)
    }
    Fold(e, scroll, drawer, 0f, 220f, 6f) { drawPath(w5, line(0, 900, 260, 1200, 0f to l.c2.copy(alpha = .5f), 1f to l.c2.copy(alpha = 0f))) }
}

/** A shader background. It is computed on a small area and scaled up: the surfaces are soft and the grain hides the rest. */
@Composable
private fun Painted(code: String, l: Light, e: Entrance, scroll: () -> Float, drawer: () -> Float) {
    val shader = remember { RuntimeShader(code) }
    val brush = remember { ShaderBrush(shader) }
    val grain = remember { ShaderBrush(ImageShader(dust, TileMode.Repeated, TileMode.Repeated)) }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = e.p(0f, 2.6f) }.drawWithContent {
            drawContent()
            drawRect(grain, alpha = .055f, blendMode = BlendMode.Plus)
        },
        Alignment.Center,
    ) {
        // Fills the screen without distortion, 16:10 or not.
        val cover = maxOf(maxWidth / 720.dp, maxHeight / 450.dp) * 1.02f
        Canvas(
            Modifier.requiredSize(720.dp, 450.dp).graphicsLayer {
                // Offscreen keeps the finished drawing, which only runs again when colours or position change.
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = cover; scaleY = cover
            },
        ) {
            fun put(name: String, c: Color) = shader.setFloatUniform(name, c.red, c.green, c.blue)
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("phase", scroll().coerceIn(0f, 8f) * .22f + drawer() * .35f + (1 - e.p(0f, 3.2f)) * -.9f)
            put("night", l.night); put("tone", l.c1); put("deep", l.c2); put("glow", l.c3)
            drawRect(brush)
        }
    }
}

/** A tile of fine grain. It hides the banding of dark gradients. */
private val dust: ImageBitmap by lazy {
    val side = 256
    val r = Random(3)
    val px = IntArray(side * side) { val v = r.nextInt(256); (0xFF shl 24) or (v shl 16) or (v shl 8) or v }
    Bitmap.createBitmap(px, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}
