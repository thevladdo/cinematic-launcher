package cinematic.launcher.data

import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

/** The first episode of a series that comes out on [date]. [cover] and [scene] are TVmaze image paths, upright and wide. */
data class Release(
    val id: Int, val show: String, val channel: String, val date: LocalDate, val season: Int, val episode: Int, val weight: Int, val link: String,
    val cover: String? = null, val scene: String? = null,
) {
    val picture get() = scene ?: cover
}

private const val BEFORE = 4L
private const val AFTER = 6L
private val KINDS = setOf("Scripted", "Animation", "Documentary")

/**
 * What to tell about: a series already out and one on its way. The start of a season beats a big show in the middle of one.
 * Only series on [mine] count, unless there are none.
 */
fun highlights(all: List<Release>, mine: Set<String>, today: LocalDate): Pair<Release?, Release?> {
    val seen = all.filter { it.channel in mine }.ifEmpty { all }
    fun best(list: List<Release>) = list.maxByOrNull { it.weight + (if (it.episode == 1) 40 else 0) - 2 * Math.abs(it.date.toEpochDay() - today.toEpochDay()) }
    val out = best(seen.filter { it.date <= today && it.date >= today.minusDays(BEFORE) })
    return out to best(seen.filter { it.date > today && it.id != out?.id })
}

/** Series on streaming services, from the TVmaze schedule. */
class ReleaseSource(private val file: File) {
    /** The last download, if it is from [today]. */
    fun cached(today: LocalDate): List<Release>? = runCatching {
        val o = JSONObject(file.readText())
        if (o.getString("day") != today.toString()) return null
        val list = o.getJSONArray("list")
        List(list.length()) { list.getJSONObject(it) }.map {
            Release(
                it.getInt("id"), it.getString("show"), it.getString("channel"), LocalDate.parse(it.getString("date")), it.getInt("season"),
                it.getInt("episode"), it.getInt("weight"), it.getString("link"), it.optString("cover").ifEmpty { null }, it.optString("scene").ifEmpty { null },
            )
        }
    }.getOrNull()

    suspend fun download(today: LocalDate, channels: Set<String>, mine: Set<String>): List<Release> {
        val all = (-BEFORE..AFTER).flatMap { d ->
            // TVmaze allows twenty requests every ten seconds.
            if (d > -BEFORE) delay(600)
            parseSchedule(String(fetch("https://api.tvmaze.com/schedule/web?date=${today.plusDays(d)}&country=")), channels)
        }
        val shown = highlights(all, mine, today).toList().filterNotNull().map { r ->
            r.copy(scene = runCatching { parseScene(String(fetch("https://api.tvmaze.com/shows/${r.id}/images"))) }.getOrNull())
        }
        return (shown + all.filter { r -> shown.none { it.id == r.id && it.date == r.date } }).also { save(today, it) }
    }

    private fun save(today: LocalDate, list: List<Release>) {
        val json = JSONArray(list.map {
            JSONObject().put("id", it.id).put("show", it.show).put("channel", it.channel).put("date", it.date.toString()).put("season", it.season)
                .put("episode", it.episode).put("weight", it.weight).put("link", it.link).put("cover", it.cover).put("scene", it.scene)
        })
        file.writeText(JSONObject().put("day", today.toString()).put("list", json).toString())
    }
}

/** A season released in one day is a single entry, its first episode. */
fun parseSchedule(json: String, channels: Set<String>): List<Release> {
    val all = JSONArray(json)
    return (0 until all.length()).mapNotNull { i ->
        runCatching {
            val e = all.getJSONObject(i)
            val show = e.getJSONObject("_embedded").getJSONObject("show")
            val channel = show.getJSONObject("webChannel").getString("name")
            if (channel !in channels || show.getString("type") !in KINDS) null
            else Release(
                show.getInt("id"), show.getString("name"), channel, LocalDate.parse(e.getString("airdate")), e.getInt("season"), e.getInt("number"),
                show.getInt("weight"), show.getString("url"), show.optJSONObject("image")?.optString("original")?.let(::imagePath),
            )
        }.getOrNull()
    }.sortedBy { it.episode }.distinctBy { it.id to it.season }
}

private fun parseScene(json: String): String? {
    val all = JSONArray(json)
    return (0 until all.length()).map(all::getJSONObject).firstOrNull { it.optString("type") == "background" }
        ?.getJSONObject("resolutions")?.getJSONObject("original")?.getString("url")?.let(::imagePath)
}

private fun imagePath(url: String) = Regex("original_untouched/(\\d+/\\d+)\\.jpg$").find(url)?.groupValues?.get(1)
