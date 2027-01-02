package cinematic.launcher.data

import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.text.RelativeDateTimeFormatter.Style
import android.icu.util.ULocale
import cinematic.launcher.R
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.w3c.dom.Element

data class News(val title: String, val source: String, val link: String, val time: Instant, val image: File, val topic: Topic? = null)

fun ago(t: Instant, locale: Locale): String {
    val m = Duration.between(t, Instant.now()).toMinutes().coerceAtLeast(1)
    fun words(style: Style) = RelativeDateTimeFormatter.getInstance(ULocale.forLocale(locale), null, style, DisplayContext.CAPITALIZATION_NONE)
    return when {
        m < 60 -> words(Style.SHORT).format(m.toDouble(), Direction.LAST, RelativeUnit.MINUTES)
        m < 1440 -> words(Style.LONG).format((m / 60).toDouble(), Direction.LAST, RelativeUnit.HOURS)
        m < 2880 -> words(Style.LONG).format(Direction.LAST, AbsoluteUnit.DAY)
        else -> words(Style.LONG).format((m / 1440).toDouble(), Direction.LAST, RelativeUnit.DAYS)
    }
}

/** Sections of Google News, named as in the feed’s address. [CINEMA] is not one of them: it is a search. */
enum class Topic(val label: Int) {
    CINEMA(R.string.cinema),
    NATION(R.string.nation), WORLD(R.string.world), BUSINESS(R.string.business), TECHNOLOGY(R.string.technology),
    ENTERTAINMENT(R.string.entertainment), SCIENCE(R.string.science), SPORTS(R.string.sports), HEALTH(R.string.health)
}

/**
 * Languages of the news, with the countries where Google News has an edition. Any other country gets the first one, because
 * asking for an edition that does not exist leads to another language.
 */
enum class Lang(val code: String, vararg val regions: String) {
    EN("en", "US", "GB", "CA", "AU", "IE", "IN"), IT("it", "IT"), RO("ro", "RO"), FR("fr", "FR", "BE", "CH", "CA"), ES("es", "ES", "MX", "AR", "US"),
    AR("ar", "EG", "SA"), BN("bn", "BD", "IN"), BG("bg", "BG"), CA("ca", "ES"), ZH_HANS("zh-Hans", "CN"), ZH_HANT("zh-Hant", "TW", "HK"),
    CS("cs", "CZ"), NL("nl", "NL", "BE"), ET("et", "EE"), FI("fi", "FI"), DE("de", "DE", "AT", "CH"), EL("el", "GR"), GU("gu", "IN"),
    HE("he", "IL"), HI("hi", "IN"), HU("hu", "HU"), ID("id", "ID"), JA("ja", "JP"), KO("ko", "KR"), LV("lv", "LV"), LT("lt", "LT"),
    MS("ms", "MY"), ML("ml", "IN"), MR("mr", "IN"), NO("no", "NO"), PL("pl", "PL"), PT_BR("pt-BR", "BR"), PT_PT("pt-PT", "PT"),
    PA("pa", "IN"), RU("ru", "RU", "UA"), SR("sr", "RS"), SK("sk", "SK"), SL("sl", "SI"), SV("sv", "SE"), TA("ta", "IN"), TE("te", "IN"),
    TH("th", "TH"), TR("tr", "TR"), UK("uk", "UA"), VI("vi", "VN");

    fun label(reader: Locale = Locale.forLanguageTag(code)): String =
        Locale.forLanguageTag(code).getDisplayName(reader).replaceFirstChar { it.titlecase(reader) }

    companion object {
        val APP = listOf(EN, IT, RO, FR, ES)
        fun of(l: Locale) = APP.find { it.code == l.language } ?: EN
    }
}

enum class Source { OWN, CUSTOM, BOTH }

data class Edition(val lang: Lang, val region: String) {
    constructor(l: Lang, tablet: Locale) : this(l, tablet.country.takeIf { it in l.regions } ?: l.regions.first())

