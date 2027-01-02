package cinematic.launcher

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import cinematic.launcher.data.Day
import cinematic.launcher.data.News
import cinematic.launcher.data.Release
import cinematic.launcher.data.Source
import cinematic.launcher.data.Update
import cinematic.launcher.data.Weather
import cinematic.launcher.ui.Actions
import cinematic.launcher.ui.Bottom
import cinematic.launcher.ui.Home
import cinematic.launcher.ui.Look
import cinematic.launcher.ui.Top
import cinematic.launcher.ui.label
import cinematic.launcher.ui.versus
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** No text on the Home may be cut off, in any language and at the largest text size. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LanguageTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val cut = LinkedHashSet<String>()
    private var presses by mutableIntStateOf(0)
    private var shown by mutableStateOf<Model?>(null)

    private fun settle(ms: Long = 2_500) { ui.waitForIdle(); ui.mainClock.advanceTimeBy(ms); ui.waitForIdle() }
    private fun s(id: Int) = ui.activity.getString(id)

    private fun look(where: String) {
        settle()
        val texts = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue(texts.size > 10)
        for (n in texts) {
            val out = ArrayList<TextLayoutResult>()
            n.config[SemanticsActions.GetTextLayoutResult].action!!(out)
            out.filter { t -> (0 until t.lineCount).any(t::isLineEllipsized) || t.size.height < t.multiParagraph.height - 1 }.forEach { cut += "$where: ${it.layoutInput.text}" }
        }
    }

    private fun lines(text: String): Int {
        val out = ArrayList<TextLayoutResult>()
        ui.onNodeWithText(text, substring = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out.single().lineCount
    }

    private fun check(tall: Boolean = false) {
        val wide = if (tall) 1200f else 1920f
        val model = Model(ApplicationProvider.getApplicationContext())
        repeat(200) { if (!model.loaded) { Thread.sleep(20); shadowOf(Looper.getMainLooper()).idle() } }
        val icon = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888).asImageBitmap()
        model.apps = listOf("Calc" to "calc", "Netflix" to "com.netflix.mediaclient", "Plex" to "com.plexapp.android").map { (n, p) -> AppEntry(p, ComponentName(p, "$p.Main"), n, icon, Color.Red) }
        model.row += listOf("com.netflix.mediaclient", "com.plexapp.android")
        val none = {}
        ui.mainClock.autoAdvance = false
        ui.setContent {
            BoxWithConstraints {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / wide, MAX_TEXT)) {
                    Home(shown ?: model, false, 0, true, presses, Actions({ _, _ -> true }, {}, none, none, none, none, none, none, none, none, {}, none, none))
                }
            }
        }
        settle(4_500)
        ui.onNodeWithContentDescription(s(R.string.next)).performClick(); look("languages of the app")
        ui.onNodeWithText(model.own.label()).performClick(); look("orientation")
        ui.onNodeWithText(s(if (tall) R.string.orientation_tall else R.string.orientation_wide)).performClick(); look("orientation chosen")
        ui.onNodeWithText(s(R.string.next)).performClick(); look("welcome")
        ui.onNodeWithText(s(R.string.welcome_start)).performClick()
        for (l in Look.entries - Look.ACCESS) {
            look("welcome, $l")
            if (l == Look.BACKGROUND) {
                ui.onNodeWithText(s(R.string.prism)).performClick(); look("background")
                ui.onNodeWithText(s(R.string.light_fixed)).performClick(); look("fixed light")
                ui.onNodeWithText(s(R.string.light_day)).performClick(); look("background in use")
                ui.onNodeWithText(s(R.string.back)).performClick(); settle()
            }
            ui.onNodeWithText(s(R.string.next)).performClick()
        }
        look("welcome, permissions")
        ui.onNodeWithText(s(R.string.done)).performClick()
        settle(4_500); look("first start")
        model.dress(Top.PANELS); model.dress(Bottom.COLUMNS); look("news and weather, empty")
        val month = YearMonth.now()
        val longest = YearMonth.of(month.year - 1, 9)
        model.months = emptyMap(); model.weather = Weather("", -10, 2, true, List(4) { Day(LocalDate.now().plusDays(it + 1L), 61, 15, -10) })
        look("empty month")
        val long = List(3) { "a very long title ".repeat(12) + it }
        model.news = long.map { News(it, "Source", "https://example.com/$it", Instant.now(), File("none")) }
        look("news")
        assertTrue("the check misses texts that are cut off", long.all { "news: $it" in cut })
        cut -= long.map { "news: $it" }.toSet(); model.news = emptyList()
        model.months = mapOf(month to mapOf("com.plexapp.android" to 5_999 * 60_000L), month.minusMonths(1) to mapOf("com.plexapp.android" to 60_000L), longest to mapOf("com.plexapp.android" to 9_999 * 60_000L))
        look("home")
        val release = Release(1, "The House of the Dragon", "HBO Max", LocalDate.now(), 2, 3, 90, "")
        for (first in listOf(1 to 1, 2 to 1, 2 to 3)) {
            model.releases = release.copy(season = first.first, episode = first.second) to release.copy(id = 2, date = LocalDate.now().plusDays(3), season = first.first, episode = first.second)
            for (t in listOf(Top.LINE, Top.POSTER)) { model.dress(t); look("$t $first") }
        }
        for (b in Bottom.entries) { model.dress(b); look("$b") }
        if (tall) {
            model.roll(true); look("the reel"); model.roll(false)
            model.dress(Top.POSTER); for (b in Bottom.entries) { model.dress(b); look("poster, $b") }
            model.dress(Top.LINE); settle()
        }
        ui.onNodeWithText(ui.activity.resources.versus(5_999 * 60_000L, 60_000L, month.minusMonths(1))).performClick(); look("history")
        val name = longest.label(ui.activity.resources.locale)
        ui.onNodeWithContentDescription("$name ${longest.year}", substring = true).performSemanticsAction(SemanticsActions.OnClick); look("history of $name")
        assertEquals("the month is on one line", 1, lines("$name ${longest.year}"))
        presses++; settle()
        ui.onNodeWithContentDescription(s(R.string.settings)).performClick(); look("settings, no news")
        model.dress(Top.PANELS); look("settings")
        model.update = Update("1.10.12", "", "", "")
        for (u in Updating.entries) { model.updating = u; look("update, $u") }
        model.updating = Updating.FOUND; model.installer = true; look("update, allowed")
        ui.onNodeWithText(s(Look.ACCESS.why)).performSemanticsAction(SemanticsActions.OnClick); look("accessibility")
        for (part in listOf(R.string.access_text, R.string.access_contrast, R.string.access_motion)) { ui.onNodeWithText(s(part)).performSemanticsAction(SemanticsActions.OnClick); look("accessibility, ${s(part)}") }
        ui.onNodeWithContentDescription(s(R.string.back)).performClick(); settle()
        model.newsFrom(Source.BOTH); settle()
        ui.onNodeWithText(model.custom.label(ui.activity.resources.locale)).performSemanticsAction(SemanticsActions.OnClick); look("languages")
        assertTrue(ui.onAllNodesWithText(model.custom.label(ui.activity.resources.locale)).fetchSemanticsNodes().size == 2)
        val panel = ui.onNodeWithText(s(R.string.taste)).fetchSemanticsNode().boundsInRoot
        assertTrue("the settings go past the screen", panel.bottom < ui.activity.resources.displayMetrics.heightPixels)
        val home = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME); addCategory(Intent.CATEGORY_DEFAULT) }
        val stock = ComponentName("com.miui.home", "com.miui.home.launcher.Launcher")
        val service = ComponentName(ui.activity, HomeRedirectService::class.java)
        shadowOf(ui.activity.packageManager).run {
            addActivityIfNotPresent(stock); addIntentFilterForActivity(stock, home)
            addServiceIfNotPresent(service); addIntentFilterForService(service, IntentFilter(AccessibilityService.SERVICE_INTERFACE))
        }
        shown = Model(ApplicationProvider.getApplicationContext()).also { it.order(byHours = true); it.dress(Top.PANELS) }
        look("settings on Xiaomi, automatic order")
        ui.onNodeWithText(s(R.string.setting_gestures)).assertIsDisplayed()
        shown!!.asking = true; look("which Home")
        shown!!.asking = false; shown!!.denied = true; look("refused permission")
        shown!!.denied = false; shown = null
        presses++; settle()
        ui.onNodeWithContentDescription("Netflix").performTouchInput { longClick() }; look("edit")
        ui.onAllNodesWithText(s(R.string.add_app)).onLast().performClick(); look("app picker")
        presses++; settle()
        ui.onNodeWithContentDescription(s(R.string.all_apps)).performClick(); settle()
        ui.onNodeWithText("Calc").performTouchInput { longClick() }; look("drawer")
        assertEquals("texts cut off", emptyList<String>(), cut.toList())
    }

    // Without it, turning the screen shows the tablet's second language in place of English. The public list of languages
    // also has Android's own, so it can't tell.
    @Test fun englishHasItsOwnFolder() {
        val own = AssetManager::class.java.getMethod("getNonSystemLocales").invoke(ui.activity.assets) as Array<*>
        assertTrue(own.joinToString(), "en" in own)
    }

    @Test @Config(qualifiers = "en-rUS-w1280dp-h800dp-land-xhdpi") fun english() = check()
    @Test @Config(qualifiers = "it-rIT-w1280dp-h800dp-land-xhdpi") fun italian() = check()
    @Test @Config(qualifiers = "ro-rRO-w1280dp-h800dp-land-xhdpi") fun romanian() = check()
    @Test @Config(qualifiers = "fr-rFR-w1280dp-h800dp-land-xhdpi") fun french() = check()
    @Test @Config(qualifiers = "es-rES-w1280dp-h800dp-land-xhdpi") fun spanish() = check()

    @Test @Config(qualifiers = "en-rUS-w800dp-h1280dp-port-xhdpi") fun englishUpright() = check(tall = true)
    @Test @Config(qualifiers = "it-rIT-w800dp-h1280dp-port-xhdpi") fun italianUpright() = check(tall = true)
    @Test @Config(qualifiers = "ro-rRO-w800dp-h1280dp-port-xhdpi") fun romanianUpright() = check(tall = true)
    @Test @Config(qualifiers = "fr-rFR-w800dp-h1280dp-port-xhdpi") fun frenchUpright() = check(tall = true)
    @Test @Config(qualifiers = "es-rES-w800dp-h1280dp-port-xhdpi") fun spanishUpright() = check(tall = true)
}
