package cinematic.launcher.ui

import android.content.res.Resources
import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.util.ULocale
import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.Release
import cinematic.launcher.data.Weather
import cinematic.launcher.data.aboutFilms
import cinematic.launcher.data.ago
import cinematic.launcher.data.describe
import cinematic.launcher.locale
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun Header(m: Model, now: LocalDateTime, e: Entrance, act: Actions, deck: Deck, margin: DpSize = DpSize.Zero) =
    Crossfade(m.top.takeIf { !deck.down }, Modifier.fillMaxSize(), tween(420), label = "top") {
        Box(Modifier.fillMaxSize()) {
            when (it) {
                null -> Clock(m, now, e, act)
                Top.LINE -> Sentence(m, now, e, act)
                Top.POSTER -> Poster(m, now, e, act, margin)
                Top.PANELS -> Panels(m, now, e, act)
            }
        }
    }

@Composable
private fun hour(now: LocalDateTime): String = now.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm"))

@Composable
private fun day(now: LocalDateTime): String {
    val locale = LocalResources.current.locale
    return now.format(remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale) })
}

@Composable
private fun greeting(now: LocalDateTime) = stringResource(Moment.at(now.hour).greeting)

fun Resources.dayName(date: LocalDate, today: LocalDate): String {
    val near = RelativeDateTimeFormatter.getInstance(ULocale.forLocale(locale), null, RelativeDateTimeFormatter.Style.LONG, DisplayContext.CAPITALIZATION_NONE)
    return when (date.toEpochDay() - today.toEpochDay()) {
        -1L -> near.format(Direction.LAST, AbsoluteUnit.DAY)
        0L -> near.format(Direction.THIS, AbsoluteUnit.DAY)
        1L -> near.format(Direction.NEXT, AbsoluteUnit.DAY)
        else -> getString(R.string.weekday, date.dayOfWeek.getDisplayName(TextStyle.FULL, locale))
    }
}

private fun String.capital(locale: Locale) = replaceFirstChar { it.titlecase(locale) }

/** The weather as the end of a sentence, null when there is no good way to say it. */
private fun outside(code: Int) = when (code) {
    0 -> R.string.out_clear; 1, 2 -> R.string.out_partly; 3 -> R.string.out_overcast; 45, 48 -> R.string.out_fog; in 51..57 -> R.string.out_drizzle
    in 61..67, in 80..82 -> R.string.out_rain; in 71..77, 85, 86 -> R.string.out_snow; in 95..99 -> R.string.out_storm; else -> null
}

private fun Model.play(r: Release, act: Actions) {
    val app = apps.firstOrNull { brandOf(it.pkg)?.channel == r.channel }
    if (app != null) act.launch(app, null) else act.link(r.link)
}

private class Word(val text: String, val picture: File? = null, val tap: (() -> Unit)? = null)

/** Puts [words] in the place of %1$s, %2$s and so on. */
private fun AnnotatedString.Builder.say(template: String, vararg words: Word) {
    var from = 0
    for (hit in Regex("%(\\d)\\\$s").findAll(template)) {
        append(template.substring(from, hit.range.first)); from = hit.range.last + 1
        val w = words[hit.groupValues[1].toInt() - 1]
        val strong = SpanStyle(Ink, fontWeight = FontWeight.Medium)
        if (w.picture != null) { appendInlineContent(w.picture.path, "\uFFFD"); append(" ") }
        when {
            w.tap != null -> withLink(LinkAnnotation.Clickable(w.text) { w.tap.invoke() }) { withStyle(strong) { append(w.text) } }
            else -> append(w.text)
        }
    }
    append(template.substring(from))
}

private const val LONGEST = 210

