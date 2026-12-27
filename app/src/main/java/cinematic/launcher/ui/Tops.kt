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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.Release
import cinematic.launcher.data.ago
import cinematic.launcher.data.describe
import cinematic.launcher.locale
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The upper part of the Home. [margin] is how far the screen goes past the canvas on each side, for pictures that reach the edge. */
@Composable
fun Header(m: Model, now: LocalDateTime, e: Entrance, act: Actions, margin: DpSize = DpSize.Zero) =
    Crossfade(m.top, Modifier.fillMaxSize(), tween(420), label = "top") {
        Box(Modifier.fillMaxSize()) {
            when (it) {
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

/** “yesterday”, “today”, “tomorrow” or the name of the day, as they appear inside a sentence. */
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

/** A series opens in its app or, if it is not on the tablet, on its TVmaze page. */
private fun Model.play(r: Release, act: Actions) {
    val app = apps.firstOrNull { brandOf(it.pkg)?.channel == r.channel }
    if (app != null) act.launch(app, null) else act.link(r.link)
}

/** Part of a sentence that stands out and can be tapped, with a small picture in front if there is one. */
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

/** A greeting, and what there is to know told in a few words. */
@Composable
private fun Sentence(m: Model, now: LocalDateTime, e: Entrance, act: Actions) {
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
        m.news.firstOrNull { it.title.length <= room }?.let { n ->
            if (length > 0) append(" ")
            say(res.getText(R.string.line_news).toString(), Word(n.title) { m.read(n); act.link(n.link) })
        }
        if (length == 0) append(res.getString(R.string.line_empty))
    }
    val chips = listOfNotNull(out, next).mapNotNull(::still).associate { f ->
        f.path to InlineTextContent(Placeholder(96.sp, 46.sp, PlaceholderVerticalAlign.TextCenter)) {
            rememberImage(f)?.let { Image(it, null, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -.3f)) }
        }
    }
    T(greeting(now) + ".", 128.sp, Modifier.offset(194.dp, 78.dp).enter(e, .45f, 1.1f, dy = 40.dp), weight = FontWeight.Medium, lineHeight = 146.sp, spacing = (-5).sp)
    BasicText(
        text, Modifier.offset(204.dp, 244.dp).width(1180.dp).enter(e, .75f, 1.1f, dy = 34.dp),
        style(37.sp, Soft, FontWeight.Light).copy(lineHeight = 57.sp, letterSpacing = (-.4).sp, shadow = Shadow(Color(0xA6000000), blurRadius = 34f)),
        maxLines = 4, overflow = TextOverflow.Ellipsis, inlineContent = chips,
    )
    Column(Modifier.offset(1436.dp, 96.dp).width(440.dp).enter(e, .9f, .9f, dy = 20.dp), horizontalAlignment = Alignment.End) {
        val big = style(56.sp).copy(letterSpacing = (-1).sp)
        Rolling(hour(now), { big })
        T(day(now), 24.sp, color = Soft)
    }
}

/** The series of the moment, as large as its picture. Without one, the first article about films takes its place. */
@Composable
private fun Poster(m: Model, now: LocalDateTime, e: Entrance, act: Actions, margin: DpSize) {
    val res = LocalResources.current
    val out = m.releases.first ?: m.releases.second
    val news = m.news.firstOrNull { m.ready[it.image] == true } ?: m.news.firstOrNull()
    val file = if (out != null) out.picture?.let(m.stills::file) else news?.image?.takeIf { m.ready[it] == true }
    Crossfade(rememberImage(file?.takeIf(File::exists)), Modifier.fillMaxSize(), tween(900), label = "poster") { img ->
        if (img != null) Box(Modifier.fillMaxSize(), Alignment.TopEnd) {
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
    T(greeting(now), 96.sp, Modifier.offset(197.dp, 90.dp).enter(e, .45f, 1.1f, dy = 34.dp), weight = FontWeight.Medium, lineHeight = 108.sp, spacing = (-3.5).sp)
    Row(Modifier.offset(204.dp, 212.dp).enter(e, .6f, 1f, dy = 24.dp), Arrangement.spacedBy(26.dp)) {
        T(hour(now), 29.sp, weight = FontWeight.Medium)
        T(day(now), 29.sp, color = Soft)
        m.weather?.let { w -> T("${w.temp}°, ${stringResource(describe(w.code)).lowercase()}", 29.sp, Modifier.press(stringResource(R.string.weather), onClick = act.weather), Soft) }
    }
    val title = out?.show ?: news?.title ?: return
    val detail = when {
        out == null -> "${ago(news!!.time, res.locale)}, ${news.source}"
        out.episode == 1 && out.season == 1 -> res.getString(R.string.poster_first, out.channel, res.dayName(out.date, now.toLocalDate()))
        else -> res.getString(R.string.poster_episode, out.season, out.episode, out.channel, res.dayName(out.date, now.toLocalDate()))
    }
    Column(
        Modifier.offset(204.dp, 312.dp).size(820.dp, 176.dp).enter(e, .8f, 1f, dy = 30.dp).press(depth = .98f) {
            if (out != null) m.play(out, act) else { m.read(news!!); act.link(news.link) }
        },
        Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        T(title, if (title.length > 44) 34.sp else 54.sp, weight = FontWeight.Medium, lines = 3, lineHeight = if (title.length > 44) 42.sp else 60.sp, spacing = (-1).sp)
        T(detail, 26.sp, color = Soft)
    }
}

/** The hour with the news and the weather beside it. */
@Composable
private fun Panels(m: Model, now: LocalDateTime, e: Entrance, act: Actions) {
    Column(Modifier.offset(200.dp, 116.dp).width(440.dp)) {
        T(greeting(now), 44.sp, Modifier.enter(e, .45f, .8f, dy = 14.dp), weight = FontWeight.Medium, spacing = (-.6).sp)
        val big = style(150.sp, weight = FontWeight.Light).copy(lineHeight = 158.sp, letterSpacing = (-4).sp)
        Rolling(hour(now), { big }, Modifier.offset(x = (-8).dp).padding(top = 14.dp), e, .45f)
        T(day(now).capital(LocalResources.current.locale), 28.sp, Modifier.padding(top = 10.dp).enter(e, 1.1f, .6f, dy = 14.dp), Soft)
    }
    NewsPanel(m, e, Modifier.offset(660.dp, 90.dp).size(784.dp, 356.dp).enter(e, .75f, 1f, dy = 46.dp, from = .97f), act.link, act.allNews)
    WeatherPanel(
        m.weather, m.located, m.weatherLost, e, Modifier.offset(1452.dp, 90.dp).size(424.dp, 356.dp).enter(e, .87f, 1f, dy = 46.dp, from = .97f),
        act.askLocation, act.weather,
    )
}
