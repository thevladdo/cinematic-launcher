package cinematic.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.Lang
import cinematic.launcher.data.Source
import cinematic.launcher.data.Topic
import cinematic.launcher.locale
import java.text.Collator
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class Setting(val title: String, val detail: String, val on: Boolean?, val open: () -> Unit)

@Composable
fun SettingsPanel(p: () -> Float, m: Model, items: List<Setting>, moment: Moment, accent: Color?, close: () -> Unit) {
    val visible by remember { derivedStateOf { p() > 0f } }
    if (!visible) return
    val locale = LocalResources.current.locale
    var menu by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(Modifier.size(1920.dp, 1200.dp).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); close() } })
    Column(
        Modifier.offset(140.dp).size(1700.dp, 1200.dp).wrapContentHeight().graphicsLayer {
            alpha = (p() * 1.6f).coerceIn(0f, 1f); transformOrigin = TransformOrigin(0f, .66f); scaleX = .82f + .18f * p(); scaleY = scaleX
        }.clip(RoundedCornerShape(44.dp)).background(Color(0xFF1B1E33)).border(1.5.dp, Color(0x21FFFFFF), RoundedCornerShape(44.dp))
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.padding(vertical = 26.dp),
    ) {
        T(stringResource(R.string.settings), 34.sp, Modifier.padding(40.dp, 14.dp), weight = FontWeight.Medium)
        Row {
            Column(Modifier.weight(1f)) {
                items.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().press(depth = .98f, onClick = s.open).padding(40.dp, 18.dp),
                        Arrangement.spacedBy(24.dp), Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                            T(s.title, 26.sp, weight = FontWeight.Medium)
                            T(s.detail, 21.sp, color = Dim, lines = 3, lineHeight = 28.sp)
                        }
                        if (s.on != null) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).background(if (s.on) Color(0xFF5BE3A0) else Color(0xFFFFB35C), CircleShape))
                            T(stringResource(if (s.on) R.string.state_on else R.string.state_off), 21.sp, color = Soft)
                        } else Glyph(Icons.NEXT, 26.dp, color = Dim)
                    }
                }
                Row(Modifier.padding(40.dp, 18.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                        T(stringResource(R.string.order), 26.sp, weight = FontWeight.Medium)
                        T(
                            when {
                                !m.auto -> stringResource(R.string.order_manual_why)
                                m.months == null -> stringResource(R.string.order_needs_hours)
                                else -> stringResource(R.string.order_auto_why)
                            },
                            21.sp, color = Dim, lines = 3, lineHeight = 28.sp,
                        )
                    }
                    Choice(330.dp, listOf(stringResource(R.string.order_manual), stringResource(R.string.order_auto)), if (m.auto) 1 else 0) { m.order(byHours = it == 1) }
                }
                Column(Modifier.padding(40.dp, 18.dp), Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T(stringResource(R.string.app_language), 26.sp, weight = FontWeight.Medium)
                        T(stringResource(R.string.app_language_why), 21.sp, color = Dim, lines = 2, lineHeight = 28.sp)
                    }
                    val all = listOf(null) + Lang.APP
                    val auto = stringResource(R.string.language_auto)
                    Choice(770.dp, all.map { it?.label() ?: auto }, all.indexOf(m.language)) { m.speak(all[it]) }
                }
                T(stringResource(R.string.credits), 18.sp, Modifier.padding(40.dp, 14.dp), Dim)
            }
            Column(Modifier.weight(1f)) {
                Column(Modifier.padding(40.dp, 18.dp), Arrangement.spacedBy(6.dp)) {
                    T(stringResource(R.string.background), 26.sp, weight = FontWeight.Medium)
                    T(stringResource(R.string.background_why), 21.sp, color = Dim, lines = 2, lineHeight = 28.sp)
                    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(14.dp)) {
                        Scene.entries.forEach { s -> Preview(s, m.scene == s, moment, accent) { m.paint(s) } }
                    }
                }
                Column(Modifier.padding(40.dp, 18.dp), Arrangement.spacedBy(28.dp)) {
                    T(stringResource(R.string.news), 26.sp, weight = FontWeight.Medium)
                    Column {
                        Group(stringResource(R.string.news_language)) {
                            Choice(500.dp, listOf(m.own.label(), stringResource(R.string.news_other), stringResource(R.string.news_both)), m.source.ordinal) { m.newsFrom(Source.entries[it]) }
                        }
                        AnimatedVisibility(m.source != Source.OWN, label = "custom language") {
                            Box(Modifier.padding(top = 16.dp)) {
                                Group(stringResource(R.string.news_custom)) {
                                    val turn by animateFloatAsState(if (menu) -90f else 90f, spring(.7f, 420f), label = "arrow")
                                    Row(
                                        Modifier.onGloballyPositioned { field = it }.press { menu = true }.background(Color(0x1AFFFFFF), RoundedCornerShape(34.dp)).padding(30.dp, 19.dp),
                                        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                                    ) {
                                        T(m.custom.label(locale), 21.sp, weight = FontWeight.Medium)
                                        Glyph(Icons.NEXT, 22.dp, Modifier.graphicsLayer { rotationZ = turn }, Soft)
                                    }
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Group(stringResource(R.string.topics), stringResource(R.string.topics_why))
                        Topic.entries.chunked(4).forEach { four ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                four.forEach { t -> Chip(stringResource(t.label), t in m.topics, Modifier.weight(1f)) { m.toggleTopic(t) } }
                            }
                        }
                    }
                    Group(stringResource(R.string.taste), stringResource(R.string.taste_why)) {
                        if (m.taste.opened > 0) {
                            var sure by remember { mutableStateOf(false) }
                            Chip(stringResource(if (sure) R.string.taste_sure else R.string.taste_reset), false, Modifier.width(150.dp)) { if (sure) m.forgetTaste() else sure = true }
                        }
                    }
                }
            }
        }
    }
    LanguageMenu(menu, field, m, locale) { menu = false }
}