@Composable
private fun BoxScope.Sentence(m: Model, now: LocalDateTime, e: Entrance, act: Actions) {
    val res = LocalResources.current
    val locale = res.locale
    val (out, next) = m.releases
    fun still(r: Release) = r.picture?.let(m.stills::file)?.takeIf(File::exists)
    val text = buildAnnotatedString {
        val w = m.weather
        val sky = w?.let { outside(it.code) }
        if (w != null) say(
            if (sky != null) res.getText(R.string.line_weather).toString() else res.getText(R.string.line_degrees).toString(),
            Word("${w.temp}°", tap = act.weather), Word(sky?.let(res::getString).orEmpty()),
        ) else if (!m.located) say(res.getText(R.string.line_where).toString(), Word(res.getString(R.string.line_where_tap), tap = act.askLocation))
        if (out != null) {
            if (length > 0) append(" ")
            val how = if (out.episode > 1) R.string.line_out_episode else if (out.season > 1) R.string.line_out_season else R.string.line_out
            say(res.getText(how).toString(), Word(out.channel), Word(out.show, still(out)) { m.play(out, act) })
        }
        if (next != null) {
            if (length > 0) append(" ")
            val how = if (next.episode > 1) R.string.line_next_episode else if (next.season > 1) R.string.line_next_season else R.string.line_next
            say(res.getText(how).toString(), Word(res.dayName(next.date, now.toLocalDate()).capital(locale)), Word(next.show, still(next)) { m.play(next, act) })
        }
        val room = LONGEST - length - 24
        aboutFilms(m.news).firstOrNull { it.title.length <= room }?.let { n ->
            if (length > 0) append(" ")
            say(res.getText(R.string.line_news).toString(), Word(n.title) { m.read(n); act.link(n.link) })
        }
        if (length == 0) append(res.getString(R.string.line_empty))
    }
    val chips = listOfNotNull(out, next).mapNotNull(::still).associate { f ->
        f.path to InlineTextContent(Placeholder((96 / 37f).em, (46 / 37f).em, PlaceholderVerticalAlign.TextCenter)) {
            rememberImage(f, DpSize(96.dp, 46.dp))?.let { Image(it, null, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -.3f)) }
        }
    }
    val tall = tall()
    if (tall) {
        T(day(now), 25.sp, Modifier.align(Alignment.TopEnd).offset((-64).dp, 62.dp).enter(e, .9f, .9f, dy = 20.dp), Soft)
        T(greeting(now) + ".", 148.sp, Modifier.offset(57.dp, 96.dp).width(1110.dp).enter(e, .45f, 1.1f, dy = 40.dp), weight = FontWeight.Medium, lineHeight = 168.sp, spacing = (-6).sp)
    } else T(greeting(now) + ".", 128.sp, Modifier.offset(194.dp, 78.dp).enter(e, .45f, 1.1f, dy = 40.dp), weight = FontWeight.Medium, lineHeight = 146.sp, spacing = (-5).sp)
    val large = LocalDensity.current.fontScale > 1.2f
    val size = if (!tall) 37f else if (large) 38f else 44f
    BasicText(
        text, (if (tall) Modifier.offset(66.dp, 288.dp).width(1070.dp) else Modifier.offset(204.dp, 244.dp).width(1180.dp)).enter(e, .75f, 1.1f, dy = 34.dp),
        style(size.sp, Soft, FontWeight.Light).copy(lineHeight = (size * 57 / 37).sp, letterSpacing = (-.4).sp, lineBreak = LineBreak.Heading, shadow = Shadow(Color(0xA6000000), blurRadius = 34f)),
        maxLines = if (!tall) 4 else if (large) 6 else 5, overflow = TextOverflow.Ellipsis, inlineContent = chips,
    )
    if (!tall) Column(Modifier.offset(1436.dp, 96.dp).width(440.dp).enter(e, .9f, .9f, dy = 20.dp), horizontalAlignment = Alignment.End) {
        val big = style(56.sp).copy(letterSpacing = (-1).sp)
        Rolling(hour(now), { big })
        T(day(now), 24.sp, color = Soft)
    }
}

@Composable
private fun outside(w: Weather) = "${w.temp}°, ${stringResource(describe(w.code)).lowercase()}"

