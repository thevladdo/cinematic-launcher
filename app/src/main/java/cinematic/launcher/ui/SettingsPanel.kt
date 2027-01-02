package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.Updating
import cinematic.launcher.data.Lang
import cinematic.launcher.data.Source
import cinematic.launcher.data.Topic
import cinematic.launcher.locale
import java.text.Collator
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class Setting(val title: String, val detail: String, val on: Boolean, val open: () -> Unit)

@Composable
fun SettingsPanel(
    p: () -> Float, m: Model, permissions: List<Setting>, leave: () -> Unit, now: LocalDateTime, accent: Color?, act: Actions, close: () -> Unit,
) {
    val visible by remember { derivedStateOf { p() > 0f } }
    if (!visible) return
    var page by remember { mutableStateOf<Look?>(null) }
    var scene by remember { mutableStateOf<Scene?>(null) }
    fun back() { if (scene != null) scene = null else page = null }
    BackHandler(page != null) { back() }
    val tall = tall()
    Box((if (tall) Modifier.size(1200.dp, 1740.dp) else Modifier.offset(150.dp).size(1770.dp, 1200.dp)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); close() } })
    val name = stringResource(R.string.settings)
    Column(Modifier.sheet(p, tall, if (tall) TransformOrigin(.66f, 1f) else TransformOrigin(0f, .66f)).semantics { paneTitle = name }) {
        Row(Modifier.fillMaxWidth().padding(start = 64.dp, top = 24.dp, end = 32.dp, bottom = 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            AnimatedContent(page, transitionSpec = { fadeIn(tween(320, 90)) togetherWith fadeOut(tween(160)) }, label = "title") { look ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val name = stringResource(R.string.back)
                    if (look != null) Box(
                        Modifier.offset(x = (-14).dp).press { back() }.semantics { contentDescription = name }.size(64.dp).background(Color(0x1AFFFFFF), CircleShape), Alignment.Center,
                    ) { Glyph(Icons.NEXT, 28.dp, Modifier.graphicsLayer { rotationZ = 180f }) }
                    T(stringResource(look?.label ?: R.string.settings), 44.sp, weight = FontWeight.Medium)
                }
            }
            Pill(stringResource(R.string.close), onClick = close)
        }
        AnimatedContent(
            page, Modifier.weight(1f),
            {
                val way = if (targetState != null) 1 else -1
                if (Ease.fades) FADE else (fadeIn(tween(420, 90)) + slideInHorizontally(tween(620, 40, ExpoOut)) { it / 12 * way }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 16 * way })
            }, label = "page",
        ) { look ->
            if (look == null) General(m, permissions, leave, now, accent, act) { page = it }
            else Box(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 16.dp)) { Chooser(look, m, now, accent, act, scene) { scene = it } }
        }
    }
}