    val query: String get() {
        val hl = when (lang) {
            Lang.EN, Lang.CA, Lang.ET, Lang.FI, Lang.GU, Lang.MS, Lang.PA -> "${lang.code}-$region"
            Lang.ZH_HANS, Lang.ZH_HANT -> "zh-$region"
            Lang.FR -> if (region == "CA") "fr-CA" else "fr"
            Lang.ES -> if (region == "ES") "es" else "es-419"
            else -> lang.code
        }
        val edition = when (lang) { Lang.ES -> hl; Lang.PT_BR -> "pt-419"; Lang.PT_PT -> "pt-150"; else -> lang.code }
        return "hl=$hl&gl=$region&ceid=$region:$edition"
    }
}

private fun words(list: String) = Regex("(?<![\\p{L}\\d])($list)(?![\\p{L}\\d])", RegexOption.IGNORE_CASE)

/** What is watched at home: listings of the evening, series and streaming, in the languages of the app. */
private val HOME = words(
    "tv|tele\\p{L}*|stasera|rai|streaming\\p{L}*|netflix|prime video|disney ?\\+|hbo|paramount ?\\+|youtube|dvd|blu-ray|digital\\p{L}*|" +
        "series?|séries?|serial\\p{L}*|sitcom|episod\\p{L}*|épisodes?|iphone|android",
)
private val THEATRE = words(
    "cinema\\p{L}*|cinéma\\p{L}*|cines?|cineast\\p{L}*|cartelera|taquill\\p{L}*|movies?|theaters?|theatres?|box[ -]office|sal[ae]|salles?|" +
        "regist[ai]|réalisat\\p{L}*|regizor\\p{L}*|lungmetraj\\p{L}*|incass\\p{L}*|încasări\\p{L}*|director\\p{L}*|oscar\\p{L}*|biopic",
)

/** The articles about films in theatres, with the titles that say so first. The search by title also finds TV listings. */
fun aboutFilms(news: List<News>): List<News> = news.filter { !HOME.containsMatchIn(it.title) }.sortedByDescending { THEATRE.containsMatchIn(it.title) }

const val SHOWN = 15
private const val MAX_FEEDS = 9

private fun address(t: Topic?, c: Edition): String {
    val words = when (c.lang) {
        Lang.EN -> "intitle:movie OR intitle:film OR intitle:\"TV series\""
        Lang.IT -> "intitle:film OR intitle:\"serie tv\""
        Lang.RO -> "intitle:film OR intitle:filmul OR intitle:serial OR intitle:serialul"
        Lang.FR -> "intitle:film OR intitle:cinéma OR intitle:\"série TV\""
        Lang.ES -> "intitle:película OR intitle:cine OR intitle:\"nueva serie\""
        else -> null
    }
    val path = when {
        t == null -> "?"
        t == Topic.CINEMA && words != null -> "/search?q=${enc("($words) when:3d")}&"
        t == Topic.CINEMA -> "/headlines/section/topic/${Topic.ENTERTAINMENT.name}?"
        else -> "/headlines/section/topic/${t.name}?"
    }
    return "https://news.google.com/rss$path${c.query}"
}

/** One article per section in turn, so the first section does not fill the panel. */
fun mix(lists: List<List<News>>): List<News> =
    (0 until (lists.maxOfOrNull { it.size } ?: 0)).flatMap { i -> lists.mapNotNull { it.getOrNull(i) } }.distinctBy { it.title }

/**
 * Feeds to read. Without topics it is the front page, null here, and the other sections only help to tell what its articles are
 * about. With two editions, each topic starts from a different one.
 */
fun sections(topics: Set<Topic>, from: List<Edition>): List<Pair<Topic?, Edition>> {
    if (topics.isEmpty()) return from.map { null to it } + Topic.entries.mapIndexed { i, t -> t to from[i % from.size] }
    return from.indices.flatMap { turn -> topics.sorted().mapIndexed { i, t -> t to from[(i + turn) % from.size] } }.take(MAX_FEEDS)
}

class NewsFeed(private val cache: File) {
    private val pics = File(cache, "news")
    /** Upright a picture can fill the screen from side to side, so larger ones are kept, with a name of their own. */
    var wide = false

    private fun rss(t: Topic?, c: Edition) = File(cache, "news-${c.lang}-${c.region}${if (t == null) "" else "-${t.name}"}.xml")