@Composable
private fun BoxScope.Clock(m: Model, now: LocalDateTime, e: Entrance, act: Actions) {
    val big = style(150.sp, weight = FontWeight.Light).copy(lineHeight = 158.sp, letterSpacing = (-5).sp)
    Rolling(hour(now), { big }, Modifier.offset(55.dp, 72.dp), e, .45f)
    Column(Modifier.align(Alignment.TopEnd).offset((-64).dp, 92.dp).width(520.dp).enter(e, .9f, .9f, dy = 20.dp), Arrangement.spacedBy(4.dp), Alignment.End) {
        T(greeting(now), 44.sp, weight = FontWeight.Medium, spacing = (-.6).sp)
        T(day(now), 26.sp, color = Soft)
        m.weather?.let { T(outside(it), 26.sp, Modifier.press(stringResource(R.string.weather), onClick = act.weather), Soft) }
    }
}

@Composable
private fun BoxScope.Poster(m: Model, now: LocalDateTime, e: Entrance, act: Actions, margin: DpSize) {
    val res = LocalResources.current
    val out = m.releases.first ?: m.releases.second
    val news = aboutFilms(m.news).let { films -> films.firstOrNull { m.ready[it.image] == true } ?: films.firstOrNull() }
    val file = if (out != null) out.picture?.let(m.stills::file) else news?.image?.takeIf { m.ready[it] == true }
    val tall = tall()
    Crossfade(rememberImage(file?.takeIf(File::exists)), Modifier.fillMaxSize(), tween(900), label = "poster") { img ->
        // On a white picture the text above and below it needs a darker shade.
        fun shade(rows: IntRange) = img?.takeIf { tall }?.let { 1 - .26f / brightness(it, rows).coerceAtLeast(.26f) } ?: 0f
        val above = remember(img) { shade(0..4) }
        val below = remember(img) { shade(10..19) }
        if (img != null && tall) Box(
            // A small picture takes less of the screen, or it would be stretched until it looks soft.
            Modifier.offset(-margin.width, -margin.height).wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(1200.dp + margin.width * 2, with(LocalDensity.current) { (img.height * 1.4f).toDp() }.coerceIn(760.dp, 1180.dp) + margin.height).enter(e, .3f, 1.8f, from = 1.05f)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                    drawContent()
                    fun at(y: Dp) = (y + margin.height).toPx() / size.height
                    fun dark(alpha: Float) = Color(0xFF05060D).copy(alpha = alpha)
                    drawRect(Brush.verticalGradient(0f to dark(.9f), at(190.dp) to dark(above.coerceAtLeast(.5f)), at(390.dp) to Color.Transparent))
                    drawRect(Brush.verticalGradient(.34f to Color.Transparent, .56f to dark(below.coerceAtLeast(.14f)), .88f to dark(.78f)))
                    drawRect(Brush.verticalGradient(.62f to Color.Black, .97f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
        ) { Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        else if (img != null) Box(Modifier.fillMaxSize(), Alignment.TopEnd) {
            Box(
                Modifier.offset(margin.width, -margin.height).requiredSize(1180.dp + margin.width, 660.dp + margin.height).enter(e, .3f, 1.8f, from = 1.05f)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(.1f to Color(0x8C05060D), .3f to Color.Transparent))
                        drawRect(Brush.horizontalGradient(0f to Color(0xB305060D), .4f to Color.Transparent))
                        drawRect(Brush.horizontalGradient(.02f to Color.Transparent, .16f to Color(0xB3000000), .34f to Color.Black), blendMode = BlendMode.DstIn)
                        drawRect(Brush.verticalGradient(.46f to Color.Black, .97f to Color.Transparent), blendMode = BlendMode.DstIn)
                    },
            ) { Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -.5f)) }
        }
    }
    if (tall) {
        val big = style(62.sp).copy(letterSpacing = (-1).sp, lineHeight = 74.sp)
        Column(Modifier.offset(64.dp, 76.dp).width(620.dp).enter(e, .45f, 1.1f, dy = 34.dp), Arrangement.spacedBy(4.dp)) {
            T(greeting(now), 62.sp, weight = FontWeight.Medium, lineHeight = 74.sp, spacing = (-2).sp)
            T(day(now), 27.sp, color = Soft)
        }
        Column(Modifier.align(Alignment.TopEnd).offset((-64).dp, 76.dp).width(440.dp).enter(e, .6f, 1f, dy = 24.dp), Arrangement.spacedBy(4.dp), Alignment.End) {
            Rolling(hour(now), { big })
            m.weather?.let { T(outside(it), 27.sp, Modifier.press(stringResource(R.string.weather), onClick = act.weather), Soft) }
        }
    } else T(greeting(now), 96.sp, Modifier.offset(197.dp, 90.dp).enter(e, .45f, 1.1f, dy = 34.dp), weight = FontWeight.Medium, lineHeight = 108.sp, spacing = (-3.5).sp)
    if (!tall) Row(Modifier.offset(204.dp, 212.dp).enter(e, .6f, 1f, dy = 24.dp), Arrangement.spacedBy(26.dp)) {
        T(hour(now), 29.sp, weight = FontWeight.Medium)
        T(day(now), 29.sp, color = Soft)
        m.weather?.let { w -> T(outside(w), 29.sp, Modifier.press(stringResource(R.string.weather), onClick = act.weather), Soft) }
    }
    val title = out?.show ?: news?.title ?: return
    val detail = when {
        out == null -> "${ago(news!!.time, res.locale)}, ${news.source}"
        out.episode == 1 && out.season == 1 -> res.getString(R.string.poster_first, out.channel, res.dayName(out.date, now.toLocalDate()))
        else -> res.getString(R.string.poster_episode, out.season, out.episode, out.channel, res.dayName(out.date, now.toLocalDate()))
    }
    Column(
        (if (tall) Modifier.offset(62.dp, 620.dp).size(1076.dp, 392.dp) else Modifier.offset(204.dp, 312.dp).size(820.dp, 176.dp)).enter(e, .8f, 1f, dy = 30.dp).press(depth = .98f) {
            if (out != null) m.play(out, act) else { m.read(news!!); act.link(news.link) }
        },
        Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        if (tall) {
            val size = if (title.length > 60) 50 else if (title.length > 34) 64 else if (title.length > 16) 84 else 112
            T(title, size.sp, weight = FontWeight.Medium, lines = 4, lineHeight = (size * 1.1f).sp, spacing = (-size / 28f).sp)
        } else T(title, if (title.length > 44) 34.sp else 54.sp, weight = FontWeight.Medium, lines = 3, lineHeight = if (title.length > 44) 42.sp else 60.sp, spacing = (-1).sp)
        T(detail, if (tall) 30.sp else 26.sp, color = Soft)
    }
}

