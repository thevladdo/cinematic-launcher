package cinematic.launcher

import cinematic.launcher.data.Edition
import cinematic.launcher.data.Ev
import cinematic.launcher.data.Lang
import cinematic.launcher.data.News
import cinematic.launcher.data.Topic
import cinematic.launcher.data.foregroundPerDay
import cinematic.launcher.data.mix
import cinematic.launcher.data.sections
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageTest {
    private val IT = Edition(Lang.IT, "IT"); private val RO = Edition(Lang.RO, "RO")
    private val zone = ZoneId.of("America/New_York")
    private val min = 60_000L
    private fun at(d: Int, h: Int, m: Int) = LocalDateTime.of(2026, 12, d, h, m).atZone(zone).toInstant().toEpochMilli()
    private fun day(d: Int) = LocalDate.of(2026, 12, d)
    private val on = 1; private val off = 2; private val stop = 23; private val screenOff = 16

    @Test fun changingScreenInsideAnAppCountsOnce() {
        val r = foregroundPerDay(listOf(
            Ev(at(5, 20, 0), on, "n", "A"), Ev(at(5, 20, 10), on, "n", "B"), Ev(at(5, 20, 10), off, "n", "A"),
            Ev(at(5, 20, 11), stop, "n", "A"), Ev(at(5, 20, 30), off, "n", "B"), Ev(at(5, 20, 31), stop, "n", "B"),
        ), at(5, 22, 0), zone)
        assertEquals(30 * min, r[day(5)]!!["n"])
    }

    @Test fun midnightSplitsTheFilmBetweenTwoDays() {
        val r = foregroundPerDay(listOf(Ev(at(5, 23, 0), on, "n", "A"), Ev(at(6, 0, 45), off, "n", "A")), at(6, 9, 0), zone)
        assertEquals(60 * min, r[day(5)]!!["n"]); assertEquals(45 * min, r[day(6)]!!["n"])
    }

    @Test fun screenOffStopsTheClockAndRunningAppCountsUntilNow() {
        val r = foregroundPerDay(listOf(
            Ev(at(5, 10, 0), on, "n", "A"), Ev(at(5, 10, 20), screenOff), Ev(at(5, 10, 21), off, "n", "A"), Ev(at(5, 12, 0), on, "p", "A"),
        ), at(5, 12, 5), zone)
        assertEquals(20 * min, r[day(5)]!!["n"]); assertEquals(5 * min, r[day(5)]!!["p"])
    }

    @Test fun nextEpisodeInAnIdenticalScreenKeepsCounting() {
        val r = foregroundPerDay(listOf(
            Ev(at(5, 20, 0), on, "n", "Player"), Ev(at(5, 20, 50), off, "n", "Player"), Ev(at(5, 20, 50) + 100, on, "n", "Player"),
            Ev(at(5, 20, 50) + 900, stop, "n", "Player"), Ev(at(5, 21, 40), off, "n", "Player"),
        ), at(5, 23, 0), zone)
        assertEquals(100 * min - 100, r[day(5)]!!["n"])
    }

    @Test fun crashesAndSuddenRebootsDoNotInflateTheHours() {
        val r = foregroundPerDay(listOf(
            Ev(at(5, 20, 0), on, "n", "A"), Ev(at(5, 20, 30), on, "home", "H"), Ev(at(5, 21, 0), off, "home", "H"),
            Ev(at(5, 21, 0), on, "p", "A"), Ev(at(5, 21, 40), 5, "p"), Ev(at(6, 9, 0), 27), Ev(at(6, 9, 1), on, "home", "H"),
        ), at(6, 10, 0), zone, "home")
        assertEquals(30 * min, r[day(5)]!!["n"]); assertEquals(40 * min, r[day(5)]!!["p"]); assertEquals(null, r[day(6)]!!["p"])
    }

    @Test fun onlyTheRealHomeIsRedirected() {
        assertEquals(true, isStockHome("com.miui.home.launcher.Launcher", "Home"))
        assertEquals(false, isStockHome("com.miui.home.recents.RecentsActivity", ""))
        assertEquals(false, isStockHome("com.miui.home.launcher.Launcher", "App recenti"))
        assertEquals(false, isStockHome("com.miui.home.launcher.Launcher", "Applications récentes"))
        assertEquals(false, isStockHome("android.app.AlertDialog", ""))
    }

    @Test fun twoEditionsShareTheTopicsWithinNineFeeds() {
        assertEquals(listOf(null) + Topic.entries, sections(emptySet(), listOf(IT)).map { it.first })
        assertEquals(listOf(null to IT, null to RO), sections(emptySet(), listOf(IT, RO)).take(2))
        assertEquals(
            listOf(Topic.WORLD to IT, Topic.SPORTS to RO, Topic.WORLD to RO, Topic.SPORTS to IT),
            sections(setOf(Topic.SPORTS, Topic.WORLD), listOf(IT, RO)),
        )
        val all = sections(Topic.entries.toSet(), listOf(IT, RO))
        assertEquals(9, all.size); assertEquals(Topic.entries.toSet(), all.map { it.first }.toSet())
    }

    @Test fun chosenTopicsTakeTurns() {
        fun list(name: String, n: Int) = List(n) { News("$name $it", "Source", "https://example.com", Instant.now(), File("photo")) }
        assertEquals(
            listOf("sport 0", "health 0", "sport 1", "sport 2", "sport 3", "sport 4", "sport 5", "sport 6", "sport 7"),
            mix(listOf(list("sport", 20), list("health", 1), list("sport", 1))).map { it.title }.take(9),
        )
    }
}
