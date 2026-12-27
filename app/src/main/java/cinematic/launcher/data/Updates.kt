package cinematic.launcher.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageInstaller.SessionParams
import android.content.pm.PackageManager
import cinematic.launcher.R
import java.io.IOException
import java.security.MessageDigest
import org.json.JSONObject

private const val LATEST = "https://api.github.com/repos/thevladdo/cinematic-launcher/releases/latest"
private const val MAX_APK = 64_000_000

/** A published version. [page] tells what changed, [sha256] is the digest GitHub computed for the APK at [url]. */
class Update(val version: String, val page: String, val url: String, val sha256: String)

/** Numbers are compared one by one, because 1.10 comes after 1.9. */
fun newer(version: String, than: String): Boolean {
    fun parts(v: String) = v.split('.').map { it.toIntOrNull() ?: 0 }
    val (a, b) = parts(version) to parts(than)
    return (0 until maxOf(a.size, b.size)).map { a.getOrElse(it) { 0 }.compareTo(b.getOrElse(it) { 0 }) }.firstOrNull { it != 0 } == 1
}

/** The release in GitHub’s answer, null if it is not newer than [installed]. [apk] is the file of this edition. */
fun update(json: String, installed: String, apk: String): Update? {
    val o = JSONObject(json)
    val version = o.getString("tag_name").removePrefix("v")
    if (!newer(version, installed)) return null
    val assets = o.getJSONArray("assets")
    val file = (0 until assets.length()).map(assets::getJSONObject).first { it.getString("name") == apk }
    return Update(version, o.getString("html_url"), file.getString("browser_download_url"), file.getString("digest").removePrefix("sha256:"))
}

/** Updates from the project’s GitHub releases. */
class Updates(private val ctx: Context) {
    val installed: String = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(0)).versionName.orEmpty()

    fun latest(): Update? = update(fetch(LATEST).decodeToString(), installed, ctx.getString(R.string.apk))

    fun download(u: Update): ByteArray {
        val apk = fetch(u.url, limit = MAX_APK)
        val digest = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
        if (digest != u.sha256) throw IOException("digest of ${u.version}")
        return apk
    }

    /** Android checks the signature and closes the app to replace it. [RESULT] only arrives if it needs the user or refuses. */
    fun install(apk: ByteArray) {
        val installer = ctx.packageManager.packageInstaller
        installer.mySessions.forEach { installer.abandonSession(it.sessionId) }
        val params = SessionParams(SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            setRequireUserAction(SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        installer.openSession(installer.createSession(params)).use { s ->
            s.openWrite("apk", 0, apk.size.toLong()).use { it.write(apk); s.fsync(it) }
            // Mutable because Android adds the result to it.
            s.commit(PendingIntent.getBroadcast(ctx, 0, Intent(RESULT).setPackage(ctx.packageName), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT).intentSender)
        }
    }

    companion object { const val RESULT = "cinematic.launcher.INSTALL_RESULT" }
}