    /** Calls [arrived] after each feed. Google refuses requests sent too close together, so they are spaced out and retried if needed. */
    suspend fun download(from: List<Pair<Topic?, Edition>>, arrived: suspend () -> Unit) {
        val results = from.mapIndexed { i, (t, c) ->
            if (i > 0) delay(1_000)
            var got = read(t, c)
            if ((got.exceptionOrNull() as? HttpError)?.code == 429) { delay(3_000); got = read(t, c) }
            // Offline, the other feeds would fail too.
            if (i == 0 && got.isFailure && got.exceptionOrNull() !is HttpError) got.getOrThrow()
            got.onSuccess { arrived() }
        }
        if (results.none { it.isSuccess }) results.first().getOrThrow()
    }

    private suspend fun read(t: Topic?, c: Edition) = withContext(Dispatchers.IO) {
        runCatching {
            val raw = fetch(address(t, c))
            parse(raw)
            rss(t, c).writeBytes(raw)
        }
    }

    fun cached(from: List<Pair<Topic?, Edition>>, taste: Taste): List<News> {
        val lists = from.map { (t, c) -> t to runCatching { parse(rss(t, c).readBytes()) }.getOrDefault(emptyList()) }
        val topicOf = lists.flatMap { (t, list) -> if (t == null) emptyList() else list.map { it.title to t } }.toMap()
        val named = lists.map { (t, list) -> t to list.map { it.copy(topic = t ?: topicOf[it.title]) } }
        val front = named.filter { it.first == null }.ifEmpty { named }
        return choose(mix(front.map { it.second }), named.flatMap { it.second }, taste, Instant.now())
    }

    private fun parse(raw: ByteArray): List<News> {
        val items = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(raw.inputStream()).getElementsByTagName("item")
        return (0 until items.length).asSequence().mapNotNull { runCatching { item(items.item(it) as Element) }.getOrNull() }.toList()
    }

    private fun item(e: Element): News {
        fun t(n: String) = e.getElementsByTagName(n).item(0)?.textContent.orEmpty()
        val link = t("link")
        return News(
            t("title").removeSuffix(" - " + t("source")), t("source"), link,
            ZonedDateTime.parse(t("pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant(),
            File(pics, link.substringAfterLast('/').substringBefore('?').hashCode().toString() + (if (wide) "-wide.jpg" else ".jpg")),
        )
    }

    /**
     * The feed has no pictures, so this finds the article and uses its preview image. The Google step is undocumented: an error
     * just leaves the article without a picture.
     */
    fun loadImage(n: News): Boolean {
        val page = String(fetch(n.link))
        fun attr(k: String) = Regex("data-n-a-$k=\"([^\"]+)\"").find(page)?.groupValues?.get(1)
        val req = JSONArray(
            """["garturlreq",[["X","X",["X","X"],null,null,1,1,"US:en",null,1,null,null,null,null,null,0,1],"X","X",1,[1,1,1],1,1,null,0,0,null,0]]""",
        ).put(attr("id") ?: return false).put((attr("ts") ?: return false).toLong()).put(attr("sg") ?: return false)
        val body = JSONArray().put(JSONArray().put(JSONArray().put("Fbv4je").put(req.toString()).put(null as Any?).put("generic")))
        val answer = String(fetch("https://news.google.com/_/DotsSplashUi/data/batchexecute", "f.req=" + enc(body.toString())))
        val url = Regex("""garturlres\\",\\"(.*?)\\"""").find(answer)?.groupValues?.get(1) ?: return false
        if (!url.startsWith("https://")) return false
        val html = String(fetch(url, limit = 600_000))
        val meta = Regex("<meta[^>]+og:image[\"'][^>]*>").find(html)?.value ?: return false
        val img = Regex("content=[\"']([^\"']+)").find(meta)?.groupValues?.get(1)?.replace("&amp;", "&") ?: return false
        return img.startsWith("https://") && saveImage(img, n.image, if (wide) 1200 else 480)
    }

    fun prune(keep: List<News>) {
        val names = keep.map { it.image.name }.toSet()
        pics.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }
}
