package cinematic.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import cinematic.launcher.AppEntry
import cinematic.launcher.Model
import cinematic.launcher.R
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val X0 = 200f
const val CARD_W = 480f
const val CARD_H = 262f
const val CARD_Y = 519f
private const val SMALL = 0.875f
private const val GAP = 24f
private const val STEP = CARD_W * SMALL + GAP

/** Position of a card at distance [d] from the one in front. */
private fun slot(d: Float) = when {
    d <= 0f -> X0 + d * STEP
    d < 1f -> X0 + d * (CARD_W + GAP)
    else -> X0 + CARD_W + GAP + (d - 1) * STEP
}

class RowState {
    val pos = Animatable(0f)
    var edit by mutableStateOf(false)
    var dragged by mutableStateOf<String?>(null)
    /** Distance between the dragged card and its slot, in canvas units. */
    val lift = Animatable(0f)

    /** How far the nearest card covers the rail: 0 in its place, 1 once past it. */
    fun under(row: List<String>): Float {
        val held = row.indexOf(dragged)
        val x = if (held < 0) X0 else slot(held - pos.value) + lift.value
        val k = ((X0 - minOf(x, slot(-pos.value))) / 230f).coerceIn(0f, 1f)
        return k * k * (3 - 2 * k)
    }
}

