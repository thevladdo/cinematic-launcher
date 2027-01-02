package cinematic.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.Model
import cinematic.launcher.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.random.Random
import kotlinx.coroutines.currentCoroutineContext

enum class Look(val label: Int, val why: Int) {
    TOP(R.string.look_top, R.string.look_top_why), BOTTOM(R.string.look_bottom, R.string.look_bottom_why),
    BACKGROUND(R.string.background, R.string.background_why), DRAWER(R.string.look_drawer, R.string.look_drawer_why),
    ACCESS(R.string.look_access, R.string.look_access_why)
}

val CARD = Color(0xFF1B1E33)

@Composable
fun Chooser(look: Look, m: Model, now: LocalDateTime, accent: Color?, act: Actions, scene: Scene?, show: (Scene?) -> Unit) {
    if (look == Look.BACKGROUND) return Library(m, now, accent, act, scene, show)
    if (look == Look.ACCESS) return Accessibility(m, now, accent, act)
    val tall = tall()
    Beside({ MiniHome(m, now, m.fixed ?: Moment.at(now.hour), accent, act, Modifier.width(if (tall) 520.dp else 1040.dp), drawer = look == Look.DRAWER) }) {
        Column(it.verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) {
            when (look) {
                Look.TOP -> {
                    Top.entries.forEach { Option(it.label, it.why, m.top == it && !(tall && m.reel)) { m.roll(false); m.dress(it) } }
                    if (tall) Option(R.string.bottom_reel, R.string.top_reel_why, m.reel) { m.roll(true) }
                }
                Look.BOTTOM -> Bottom.entries.forEach { Option(it.label, it.why, m.bottom == it) { m.dress(it) } }
                else -> Shelves.entries.forEach { Option(it.label, it.why, m.shelves == it) { m.dress(it) } }
            }
        }
    }
}

/** A picture of the Home with its controls next to it, or below it upright. */
@Composable
fun Beside(picture: @Composable () -> Unit, controls: @Composable (Modifier) -> Unit) {
    if (tall()) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(36.dp), Alignment.CenterHorizontally) { picture(); controls(Modifier.weight(1f, false).fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(48.dp), if (LocalFramed.current) Alignment.CenterVertically else Alignment.Top) { picture(); controls(Modifier.weight(1f)) }
}

@Composable
fun Option(title: Int, detail: Int, on: Boolean, badge: String? = null, pick: () -> Unit) {
    val fill by animateColorAsState(if (on) Color(0xFF30355A) else CARD, tween(320), label = "fill")
    val dot by animateColorAsState(if (on) Ink else Color.Transparent, tween(320), label = "dot")
    Row(
        Modifier.fillMaxWidth().press(depth = .98f, onClick = pick).semantics { selected = on }.background(fill, RoundedCornerShape(30.dp)).padding(28.dp, 22.dp),
        Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                T(stringResource(title), 27.sp, weight = FontWeight.Medium)
                if (badge != null) T(badge, 18.sp, Modifier.background(Ink, CircleShape).padding(14.dp, 4.dp), Paper, FontWeight.Medium)
            }
            T(stringResource(detail), 20.sp, color = if (on) Soft else Dim, lines = 5, lineHeight = 26.sp)
        }
        Box(Modifier.size(28.dp).border(2.dp, if (on) Ink else Dim, CircleShape).padding(7.dp).background(dot, CircleShape))
    }
}

/** A made-up month, to show the charts before there are hours to count. */
private fun sample(row: List<AppEntry>, month: YearMonth): Map<LocalDate, Map<String, Long>> {
    val r = Random(9)
    return (1..24).associate { d -> month.atDay(d) to row.take(4).filter { r.nextInt(10) < 4 }.associate { it.pkg to (20L + r.nextInt(100)) * 60_000 } }
}

/** Puts the pictures of the Home inside a tablet, to tell their background from the one behind them. */
val LocalFramed = staticCompositionLocalOf { false }

private val BEZEL = 18.dp

/** Size of a tablet lying down whose screen is 960 wide. */
val TABLET = DpSize(960.dp, 600.dp) + DpSize(BEZEL * 2, BEZEL * 2)

private fun Modifier.bezel(upright: Boolean) = background(Color(0xFF050508), RoundedCornerShape(36.dp + BEZEL)).border(2.dp, Color(0xFF3A3D4E), RoundedCornerShape(36.dp + BEZEL)).drawBehind {
    val at = BEZEL.toPx() / 2
    drawCircle(Color(0xFF262833), 3.5.dp.toPx(), if (upright) Offset(at, center.y) else Offset(center.x, at))
}.padding(BEZEL)