@Composable
private fun General(m: Model, permissions: List<Setting>, leave: () -> Unit, now: LocalDateTime, accent: Color?, act: Actions, open: (Look) -> Unit) {
    val locale = LocalResources.current.locale
    var menu by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(Modifier.fillMaxSize()) {
        Halves(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 32.dp, end = 32.dp, bottom = 32.dp)) {
            Column(it, Arrangement.spacedBy(20.dp)) {
                Section(stringResource(R.string.look)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        val still = remember { Entrance { 10f } }
                        val canvas = canvas()
                        val small = 110.dp / minOf(canvas.width, canvas.height)
                        Box(Modifier.size(canvas * small).clip(RoundedCornerShape(20.dp)), Alignment.Center) {
                            Box(Modifier.requiredSize(canvas).scale(small)) {
                                Backdrop(m.scene, m.photo, m.fixed ?: Moment.at(now.hour), accent, false, still, { 0f }, { 0f }, plain = true)
                            }
                        }
                        Titled(stringResource(R.string.background), stringResource(m.scene.label), Modifier.weight(1f))
                        Pill(stringResource(R.string.background_change)) { open(Look.BACKGROUND) }
                    }
                    Line()
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Titled(stringResource(R.string.orientation), stringResource(R.string.orientation_why), Modifier.weight(1f))
                        Choice(Modifier.width(330.dp), listOf(stringResource(R.string.orientation_wide), stringResource(R.string.orientation_tall)), if (m.tall) 1 else 0) { m.stand(it == 1) }
                    }
                    listOfNotNull(Look.TOP to m.front, (Look.BOTTOM to m.bottom.label).takeIf { !m.reeling }, Look.DRAWER to m.shelves.label).forEach { (look, chosen) ->
                        Line()
                        Row(Modifier.fillMaxWidth().press(depth = .98f) { open(look) }, Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
                            T(stringResource(look.label), 24.sp, Modifier.weight(1f), weight = FontWeight.Medium)
                            T(stringResource(chosen), 21.sp, color = Soft)
                            Glyph(Icons.NEXT, 26.dp, color = Dim)
                        }
                    }
                }
                Section(stringResource(R.string.look_access)) {
                    Row(Modifier.fillMaxWidth().press(depth = .98f) { open(Look.ACCESS) }, Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
                        T(stringResource(R.string.look_access_why), 21.sp, Modifier.weight(1f), Dim, lines = 3, lineHeight = 28.sp)
                        Glyph(Icons.NEXT, 26.dp, color = Dim)
                    }
                }
                Section(stringResource(R.string.permissions)) {
                    Permissions(permissions)
                }
                Section(stringResource(R.string.app_language), stringResource(R.string.app_language_why)) {
                    val all = listOf(null) + Lang.APP
                    val auto = stringResource(R.string.language_auto)
                    Choice(Modifier.fillMaxWidth(), all.map { it?.label() ?: auto }, all.indexOf(m.language)) { m.speak(all[it]) }
                }
                Section(stringResource(R.string.updates)) { Updates(m, act) }
            }
            Column(it, Arrangement.spacedBy(20.dp)) {
                Section(stringResource(R.string.home)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        val why = if (!m.auto) R.string.order_manual_why else if (m.months == null) R.string.order_needs_hours else R.string.order_auto_why
                        Titled(stringResource(R.string.order), stringResource(why), Modifier.weight(1f))
                        Choice(Modifier.width(330.dp), listOf(stringResource(R.string.order_manual), stringResource(R.string.order_auto)), if (m.auto) 1 else 0) { m.order(byHours = it == 1) }
                    }
                    Line()
                    Row(Modifier.press(depth = .98f, onClick = leave), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                        Titled(stringResource(R.string.setting_leave), stringResource(R.string.setting_leave_why), Modifier.weight(1f))
                        Glyph(Icons.NEXT, 26.dp, color = Dim)
                    }
                }
                Section(stringResource(R.string.news)) {
                    val shown = m.panels
                    if (!shown) Row(
                        Modifier.fillMaxWidth().background(Color(0x1FFFB35C), RoundedCornerShape(24.dp)).padding(start = 24.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                        Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
                    ) {
                        T(stringResource(R.string.news_off, stringResource(R.string.top_panels), stringResource(m.front)), 21.sp, Modifier.weight(1f), lines = 3, lineHeight = 28.sp)
                        Pill(stringResource(R.string.news_off_change)) { open(Look.TOP) }
                    }
                    Box {
                        Column(if (shown) Modifier else Modifier.alpha(.35f).clearAndSetSemantics { }, Arrangement.spacedBy(18.dp)) {
                            Group(stringResource(R.string.news_language)) {
                                Choice(Modifier.width((480 * LocalDensity.current.fontScale.coerceAtMost(1.25f)).dp), listOf(m.own.label(), stringResource(R.string.news_other), stringResource(R.string.news_both)), m.source.ordinal) { m.newsFrom(Source.entries[it]) }
                            }
                            AnimatedVisibility(m.source != Source.OWN, label = "custom language") {
                                Group(stringResource(R.string.news_custom)) {
                                    val turn by animateFloatAsState(if (menu) -90f else 90f, spring(.7f, 420f), label = "arrow")
                                    Row(
                                        Modifier.onGloballyPositioned { field = it }.press { menu = true }.background(Color(0x1AFFFFFF), RoundedCornerShape(34.dp)).padding(30.dp, 19.dp),
                                        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                                    ) {
                                        T(m.custom.label(locale), 21.sp, Modifier.weight(1f, false), weight = FontWeight.Medium, fit = true)
                                        Glyph(Icons.NEXT, 22.dp, Modifier.graphicsLayer { rotationZ = turn }, Soft)
                                    }
                                }
                            }
                            Line()
                            Group(stringResource(R.string.topics), stringResource(R.string.topics_why))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Topic.entries.chunked(3).forEach { four ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        four.forEach { t -> Chip(stringResource(t.label), t in m.topics, Modifier.weight(1f)) { m.toggleTopic(t) } }
                                    }
                                }
                            }
                            Line()
                            Group(stringResource(R.string.taste), stringResource(R.string.taste_why)) {
                                if (m.taste.opened > 0) {
                                    var sure by remember { mutableStateOf(false) }
                                    Chip(stringResource(if (sure) R.string.taste_sure else R.string.taste_reset), false, Modifier.width(150.dp)) { if (sure) m.forgetTaste() else sure = true }
                                }
                            }
                        }
                        if (!shown) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
                    }
                }
                T(stringResource(R.string.credits), 18.sp, Modifier.press { act.link("https://www.tvmaze.com") }.padding(horizontal = 32.dp), Dim, lines = 2, lineHeight = 25.sp)
            }
        }
        LanguageMenu(menu, field, m, locale) { menu = false }
    }
}

