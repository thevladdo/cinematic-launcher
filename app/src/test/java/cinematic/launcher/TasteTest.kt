package cinematic.launcher

import cinematic.launcher.data.News
import cinematic.launcher.data.SHOWN
import cinematic.launcher.data.Taste
import cinematic.launcher.data.Topic
import cinematic.launcher.data.aboutFilms
import cinematic.launcher.data.choose
import cinematic.launcher.data.keywords
import java.io.File
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TasteTest {
    private val now = Instant.parse("2026-12-26T20:00:00Z")
    private fun news(title: String, topic: Topic? = null, hours: Long = 1) =
        News(title, "Source", "https://example.com/$title", now.minus(Duration.ofHours(hours)), File("photo"), topic)
    private fun many(topic: Topic, n: Int = 30) = List(n) { news("${topic.name.lowercase()}$it chapter$it", topic) }
    private fun Taste.open(vararg n: News) = n.fold(this) { t, x -> t.after(x, now.toEpochMilli()) }

    private val sport = many(Topic.SPORTS)
    private val health = many(Topic.HEALTH)
    private val base = health + sport

    @Test fun withoutClicksTheOrderIsTheOneOfGoogle() = assertEquals(base.take(SHOWN), choose(base, base, Taste(), now))

    @Test fun openedTopicsRiseLittleByLittleAndNeverTakeEverything() {
        fun sports(clicks: Int) = choose(base, base, Taste().open(*many(Topic.SPORTS, 90).drop(30).take(clicks).toTypedArray()), now)
            .count { it.topic == Topic.SPORTS }
        assertTrue("a single click barely shows", sports(1) in 1..2)
        assertTrue(sports(10) in 5..8)
        assertTrue("a third stays with Google", sports(60) in 8..SHOWN * 2 / 3)
    }

    @Test fun wordsCountEvenWhenTheTopicIsUnknown() {
        val ferrari = news("Ferrari ready for the new F1 season")
        val taste = Taste().open(news("Ferrari unveils its car"), news("Ferrari, the drivers speak"), news("F1 market"))
        assertEquals(ferrari, choose(health + ferrari, health + ferrari, taste, now).first())
        assertEquals(setOf("ferrari", "ready", "season", "f1"), keywords(ferrari.title))
    }

    @Test fun readNewsDoNotComeBackNotEvenFromAnotherSource() {
        val read = news("Late Carter goal wins the derby", Topic.SPORTS)
        val same = news("Derby, Carter scores: who’s the striker", Topic.SPORTS)
        val got = choose(listOf(read, same) + base, listOf(read, same) + base, Taste().open(read), now)
        assertFalse(read in got); assertFalse(same in got)
        assertEquals("opening it again does not count twice", 1.0, Taste().open(read, read).opened, .001)
    }

    @Test fun oldNewsAndOldTastesFade() {
        val taste = Taste().open(news("Ferrari on track", Topic.SPORTS), news("Ferrari in the pits", Topic.SPORTS))
        val (old, fresh) = news("Ferrari then", Topic.SPORTS, 90) to news("Ferrari now", Topic.SPORTS, 1)
        assertEquals(fresh, choose(health, health + old + fresh, taste, now).first())
        assertEquals(1.0, taste.aged(now.plus(Duration.ofDays(14)).toEpochMilli()).opened, .001)
        assertTrue(taste.aged(now.plus(Duration.ofDays(120)).toEpochMilli()).words.isEmpty())
    }

    @Test fun tastesSurviveARestartAndABrokenFile() {
        val file = File.createTempFile("taste", ".json").apply { deleteOnExit() }
        val taste = Taste().open(news("Ferrari “first” in F1", Topic.SPORTS))
        taste.save(file); assertEquals(taste, Taste.load(file))
        file.writeText("{broken"); assertEquals(Taste(), Taste.load(file))
    }

    @Test fun fewNewsAreAllShownOnce() {
        val two = listOf(news("Only one"), news("Only two"))
        assertEquals(two, choose(two, two + two, Taste(), now))
    }

    @Test fun talkAboutFilmsLeavesTelevisionOut() {
        fun about(vararg titles: String) = aboutFilms(titles.map { News(it, "Source", "https://example.com", Instant.now(), File("none")) }).map { it.title }
        assertEquals(
            listOf("16 film da vedere al cinema a gennaio", "Werwulf non va per il sottile"),
            about(
                "Stasera in TV: i film da non perdere di sabato 2 gennaio 2027", "Werwulf non va per il sottile",
                "10 film in streaming da non perdere a gennaio", "Prime Video, tutte le nuove serie e i film in uscita", "16 film da vedere al cinema a gennaio",
            ),
        )
        assertEquals(emptyList<String>(), about("„Ultima vară”, un nou serial turcesc", "“Sunny Dancer”, sur HBO Max : un joli film", "The MCU Movie Is a Streaming Hit"))
    }
}