/** The real Home, scaled down and out of reach of fingers and screen readers. [upright] is the orientation it shows, whatever the screen does. */
@Composable
fun MiniHome(
    m: Model, now: LocalDateTime, light: Moment, accent: Color?, act: Actions, modifier: Modifier, drawer: Boolean = false, live: Boolean = false, pace: Int = 900,
    scene: Scene = m.scene, upright: Boolean = tall(), front: Int = 0,
) = CompositionLocalProvider(LocalTall provides upright.takeIf { it || tall() }) {
    Picture(m, now, light, accent, act, if (LocalFramed.current) modifier.bezel(upright) else modifier, drawer, live, pace, scene, upright, front)
}

@Composable
private fun Picture(
    m: Model, now: LocalDateTime, light: Moment, accent: Color?, act: Actions, modifier: Modifier, drawer: Boolean, live: Boolean, pace: Int,
    scene: Scene, upright: Boolean, front: Int,
) = BoxWithConstraints(modifier.aspectRatio(if (upright) .625f else 1.6f).clip(RoundedCornerShape(36.dp)).clearAndSetSemantics { }, Alignment.Center) {
    val e = remember { Entrance { 10f } }
    val row = m.row.mapNotNull(m::app)
    val watched = row.filter { brandOf(it.pkg)?.diary != true }
    val month = YearMonth.from(now)
    val enough = m.days.count { (d, apps) -> YearMonth.from(d) == month && watched.any { (apps[it.pkg] ?: 0L) >= HALF_HOUR } } > 4
    val days = if (enough) m.days else remember(watched, month) { sample(watched, month) }
    val months = if (enough) m.months.orEmpty() else mapOf(month to days.values.flatMap { it.entries }.groupBy({ it.key }, { it.value }).mapValues { it.value.sum() })
    val canvas = canvas()
    Box(Modifier.requiredSize(canvas).scale(maxWidth / canvas.width)) {
        Backdrop(scene, m.photo, light, accent, live, e, { 0f }, { 0f }, pace)
        if (drawer) {
            Box(Modifier.fillMaxSize().background(Color(0x7304050B)))
            val edge = if (upright) 60.dp else 72.dp
            Box((if (upright) Modifier.offset(y = 150.dp).size(1200.dp, 1830.dp) else Modifier.offset(36.dp, 92.dp).size(1848.dp, 1160.dp)).clip(RoundedCornerShape(52.dp)).background(SHEET)) {
                T(stringResource(R.string.search_app), 56.sp, Modifier.offset(edge + 64.dp, 48.dp), Dim, FontWeight.Medium, spacing = (-1.6).sp)
                Glyph(Icons.SEARCH, 42.dp, Modifier.offset(edge, 62.dp), Dim)
                Crossfade(m.shelves, Modifier.fillMaxSize(), tween(420), label = "drawer") {
                    Box(Modifier.fillMaxSize()) {
                        if (it == Shelves.CINEMA) CinemaShelves(m, m.apps, true, false, Modifier, { _, _ -> }, { _, _ -> })
                        else ClassicIndex(m, m.apps, false, {}, { _, _ -> }, { _, _ -> })
                    }
                }
            }
        } else {
            val deck = deck(m)
            Header(m, now, e, act, deck)
            HoursPanel(
                deck, m.bottom, watched, months, days, null, if (enough) now.toLocalDate() else month.atDay(24), e, Modifier.offset(deck.hours.left.dp, deck.hours.top.dp).size(deck.hours.width.dp, deck.hours.height.dp), {}, {},
            )
            val cards = remember { RowState() }
            LaunchedEffect(front) { cards.pos.animateTo(front.toFloat(), tween(900, easing = ExpoOut)) }
            AppRow(m, cards, deck, e, false, {}, {})
            if (upright) Rail(deck, e, light, m, act, false, { 0f }, emptyList(), {}, {}, {})
        }
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } })
}

