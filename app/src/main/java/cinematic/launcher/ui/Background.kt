package cinematic.launcher.ui

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.RuntimeShader
import android.os.PowerManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import cinematic.launcher.R
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.currentCoroutineContext

enum class Moment(val label: Int, val greeting: Int, val sky: Long, val ground: Long, val tone: Long, val deep: Long, val glow: Long, val bright: Float) {
    MORNING(R.string.in_the_morning, R.string.morning, 0xFF3F8FEA, 0xFF9ADBF2, 0xFFFFB27A, 0xFF6BB4FF, 0xFFFFF0C2, .78f),
    AFTERNOON(R.string.in_the_afternoon, R.string.afternoon, 0xFF2C1140, 0xFF9A3F22, 0xFFFF7A3C, 0xFFD0306A, 0xFFFFBE5C, .45f),
    EVENING(R.string.in_the_evening, R.string.evening, 0xFF040A28, 0xFF143A8C, 0xFF5B7CFF, 0xFF1F55E0, 0xFFFFB98A, .3f),
    NIGHT(R.string.at_night, R.string.night, 0xFF020205, 0xFF07080F, 0xFF4B55B8, 0xFF1A2154, 0xFF8E9BE0, 0f);

    companion object {
        fun at(hour: Int) = when (hour) { in 5..12 -> MORNING; in 13..17 -> AFTERNOON; in 18..22 -> EVENING; else -> NIGHT }
    }
}

/** [code] is the shader, null for the user’s own picture, which stays still. */
enum class Scene(val label: Int, val code: String?) {
    PHOTO(R.string.photo, null),
    PRISM(R.string.prism, cinematic.launcher.ui.PRISM),
    HORIZON(R.string.horizon, cinematic.launcher.ui.HORIZON),
    FILM(R.string.film, cinematic.launcher.ui.FILM),
    SATIN(R.string.satin, cinematic.launcher.ui.SATIN),
    REEDS(R.string.reeds, cinematic.launcher.ui.REEDS),
    PROJECTOR(R.string.projector, cinematic.launcher.ui.PROJECTOR),
    AURORA(R.string.aurora, cinematic.launcher.ui.AURORA),
    DUNES(R.string.dunes, cinematic.launcher.ui.DUNES),
}

/** How dark the veil over a background has to be for light text, from the brightness of its lightest areas. */
fun veil(bright: Float) = (1 - .40f / bright.coerceAtLeast(.01f)).coerceIn(0f, .64f)

/** Brightness that only one pixel in ten exceeds. */
fun brightness(img: ImageBitmap, rows: IntRange = 0..19): Float {
    val s = img.asAndroidBitmap().scale(32, 20)
    val px = IntArray(32 * rows.count()).also { s.getPixels(it, 0, 32, 0, rows.first, 32, rows.count()) }
    return px.map { (.30f * AColor.red(it) + .59f * AColor.green(it) + .11f * AColor.blue(it)) / 255 }.sorted()[px.size * 9 / 10]
}

/**
 * Colours of the moment. The app in front mostly tints [tone]: spread over all of them, red on blue turns grey.
 * They are read only while drawing, so a transition does not recompose anything.
 */
private class Light(private val c: List<State<Color>>, private val accent: State<Color>, val air: State<Float>) {
    val sky get() = c[0].value
    val ground get() = c[1].value
    val tone get() = lerp(c[2].value, accent.value, .82f)
    val deep get() = lerp(c[3].value, accent.value, .12f)
    val glow get() = lerp(c[4].value, accent.value, .1f)
}

/** Brings a colour down to the brightness of [like], so a bright red still looks like night at night. */
private fun Color.dimmedTo(like: Color): Color {
    val k = maxOf(like.red, like.green, like.blue) / maxOf(red, green, blue, .01f)
    return if (k >= 1) this else Color(red * k, green * k, blue * k)
}