private val Model.front get() = if (reeling) R.string.bottom_reel else top.label

/** Two halves side by side, or one below the other upright. */
@Composable
private fun Halves(modifier: Modifier, content: @Composable (Modifier) -> Unit) =
    if (tall()) Column(modifier, Arrangement.spacedBy(20.dp)) { content(Modifier.fillMaxWidth()) }
    else Row(modifier, Arrangement.spacedBy(20.dp)) { content(Modifier.weight(1f)) }

@Composable
fun Section(title: String, detail: String? = null, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(32.dp)).padding(32.dp, 26.dp), Arrangement.spacedBy(18.dp),
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(title, 29.sp, Modifier.semantics { heading() }, weight = FontWeight.Medium)
        if (detail != null) T(detail, 21.sp, color = Dim, lines = 2, lineHeight = 28.sp)
    }
    content()
}

@Composable
private fun Line() = Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color(0x17FFFFFF)))

@Composable
fun Titled(title: String, detail: String, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(4.dp)) {
    T(title, 24.sp, weight = FontWeight.Medium)
    T(detail, 20.sp, color = Dim, lines = 6, lineHeight = 26.sp)
}

@Composable
private fun Updates(m: Model, act: Actions) {
    val found = m.update
    val name = found?.version.orEmpty()
    val state = when (m.updating) {
        Updating.IDLE -> stringResource(R.string.update_idle)
        Updating.CHECKING -> stringResource(R.string.update_checking)
        Updating.LATEST -> stringResource(R.string.update_latest)
        Updating.FOUND -> stringResource(if (m.installer) R.string.update_found else R.string.update_allow, name)
        Updating.DOWNLOADING -> stringResource(R.string.update_downloading, name)
        Updating.LOST -> stringResource(R.string.update_lost)
        Updating.REFUSED -> stringResource(R.string.update_refused, name)
    }
    val button = if (m.updating.busy) Modifier.alpha(.35f).semantics { disabled() } else Modifier
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Titled(stringResource(R.string.update_installed, m.version), state, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
        if (found == null) Pill(stringResource(R.string.update_check), button) { m.checkUpdate() }
    }
    val view = remember { BringIntoViewRequester() }
    if (found != null) Row(Modifier.bringIntoViewRequester(view), Arrangement.spacedBy(12.dp)) {
        // The buttons appear below the last line, which can be the edge of the panel.
        val height = with(LocalDensity.current) { 130.dp.toPx() }
        LaunchedEffect(Unit) { withFrameNanos { }; view.bringIntoView(Rect(0f, 0f, 1f, height)) }
        Pill(stringResource(R.string.update_install), button, solid = true) { m.installUpdate() }
        Pill(stringResource(R.string.update_news)) { act.link(found.page) }
    }
}

@Composable
private fun LanguageMenu(open: Boolean, field: LayoutCoordinates?, m: Model, locale: Locale, close: () -> Unit) {
    val p = animateFloatAsState(if (open) 1f else 0f, if (open) spring(.8f, 420f) else spring(1f, 900f), label = "menu")
    val visible by remember { derivedStateOf { p.value > 0f } }
    if (!open && !visible) return
    BackHandler(open, close)
    val all = remember(locale, m.own) { (Lang.entries - m.own).sortedWith(compareBy(Collator.getInstance(locale)) { it.label(locale) }) }
    var corner by remember { mutableStateOf(Offset.Zero) }
    var room by remember { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned { canvas ->
            room = canvas.size.height
            if (field?.isAttached == true) corner = canvas.localPositionOf(field, Offset(field.size.width.toFloat(), field.size.height.toFloat()))
        }.pointerInput(open) { if (open) awaitEachGesture { awaitFirstDown().consume(); close() } },
    ) {
        LazyColumn(
            Modifier.offset { IntOffset((corner.x - 560.dp.toPx()).roundToInt(), (corner.y + 12.dp.toPx()).coerceAtMost(room - 452.dp.toPx()).roundToInt()) }.size(560.dp, 440.dp).graphicsLayer {
                alpha = p.value.coerceIn(0f, 1f); transformOrigin = TransformOrigin(.9f, 0f); scaleX = .94f + .06f * p.value; scaleY = .8f + .2f * p.value
            }.clip(RoundedCornerShape(34.dp)).background(Color(0xFF2A2E4A)).border(1.5.dp, Color(0x2BFFFFFF), RoundedCornerShape(34.dp))
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } },
            rememberLazyListState((all.indexOf(m.custom) - 2).coerceAtLeast(0)), PaddingValues(10.dp),
        ) {
            items(all) { l ->
                val on = l == m.custom
                Row(
                    Modifier.fillMaxWidth().press(depth = .98f) { m.customize(l); close() }.semantics { selected = on }
                        .background(if (on) Color(0x24FFFFFF) else Color.Transparent, RoundedCornerShape(24.dp)).padding(24.dp, 16.dp),
                    Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
                ) {
                    T(l.label(locale), 22.sp, Modifier.weight(1f), weight = FontWeight.Medium, lines = 2, lineHeight = 28.sp)
                    T(l.label(), 20.sp, color = Dim)
                }
            }
        }
    }
}

