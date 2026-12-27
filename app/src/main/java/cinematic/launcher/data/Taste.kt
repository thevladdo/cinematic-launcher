package cinematic.launcher.data

import java.io.File
import java.time.Duration
import java.time.Instant
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

private val HALF_LIFE = Duration.ofDays(14).toMillis().toDouble()

/** Words found everywhere, which say nothing about the subject of a title. */
private val COMMON = """
    della delle dello degli dell nella nelle nello negli nell sulla sulle sullo sugli sull dalla dalle dallo dagli dall alla alle allo agli
    come dopo prima primo sono anche ancora contro senza sotto sopra verso perché quando quanto quanti quale quali questo questa questi queste
    quello quella quelli quelle quell quest tutto tutta tutti tutte essere stato stata stati state hanno aveva fatto cosa ecco oggi ieri domani
    anni anno mesi giorni giorno volta sempre molto meno altro altri altra altre nuovo nuova nuovi nuove così solo dove loro suoi sarà
    video foto notizie notizia diretta news live ultime
    pentru după care este sunt fost această acest aceste acesta când unde fără către despre între prin până peste doar foarte mult multe toate
    toți toată avea poate trebuie spune spus anul ziua zile astăzi acum mâine două trei primul prima știri noua noul nouă decât dintre dacă
    about after again against also been before being between could does down during each first from have here into just last like live make many
    more most much near next only other over people says said should some still than that their them then there these they this those today under
    until very week well were what when where which while will with without would year years your
    alors après aussi autres avant avec avoir cela cette ceux chez comme comment contre dans depuis deux dont elle elles encore entre être fait
    faire jour jours leur leurs mais même moins notre nous nouveau nouvelle plus pour pourquoi quand quel quelle sans selon sera ses sont sous sur
    tous tout toute toutes très trois vers votre vous
    ahora algo antes aquí años cada como cómo contra cuál cuando cuándo desde después días donde durante ella ellos entre esta están estas este esto
    estos hace hacer hasta hombre hombres hoy mañana mejor menos mientras mucho muere muertos nueva nuevo para pero poco porque puede qué quién según
    será sido sobre también tiene tienen todas todo todos tras unos usted vida
""".split(Regex("\\s+")).toSet()

/** The words that tell what a title is about, including short ones with digits such as F1. */
fun keywords(title: String): Set<String> = Regex("""[\p{L}\p{M}\d]+""").findAll(title.lowercase()).map { it.value }
    .filter { w -> w.any(Char::isLetter) && (w.length > 3 && w !in COMMON || w.any(Char::isDigit)) }.toSet()

/** What the opened articles reveal. Points halve every two weeks, so recent taste counts more. */
data class Taste(
    val opened: Double = 0.0, val topics: Map<String, Double> = emptyMap(), val words: Map<String, Double> = emptyMap(),
    val read: List<String> = emptyList(), val at: Long = 0,
) {
    fun aged(now: Long): Taste {
        val k = .5.pow((now - at).coerceAtLeast(0) / HALF_LIFE)
        fun Map<String, Double>.fade() = mapValues { it.value * k }.filterValues { it > .05 }
        return copy(opened = opened * k, topics = topics.fade(), words = words.fade(), at = now)
    }

    fun after(n: News, now: Long): Taste {
        if (n.title in read) return this
        val t = aged(now)
        fun Map<String, Double>.plusOne(k: String) = this + (k to (this[k] ?: 0.0) + 1)
        return t.copy(
            opened = t.opened + 1, topics = n.topic?.let { t.topics.plusOne(it.name) } ?: t.topics,
            words = keywords(n.title).fold(t.words) { all, w -> all.plusOne(w) }, read = (read + n.title).takeLast(200),
        )
    }

    /** Each extra click weighs less than the one before, so a topic cannot bury the others. */
    fun likes(n: News) = ln(1 + (n.topic?.let { topics[it.name] } ?: 0.0)) + keywords(n.title).sumOf { ln(1 + (words[it] ?: 0.0)) }

    fun save(file: File) {
        val o = JSONObject().put("opened", opened).put("topics", JSONObject(topics)).put("words", JSONObject(words)).put("read", JSONArray(read)).put("at", at)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(file)
    }

    companion object {
        fun load(file: File) = runCatching {
            val o = JSONObject(file.readText())
            fun points(k: String) = o.getJSONObject(k).let { p -> p.keys().asSequence().associateWith(p::getDouble) }
            val read = o.getJSONArray("read")
            Taste(o.getDouble("opened"), points("topics"), points("words"), List(read.length(), read::getString), o.getLong("at"))
        }.getOrDefault(Taste())
    }
}

/**
 * The news to show. As articles are opened, up to two places in three go to taste. The third always follows Google’s order
 * in [base], to avoid reading about one thing only. Articles already opened do not come back.
 */
fun choose(base: List<News>, pool: List<News>, taste: Taste, now: Instant): List<News> {
    val t = taste.aged(now.toEpochMilli())
    val known = HashMap<String, Set<String>>()
    fun words(title: String) = known.getOrPut(title) { keywords(title) }
    // The same story from another source shares most of its words.
    fun same(a: String, b: String) = a == b || (words(a) intersect words(b)).size.let { it > 1 && it * 2 >= minOf(words(a).size, words(b).size) }

    val opened = t.read.toSet()
    val lately = t.read.takeLast(30)
    fun unread(list: List<News>) = list.filter { n -> n.title !in opened && lately.none { same(it, n.title) } }
    val rest = unread(base)
    val liked = unread(pool).distinctBy { it.title }.mapNotNull { n ->
        val hours = Duration.between(n.time, now).toMinutes().coerceAtLeast(0) / 60.0
        (n to t.likes(n) * .5.pow(hours / 36)).takeIf { it.second > 0 }
    }
    var mine = (SHOWN * 2 / 3 * t.opened / (t.opened + 5)).roundToInt()
    val out = ArrayList<News>()
    fun isNew(n: News) = out.none { same(it.title, n.title) }
    while (out.size < SHOWN) {
        val own = if (out.size % 3 == 2 || mine == 0) null
        else liked.filter { isNew(it.first) }.maxByOrNull { (n, points) -> points / (1 + out.count { it.topic == n.topic }) }?.first
        if (own != null) mine--
        out += own ?: rest.firstOrNull(::isNew) ?: rest.firstOrNull { n -> out.none { it.title == n.title } } ?: break
    }
    return out
}