/** [plain] leaves out the extra shade, for the pictures the background is chosen from. */
@Composable
fun Backdrop(scene: Scene, photo: File?, m: Moment, accent: Color?, live: Boolean, e: Entrance, scroll: () -> Float, drawer: () -> Float, pace: Int = 2600, plain: Boolean = false) {
    val slow = tween<Color>(pace, easing = PowerInOut)
    val c = listOf(m.sky, m.ground, m.tone, m.deep, m.glow).map { animateColorAsState(Color(it), slow, label = "light") }
    val tone = animateColorAsState((accent ?: Color(m.tone)).dimmedTo(Color(m.tone)).let { if (m == Moment.MORNING) lerp(it, Color(m.glow), .4f) else it }, tween(1100, easing = PowerInOut), label = "accent")
    val air = animateFloatAsState(if (m == Moment.MORNING) 1f else 0f, tween(pace, easing = PowerInOut), label = "air")
    val light = remember { Light(c, tone, air) }
    val time = remember { mutableFloatStateOf(4f) }
    val moving = live && scene.code != null && !Ease.still
    val power = LocalContext.current.getSystemService(PowerManager::class.java)
    LaunchedEffect(moving) {
        // Zero means the user turned animations off in Android's settings.
        if (!moving || currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // Sixty frames a second, or thirty with the battery saver on. The drift is too slow for 120 to look any better.
            if (now - before < if (power.isPowerSaveMode) 30_000_000L else 10_000_000L) continue
            time.floatValue += ((now - before) / 1e9f).coerceAtMost(.1f)
            before = now
        }
    }
    val picture = if (scene.code == null) rememberImage(photo) else null
    val dark = remember(picture) { picture?.let { veil(brightness(it)) } }
    val shade by animateFloatAsState(dark ?: veil(m.bright), tween(if (dark == null) pace else 700, easing = PowerInOut), label = "veil")
    val extra by animateFloatAsState(if (plain) 0f else Ease.shade, tween(700, easing = PowerInOut), label = "shade")
    Box(
        Modifier.fillMaxSize().background(Color.Black).drawWithContent {
            drawContent()
            if (shade > 0f) {
                // Over a morning sky grey would look like dirt, so the veil is a deeper blue.
                val veil = if (dark == null) lerp(VEIL, DAWN, air.value) else VEIL
                drawRect(veil, alpha = shade * .87f)
                drawRect(Brush.horizontalGradient(0f to veil, .78f to Color.Transparent), alpha = shade * .72f)
                drawRect(Brush.verticalGradient(0f to veil, .3f to Color.Transparent, .46f to Color.Transparent, .86f to veil), alpha = shade * .8f)
            }
            if (extra > 0f) drawRect(Color.Black, alpha = extra)
        },
    ) {
        Crossfade(scene, Modifier.fillMaxSize(), tween(900, easing = PowerInOut), "background") {
            if (it.code != null) Painted(it.code, light, time, e, scroll, drawer)
            else picture?.let { p -> Image(p, null, Modifier.fillMaxSize().graphicsLayer { alpha = e.p(0f, 2.6f) }, contentScale = ContentScale.Crop) }
        }
    }
}

private val VEIL = Color(0xFF080B1A)
private val DAWN = Color(0xFF02285C)

/** A shader background. It is computed on a small area and scaled up: the surfaces are soft and the grain hides the rest. */
@Composable
private fun Painted(code: String, l: Light, time: State<Float>, e: Entrance, scroll: () -> Float, drawer: () -> Float) {
    val tall = tall()
    val shader = remember(tall) { RuntimeShader(if (tall) code.replace(CALM, CALM_UPRIGHT) else code) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val grain = remember { ShaderBrush(ImageShader(dust, TileMode.Repeated, TileMode.Repeated)) }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = e.p(0f, 2.6f) }.drawWithContent {
            drawContent()
            drawRect(grain, alpha = .24f, blendMode = BlendMode.Overlay)
        },
        Alignment.Center,
    ) {
        val area = canvas() * .375f
        val cover = maxOf(maxWidth / area.width, maxHeight / area.height) * 1.02f
        Canvas(
            Modifier.requiredSize(area).graphicsLayer {
                // Offscreen keeps the finished drawing, which only runs again when time, colours or position change.
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = cover; scaleY = cover
            },
        ) {
            fun put(name: String, c: Color) = shader.setFloatUniform(name, c.red, c.green, c.blue)
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("time", time.value)
            shader.setFloatUniform("phase", if (Ease.still) 0f else scroll().coerceIn(0f, 8f) * .22f + drawer() * .35f + (1 - e.p(0f, 3.2f)) * -.9f)
            shader.setFloatUniform("air", l.air.value)
            put("sky", l.sky); put("ground", l.ground); put("tone", l.tone); put("deep", l.deep); put("glow", l.glow)
            drawRect(brush)
        }
    }
}

/** A tile of film grain. It also hides the banding of dark gradients. */
private val dust: ImageBitmap by lazy {
    val side = 256
    val r = Random(3)
    val px = IntArray(side * side) { val v = r.nextInt(256); (0xFF shl 24) or (v shl 16) or (v shl 8) or v }
    Bitmap.createBitmap(px, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}
