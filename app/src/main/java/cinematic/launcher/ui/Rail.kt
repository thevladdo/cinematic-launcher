package cinematic.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.News
import kotlin.math.roundToInt

fun Modifier.capture(layer: GraphicsLayer) = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/** With nothing [behind] it, a veil looks the same as blurred glass and costs nothing. */
private fun Modifier.frosted(glass: GraphicsLayer, behind: List<GraphicsLayer>, x: Dp, y: Dp, canvas: DpSize, amount: () -> Float) = drawBehind {
    val k = amount()
    if (k == 0f) return@drawBehind
    val corner = CornerRadius(size.minDimension / 2)
    if (Ease.solid) return@drawBehind drawRoundRect(SHEET, cornerRadius = corner, alpha = k)
    val rim = Stroke(1.5.dp.toPx())
    if (behind.isEmpty()) {
        drawRoundRect(Color(0x8014172A), cornerRadius = corner, alpha = k)
        return@drawBehind drawRoundRect(Color(0x24FFFFFF), cornerRadius = corner, style = rim, alpha = k)
    }
    val margin = 72.dp.toPx()
    val blur = 30.dp.toPx() * k
    // Computed outside record(), where toPx() recurses forever.
    val dx = margin - x.toPx()
    val dy = margin - y.toPx()
    val whole = canvas.toSize()
    glass.renderEffect = BlurEffect(blur, blur)
    glass.record(size = IntSize((size.width + 2 * margin).roundToInt(), (size.height + 2 * margin).roundToInt())) {
        // On screens that are not 16:10 a layer can be larger than the canvas. Their centres match.
        translate(dx, dy) { behind.forEach { translate((whole.width - it.size.width) / 2, (whole.height - it.size.height) / 2) { drawLayer(it) } } }
    }
    clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }) {
        translate(-margin, -margin) { drawLayer(glass) }
        drawRect(Color(0x8014172A), alpha = k)
    }
    drawRoundRect(Color(0x24FFFFFF), cornerRadius = corner, style = rim, alpha = k)
}

private val RAIL_X = 46.dp

private val DOCK = 96.dp

/** Distance from the bottom for what stands [least] above it: with the three buttons of Android it moves up to leave them room. */
@Composable
fun dockGap(least: Dp = 52.dp): Dp = with(LocalDensity.current) { maxOf(least, WindowInsets.navigationBars.getBottom(this).toDp() - margin().height + 12.dp) }

/** The layers in [behind] must cover the whole screen, or the frosted glass shows a gap. */
@Composable
fun Rail(
    deck: Deck, e: Entrance, moment: Moment, m: Model, act: Actions, inSettings: Boolean, under: () -> Float, behind: List<GraphicsLayer>,
    home: () -> Unit, apps: () -> Unit, settings: () -> Unit,
) {
    val charge by rememberCharge()
    val glass = rememberGraphicsLayer()
    val canvas = canvas()
    val upright = deck != Deck.WIDE

    @Composable
    fun Items() {
        val items = listOf(
            Triple(stringResource(R.string.home), Icons.HOME, home),
            Triple("Google News", Icons.NEWS, act.allNews),
            Triple(stringResource(R.string.weather), Icons.CLOUD, { if (m.located) act.weather() else act.askLocation() }),
            Triple(stringResource(R.string.all_apps), Icons.GRID, apps),
            Triple(stringResource(if (m.update != null) R.string.settings_update else R.string.settings), Icons.GEAR, settings),
        )
        items.forEachIndexed { i, (name, icon, run) ->
            val on = icon == if (inSettings) Icons.GEAR else Icons.HOME
            val lit by animateFloatAsState(if (on) 1f else 0f, label = "lit")
            Box(
                Modifier.enter(e, .7f + i * .06f, .8f, if (upright) 0.dp else (-60).dp, if (upright) 60.dp else 0.dp, .7f).press(name, .88f, run)
                    .semantics { contentDescription = name; selected = on }.size(76.dp),
                Alignment.Center,
            ) {
                Box(
                    (if (upright) Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).graphicsLayer { alpha = lit; scaleX = lit }.size(26.dp, 4.dp)
                    else Modifier.align(Alignment.CenterStart).graphicsLayer { alpha = lit; scaleY = lit }.size(4.dp, 26.dp))
                        .background(lerp(Color(moment.tone), Color.White, .35f), RoundedCornerShape(2.dp)),
                )
                Glyph(icon, 32.dp, color = Ink.copy(alpha = if (Ease.light) 1f else .62f + .38f * lit), fill = on)
                if (icon == Icons.GEAR && m.update != null) Box(Modifier.offset(15.dp, (-15).dp).size(24.dp).background(Color(0xFFE5342B), CircleShape), Alignment.Center) {
                    Tight(1.12f) { T("1", 15.sp, weight = FontWeight.SemiBold) }
                }
            }
        }
        charge?.let { Battery(it, Modifier.enter(e, 1f, .8f, if (upright) 0.dp else (-60).dp, if (upright) 60.dp else 0.dp, .7f)) }
    }
    if (upright) {
        val width = if (charge != null) 590.dp else 496.dp
        val x = (canvas.width - width) / 2
        val y = canvas.height - DOCK - dockGap()
        Row(
            Modifier.offset(x, y).size(width, DOCK).frosted(glass, if (deck.down) behind else emptyList(), x, y, canvas) { e.p(.7f, .8f) },
            Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
        ) { Items() }
    } else {
        val height = if (charge != null) 496.dp else 416.dp
        val y = (canvas.height - height) / 2
        Column(
            Modifier.offset(RAIL_X, y).size(84.dp, height).frosted(glass, behind, RAIL_X, y, canvas) { (if (Ease.solid) 1f else under()) * e.p(.7f, .8f) },
            Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) { Items() }
    }
}