@Composable
fun AppRow(m: Model, s: RowState, e: Entrance, live: Boolean, open: (AppEntry) -> Unit, add: () -> Unit) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val unit = LocalDensity.current.density
    val row = m.row.mapNotNull(m::app)
    val last = (row.size - 1).coerceAtLeast(0)
    val focus by remember(last) { derivedStateOf { s.pos.value.roundToInt().coerceIn(0, last) } }
    var fingerX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(focus) { if (s.pos.isRunning || s.pos.value != 0f) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    LaunchedEffect(last) { if (s.pos.value > last) s.pos.animateTo(last.toFloat(), spring(.86f, 220f)) }

    // With automatic order the most watched app moves to the front, so the row goes back there.
    val order = row.map { it.pkg }
    val known = remember { mutableStateOf(order) }
    LaunchedEffect(order) {
        val before = known.value
        known.value = order
        if (m.auto && !s.edit && before != order && before.toSet() == order.toSet()) s.pos.animateTo(0f, spring(.9f, 160f))
    }

    suspend fun settleDrag() {
        val i = m.row.indexOf(s.dragged)
        if (i < 0) return
        val x = slot(i - s.pos.value) + s.lift.value
        val j = m.row.indices.minBy { abs(slot(it - s.pos.value) - x) }
        if (j != i) {
            m.move(i, j)
            s.lift.snapTo(x - slot(j - s.pos.value))
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    LaunchedEffect(s.dragged) {
        var before = withFrameNanos { it }
        while (s.dragged != null) {
            val t = withFrameNanos { it }
            val step = 1.5f * ((t - before) / 1e9f).coerceAtMost(.05f)
            before = t
            val push = when { fingerX > 1740 -> step; fingerX < 250 -> -step; else -> 0f }
            val next = (s.pos.value + push).coerceIn(0f, last.toFloat())
            val i = m.row.indexOf(s.dragged)
            if (push == 0f || next == s.pos.value || i < 0) continue
            val x = slot(i - s.pos.value) + s.lift.value
            s.pos.snapTo(next)
            s.lift.snapTo(x - slot(i - next))
            settleDrag()
        }
    }

    Box(
        Modifier.offset(y = (CARD_Y - 40).dp).fillMaxWidth().height((CARD_H + 80).dp).draggable(
            rememberDraggableState { dx ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) { s.pos.snapTo((s.pos.value - dx / unit / STEP).coerceIn(-.22f, last + .22f)) }
            },
            Orientation.Horizontal,
            onDragStopped = { v ->
                val speed = -v / unit / STEP
                val to = (s.pos.value + speed * .18f).roundToInt().coerceIn(0, last)
                scope.launch { s.pos.animateTo(to.toFloat(), spring(.84f, 210f), speed) }
            },
        ),
    ) {
        (row.map { it.pkg } + "+").forEachIndexed { i, pkg ->
            key(pkg) {
                val held = s.dragged == pkg
                val place by animateFloatAsState(i.toFloat(), spring(.82f, 260f), label = "slot")
                fun d() = (if (held) i.toFloat() else place) - s.pos.value
                Box(
                    Modifier.zIndex(if (held) 2f else 0f).offset(y = 40.dp).size(CARD_W.dp, CARD_H.dp).graphicsLayer {
                        val d = d()
                        val p = e.p(1f + i * .07f, 1.35f)
                        val near = 1 - abs(d).coerceAtMost(1f)
                        transformOrigin = TransformOrigin(0f, .5f)
                        scaleX = SMALL + (1 - SMALL) * near
                        scaleY = scaleX
                        translationX = (slot(d) + (if (held) s.lift.value else 0f) + (1 - p) * (620 + i * 110)).dp.toPx()
                        alpha = p
                        // Without an offscreen buffer the glow, which spills out of the card, is not clipped while fading.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                ) {
                    val app = m.app(pkg)
                    if (app == null) AddCard(add)
                    else {
                        val current by rememberUpdatedState(app)
                        fun shift(by: Int): Boolean {
                            val k = m.row.indexOf(pkg)
                            val ok = k >= 0 && k + by in m.row.indices
                            if (ok) { m.move(k, k + by); m.saveRow() }
                            return ok
                        }
                        val res = LocalResources.current
                        Card(
                            m, app, focused = i == focus, live = live && i == focus && !s.edit, edit = s.edit, held = held,
                            near = { 1 - abs(d()).coerceAtMost(1f) }, lit = { e.p(1.55f, .9f) }, d = ::d,
                            modifier = Modifier
                                .semantics {
                                    contentDescription = app.label
                                    val move = listOf(
                                        CustomAccessibilityAction(res.getString(R.string.move_before)) { shift(-1) },
                                        CustomAccessibilityAction(res.getString(R.string.move_after)) { shift(1) },
                                    )
                                    customActions = (if (m.auto) emptyList() else move) +
                                        CustomAccessibilityAction(res.getString(R.string.remove_from_home)) { m.toggleRow(pkg); true }
                                }
                                .pointerInput(pkg, unit) {
                                    fun drop() {
                                        if (s.dragged != pkg) return
                                        m.saveRow()
                                        // Stops a scroll at the ends, which would interrupt the card settling in.
                                        fingerX = 900f
                                        scope.launch { s.pos.animateTo(s.pos.value.roundToInt().toFloat(), spring(.86f, 220f)) }
                                        scope.launch { s.lift.animateTo(0f, spring(.8f, 320f)); s.dragged = null }
                                    }
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            s.edit = true
                                            if (!m.auto) { s.dragged = pkg; fingerX = 900f; scope.launch { s.lift.snapTo(0f) } }
                                        },
                                        onDragEnd = ::drop, onDragCancel = ::drop,
                                    ) { change, delta ->
                                        change.consume()
                                        if (s.dragged != pkg) return@detectDragGesturesAfterLongPress
                                        // Coordinates are in the card’s space: this brings them back to screen units.
                                        val k = SMALL + (1 - SMALL) * (1 - abs(m.row.indexOf(pkg) - s.pos.value).coerceAtMost(1f))
                                        fingerX = slot(m.row.indexOf(pkg) - s.pos.value) + s.lift.value + change.position.x / unit * k
                                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            s.lift.snapTo(s.lift.value + delta.x / unit * k); settleDrag()
                                        }
                                    }
                                },
                            onTap = {
                                if (s.edit) Unit
                                else if (i < focus) scope.launch { s.pos.animateTo(i.toFloat(), spring(.84f, 210f)) }
                                else open(current)
                            },
                            remove = { m.toggleRow(pkg) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCard(add: () -> Unit) = Column(
    Modifier.fillMaxSize().press(stringResource(R.string.add_to_home), .97f, add).clip(RoundedCornerShape(38.dp))
        .background(Ink.copy(alpha = .08f)).border(1.5.dp, Ink.copy(alpha = .16f), RoundedCornerShape(38.dp)),
    Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
) { Glyph(Icons.PLUS, 40.dp, color = Soft); T(stringResource(R.string.add_app), 25.sp, color = Soft, weight = FontWeight.Medium) }

@Composable
private fun Card(
    m: Model, app: AppEntry, focused: Boolean, live: Boolean, edit: Boolean, held: Boolean, near: () -> Float, lit: () -> Float, d: () -> Float,
    modifier: Modifier, onTap: () -> Unit, remove: () -> Unit,
) {
    val color = toneOf(app)
    val shape = RoundedCornerShape(38.dp)
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val up by animateFloatAsState(if (held) 1f else 0f, spring(.62f, 340f), label = "lift")
    val squeeze by animateFloatAsState(if (down && !held) .965f else 1f, spring(.75f, if (down) 700f else 380f), label = "press")
    Box(
        Modifier.fillMaxSize().graphicsLayer { scaleX = squeeze + up * .05f; scaleY = scaleX; translationY = -16.dp.toPx() * up }
            .drawBehind {
                // Glow in the colour of the app. A gradient is cheaper than a blur on every frame.
                val a = near() * lit()
                val r = size.width * .7f
                if (a > 0f) scale(1f, .68f) {
                    val glow = Brush.radialGradient(
                        0f to color, .5f to color.copy(alpha = .62f), .75f to color.copy(alpha = .2f), 1f to color.copy(alpha = 0f),
                        center = center, radius = r,
                    )
                    drawCircle(glow, r, alpha = .8f * a)
                }
            }
            .then(modifier).clickable(source, null, onClick = onTap),
    ) {
        Face(m, app, live, Modifier.fillMaxSize().clip(shape), near, d)
        Box(Modifier.fillMaxSize().border(1.5.dp, Color(0x26FFFFFF), shape))
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = near() * lit() }.border(4.dp, Color(0xFFF3F1FF), shape))
        val arrow = tween<Float>(if (focused) 420 else 160, if (focused) 180 else 0, ExpoOut)
        val go by animateFloatAsState(if (focused && !edit) 1f else 0f, arrow, label = "arrow")
        Box(
            Modifier.align(Alignment.BottomEnd).padding(22.dp, 20.dp).size(58.dp)
                .graphicsLayer { alpha = go * lit(); translationX = (go - 1) * 14.dp.toPx() }.background(Color(0xC7181826), CircleShape),
            Alignment.Center,
        ) { Glyph(Icons.NEXT, 28.dp, width = 2.4f) }
        val minus by animateFloatAsState(if (edit) 1f else 0f, spring(.6f, 420f), label = "minus")
        if (minus > .01f) Box(
            Modifier.offset((-16).dp, (-16).dp).size(64.dp)
                .graphicsLayer { alpha = minus.coerceIn(0f, 1f); scaleX = .3f + .7f * minus; scaleY = scaleX }
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = stringResource(R.string.remove_named, app.label), onClick = remove),
            Alignment.Center,
        ) {
            Box(Modifier.size(52.dp).background(Color(0xFFECEEFA), CircleShape))
            Box(Modifier.size(22.dp, 4.dp).background(Color(0xFF1A1C2A), RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
private fun Scene(m: Model, brand: Brand, live: Boolean, near: () -> Float, d: () -> Float) {
    val files = brand.scenes.map(m.art::file).filter { m.ready[it] == true }
    if (files.isEmpty()) return
    var i by remember { mutableIntStateOf((System.currentTimeMillis() / 3_600_000 % 97).toInt()) }
    LaunchedEffect(live, files.size) { while (live && files.size > 1) { delay(12_000); i++ } }
    val img = rememberImage(files[i % files.size]) ?: return
    Crossfade(img, Modifier.fillMaxSize(), tween(1100, easing = PowerInOut), label = "scene") {
        Box(Modifier.fillMaxSize().fadeLeft()) {
            Image(
                it, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val z = 1.16f - .1f * near()
                    scaleX = z; scaleY = z
                    translationX = -d().coerceIn(-1f, 1f) * 14.dp.toPx()
                },
            )
        }
    }
}

/** The front of a card: the pictures of the app with its logo or icon. */
@Composable
fun Face(m: Model, app: AppEntry, live: Boolean, modifier: Modifier, near: () -> Float = { 0f }, d: () -> Float = { 0f }) {
    val brand = brandOf(app.pkg)
    val color = toneOf(app)
    val fill = listOf(brand?.from ?: lerp(color, Color.Black, .86f), brand?.to ?: lerp(color, Color.Black, .45f))
    Box(modifier.background(Brush.linearGradient(fill))) {
        if (brand?.wall == true) Posters(m, brand) else if (brand != null) Scene(m, brand, live, near, d)
        Column(
            // On the left only when there are pictures on the right.
            if (brand?.scenes?.isNotEmpty() == true) Modifier.padding(start = 38.dp).fillMaxHeight().width(240.dp) else Modifier.fillMaxSize(),
            Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) {
            if (brand != null) brand.logo() else Image(app.icon, null, Modifier.size(104.dp).clip(RoundedCornerShape(30.dp)))
            if (brand == null || brand.captioned) T(app.label, 27.sp, weight = FontWeight.Medium)
        }
    }
}

/** Leaves room for the logo and lets the picture fade in from there. */
private fun Modifier.fadeLeft() = padding(start = 176.dp)
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; clip = true }
    .drawWithContent {
        drawContent()
        drawRect(Brush.horizontalGradient(.08f to Color.Transparent, .6f to Color.Black), blendMode = BlendMode.DstIn)
    }

/** A slanted wall of posters. Each app starts from a different one, so two of them side by side do not look the same. */
@Composable
private fun Posters(m: Model, brand: Brand) {
    val files = brand.scenes.map(m.art::file).filter { m.ready[it] == true }
    val from = brands.indexOf(brand) * 4
    Box(Modifier.fillMaxSize().fadeLeft(), Alignment.Center) {
        Row(Modifier.requiredSize(350.dp, 480.dp).graphicsLayer { rotationZ = 12f }, Arrangement.spacedBy(10.dp)) {
            repeat(3) { x ->
                Column(Modifier.offset(y = (x * -46).dp), Arrangement.spacedBy(10.dp)) {
                    repeat(4) { y ->
                        val img = rememberImage(files.getOrNull((from + x * 4 + y) % brand.scenes.size))
                        Box(Modifier.size(110.dp, 160.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF))) {
                            if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }
}
