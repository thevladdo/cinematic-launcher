package cinematic.launcher.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val UA = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0 Safari/537.36"

private const val MAX_BYTES = 8_000_000

class HttpError(val code: Int, host: String) : IOException("HTTP $code $host")

fun fetch(url: String, form: String? = null, limit: Int = MAX_BYTES, cookie: String? = null): ByteArray {
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", UA)
        if (cookie != null) c.setRequestProperty("Cookie", cookie)
        if (form != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
            c.outputStream.use { it.write(form.toByteArray()) }
        }
        if (c.responseCode !in 200..299) throw HttpError(c.responseCode, c.url.host)
        // In the EU Google may redirect to its consent page. The cookie answers “reject all”.
        if (c.url.host == "consent.google.com" && cookie == null) return fetch(url, form, limit, "SOCS=CAESHAgBEhIaAB")
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16_384)
        c.inputStream.use { s ->
            while (out.size() < limit) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n) }
        }
        return out.toByteArray()
    } finally { c.disconnect() }
}

fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

fun saveImage(url: String, file: File, width: Int): Boolean {
    val raw = fetch(url)
    if (raw.size >= MAX_BYTES) return false
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(raw, 0, raw.size, o)
    if (o.outWidth <= 0) return false
    o.inJustDecodeBounds = false
    o.inSampleSize = Integer.highestOneBit((o.outWidth / width).coerceAtLeast(1))
    val b = BitmapFactory.decodeByteArray(raw, 0, raw.size, o) ?: return false
    file.parentFile?.mkdirs()
    // A cancelled download may still be writing: two of them must not share a file.
    val tmp = File.createTempFile("photo", null, file.parentFile)
    try { return tmp.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } && tmp.renameTo(file) } finally { tmp.delete() }
}
