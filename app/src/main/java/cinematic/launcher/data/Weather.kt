package cinematic.launcher.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.text.util.LocalePreferences
import cinematic.launcher.R
import cinematic.launcher.locale
import java.time.LocalDate
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class Day(val date: LocalDate, val code: Int, val max: Int, val min: Int)
/** [city] is empty when the name of the place is unknown. */
data class Weather(val city: String, val temp: Int, val code: Int, val day: Boolean, val days: List<Day>)

fun describe(code: Int) = when (code) {
    0 -> R.string.sky_clear; 1 -> R.string.sky_mostly_clear; 2 -> R.string.sky_partly; 3 -> R.string.sky_overcast
    45, 48 -> R.string.sky_fog; in 51..57 -> R.string.sky_drizzle; in 61..67 -> R.string.sky_rain; in 71..77, 85, 86 -> R.string.sky_snow
    in 80..82 -> R.string.sky_showers; in 95..99 -> R.string.sky_storm; else -> R.string.sky_mixed
}

class WeatherSource(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("weather", Context.MODE_PRIVATE)

    /** The last download, if it is from today. */
    fun cached(): Weather? = runCatching {
        val json = prefs.getString("json", null) ?: return null
        if (JSONObject(json).getJSONObject("daily").getJSONArray("time").getString(0) != LocalDate.now().toString()) return null
        parse(json, prefs.getString("city", "")!!)
    }.getOrNull()

    @SuppressLint("MissingPermission") // callers check the permission first
    suspend fun download(): Weather? {
        val at = locate() ?: return null
        val lat = "%.2f".format(Locale.US, at.latitude)
        val lon = "%.2f".format(Locale.US, at.longitude)
        val json = String(
            fetch(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=5&timezone=auto&temperature_unit=${LocalePreferences.getTemperatureUnit().replace("fahrenhe", "fahrenheit").replace("kelvin", "celsius")}",
            ),
        )
        val city = cityOf(at) ?: prefs.getString("city", null) ?: ""
        return parse(json, city).also { prefs.edit().putString("json", json).putString("city", city).apply() }
    }

    @SuppressLint("MissingPermission")
    private suspend fun locate(): Location? {
        val lm = ctx.getSystemService(LocationManager::class.java)
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER).firstOrNull { lm.isProviderEnabled(it) }
        val now = provider?.let {
            withTimeoutOrNull(12_000) {
                suspendCancellableCoroutine<Location?> { k -> lm.getCurrentLocation(it, null, ctx.mainExecutor) { l -> if (k.isActive) k.resume(l) } }
            }
        }
        return now ?: lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    }

    private suspend fun cityOf(l: Location): String? = if (!Geocoder.isPresent()) null else withTimeoutOrNull(6_000) {
        suspendCancellableCoroutine { k ->
            Geocoder(ctx, ctx.resources.locale).getFromLocation(l.latitude, l.longitude, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(a: MutableList<android.location.Address>) { if (k.isActive) k.resume(a.firstOrNull()?.locality) }
                override fun onError(m: String?) { if (k.isActive) k.resume(null) }
            })
        }
    }

    private fun parse(json: String, city: String): Weather {
        val o = JSONObject(json)
        val c = o.getJSONObject("current")
        val d = o.getJSONObject("daily")
        val dates = d.getJSONArray("time")
        return Weather(
            city, c.getDouble("temperature_2m").roundToInt(), c.getInt("weather_code"), c.getInt("is_day") == 1,
            (1 until dates.length()).map { i ->
                Day(
                    LocalDate.parse(dates.getString(i)),
                    d.getJSONArray("weather_code").getInt(i),
                    d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
                    d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
                )
            },
        )
    }
}