/** Every news language, below [field]. */
@Composable
private fun LanguageMenu(open: Boolean, field: LayoutCoordinates?, m: Model, locale: Locale, close: () -> Unit) {
    val p = animateFloatAsState(if (open) 1f else 0f, if (open) spring(.8f, 420f) else spring(1f, 900f), label = "menu")
    val visible by remember { derivedStateOf { p.value > 0f } }
    if (!open && !visible) return
    BackHandler(open, close)
    val all = remember(locale, m.own) { (Lang.entries - m.own).sortedWith(compareBy(Collator.getInstance(locale)) { it.label(locale) }) }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.size(1920.dp, 1200.dp).onGloballyPositioned { canvas ->
            if (field?.isAttached == true) corner = canvas.localPositionOf(field, Offset(field.size.width.toFloat(), field.size.height.toFloat()))
        }.pointerInput(open) { if (open) awaitEachGesture { awaitFirstDown().consume(); close() } },
    ) {
        LazyColumn(
            Modifier.offset { IntOffset((corner.x - 560.dp.toPx()).roundToInt(), (corner.y + 12.dp.toPx()).roundToInt()) }.size(560.dp, 440.dp).graphicsLayer {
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
                    T(l.label(locale), 22.sp, Modifier.weight(1f), weight = FontWeight.Medium)
                    T(l.label(), 20.sp, color = Dim)
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, detail: String? = null, control: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            T(title, 22.sp, color = Soft, weight = FontWeight.Medium)
            if (detail != null) T(detail, 20.sp, color = Dim, lines = 2, lineHeight = 27.sp)
        }
        control()
    }

/** One choice among a few, in a shared container. Topics are separate chips because they add up. */
@Composable
private fun Choice(width: Dp, options: List<String>, chosen: Int, pick: (Int) -> Unit) {
    val left = remember { Animatable(chosen.toFloat()) }
    val right = remember { Animatable(chosen.toFloat()) }
    // The side that leads is quicker than the one that follows, so the pill stretches on the way.
    LaunchedEffect(chosen) {
        val forward = chosen > left.value
        launch { left.animateTo(chosen.toFloat(), spring(.86f, if (forward) 260f else 700f)) }
        launch { right.animateTo(chosen.toFloat(), spring(.86f, if (forward) 700f else 260f)) }
    }
    Row(
        Modifier.width(width).background(Color(0x1AFFFFFF), RoundedCornerShape(34.dp)).padding(5.dp).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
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
                T(text, 21.sp, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun RowScope.Preview(scene: Scene, on: Boolean, moment: Moment, accent: Color?, onClick: () -> Unit) = Column(
    Modifier.weight(1f).press(onClick = onClick).semantics(mergeDescendants = true) { selected = on },
    Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
) {
    val still = remember { Entrance { 10f } }
    val edge by animateColorAsState(if (on) Ink else Color(0x21FFFFFF), tween(320), label = "edge")
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(20.dp)), Alignment.Center) {
        // The real background, scaled down.
        Box(Modifier.requiredSize(1920.dp, 1200.dp).scale(maxWidth / 1920.dp)) { Backdrop(scene, moment, accent, still, { 0f }, { 0f }) }
        Box(Modifier.fillMaxSize().border(3.dp, edge, RoundedCornerShape(20.dp)))
    }
    T(stringResource(scene.label), 20.sp, color = if (on) Ink else Soft, weight = FontWeight.Medium)
}

@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.press(onClick = onClick).semantics { selected = on }.clip(RoundedCornerShape(30.dp))
        .background(if (on) Color(0xFFF1F2FB) else Color(0x24FFFFFF)).padding(vertical = 15.dp),
    Alignment.Center,
) { T(text, 21.sp, color = if (on) Color(0xFF11131F) else Ink, weight = FontWeight.Medium) }

@Composable
fun settingsList(m: Model, act: Actions, close: () -> Unit) = listOf(
    Setting(stringResource(R.string.setting_hours), stringResource(R.string.setting_hours_why), m.months != null, act.askUsage),
    Setting(stringResource(R.string.setting_location), stringResource(R.string.setting_location_why), m.located, act.askLocation),
    if (m.xiaomi) Setting(
        stringResource(R.string.setting_gestures), stringResource(R.string.setting_gestures_why, stringResource(R.string.redirect_label)),
        m.redirecting, act.askRedirect,
    ) else Setting(stringResource(R.string.setting_home), stringResource(R.string.setting_home_why), m.default, act.askHome),
    Setting(stringResource(R.string.setting_leave), stringResource(R.string.setting_leave_why), null) { close(); act.leave() },
)
