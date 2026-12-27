package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.Model
import cinematic.launcher.R
import java.text.Normalizer
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

const val SHEET_TRAVEL = 1180f

class DrawerState(private val scope: CoroutineScope) {
    /** 0 closed, 1 open. */
    val p = Animatable(0f)
    var picking by mutableStateOf(false)

    // Undispatched, so the value is already up to date when the finger lifts.
    fun drag(units: Float) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            p.snapTo((p.value - units / SHEET_TRAVEL).coerceIn(0f, 1f))
            if (p.value == 0f) picking = false
        }
    }
    /** [speed] is in full openings per second, positive upwards. */
    fun settle(speed: Float) = go(if (abs(speed) > .5f) speed > 0 else p.value > .5f, speed)
    suspend fun reset() { picking = false; p.snapTo(0f) }
    fun go(open: Boolean, speed: Float = 0f) {
        if (!open) picking = false
        scope.launch { p.animateTo(if (open) 1f else 0f, spring(if (open) .9f else 1f, if (open) 190f else 260f, .0005f), speed) }
    }
}

private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
private fun initial(a: AppEntry) = plain(a.label).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
private val alphabet = listOf('#') + ('A'..'Z')

@Composable
fun Drawer(m: Model, s: DrawerState, open: (AppEntry, Rect) -> Unit, info: (AppEntry) -> Unit) {
    val visible by remember { derivedStateOf { s.p.value > 0f } }
    if (!visible) return
    val unit = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val grid = rememberLazyGridState()
    val fan = remember { Animatable(0f) }
    var query by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf<Char?>(null) }
    var letterY by remember { mutableFloatStateOf(0f) }
    var menu by remember { mutableStateOf<Pair<AppEntry, Rect>?>(null) }
    val shown = remember(m.apps, query) { val q = plain(query.trim()); m.apps.filter { plain(it.label).contains(q) } }
    val initials = remember(m.apps) { m.apps.map(::initial).toSet() }

    BackHandler(menu != null) { menu = null }
    LaunchedEffect(letter) { letter?.let { l -> grid.animateScrollToItem(m.apps.indexOfFirst { initial(it) == l }.coerceAtLeast(0) / 7 * 7) } }
    LaunchedEffect(Unit) { fan.animateTo(1.4f, tween(1400, easing = LinearEasing)) }

    fun tap(a: AppEntry, r: Rect) {
        focus.clearFocus()
        if (s.picking) { if (a.pkg !in m.row) m.toggleRow(a.pkg); s.go(false) } else open(a, r)
    }

    val pull = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) focus.clearFocus()
                if (s.p.value >= 1f || available.y >= 0f) return Offset.Zero
                s.drag(available.y / unit); return available
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                s.drag(available.y / unit); return available
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (s.p.value >= 1f) return Velocity.Zero
                s.settle(-available.y / unit / SHEET_TRAVEL); return available
            }
        }
    }

    Box(
        Modifier.offset(36.dp, 92.dp).size(1848.dp, 1300.dp).graphicsLayer { translationY = (1 - s.p.value) * SHEET_TRAVEL.dp.toPx() }
            .clip(RoundedCornerShape(52.dp))
            .background(Brush.linearGradient(0f to Color(0xD9383E62), .45f to Color(0xEB11131F), 1f to Color(0xEB11131F)))
            .border(1.5.dp, Brush.verticalGradient(0f to Color(0x33FFFFFF), .3f to Color.Transparent), RoundedCornerShape(52.dp))
            .draggable(rememberDraggableState { s.drag(it / unit) }, Orientation.Vertical, onDragStopped = { s.settle(-it / unit / SHEET_TRAVEL) }),
    ) {
        Box(Modifier.align(Alignment.TopCenter).offset(y = 18.dp).size(72.dp, 6.dp).background(Color(0x59FFFFFF), RoundedCornerShape(3.dp)))
        Row(
            Modifier.offset(72.dp, 58.dp).size(640.dp, 78.dp).background(Color(0x17FFFFFF), RoundedCornerShape(39.dp)).padding(horizontal = 28.dp),
            Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
        ) {
            Glyph(Icons.SEARCH, 30.dp, color = Soft)
            BasicTextField(
                query, { query = it }, Modifier.weight(1f), textStyle = style(25.sp), singleLine = true, cursorBrush = SolidColor(Ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions { if (query.isBlank()) focus.clearFocus() else shown.firstOrNull()?.let { tap(it, Rect.Zero) } },
                decorationBox = { inner -> Box { if (query.isEmpty()) T(stringResource(R.string.search_app), 25.sp, color = Soft); inner() } },
            )
        }
        T(
            if (s.picking) stringResource(R.string.pick_app) else pluralStringResource(R.plurals.apps_count, m.apps.size, m.apps.size),
            23.sp, Modifier.align(Alignment.TopEnd).offset((-136).dp, 84.dp), Dim,
        )
        if (shown.isEmpty()) T(stringResource(R.string.no_app_found), 25.sp, Modifier.offset(72.dp, 200.dp), Soft)
        LazyVerticalGrid(
            GridCells.Fixed(7), Modifier.offset(44.dp, 168.dp).size(1660.dp, 940.dp).nestedScroll(pull), grid,
            contentPadding = PaddingValues(top = 20.dp, bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(34.dp),
        ) {
            itemsIndexed(shown, key = { _, a -> a.component.flattenToShortString() }) { i, a ->
                AppCell(
                    a, letter?.let { it == initial(a) }, inRow = s.picking && a.pkg in m.row,
                    Modifier.animateItem().graphicsLayer {
                        val r = (i / 7).coerceAtMost(5)
                        val q = ExpoOut.transform(((fan.value - r * .055f - abs(i % 7 - 3) * .028f) / .85f).coerceIn(0f, 1f))
                        alpha = q; translationY = (1 - q) * (150 + r * 46).dp.toPx(); scaleX = .86f + .14f * q; scaleY = scaleX
                    },
                    tap = { tap(a, it) }, hold = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = a to it },
                )
            }
        }
        Column(
            Modifier.offset(1764.dp, 176.dp).size(72.dp, 880.dp).pointerInput(m.apps) {
                awaitEachGesture {
                    fun pick(y: Float) {
                        letterY = (y / unit).coerceIn(0f, 880f)
                        val at = alphabet[(y / size.height * alphabet.size).toInt().coerceIn(alphabet.indices)]
                        val near = initials.minByOrNull { abs(alphabet.indexOf(it) - alphabet.indexOf(at)) } ?: return
                        if (near == letter) return
                        letter = near; query = ""
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    val first = awaitFirstDown()
                    first.consume(); pick(first.position.y)
                    try {
                        while (true) {
                            val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                            if (!c.pressed) break
                            pick(c.position.y); c.consume()
                        }
                    } finally { letter = null }
                }
            },
            Arrangement.SpaceBetween, Alignment.CenterHorizontally,
        ) {
            alphabet.forEach { l ->
                val big by animateFloatAsState(if (l == letter) 1f else 0f, spring(.7f, 600f), label = "letter")
                T(
                    l.toString(), 20.sp, Modifier.graphicsLayer { scaleX = 1 + big * .5f; scaleY = scaleX; translationX = -8.dp.toPx() * big },
                    if (l == letter) Color.White else if (l in initials) Dim else Color(0xFF676D86), FontWeight.Medium,
                )
            }
        }
        val bubble by animateFloatAsState(if (letter != null) 1f else 0f, spring(.62f, 420f), label = "bubble")
        var last by remember { mutableStateOf('A') }
        letter?.let { last = it }
        if (bubble > .01f) Box(
            Modifier.offset(1640.dp, (176 - 92).dp).size(104.dp).graphicsLayer {
                translationY = letterY.dp.toPx(); alpha = bubble.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(1f, 1f); scaleX = .4f + .6f * bubble; scaleY = scaleX
            }.background(Color(0xFFF1F2FB), RoundedCornerShape(52.dp, 52.dp, 12.dp, 52.dp)),
            Alignment.Center,
        ) { T(last.toString(), 52.sp, color = Color(0xFF11131F), weight = FontWeight.Medium) }
    }

    menu?.let { (a, r) ->
        Box(Modifier.size(1920.dp, 1200.dp).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); menu = null } })
        val grow = remember(a) { Animatable(0f) }
        LaunchedEffect(a) { grow.animateTo(1f, spring(.72f, 480f)) }
        val x = (r.center.x / unit - 190).coerceIn(60f, 1480f)
        val y = if (r.bottom / unit > 980) r.top / unit - 190 else r.bottom / unit + 8
        Column(
            Modifier.offset(x.dp, y.dp).width(380.dp)
                .graphicsLayer { alpha = grow.value.coerceIn(0f, 1f); scaleX = .8f + .2f * grow.value; scaleY = scaleX }
                .clip(RoundedCornerShape(30.dp)).background(Color(0xFF2B3050)).border(1.5.dp, Color(0x26FFFFFF), RoundedCornerShape(30.dp)),
        ) {
            @Composable
            fun Item(t: String, run: () -> Unit) = Box(
                Modifier.fillMaxWidth().press(depth = .97f) { menu = null; run() }.padding(30.dp, 26.dp),
            ) { T(t, 24.sp) }
            Item(stringResource(if (a.pkg in m.row) R.string.remove_from_home else R.string.add_to_home)) { m.toggleRow(a.pkg) }
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color(0x1FFFFFFF)))
            Item(stringResource(R.string.app_info)) { info(a) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(a: AppEntry, lit: Boolean?, inRow: Boolean, modifier: Modifier, tap: (Rect) -> Unit, hold: (Rect) -> Unit) {
    var where by remember { mutableStateOf(Rect.Zero) }
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) .92f else if (lit == true) 1.06f else if (lit == false) .97f else 1f, spring(.7f, 520f), label = "cell")
    val o by animateFloatAsState(if (lit == false) .2f else if (inRow) .4f else 1f, tween(200), label = "light")
    Column(
        modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = o }.onGloballyPositioned { where = it.boundsInRoot() }
            .combinedClickable(source, null, onLongClick = { hold(where) }, onClick = { tap(where) }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(a.icon, null, Modifier.size(112.dp).clip(RoundedCornerShape(32.dp)))
        Spacer(Modifier.height(14.dp))
        BasicText(
            a.label, Modifier.padding(horizontal = 10.dp), style(22.sp).copy(textAlign = TextAlign.Center),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