@Composable
private fun Panels(m: Model, now: LocalDateTime, e: Entrance, act: Actions) {
    val tall = tall()
    Column((if (tall) Modifier.offset(64.dp, 96.dp) else Modifier.offset(200.dp, 116.dp)).width(440.dp)) {
        T(greeting(now), 44.sp, Modifier.enter(e, .45f, .8f, dy = 14.dp), weight = FontWeight.Medium, spacing = (-.6).sp)
        val big = style(150.sp, weight = FontWeight.Light).copy(lineHeight = 158.sp, letterSpacing = (-4).sp)
        Rolling(hour(now), { big }, Modifier.offset(x = (-8).dp).padding(top = 14.dp), e, .45f)
        T(day(now).capital(LocalResources.current.locale), 28.sp, Modifier.padding(top = 10.dp).enter(e, 1.1f, .6f, dy = 14.dp), Soft)
    }
    // Upright the same panel is as wide as the screen, so everything in it is larger.
    val own = LocalDensity.current
    val zoom = if (tall) 1.42f else 1f
    CompositionLocalProvider(LocalDensity provides Density(own.density * zoom, own.fontScale)) {
        NewsPanel(m, e, (if (tall) Modifier.offset(17.dp, 342.dp) else Modifier.offset(660.dp, 90.dp)).size(784.dp, 356.dp).enter(e, .75f, 1f, dy = 46.dp, from = .97f), act.link, act.allNews)
    }
    WeatherPanel(
        m.weather, m.located, m.weatherLost, e, (if (tall) Modifier.offset(744.dp, 72.dp) else Modifier.offset(1452.dp, 90.dp)).size(424.dp, 356.dp).enter(e, .87f, 1f, dy = 46.dp, from = .97f),
        act.askLocation, act.weather,
    )
}
