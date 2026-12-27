package cinematic.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w1280dp-h800dp-land-xhdpi")
class MainActivityTest {
    private val ui = createEmptyComposeRule()

    /** A proxy that never answers: the test downloads nothing, and the Home has to work offline. */
    private val offline = object : ExternalResource() {
        override fun before() { System.setProperty("https.proxyHost", "127.0.0.1"); System.setProperty("https.proxyPort", "9") }
        override fun after() { System.clearProperty("https.proxyHost"); System.clearProperty("https.proxyPort") }
    }
    private val clock = object : ExternalResource() { override fun before() { ui.mainClock.autoAdvance = false } }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(offline).around(clock).around(ui)

    private fun settle() { ui.waitForIdle(); ui.mainClock.advanceTimeBy(2_500); ui.waitForIdle() }

    @Before fun afterTheFirstStart() {
        ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("launcher", 0).edit().putBoolean("welcomed", true).commit()
    }

    @Test fun theHomeGestureOnTheHomeClosesTheDrawer() {
        val screen = Robolectric.buildActivity(MainActivity::class.java).setup()
        settle(); settle()
        ui.onNodeWithContentDescription("All apps").performClick(); settle()
        ui.onNodeWithText("What shall we open?").assertExists()
        // Android pauses the activity before delivering the new intent.
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        screen.pause().newIntent(home).resume().postResume()
        settle()
        ui.onNodeWithText("What shall we open?").assertDoesNotExist()
        ui.onNodeWithContentDescription("Settings").assertExists()
    }
}
