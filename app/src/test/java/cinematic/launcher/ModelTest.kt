package cinematic.launcher

import android.Manifest
import android.app.Application
import android.app.UiModeManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import cinematic.launcher.data.Edition
import cinematic.launcher.data.Lang
import cinematic.launcher.data.News
import cinematic.launcher.data.Source
import cinematic.launcher.data.ago
import cinematic.launcher.ui.Aid
import cinematic.launcher.ui.Ease
import cinematic.launcher.ui.Shade
import cinematic.launcher.ui.Top
import java.io.File
import java.time.Instant
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()

    @Test fun removingAnAppWhileTheListLoadsKeepsTheSavedRow() {
        val prefs = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)
        prefs.edit().putString("row", "a,b").commit()
        val m = Model(ctx)
        shadowOf(ctx.getSystemService(LauncherApps::class.java)).notifyPackageRemoved("other")
        repeat(100) { if (!m.loaded) { Thread.sleep(20); shadowOf(Looper.getMainLooper()).idle() } }
        assertEquals("a,b", prefs.getString("row", null))
    }

    @Test fun aPhotoThatWasDeletedIsNoticedWhenItComesBack() {
        val m = Model(ctx)
        val photo = File.createTempFile("photo", ".jpg")
        val news = listOf(News("Title", "Source", "https://example.com", Instant.now(), photo))
        m.show(news); assertEquals(true, m.ready[photo])
        photo.delete()
        m.show(news); assertEquals(null, m.ready[photo])
    }

    @Test fun theTabletCanOnlyAskForMoreHelp() {
        val tablet = shadowOf(ctx.getSystemService(UiModeManager::class.java))
        val m = Model(ctx)
        assertEquals(0f, Ease.shade); assertEquals(emptySet<Aid>(), Ease.aids)
        m.darken(Shade.SOME); m.aid(Aid.STILL, true)
        tablet.setContrast(1f); m.refresh()
        assertEquals(Shade.DARK.amount, Ease.shade); assertEquals(setOf(Aid.STILL, Aid.LIGHT, Aid.SOLID), Ease.aids)
        m.darken(Shade.DARKEST); assertEquals(Shade.DARKEST.amount, Ease.shade)
        tablet.setContrast(0f); Model(ctx)
        assertEquals("the choices are kept", Shade.DARKEST.amount, Ease.shade); assertEquals(setOf(Aid.STILL), Ease.aids)
    }

    private fun langs(m: Model) = m.editions.map { it.lang }

    @Test @Config(qualifiers = "it-rIT") fun newsFollowTheTabletUntilAnotherChoiceIsMadeAndItIsKept() {
        val m = Model(ctx)
        assertEquals(listOf(Lang.IT), langs(m)); assertEquals(Lang.RO, m.custom)
        m.newsFrom(Source.BOTH); assertEquals("only the news at the top has a language", listOf(Lang.IT), langs(Model(ctx)))
        m.dress(Top.PANELS); assertEquals(listOf(Lang.IT, Lang.RO), langs(Model(ctx)))
        m.customize(Lang.FR); m.newsFrom(Source.CUSTOM); assertEquals(listOf(Lang.FR), langs(Model(ctx)))
    }

    @Test @Config(qualifiers = "ro-rRO") fun theCustomLanguageIsNeverTheMainOne() {
        val m = Model(ctx)
        m.dress(Top.PANELS); m.newsFrom(Source.BOTH); assertEquals(listOf(Lang.RO, Lang.EN), langs(m))
        m.customize(Lang.IT); assertEquals(listOf(Lang.RO, Lang.IT), langs(m))
        RuntimeEnvironment.setQualifiers("it-rIT"); m.refresh()
        assertEquals("the tablet now uses the custom language", listOf(Lang.IT, Lang.RO), langs(m))
    }

    @Test fun editionsAreOnlyTheOnesGoogleHas() {
        fun q(l: Lang, tag: String) = Edition(l, Locale.forLanguageTag(tag)).query
        assertEquals("hl=en-GB&gl=GB&ceid=GB:en", q(Lang.EN, "en-GB")); assertEquals("hl=en-US&gl=US&ceid=US:en", q(Lang.EN, "en-IT"))
        assertEquals("hl=es-419&gl=MX&ceid=MX:es-419", q(Lang.ES, "es-MX")); assertEquals("hl=es&gl=ES&ceid=ES:es", q(Lang.ES, "it-IT"))
        assertEquals("hl=fr-CA&gl=CA&ceid=CA:fr", q(Lang.FR, "fr-CA")); assertEquals("hl=ro&gl=RO&ceid=RO:ro", q(Lang.RO, "it-IT"))
        assertEquals("hl=pt-BR&gl=BR&ceid=BR:pt-419", q(Lang.PT_BR, "it-IT")); assertEquals("hl=zh-HK&gl=HK&ceid=HK:zh-Hant", q(Lang.ZH_HANT, "zh-HK"))
    }

    @Test @Config(qualifiers = "de-rDE") fun aLanguageWeDoNotSpeakFallsBackToEnglish() {
        assertEquals("en", ctx.resources.locale.language); assertEquals(Lang.EN, Model(ctx).own)
    }

    @Test fun leavingGivesTheHomeBackAndIsRemembered() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(ctx.packageName)
        fun canBeHome() = ctx.packageManager.queryIntentActivities(home, PackageManager.ResolveInfoFlags.of(0)).isNotEmpty()
        assertEquals(true, canBeHome())
        Model(ctx).leave(true)
        assertEquals(false, canBeHome()); assertEquals(true, Model(ctx).left)
        Model(ctx).leave(false)
        assertEquals(true, canBeHome()); assertEquals(false, Model(ctx).left)
    }

    @Test fun onlyXiaomiTabletsNeedTheRedirect() {
        assertEquals(false, Model(ctx).xiaomi)
        val home = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME); addCategory(Intent.CATEGORY_DEFAULT) }
        val stock = ComponentName("com.miui.home", "com.miui.home.launcher.Launcher")
        shadowOf(ctx.packageManager).run { addActivityIfNotPresent(stock); addIntentFilterForActivity(stock, home) }
        assertEquals(true, Model(ctx).xiaomi)
    }

    /** Play Protect refuses to install an APK from a browser if it declares one. */
    @Test fun theStandardEditionHasNoAccessibilityService() {
        val all = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_SERVICES.toLong())).services.orEmpty()
        assertEquals(emptyList<String>(), all.filter { it.permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE }.map { it.name })
    }

    @Test fun newsAgePicksTheRightUnit() {
        fun say(minutes: Long) = ago(Instant.now().minusSeconds(minutes * 60 + 5), Locale.US)
        assertEquals(listOf("1 hour ago", "3 hours ago", "yesterday", "2 days ago"), listOf(61L, 180L, 1800L, 2 * 1440L).map(::say))
    }
}
