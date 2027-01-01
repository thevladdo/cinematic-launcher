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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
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
    fun settle(speed: Float) {
        // The finger has already closed it, and may be resting or bouncing back below the edge.
        if (p.value > 0f) go(if (abs(speed) > .5f) speed > 0 else p.value > .5f, speed)
    }
    suspend fun reset() { picking = false; p.snapTo(0f) }
    fun go(open: Boolean, speed: Float = 0f) {
        if (!open) picking = false
        scope.launch { p.animateTo(if (open) 1f else 0f, spring(if (open) .9f else 1f, if (open) 190f else 260f, .0005f), speed) }
    }
}

private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
private fun initial(a: AppEntry) = plain(a.label).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
private val alphabet = ('A'..'Z') + '#'

@Composable
fun Drawer(m: Model, s: DrawerState, ready: Boolean, open: (AppEntry, Rect) -> Unit, info: (AppEntry) -> Unit) {
    val visible by remember { derivedStateOf { s.p.value > 0f } }
    if (visible || ready) Kept(visible) { Sheet(m, s, { visible }, open, info) }
}

@Composable
private fun Sheet(m: Model, s: DrawerState, visible: () -> Boolean, open: (AppEntry, Rect) -> Unit, info: (AppEntry) -> Unit) {
    val unit = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<Pair<AppEntry, Rect>?>(null) }
    val shown = remember(m.apps, query) { val q = plain(query.trim()); m.apps.filter { plain(it.label).contains(q) } }

    val name = stringResource(R.string.all_apps)
    val ask = stringResource(if (s.picking) R.string.pick_app else R.string.search_app)

    BackHandler(menu != null) { menu = null }
    OnShown(visible) { if (!it) { query = ""; menu = null; focus.clearFocus() } }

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
        Modifier.offset(36.dp, 92.dp).wrapContentSize(Alignment.TopStart, unbounded = true).size(1848.dp, 1500.dp)
            .graphicsLayer { if (Ease.fades) alpha = s.p.value.coerceIn(0f, 1f) else translationY = (1 - s.p.value) * SHEET_TRAVEL.dp.toPx() }
            .clip(RoundedCornerShape(52.dp)).background(SHEET).semantics { paneTitle = name }
            .draggable(rememberDraggableState { s.drag(it / unit) }, Orientation.Vertical, onDragStopped = { s.settle(-it / unit / SHEET_TRAVEL) }),
    ) {
        Box(Modifier.align(Alignment.TopCenter).offset(y = 18.dp).size(72.dp, 6.dp).background(Color(0x59FFFFFF), RoundedCornerShape(3.dp)))
        val big = style(56.sp, weight = FontWeight.Medium).copy(letterSpacing = (-1.6).sp)
        BasicTextField(
            query, { query = it }, Modifier.offset(72.dp, 48.dp).width(1400.dp).semantics { contentDescription = ask }, textStyle = big, singleLine = true, cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions { if (query.isBlank()) focus.clearFocus() else shown.firstOrNull()?.let { tap(it, Rect.Zero) } },
            decorationBox = { inner ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Icons.SEARCH, 42.dp, color = Dim)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) T(ask, 56.sp, color = Dim, weight = FontWeight.Medium, spacing = (-1.6).sp)
                        inner()
                    }
                }
            },
        )
        T(pluralStringResource(R.plurals.apps_count, m.apps.size, m.apps.size), 23.sp, Modifier.align(Alignment.TopEnd).offset((-72).dp, 72.dp), Dim)
        if (shown.isEmpty()) T(stringResource(R.string.no_app_found), 25.sp, Modifier.offset(72.dp, 200.dp), Soft)
        val hold = { a: AppEntry, r: Rect -> haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = a to r }
        if (m.shelves == Shelves.CINEMA) CinemaShelves(m, shown, query.isBlank(), s.picking, Modifier.nestedScroll(pull), ::tap, hold, visible)
        else ClassicIndex(m, shown, s.picking, { query = "" }, ::tap, hold, visible)
    }

    menu?.let { (a, r) ->
        Box(Modifier.requiredSize(3000.dp, 2000.dp).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); menu = null } })
        val margin = margin()
        val grow = remember(a) { Animatable(0f) }
        LaunchedEffect(a) { grow.animateTo(1f, spring(.72f, 480f)) }
        val x = (r.center.x / unit - margin.width.value - 190).coerceIn(60f, 1480f)
        val bottom = r.bottom / unit - margin.height.value
        val y = if (bottom > 980) r.top / unit - margin.height.value - 190 else bottom + 8
        Column(
            Modifier.offset(x.dp, y.dp).width(380.dp)
                .graphicsLayer { alpha = grow.value.coerceIn(0f, 1f); scaleX = .8f + .2f * grow.value; scaleY = scaleX }
                .clip(RoundedCornerShape(30.dp)).background(Color(0xFF2B3050)),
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

@Composable
fun CinemaShelves(
    m: Model, shown: List<AppEntry>, sorted: Boolean, picking: Boolean, modifier: Modifier, tap: (AppEntry, Rect) -> Unit, hold: (AppEntry, Rect) -> Unit,
    visible: () -> Boolean = { true },
) {
    val list = rememberLazyGridState()
    val films = if (sorted) shown.filter { brandOf(it.pkg)?.diary == false }.sortedBy { a -> brands.indexOfFirst { a.pkg in it.packages } } else emptyList()
    val rest = shown - films.toSet()
    val fan = remember { Animatable(0f) }
    OnShown(visible) { if (it) fan.animateTo(1.4f, tween(1400, easing = LinearEasing)) else { fan.snapTo(0f); list.scrollToItem(0) } }
    val e = remember { Entrance { fan.value } }
    LazyVerticalGrid(
        GridCells.Fixed(10), modifier.offset(y = 146.dp).size(1848.dp, 962.dp + margin().height), list,
        contentPadding = PaddingValues(56.dp, 20.dp, 56.dp, 60.dp), verticalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        if (films.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }, key = "films") {
            Column(Modifier.layout { it, c -> it.measure(c.copy(minWidth = c.maxWidth + 112.dp.roundToPx(), maxWidth = c.maxWidth + 112.dp.roundToPx())).run { layout(c.maxWidth, height) { place(-56.dp.roundToPx(), 0) } } }) {
                T(stringResource(R.string.shelf_films), 28.sp, Modifier.padding(start = 72.dp, bottom = 20.dp).enter(e, 0f, .6f).semantics { heading() }, weight = FontWeight.Medium)
                LazyRow(contentPadding = PaddingValues(horizontal = 72.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    itemsIndexed(films, key = { _, a -> a.component.flattenToShortString() }) { i, a ->
                        Cover(m, a, inRow = picking && a.pkg in m.row, Modifier.enter(e, .06f + i.coerceAtMost(6) * .05f, .8f, dx = 90.dp, from = .94f), tap, hold)
                    }
                }
            }
        }
        if (films.isNotEmpty() && rest.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }, key = "rest") {
            T(stringResource(R.string.shelf_rest), 28.sp, Modifier.padding(start = 16.dp, top = 14.dp).enter(e, .2f, .6f).semantics { heading() }, weight = FontWeight.Medium)
        }
        itemsIndexed(rest, key = { _, a -> a.component.flattenToShortString() }) { i, a ->
            AppCell(
                a, inRow = picking && a.pkg in m.row, Modifier.animateItem().enter(e, .2f + (i / 10).coerceAtMost(4) * .06f + abs(i % 10 - 4.5f) * .02f, .8f, dy = 90.dp, from = .9f), { tap(a, it) }, { hold(a, it) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Cover(m: Model, a: AppEntry, inRow: Boolean, modifier: Modifier, tap: (AppEntry, Rect) -> Unit, hold: (AppEntry, Rect) -> Unit) {
    var where by remember { mutableStateOf(Rect.Zero) }
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) .95f else 1f, spring(.7f, 520f), label = "cover")
    Box(
        modifier.size(336.dp, 184.dp).graphicsLayer { scaleX = s; scaleY = s; alpha = if (inRow) .4f else 1f }.onGloballyPositioned { where = it.boundsInRoot() }
            .combinedClickable(source, null, onLongClickLabel = stringResource(R.string.app_options), onLongClick = { hold(a, where) }, onClick = { tap(a, where) })
            .semantics { contentDescription = a.label }.clip(RoundedCornerShape(28.dp)),
        Alignment.Center,
    ) { Box(Modifier.requiredSize(CARD_W.dp, CARD_H.dp).scale(336 / CARD_W)) { Face(m, a, false, Modifier.fillMaxSize()) } }
}

private const val LINES = 15

@Composable
fun ClassicIndex(
    m: Model, shown: List<AppEntry>, picking: Boolean, clear: () -> Unit, tap: (AppEntry, Rect) -> Unit, hold: (AppEntry, Rect) -> Unit, visible: () -> Boolean = { true },
) {
    val haptic = LocalHapticFeedback.current
    val list = rememberLazyGridState()
    var letter by remember { mutableStateOf<Char?>(null) }
    val sorted = remember(shown) { shown.sortedBy { alphabet.indexOf(initial(it)) } }
    val initials = remember(m.apps) { m.apps.map(::initial).toSet() }
    LaunchedEffect(letter) {
        letter?.let { l -> list.animateScrollToItem(sorted.indexOfFirst { initial(it) == l }.coerceAtLeast(0) / LINES * LINES) }
    }
    val fan = remember { Animatable(0f) }
    OnShown(visible) { if (it) fan.animateTo(1.4f, tween(1400, easing = LinearEasing)) else { fan.snapTo(0f); list.scrollToItem(0) } }
    val e = remember { Entrance { fan.value } }
    Column(
        Modifier.offset(68.dp, 176.dp).size(306.dp, 880.dp + margin().height).pointerInput(m.apps) {
            awaitEachGesture {
                fun pick(at: Offset) {
                    val x = (at.x / size.width * 3).toInt().coerceIn(0, 2)
                    val y = (at.y / size.height * 9).toInt().coerceIn(0, 8)
                    val near = initials.minByOrNull { abs(alphabet.indexOf(it) - (y * 3 + x)) } ?: return
                    if (near == letter) return
                    letter = near; clear()
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
                val first = awaitFirstDown()
                first.consume(); pick(first.position)
                try {
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                        if (!c.pressed) break
                        pick(c.position); c.consume()
                    }
                } finally { letter = null }
            }
        },
    ) {
        alphabet.chunked(3).forEachIndexed { y, three ->
            Row(Modifier.weight(1f).enter(e, y * .03f, .7f, dx = (-40).dp)) {
                three.forEach { l ->
                    val on by animateFloatAsState(if (l == letter) 1f else 0f, tween(if (l == letter) 90 else 380), label = "letter")
                    val has = l in initials
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(4.dp).graphicsLayer { scaleX = 1 + .1f * on; scaleY = scaleX }
                            .background(lerp(Color(if (has) 0xFF1E2136 else 0x001E2136), Ink, on), RoundedCornerShape(24.dp)),
                        Alignment.Center,
                    ) { T(l.toString(), 34.sp, color = if (has) lerp(Ink, Paper, on) else Color(0xFF676D86), weight = FontWeight.Medium) }
                }
            }
        }
    }
    LazyHorizontalGrid(
        GridCells.Fixed(LINES), Modifier.offset(430.dp, 160.dp).size(1418.dp, 920.dp + margin().height).clipToBounds(), list, contentPadding = PaddingValues(end = 60.dp),
    ) {
        itemsIndexed(sorted, key = { _, a -> a.component.flattenToShortString() }) { i, a ->
            AppLine(
                a, initial(a).takeIf { i == 0 || initial(sorted[i - 1]) != it }, letter?.let { it == initial(a) }, inRow = picking && a.pkg in m.row,
                Modifier.animateItem().enter(e, .05f + (i / LINES).coerceAtMost(3) * .08f + i % LINES * .012f, .8f, dx = 60.dp), { tap(a, it) }, { hold(a, it) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLine(a: AppEntry, letter: Char?, lit: Boolean?, inRow: Boolean, modifier: Modifier, tap: (Rect) -> Unit, hold: (Rect) -> Unit) {
    var where by remember { mutableStateOf(Rect.Zero) }
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) .96f else 1f, spring(.7f, 520f), label = "line")
    val o by animateFloatAsState(if (lit == false) .2f else if (inRow) .4f else 1f, tween(200), label = "light")
    Row(modifier.width(400.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        T(letter?.toString().orEmpty(), 26.sp, Modifier.width(44.dp).clearAndSetSemantics { }, Dim, FontWeight.Medium)
        Row(
            Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX = s; scaleY = s; alpha = o; transformOrigin = TransformOrigin(0f, .5f) }
                .onGloballyPositioned { where = it.boundsInRoot() }.combinedClickable(source, null, onLongClickLabel = stringResource(R.string.app_options), onLongClick = { hold(where) }, onClick = { tap(where) }),
            Arrangement.spacedBy(18.dp), Alignment.CenterVertically,
        ) {
            Image(a.icon, null, Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)))
            BasicText(a.label, Modifier.padding(end = 16.dp), style(27.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(a: AppEntry, inRow: Boolean, modifier: Modifier, tap: (Rect) -> Unit, hold: (Rect) -> Unit) {
    var where by remember { mutableStateOf(Rect.Zero) }
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) .92f else 1f, spring(.7f, 520f), label = "cell")
    Column(
        modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = if (inRow) .4f else 1f }.onGloballyPositioned { where = it.boundsInRoot() }
            .combinedClickable(source, null, onLongClickLabel = stringResource(R.string.app_options), onLongClick = { hold(where) }, onClick = { tap(where) }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(a.icon, null, Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)))
        Spacer(Modifier.height(14.dp))
        BasicText(
            a.label, Modifier.padding(horizontal = 8.dp), style(21.sp).copy(textAlign = TextAlign.Center),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
