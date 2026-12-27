package cinematic.launcher

import cinematic.launcher.data.Release
import cinematic.launcher.data.highlights
import cinematic.launcher.data.parseSchedule
import cinematic.launcher.ui.brands
import cinematic.launcher.ui.taken
import cinematic.launcher.ui.veil
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReleaseTest {
    private val today = LocalDate.of(2026, 12, 26)
    private fun out(id: Int, channel: String, days: Long, episode: Int = 1, weight: Int = 50) = Release(id, "Show $id", channel, today.plusDays(days), 1, episode, weight, "")

    private fun entry(id: Int, episode: String, channel: String = "Netflix", type: String = "Scripted") = """
        {"airdate":"2026-12-24","season":6,"number":$episode,"_embedded":{"show":{"id":$id,"name":"Show $id","type":"$type","weight":99,"url":"https://www.tvmaze.com/shows/$id",
        "webChannel":{"name":"$channel"},"image":{"original":"https://static.tvmaze.com/uploads/images/original_untouched/500/12$id.jpg"}}}}"""

    @Test fun aSeasonOutInOneDayIsASingleEntryAndTheRestIsLeftOut() {
        val all = parseSchedule(
            listOf(entry(1, "2"), entry(1, "1"), entry(2, "null"), entry(3, "1", type = "Talk Show"), entry(4, "1", channel = "Unknown"), """{"broken":true}""").joinToString(",", "[", "]"),
            setOf("Netflix"),
        )
        assertEquals(listOf(Release(1, "Show 1", "Netflix", LocalDate.of(2026, 12, 24), 6, 1, 99, "https://www.tvmaze.com/shows/1", "500/121")), all)
    }

    @Test fun theInstalledServicesComeFirstAndANewSeasonBeatsAnEpisode() {
        val all = listOf(out(1, "Netflix", -1, episode = 5, weight = 80), out(2, "Netflix", -1, weight = 60), out(3, "HBO Max", 0, weight = 99), out(4, "Netflix", 2), out(5, "Netflix", -9, weight = 100))
        assertEquals(2 to 4, highlights(all, setOf("Netflix"), today).let { it.first?.id to it.second?.id })
        assertEquals("without those services any other will do", 3, highlights(all, setOf("Hulu"), today).first?.id)
        assertEquals(null to null, highlights(emptyList(), emptySet(), today))
    }

    @Test fun aSeatIsWorthHalfAnHourUntilTheDayIsTooLong() {
        val half = 30 * 60_000L
        assertEquals(listOf(0, 0, 0, 1), taken(listOf(3 * half, 2 * 60_000L, 0L), 6))
        assertEquals("a ten hour day needs seats of two hours", 5, taken(listOf(20 * half), 6).size)
        assertEquals(emptyList<Int>(), taken(listOf(40_000L), 6))
    }

    @Test fun theVeilGrowsWithTheBrightness() {
        assertEquals(0f, veil(.1f), 0f)
        assertTrue(veil(.6f) < veil(.8f)); assertTrue(veil(1f) >= .6f)
    }

    @Test fun anAppHasOnlyOneBrand() {
        val all = brands.flatMap { it.packages }
        assertEquals(all.groupBy { it }.filter { it.value.size > 1 }.keys, emptySet<String>())
    }
}