@Composable
private fun Library(m: Model, now: LocalDateTime, accent: Color?, act: Actions, scene: Scene?, show: (Scene?) -> Unit) {
    val known = remember { mutableStateOf(m.photo) }
    LaunchedEffect(m.photo) { if (m.photo != known.value) { known.value = m.photo; show(Scene.PHOTO) } }
    AnimatedContent(
        scene, Modifier.fillMaxWidth(),
        {
            (if (Ease.fades) FADE else if (targetState != null) (fadeIn(tween(420, 90)) + scaleIn(tween(620, 60, ExpoOut), .92f)) togetherWith (fadeOut(tween(200)) + scaleOut(tween(300), 1.04f))
            else (fadeIn(tween(420, 90)) + scaleIn(tween(620, 60, ExpoOut), 1.05f)) togetherWith (fadeOut(tween(200)) + scaleOut(tween(300), .95f))) using SizeTransform(clip = false) { _, _ -> tween(620, 60, ExpoOut) }
        }, label = "library",
    ) { opened ->
        if (opened != null) Daylight(opened, m, now, accent, act) { show(null) }
        else {
            val clock = remember { Animatable(0f) }
            LaunchedEffect(Unit) { clock.animateTo(1.6f, tween(1600, easing = LinearEasing)) }
            val e = remember { Entrance { clock.value } }
            Column(Modifier.fillMaxSize().padding(bottom = 20.dp), Arrangement.spacedBy(20.dp)) {
                Scene.entries.chunked(3).forEachIndexed { y, three ->
                    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(20.dp)) {
                        three.forEachIndexed { x, s ->
                            Tile(s, m, m.fixed ?: Moment.at(now.hour), accent, act.askPhoto, Modifier.weight(1f).fillMaxHeight().enter(e, (y * 3 + x) * .05f, .9f, dy = 60.dp, from = .94f)) {
                                if (s == Scene.PHOTO && m.photo == null) act.askPhoto() else show(s)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(s: Scene, m: Model, light: Moment, accent: Color?, askPhoto: () -> Unit, modifier: Modifier, pick: () -> Unit) {
    val on = m.scene == s
    val still = remember { Entrance { 10f } }
    val shape = RoundedCornerShape(32.dp)
    val edge by animateColorAsState(if (on) Ink else Color.Transparent, tween(320), label = "edge")
    val blank = s == Scene.PHOTO && m.photo == null
    BoxWithConstraints(modifier.press(depth = .97f, onClick = pick).semantics(mergeDescendants = true) { selected = on }.clip(shape).background(CARD), Alignment.Center) {
        if (blank) Glyph(Icons.PLUS, 72.dp, color = Soft)
        else {
            val canvas = canvas()
            Box(Modifier.requiredSize(canvas).scale(maxOf(maxWidth / canvas.width, maxHeight / canvas.height))) { Backdrop(s, m.photo, light, accent, false, still, { 0f }, { 0f }, plain = true) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.5f to Color.Transparent, 1f to Color(0xB3080B1A))))
        }
        if (s == Scene.PHOTO && !blank) Row(
            Modifier.press(onClick = askPhoto).background(Color(0xB3080B1A), CircleShape).padding(start = 22.dp, end = 28.dp, top = 15.dp, bottom = 15.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) { Glyph(Icons.PLUS, 28.dp); T(stringResource(R.string.photo_edit), 23.sp, weight = FontWeight.Medium) }
        T(stringResource(if (blank) R.string.photo_add else s.label), 25.sp, Modifier.align(Alignment.BottomStart).padding(28.dp, 22.dp), weight = FontWeight.Medium)
        if (on) InUse(Modifier.align(Alignment.TopEnd).padding(18.dp).background(Color(0xB3080B1A), CircleShape).padding(20.dp, 10.dp))
        Box(Modifier.fillMaxSize().border(4.dp, edge, shape))
    }
}

@Composable
private fun InUse(modifier: Modifier) = Row(modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Glyph(Icons.CHECK, 26.dp); T(stringResource(R.string.background_used), 22.sp, weight = FontWeight.Medium)
}

@Composable
private fun Daylight(s: Scene, m: Model, now: LocalDateTime, accent: Color?, act: Actions, done: () -> Unit) {
    var chosen by remember { mutableStateOf(m.fixed) }
    var at by remember { mutableFloatStateOf(now.hour.toFloat()) }
    var playing by remember { mutableStateOf(s != Scene.PHOTO && !Ease.still) }
    LaunchedEffect(playing, chosen) {
        if (!playing || chosen != null || currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (true) {
            val t = withFrameNanos { it }
            at = (at + (t - before) / 1e9f * 1.3f) % 24
            before = t
        }
    }
    val hour by remember { derivedStateOf { at.toInt().coerceIn(0, 23) } }
    val light = chosen ?: Moment.at(hour)

    @Composable
    fun ColumnScope.About() {
        T(stringResource(s.label), 48.sp, weight = FontWeight.Medium, spacing = (-1.4).sp)
        if (s == Scene.PHOTO) {
            T(stringResource(R.string.photo_why), 24.sp, color = Soft, lines = 5, lineHeight = 33.sp)
            Pill(stringResource(R.string.photo_change), onClick = act.askPhoto)
            return
        }
        Choice(Modifier.fillMaxWidth(), listOf(stringResource(R.string.light_day), stringResource(R.string.light_fixed)), if (chosen == null) 0 else 1) {
            chosen = if (it == 0) null else chosen ?: Moment.at(hour); playing = it == 0
        }
        AnimatedContent(
            chosen != null, Modifier.fillMaxWidth(),
            {
                val way = if (targetState) 1 else -1
                if (Ease.fades) FADE else (fadeIn(tween(320, 90)) + slideInHorizontally(tween(520, easing = ExpoOut)) { it / 5 * way }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(260)) { -it / 5 * way })
            }, label = "light",
        ) { fixed ->
            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                T(stringResource(if (fixed) R.string.light_fixed_why else R.string.light_day_why), 23.sp, color = Soft, lines = 4, lineHeight = 32.sp)
                if (fixed) Moment.entries.chunked(2).forEach { two ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        two.forEach { x ->
                            val on = chosen == x
                            val edge by animateColorAsState(if (on) Ink else Color.Transparent, tween(320), label = "edge")
                            Column(
                                Modifier.weight(1f).press(depth = .97f) { chosen = x }.semantics(mergeDescendants = true) { selected = on }
                                    .background(CARD, RoundedCornerShape(26.dp)).border(3.dp, edge, RoundedCornerShape(26.dp)).padding(14.dp),
                                Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(54.dp)
                                        .background(Brush.linearGradient(listOf(Color(x.sky), Color(x.ground), Color(x.tone))), RoundedCornerShape(16.dp)),
                                )
                                T(stringResource(x.label), 22.sp, Modifier.padding(start = 6.dp), if (on) Ink else Soft, FontWeight.Medium)
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                        T("$hour:00", 62.sp, weight = FontWeight.Light, spacing = (-2).sp)
                        T(stringResource(light.label), 24.sp, Modifier.padding(bottom = 12.dp), Soft)
                    }
                    HourSlider(at) { at = it; playing = false }
                    if (!playing) Pill(stringResource(R.string.light_play)) { playing = true }
                }
            }
        }
    }

    val tall = tall()
    Beside({ MiniHome(m, if (s == Scene.PHOTO || chosen != null) now else now.withHour(hour).withMinute(0), light, accent, act, Modifier.width(if (tall) 520.dp else 1040.dp), live = true, scene = s) }) {
        Column(if (tall) it.padding(bottom = 20.dp) else it.height(650.dp), Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(20.dp)) { About() }
            if (m.scene == s && (s == Scene.PHOTO || m.fixed == chosen)) InUse(Modifier.padding(vertical = 14.dp))
            else Pill(stringResource(R.string.background_use), solid = true) { m.paint(s); if (s != Scene.PHOTO) m.light(chosen); done() }
        }
    }
}

private val DAY = Brush.horizontalGradient(
    0f to Color(0xFF1A2154), .19f to Color(0xFF1A2154), .25f to Color(0xFF7FB2F2), .48f to Color(0xFFFFD9A8), .56f to Color(0xFFFF9A4C), .72f to Color(0xFFD0306A),
    .79f to Color(0xFF1F55E0), .92f to Color(0xFF16307E), 1f to Color(0xFF1A2154),
)

@Composable
private fun HourSlider(at: Float, move: (Float) -> Unit) {
    val name = stringResource(R.string.light_hour)
    Canvas(
        Modifier.fillMaxWidth().height(56.dp).semantics {
            contentDescription = name
            progressBarRangeInfo = ProgressBarRangeInfo(at, 0f..24f, 23)
            setProgress { move(it.coerceIn(0f, 23.99f)); true }
        }.pointerInput(Unit) {
            awaitEachGesture {
                val first = awaitFirstDown()
                fun go(x: Float) = move((x / size.width * 24).coerceIn(0f, 23.99f))
                first.consume(); go(first.position.x)
                while (true) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                    if (!c.pressed) break
                    go(c.position.x); c.consume()
                }
            }
        },
    ) {
        val h = 14.dp.toPx()
        drawRoundRect(DAY, Offset(0f, (size.height - h) / 2), size.copy(height = h), CornerRadius(h / 2))
        val r = 20.dp.toPx()
        val x = r + at / 24 * (size.width - 2 * r)
        drawCircle(SHEET, r + 5.dp.toPx(), Offset(x, center.y))
        drawCircle(Ink, r, Offset(x, center.y))
    }
}