@Composable
fun Group(title: String, detail: String? = null, control: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            T(title, 22.sp, color = Soft, weight = FontWeight.Medium)
            if (detail != null) T(detail, 20.sp, color = Dim, lines = 2, lineHeight = 27.sp)
        }
        control()
    }

@Composable
fun Choice(modifier: Modifier, options: List<String>, chosen: Int, pick: (Int) -> Unit) {
    val left = remember { Animatable(chosen.toFloat()) }
    val right = remember { Animatable(chosen.toFloat()) }
    LaunchedEffect(chosen) {
        val forward = chosen > left.value
        launch { left.animateTo(chosen.toFloat(), spring(.86f, if (forward) 260f else 700f)) }
        launch { right.animateTo(chosen.toFloat(), spring(.86f, if (forward) 700f else 260f)) }
    }
    Row(
        modifier.background(Color(0x1AFFFFFF), RoundedCornerShape(34.dp)).padding(5.dp).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
            drawContent()
            val one = size.width / options.size
            val x = left.value * one
            // Difference turns light text dark exactly where the pill covers it, and leaves the pill as it is elsewhere.
            drawRoundRect(
                Color(0xFFF1F2FB), Offset(x, 0f), Size((right.value + 1) * one - x, size.height), CornerRadius(30.dp.toPx()), blendMode = BlendMode.Difference,
            )
        },
    ) {
        options.forEachIndexed { i, text ->
            Box(Modifier.weight(1f).press { pick(i) }.semantics { selected = i == chosen }.padding(vertical = 15.dp), Alignment.Center) {
                T(text, 21.sp, Modifier.padding(horizontal = 6.dp), weight = FontWeight.Medium, fit = true)
            }
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.press(onClick = onClick).semantics { selected = on }.clip(RoundedCornerShape(30.dp))
        .background(if (on) Color(0xFFF1F2FB) else Color(0x24FFFFFF)).padding(vertical = 15.dp),
    Alignment.Center,
) { T(text, 21.sp, color = if (on) Color(0xFF11131F) else Ink, weight = FontWeight.Medium) }

@Composable
fun Permissions(all: List<Setting>) = all.forEachIndexed { i, s ->
    if (i > 0) Line()
    Row(Modifier.fillMaxWidth().press(depth = .98f, onClick = s.open), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        Titled(s.title, s.detail, Modifier.weight(1f))
        Box(Modifier.size(12.dp).background(if (s.on) Color(0xFF5BE3A0) else Color(0xFFFFB35C), CircleShape))
        T(stringResource(if (s.on) R.string.state_on else R.string.state_off), 21.sp, color = Soft)
    }
}

@Composable
fun permissions(m: Model, act: Actions) = listOfNotNull(
    Setting(stringResource(R.string.setting_home), stringResource(if (m.xiaomi) R.string.setting_home_why_xiaomi else R.string.setting_home_why), m.default, act.askHome),
    if (m.gestures) Setting(
        stringResource(R.string.setting_gestures), stringResource(R.string.setting_gestures_why, stringResource(R.string.redirect_label)),
        m.redirecting, act.askRedirect,
    ) else null,
    Setting(stringResource(R.string.setting_hours), stringResource(R.string.setting_hours_why), m.months != null, act.askUsage),
    Setting(stringResource(R.string.setting_location), stringResource(R.string.setting_location_why), m.located, act.askLocation),
)
