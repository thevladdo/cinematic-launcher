package cinematic.launcher

import cinematic.launcher.data.newer
import cinematic.launcher.data.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdatesTest {
    private fun asset(name: String, digest: String) = """{"name":"$name","digest":"sha256:$digest","browser_download_url":"https://example.org/$name"}"""
    private val answer = """{"tag_name":"v1.10.0","html_url":"https://example.org/notes","assets":[${asset("Cinematic-gestures.apk", "aa")},${asset("Cinematic.apk", "bb")}]}"""

    @Test fun versionsAreComparedNumberByNumber() {
        assertEquals(true, newer("1.10", "1.9.9")); assertEquals(true, newer("1.1.1", "1.1")); assertEquals(true, newer("2", "1.9"))
        assertEquals(false, newer("1.1", "1.1.0")); assertEquals(false, newer("1.1.1", "1.1.2")); assertEquals(false, newer("1.9", "1.10"))
    }

    @Test fun eachEditionGetsItsOwnApk() {
        val standard = update(answer, "1.9", "Cinematic.apk")!!
        assertEquals(listOf("1.10.0", "https://example.org/Cinematic.apk", "bb", "https://example.org/notes"), listOf(standard.version, standard.url, standard.sha256, standard.page))
        assertEquals("aa", update(answer, "1.9", "Cinematic-gestures.apk")!!.sha256)
    }

    @Test fun nothingToDoOnTheLatestVersion() {
        assertNull(update(answer, "1.10.0", "Cinematic.apk")); assertNull(update(answer, "2.0", "Cinematic.apk"))
    }
}
