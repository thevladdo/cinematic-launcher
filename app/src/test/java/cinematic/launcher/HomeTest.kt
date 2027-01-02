package cinematic.launcher

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import cinematic.launcher.data.Lang
import cinematic.launcher.data.News
import cinematic.launcher.data.Topic
import cinematic.launcher.data.Update
import cinematic.launcher.ui.Actions
import cinematic.launcher.ui.Bottom
import cinematic.launcher.ui.Home
import cinematic.launcher.ui.Moment
import cinematic.launcher.ui.Scene
import cinematic.launcher.ui.Shelves
import cinematic.launcher.ui.Top
import cinematic.launcher.ui.columns
import cinematic.launcher.ui.seats
import cinematic.launcher.ui.spell
import cinematic.launcher.ui.versus
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val MIN = 60_000L

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w1280dp-h800dp-land-xhdpi")
class HomeTest {
    init { System.setProperty("robolectric.pixelCopyRenderMode", "hardware") }

    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private lateinit var model: Model
    private val opened = ArrayList<String>()
    private val month = YearMonth.now()
    private var presses by mutableIntStateOf(0)
    private var arrivals by mutableIntStateOf(0)
    private var fromLock = true

    private fun app(label: String, pkg: String, argb: Long) = AppEntry(
        pkg, ComponentName(pkg, "$pkg.Main"), label,
        Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888).apply { eraseColor(argb.toInt()) }.asImageBitmap(), Color(argb),
    )

    @Before fun start() {
        model = Model(ApplicationProvider.getApplicationContext<Application>())
        model.welcomed()
        repeat(200) { if (!model.loaded) { Thread.sleep(20); shadowOf(Looper.getMainLooper()).idle() } }
        check(model.loaded) { "the app list did not load" }
        model.apps = listOf(
            app("Calculator", "calc", 0xFFFF8A3D),
            app("Disney+", "com.disney.disneyplus", 0xFF0A3F56), app("HBO Max", "com.wbd.stream", 0xFF4A14A8),
            app("Netflix", "com.netflix.mediaclient", 0xFF101010), app("Prime Video", "com.amazon.avod.thirdpartyclient", 0xFF0F5FC2),
            app("Plex", "com.plexapp.android", 0xFF1E5BD8), app("YouTube", "com.google.android.youtube", 0xFFF4F4F6),
        )
        model.row += listOf(NETFLIX, PRIME, DISNEY, HBO)
        model.months = mapOf(
            month to mapOf(NETFLIX to 327 * MIN + 40_000, PRIME to 182 * MIN + 40_000, DISNEY to 32 * MIN, HBO to 40_000L, "calc" to 900 * MIN),
            month.minusMonths(1) to mapOf(NETFLIX to 200 * MIN, HBO to 156 * MIN, "calc" to 5 * MIN),
        )
        model.days = mapOf(month.atDay(1) to mapOf(NETFLIX to 327 * MIN, PRIME to 182 * MIN), LocalDate.now() to mapOf(DISNEY to 32 * MIN))
        val none = {}
        val act = Actions({ a, _ -> opened += a.pkg; true }, {}, none, none, none, none, none, none, none, none, {}, none, none)
        ui.mainClock.autoAdvance = false
        ui.setContent {
            BoxWithConstraints {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 1920f)) { Home(model, false, arrivals, fromLock, presses, act) }
            }
        }
        ui.mainClock.advanceTimeBy(4_500)
    }

    private fun settle(ms: Long = 2_000) { ui.waitForIdle(); ui.mainClock.advanceTimeBy(ms); ui.waitForIdle() }
    private fun px(u: Float) = u * 2560 / 1920
    /** Robolectric does not draw on its own: without this, errors in the draw phase go unnoticed. */
    private fun draw() {
        val v = ui.activity.window.decorView
        var result = -1
        // PixelCopy goes through hardware rendering, which the shader backgrounds require.
        ui.runOnUiThread {
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(ui.activity.window, b, { result = it }, Handler(Looper.getMainLooper()))
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(PixelCopy.SUCCESS, result)
    }
    private fun left(card: String) = ui.onNodeWithContentDescription(card).fetchSemanticsNode().positionInRoot.x * 1920 / 2560
    private fun right(card: String) = ui.onNodeWithContentDescription(card).fetchSemanticsNode().layoutInfo.coordinates
        .let { it.localToRoot(Offset(it.size.width.toFloat(), 0f)).x } * 1920 / 2560

    @Test fun chartShowsOnlyRowAppsWatchedAtLeastOneMinute() {
        ui.onNodeWithText("3 h 2 min").assertIsDisplayed()
        ui.onNodeWithText("40 s").assertDoesNotExist()
        ui.onNodeWithText("0 min").assertDoesNotExist()
        ui.onNodeWithText("15 h 0 min").assertDoesNotExist()
        ui.onNodeWithContentDescription("9 h 1 min", substring = true).assertIsDisplayed()
        ui.onNodeWithText("3 h 5 min more", substring = true).assertIsDisplayed()
    }

    @Test fun tapOnTheTotalOpensTheHistoryAndAMonthTakesTheStage() {
        val before = month.minusMonths(1)
        ui.onNodeWithText("3 h 5 min more", substring = true).performClick(); settle(3_000); draw()
        ui.onNodeWithText("Close").assertIsDisplayed()
        ui.onNodeWithContentDescription("${before.year}, 5 h 56 min", substring = true).performClick(); settle()
        ui.onNodeWithText("2 h 36 min").assertIsDisplayed()
        ui.onNodeWithText("You took 12 seats in", substring = true).assertIsDisplayed()
        ui.onNodeWithText("5 hours, 56 minutes").assertIsDisplayed()
        ui.onRoot().performTouchInput { down(Offset(px(960f), px(1000f))); repeat(12) { moveBy(Offset(0f, -px(45f)), 16) }; up() }; settle()
        ui.onNodeWithText("What shall we open?").assertDoesNotExist()
        ui.onNodeWithText("Close").performClick(); settle()
        ui.onNodeWithText("Close").assertDoesNotExist()
    }

    @Test fun automaticOrderFollowsTheHoursAndManualComesBack() {
        val mine = listOf(HBO, DISNEY, PRIME, NETFLIX)
        model.row.clear(); model.row += mine; model.saveRow()
        model.months = emptyMap(); model.order(byHours = true); settle()
        assertEquals("without hours the saved order stays", mine, model.row.toList())

        model.months = mapOf(month to mapOf(DISNEY to 90 * MIN, NETFLIX to 30 * MIN, PRIME to 40_000L), month.minusMonths(1) to mapOf(PRIME to 500 * MIN))
        model.arrange(); settle()
        assertEquals(listOf(DISNEY, NETFLIX, PRIME, HBO), model.row.toList())
        assertRowAligned()

        // With automatic order a long press only serves to remove apps: dragging moves nothing.
        ui.onNodeWithContentDescription("Netflix").performTouchInput { down(center) }; settle(700)
        ui.onNodeWithContentDescription("Netflix").performTouchInput { repeat(20) { moveBy(Offset(px(30f), 0f), 16) }; up() }; settle()
        assertEquals(listOf(DISNEY, NETFLIX, PRIME, HBO), model.row.toList())
        assertRowAligned()

        model.toggleRow(DISNEY); model.toggleRow(DISNEY)
        assertEquals("added back, it goes where the hours say", listOf(DISNEY, NETFLIX, PRIME, HBO), model.row.toList())
        model.order(byHours = false); settle()
        assertEquals(listOf(HBO, PRIME, NETFLIX, DISNEY), model.row.toList())
        assertRowAligned()
    }

    @Test fun afterAnAutomaticReorderTheMostWatchedIsInFront() {
        model.saveRow(); model.order(byHours = true); settle()
        ui.onNodeWithContentDescription("Netflix").performTouchInput { swipeLeft() }; settle()
        assertTrue(left("Netflix") < 0)
        model.months = mapOf(month to mapOf(HBO to 900 * MIN)); model.arrange(); settle(3_000)
        assertEquals(HBO, model.row.first()); assertEquals(200f, left("HBO Max"), 1f); assertRowAligned()
    }

    private fun saved() = Model(ApplicationProvider.getApplicationContext<Application>())

    @Test fun everyBackgroundIsDrawnAndTheChoiceIsKept() {
        for (s in Scene.entries - Scene.PHOTO) {
            ui.onNodeWithContentDescription("Settings").performClick(); settle(); draw()
            ui.onNodeWithText("Change background").performClick(); settle(); draw()
            ui.onNodeWithText(ui.activity.getString(s.label)).performClick(); settle(); draw()
            if (s != Scene.PRISM) { assertNotEquals("only looking at it", s, saved().scene); ui.onNodeWithText("Use this background").performClick(); settle() }
            assertEquals(s, saved().scene)
            presses++; settle(); draw()
        }
    }

    @Test fun aFixedLightStaysUntilTheDayIsPickedAgain() {
        ui.onNodeWithContentDescription("Settings").performClick(); settle()
        ui.onNodeWithText("Change background").performClick(); settle()
        ui.onNodeWithText("Satin").performClick(); settle()
        ui.onNodeWithText("Always the same").performClick(); settle(); draw()
        ui.onNodeWithText("Afternoon").performClick(); settle(); draw()
        assertEquals(null, saved().fixed)
        ui.onNodeWithText("Use this background").performClick(); settle()
        assertEquals(Moment.AFTERNOON, saved().fixed)
        ui.onNodeWithText("Satin").performClick(); settle()
        ui.onNodeWithText("Use this background").assertDoesNotExist()
        ui.onNodeWithText("Follows the day").performClick(); settle()
        ui.onNodeWithText("Use this background").performClick(); settle()
        assertEquals(null, saved().fixed)
        ui.onNodeWithText("Your photo").assertDoesNotExist()
        ui.onNodeWithText("Add a photo").assertIsDisplayed()
    }

    private fun battery(level: Int, plugged: Int = 0, present: Boolean = true) {
        @Suppress("DEPRECATION")
        ui.activity.sendStickyBroadcast(
            Intent(Intent.ACTION_BATTERY_CHANGED).putExtra(BatteryManager.EXTRA_LEVEL, level).putExtra(BatteryManager.EXTRA_SCALE, 200)
                .putExtra(BatteryManager.EXTRA_PLUGGED, plugged).putExtra(BatteryManager.EXTRA_PRESENT, present),
        )
        shadowOf(Looper.getMainLooper()).idle(); settle(); draw()
    }

    @Test fun theRingFollowsTheBattery() {
        battery(84); ui.onNodeWithContentDescription("Battery at 42%").assertIsDisplayed()
        battery(86, plugged = BatteryManager.BATTERY_PLUGGED_USB); ui.onNodeWithContentDescription("Battery at 43%, charging").assertIsDisplayed()
        battery(0, present = false); ui.onNodeWithContentDescription("Battery at", substring = true).assertDoesNotExist()
    }

    @Test fun newsChoicesWaitForNewsAtTheTop() {
        model.dress(Top.LINE)
        ui.onNodeWithContentDescription("Settings").performClick(); settle(); draw()
        ui.onNodeWithText("Custom").assertDoesNotExist()
        ui.onNodeWithText("Change it").performClick(); settle(); draw()
        ui.onNodeWithText("News and weather").performClick(); settle()
        ui.onNodeWithContentDescription("Back").performClick(); settle(); draw()
        ui.onNodeWithText("Change it").assertDoesNotExist()
        ui.onNodeWithText("Custom").assertExists()
    }

    @Test fun aPhotoBecomesTheBackgroundAndSurvivesARestart() {
        ui.onNodeWithContentDescription("Settings").performClick(); settle()
        ui.onNodeWithText("Change background").performClick(); settle()
        val file = File(ui.activity.cacheDir, "white.png")
        file.outputStream().use { Bitmap.createBitmap(400, 250, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) }.compress(Bitmap.CompressFormat.PNG, 100, it) }
        model.hang(Uri.fromFile(file))
        repeat(200) { if (model.photo == null) { Thread.sleep(20); shadowOf(Looper.getMainLooper()).idle() } }
        settle(); draw()
        ui.onNodeWithText("Use this background").performClick(); settle(); draw()
        ui.onNodeWithText("Edit").assertIsDisplayed()
        assertEquals(Scene.PHOTO, saved().scene)
        assertTrue(saved().photo!!.length() > 0)
    }

    @Test fun everyTopAndBottomIsDrawnWithAndWithoutData() {
        for (empty in listOf(false, true)) {
            if (empty) { model.months = emptyMap(); model.days = emptyMap() }
            for (i in Bottom.entries.indices) { model.dress(Bottom.entries[i]); model.dress(Top.entries[i % Top.entries.size]); settle(); draw() }
        }
        assertEquals(Bottom.COLUMNS, saved().bottom)
    }

    @Test fun theFirstStartOpensOnTheLanguage() {
        model.welcoming = true; settle(4_000); draw()
        ui.onNodeWithContentDescription("Next").performClick(); settle(); draw()
        ui.onNodeWithText("English").assertIsSelected()
        ui.onNodeWithText("Français").assertIsNotSelected().performClick(); settle(); draw()
        assertEquals(Lang.FR, saved().language)
        ui.onNodeWithText("Landscape").assertIsSelected()
        model.speak(null)
    }

    @Test fun theFirstStartGoesThroughEveryChoiceOnce() {
        ApplicationProvider.getApplicationContext<Application>().getSharedPreferences("launcher", 0).edit().remove("welcomed").commit()
        model.welcoming = true; settle(4_000); draw()
        ui.onNodeWithContentDescription("Next").performClick(); settle()
        ui.onNodeWithText("English").performClick(); settle(); draw()
        assertTrue("the screen turns with the tablet until the orientation is chosen", model.turning)
        ui.onNodeWithText("Portrait").performClick(); settle(); draw()
        ui.onNodeWithText("Landscape").performClick(); settle()
        ui.onNodeWithText("Next").performClick(); settle(); draw()
        assertEquals(false to false, model.turning to saved().tall)
        ui.onNodeWithText("Let’s start").performClick(); settle(); draw()
        ui.onNodeWithText("Poster").performClick(); settle(); draw()
        ui.onNodeWithText("Next").performClick(); settle()
        ui.onNodeWithText("Reel").performClick(); settle(); draw()
        ui.onNodeWithText("Next").performClick(); settle(); draw()
        ui.onNodeWithText("Ribbed").performClick(); settle(); draw()
        ui.onNodeWithText("Next").assertDoesNotExist()
        ui.onNodeWithText("Use this background").performClick(); settle()
        ui.onNodeWithText("Next").performClick(); settle()
        ui.onNodeWithText("Classic").performClick(); settle(); draw()
        ui.onNodeWithText("Next").performClick(); settle(); draw()
        ui.onNodeWithText("Default Home").assertExists()
        ui.onNodeWithText("Done").performClick(); settle(4_500)
        ui.onNodeWithText("Classic").assertDoesNotExist()
        saved().run { assertEquals(listOf(Top.POSTER, Bottom.REEL, Scene.REEDS, Shelves.CLASSIC, false), listOf(top, bottom, scene, shelves, welcoming)) }
    }

    @Test fun theHistoryOpensFromTheFirstMonthWithHours() {
        model.months = mapOf(month to mapOf(NETFLIX to MIN)); model.days = mapOf(month.atDay(1) to mapOf(NETFLIX to MIN)); settle(); draw()
        ui.onNodeWithText("See the history").performClick(); settle(); draw()
        ui.onNodeWithText("There’s only one month", substring = true).assertIsDisplayed()
        ui.onNodeWithText("Close").performClick(); settle()
        model.months = emptyMap(); model.days = emptyMap(); settle(); draw()
        ui.onNodeWithText("See the history").assertDoesNotExist()
        ui.onNodeWithText("No films yet", substring = true).assertIsDisplayed()
        ui.onNodeWithContentDescription("No days with films").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "it-rIT") fun italianComparisonsAgreeWithTheMonth() {
        val res = ui.activity.resources
        assertEquals("3 h 5 min in più rispetto a novembre", res.versus(541 * MIN, 356 * MIN, YearMonth.of(2026, 11)))
        assertEquals("20 min in meno rispetto ad agosto", res.versus(10 * MIN, 30 * MIN, YearMonth.of(2026, 8)))
        assertEquals("Come a novembre", res.versus(30 * MIN, 30 * MIN + 900, YearMonth.of(2026, 11)))
        assertEquals("Non hai occupato poltrone a novembre", res.seats(0, "novembre"))
        assertEquals("Hai occupato una poltrona ad agosto", res.seats(1, "agosto"))
        assertEquals("Hai occupato 55 poltrone a dicembre", res.seats(55, "dicembre"))
        assertEquals("41 ore e 25 minuti", res.spell((41 * 60 + 25) * MIN))
        assertEquals("13 ore", res.spell(13 * 60 * MIN))
    }

    @Test fun swipeMovesFocusAndHomeReturnsToTheFirst() {
        ui.onRoot().performTouchInput {
            down(Offset(px(1100f), px(650f))); repeat(10) { moveBy(Offset(-px(30f), 0f), 16) }; up()
        }
        settle()
        assertEquals(200f, left("Prime Video"), 1f)
        assertEquals("Netflix still shows from under the rail", 176f, right("Netflix"), 1f)
        draw()
        presses++; settle()
        assertEquals(200f, left("Netflix"), 1f)
    }

    @Test fun tapOnThePassedCardBringsItBackWithoutOpeningIt() {
        ui.onRoot().performTouchInput {
            down(Offset(px(1100f), px(650f))); repeat(10) { moveBy(Offset(-px(30f), 0f), 16) }; up()
        }
        settle()
        ui.onRoot().performTouchInput { click(Offset(px(155f), px(650f))) }; settle()
        assertEquals(200f, left("Netflix"), 1f)
        assertTrue(opened.isEmpty())
    }

    @Test fun longPressAndDragReordersAndMinusRemoves() {
        ui.onRoot().performTouchInput { down(Offset(px(400f), px(650f))) }
        settle(700)
        ui.onRoot().performTouchInput { repeat(20) { moveBy(Offset(px(27f), 0f), 16) } }
        settle(400)
        ui.onRoot().performTouchInput { up() }
        settle()
        assertEquals(listOf(PRIME, NETFLIX, DISNEY, HBO), model.row.toList())
        assertTrue(opened.isEmpty())
        ui.onNodeWithText("Done").assertIsDisplayed()
        ui.onNodeWithContentDescription("Prime Video").performTouchInput { click(Offset(2f, 2f)) }; settle()
        assertEquals(listOf(NETFLIX, DISNEY, HBO), model.row.toList())
        ui.onNodeWithText("Done").performClick(); settle()
        ui.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test fun longPressWithoutMovingLeavesTheCardInPlace() {
        ui.onRoot().performTouchInput { down(Offset(px(400f), px(650f))) }
        settle(700)
        ui.onRoot().performTouchInput { up() }; settle()
        ui.onNodeWithText("Done").assertIsDisplayed()
        assertRowAligned()
    }

    @Test fun cardDroppedNearTheEdgeSettlesInItsSlot() {
        ui.onRoot().performTouchInput { down(Offset(px(400f), px(650f))) }
        settle(700)
        ui.onRoot().performTouchInput { repeat(50) { moveBy(Offset(px(28f), 0f), 16) } }
        settle(400)
        ui.onRoot().performTouchInput { up() }; settle(3_000)
        assertRowAligned()
    }

    private fun assertRowAligned() {
        val x = model.row.map { left(model.app(it)!!.label) }
        val f = x.indexOfFirst { abs(it - 200) < 1 }
        assertTrue("no card in front: $x", f >= 0)
        x.forEachIndexed { i, at -> assertEquals("$x", if (i <= f) 200f - 444 * (f - i) else 704f + 444 * (i - f - 1), at, 1f) }
    }

    private fun openDrawer() { ui.onNodeWithContentDescription("All apps").performClick(); settle() }
    private fun comeBack() { fromLock = false; arrivals++; settle() }

    @Test fun comingBackFromAnAppShowsTheHomeNotTheDrawer() {
        openDrawer()
        ui.onNodeWithText("Calculator").performClick(); settle(300)
        comeBack()
        ui.onNodeWithText("Calculator").assertDoesNotExist()
    }

    @Test fun anOldLaunchDoesNotInterruptANewOne() {
        ui.onNodeWithContentDescription("Prime Video").performClick(); settle(700)
        comeBack()
        ui.onNodeWithContentDescription("Disney+").performClick(); settle(600)
        assertEquals(listOf(PRIME, DISNEY), opened)
        ui.onNodeWithContentDescription("Netflix").performClick(); settle(600)
        assertEquals(listOf(PRIME, DISNEY), opened)
    }

    @Test fun aSlowPullNeverLeavesTheDrawerHalfOpen() {
        openDrawer()
        ui.onNodeWithContentDescription("Settings").assertDoesNotExist() // A screen reader must not reach the Home below.
        val top = ui.onNodeWithText("What shall we open?").fetchSemanticsNode().positionInRoot.y
        ui.onRoot().performTouchInput { down(Offset(px(900f), px(700f))); repeat(10) { moveBy(Offset(0f, px(9f)), 60) }; up() }
        settle()
        assertEquals(top, ui.onNodeWithText("What shall we open?").fetchSemanticsNode().positionInRoot.y, 1f)
    }

    @Test fun backClosesTheAppMenuBeforeTheDrawer() {
        openDrawer()
        ui.onNodeWithText("Calculator").performTouchInput { longClick() }; settle()
        ui.onNodeWithText("App info").assertIsDisplayed()
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; settle()
        ui.onNodeWithText("App info").assertDoesNotExist()
        ui.onNodeWithText("Calculator").assertIsDisplayed()
    }

    @Test fun theIndexLetsGoWhenTheAppListChanges() {
        model.dress(Shelves.CLASSIC); openDrawer()
        ui.onRoot().performTouchInput { down(Offset(px(254f), px(668f))) }; settle(300)
        model.apps = model.apps.drop(1); settle(300)
        ui.onRoot().performTouchInput { up() }; settle()
        ('A'..'Z').forEach { l -> ui.onAllNodesWithText("$l").assertCountEquals(1) }
    }

    @Test fun disabledAppsLeaveNoGapInTheRow() {
        model.fill(model.apps.filter { it.pkg != PRIME }); settle()
        assertEquals(listOf(NETFLIX, DISNEY, HBO), model.row.toList())
        assertRowAligned()
        model.fill(emptyList()); settle(); draw()
        ui.onNodeWithText("Add app").assertIsDisplayed()
    }

    @Test fun randomTouchesNeverBreakTheHome() {
        val all = model.apps
        for (seed in 1..SEEDS) {
            val r = Random(seed)
            fun at() = Offset(r.nextFloat() * 2559, r.nextFloat() * 1599)
            val log = ArrayList<String>()
            try {
                repeat(40) {
                    val kind = r.nextInt(14); log += "$kind"
                    when (kind) {
                        0, 1, 2 -> ui.onRoot().performTouchInput { click(at()) }
                        3, 4 -> ui.onRoot().performTouchInput { swipe(at(), at(), 40L + r.nextInt(400)) }
                        5 -> {
                            val dx = px(r.nextInt(-60, 60).toFloat())
                            ui.onRoot().performTouchInput { down(Offset(r.nextFloat() * 2559, px(650f))) }; settle(600)
                            ui.onRoot().performTouchInput { repeat(20) { moveBy(Offset(dx, 0f), 16) } }; settle(r.nextLong(600))
                            ui.onRoot().performTouchInput { if (r.nextInt(4) == 0) cancel() else up() }; settle(4_000)
                            val covered = listOf("What shall we open?", "Close").any { ui.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
                            if (!covered && model.row.isNotEmpty()) assertRowAligned()
                        }
                        6 -> presses++
                        7 -> comeBack()
                        8 -> ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
                        9 -> model.fill(all.filter { r.nextInt(5) > 0 })
                        10 -> {
                            model.days = List(month.lengthOfMonth()) { d -> month.atDay(d + 1) to model.row.associateWith { r.nextLong(200) * MIN } }.filter { r.nextBoolean() }.toMap()
                            model.months = if (r.nextBoolean()) null else mapOf(month to model.row.associateWith { r.nextLong(400) * MIN })
                        }
                        13 -> {
                            model.paint(Scene.entries.random(r)); model.light(Moment.entries.randomOrNull(r).takeIf { r.nextBoolean() })
                            model.dress(Top.entries.random(r)); model.dress(Bottom.entries.random(r)); model.dress(Shelves.entries.random(r))
                        }
                        12 -> { model.saveRow(); model.order(byHours = r.nextBoolean()) }
                        11 -> ui.onRoot().performTouchInput { swipe(Offset(px(960f), px(1000f)), Offset(px(960f), px(300f)), 200) }
                    }
                    settle(16L + r.nextInt(500))
                    if (it % 8 == 0) draw()
                }
                model.fill(all); presses++; settle(4_000); draw()
                ui.onNodeWithText("What shall we open?").assertDoesNotExist()
                ui.onNodeWithText("Close").assertDoesNotExist()
                ui.onNodeWithText("Done").assertDoesNotExist()
                if (model.row.isNotEmpty()) assertRowAligned()
                model.row.clear(); model.row += listOf(NETFLIX, PRIME, DISNEY, HBO); settle()
            } catch (t: Throwable) { throw AssertionError("seed $seed, actions $log", t) }
        }
    }

    @Test fun anAppTurnedBackOnReturnsToItsPlace() {
        val all = model.apps
        model.saveRow()
        model.fill(all.filter { it.pkg != PRIME }); model.fill(all)
        assertEquals(listOf(NETFLIX, PRIME, DISNEY, HBO), model.row.toList())

        // Editing the row while the app is disabled must not make the row forget it.
        model.fill(all.filter { it.pkg != PRIME }); model.toggleRow(HBO); model.fill(all)
        assertEquals(setOf(NETFLIX, PRIME, DISNEY), model.row.toSet())
    }

    @Test fun pullingTheDrawerAllTheWayDownForgetsThePicking() {
        model.row.clear(); settle()
        ui.onNodeWithText("Add app").performClick(); settle()
        ui.onNodeWithText("Which app shall we put on Home?").assertIsDisplayed()
        ui.onRoot().performTouchInput { down(Offset(px(960f), px(110f))); repeat(20) { moveBy(Offset(0f, px(70f)), 16) }; up() }; settle()
        ui.onNodeWithText("What shall we open?").assertDoesNotExist()
        openDrawer()
        ui.onNodeWithText("Which app shall we put on Home?").assertDoesNotExist()
    }

    @Test fun theKeyboardGoKeyNeedsASearch() {
        openDrawer()
        ui.onNode(hasSetTextAction()).performClick(); settle(300)
        ui.onNode(hasSetTextAction()).performImeAction(); settle()
        assertEquals(emptyList<String>(), opened)
        ui.onNode(hasSetTextAction()).performTextInput("ple"); settle(300)
        ui.onNode(hasSetTextAction()).performImeAction(); settle()
        assertEquals(listOf("com.plexapp.android"), opened)
    }

    @Test fun theDrawerAndTheHistoryStartOverEveryTime() {
        openDrawer()
        ui.onNode(hasSetTextAction()).performClick(); ui.onNode(hasSetTextAction()).performTextInput("ple"); settle()
        presses++; settle()
        openDrawer(); draw()
        ui.onNodeWithText("What shall we open?").assertIsDisplayed()
        ui.onNode(hasSetTextAction()).assertIsNotFocused()
        ui.onNodeWithText("Calculator").assertIsDisplayed()
        presses++; settle()
        repeat(2) {
            ui.onNodeWithText("3 h 5 min more", substring = true).performClick(); settle(3_000)
            ui.onNodeWithText("9 hours, 1 minute", substring = true).assertIsDisplayed()
            ui.onNodeWithContentDescription("5 h 56 min", substring = true).performClick(); settle()
            ui.onNodeWithText("You took 12 seats in", substring = true).assertIsDisplayed()
            ui.onNodeWithText("Close").performClick(); settle()
        }
    }

    @Test fun anUpdateLightsTheGear() {
        ui.onNodeWithContentDescription("Settings").assertIsDisplayed()
        model.update = Update("9.0", "", "", ""); model.updating = Updating.FOUND; settle(); draw()
        ui.onNodeWithContentDescription("Settings, there’s an update").performClick(); settle(); draw()
        ui.onNodeWithText("Update").assertIsDisplayed()
    }

    @Test fun openingANewsTeachesAndTheProfileCanBeCleared() {
        model.dress(Top.PANELS)
        model.news = listOf(News("Ferrari on track", "Source", "https://example.com/1", Instant.now(), File("none"), Topic.SPORTS)); settle()
        ui.onNodeWithText("Ferrari on track").performClick(); settle()
        assertEquals(1.0, model.taste.topics["SPORTS"]!!, .001)
        ui.onNodeWithContentDescription("Settings").performClick(); settle()
        ui.onNodeWithText("Reset").performClick(); settle()
        assertEquals("the first tap asks to confirm", 1.0, model.taste.opened, .001)
        ui.onNodeWithText("Sure?").performClick(); settle()
        assertEquals(0.0, model.taste.opened, .0)
        ui.onNodeWithText("Sure?").assertDoesNotExist()
    }

    @Test fun fewerNewsWhileOnTheLastPageDoNotCrash() {
        fun news(n: Int) = List(n) { News("Title $it", "Source", "https://example.com/$it", Instant.now(), File("none-$it")) }
        model.dress(Top.PANELS); model.news = news(15); settle()
        repeat(2) { ui.onRoot().performTouchInput { swipe(Offset(px(1300f), px(300f)), Offset(px(700f), px(300f)), 120) }; settle() }
        ui.onNodeWithText("Title 6").assertIsDisplayed()
        model.news = news(2); settle(); draw()
        ui.onNodeWithText("Title 0").assertIsDisplayed()
        model.news = emptyList(); settle(); draw()
    }

    @Test fun swipeUpOpensTheDrawerAndHomeClosesIt() {
        ui.onRoot().performTouchInput { down(Offset(px(960f), px(1000f))); repeat(12) { moveBy(Offset(0f, -px(45f)), 16) }; up() }
        settle()
        ui.onNodeWithText("Calculator").assertIsDisplayed()
        ui.onNodeWithText("Calculator").performClick(); settle()
        assertEquals(listOf("calc"), opened)
        presses++; settle()
        ui.onNodeWithText("Calculator").assertDoesNotExist()
    }

    private companion object {
        const val SEEDS = 6
        const val NETFLIX = "com.netflix.mediaclient"; const val PRIME = "com.amazon.avod.thirdpartyclient"
        const val DISNEY = "com.disney.disneyplus"; const val HBO = "com.wbd.stream"
    }

    @Test @Config(qualifiers = "en-rUS-w800dp-h1280dp-port-xhdpi") fun uprightFilmsTakeTwoRowsOnlyWhenTheRestLeavesRoom() {
        val films = model.apps.filter { it.pkg in listOf(NETFLIX, PRIME, DISNEY, HBO) }
        fun others(n: Int) = List(n) { app("App $it", "app$it", 0xFF808080) }
        fun rows(apps: List<AppEntry>): Int {
            model.apps = apps; ui.mainClock.advanceTimeBy(2_500); ui.waitForIdle()
            return films.filter { it in apps }.map { a -> ui.onAllNodes(hasContentDescription(a.label)).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top }.filterNotNull().distinct().size
        }
        // Without cards on the Home, only the drawer has these names.
        model.row.clear(); openDrawer()
        assertEquals("four films", 2, rows(films + others(24)))
        assertEquals("three films", 1, rows(films.take(3) + others(24)))
        assertEquals("more than four rows of other apps", 1, rows(films + others(25)))
    }

    @Test fun theLegendHasAtMostThreeAppsInAColumn() {
        assertEquals(listOf(listOf(3), listOf(2, 2), listOf(3, 2), listOf(3, 3)), (3..6).map { n -> columns(List(n) { it }).map { it.size } })
    }
}
