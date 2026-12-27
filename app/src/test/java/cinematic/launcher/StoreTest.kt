package cinematic.launcher

import android.app.Application
import android.app.usage.UsageStatsManager
import androidx.test.core.app.ApplicationProvider
import cinematic.launcher.data.Usage
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowUsageStatsManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()
    private val events = shadowOf(ctx.getSystemService(UsageStatsManager::class.java))
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
        LocalDateTime.of(y, m, d, h, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun film(from: Long, to: Long) = listOf(1 to from, 2 to to).forEach { (type, time) -> events.addEvent("n", time, type) }
    private fun minutes(all: Map<YearMonth, Map<String, Long>>, y: Int, m: Int) = all[YearMonth.of(y, m)]?.get("n")?.div(60_000)

    @Test fun monthsSurviveTheChangeOfMonthAndForgottenEvents() {
        film(at(2026, 11, 20, 21), at(2026, 11, 20, 23))
        Usage(ctx).months(at(2026, 11, 21, 9))
        ShadowUsageStatsManager.reset()

        film(at(2026, 12, 10, 21), at(2026, 12, 10, 22))
        Usage(ctx).months(at(2026, 12, 31, 20))
        // New Year’s Eve: the last save is at 8 pm and the film runs past midnight.
        film(at(2026, 12, 31, 22, 30), at(2027, 1, 1, 0, 40))
        var all = Usage(ctx).months(at(2027, 1, 1, 10))
        assertEquals(120L, minutes(all, 2026, 11)); assertEquals(150L, minutes(all, 2026, 12)); assertEquals(40L, minutes(all, 2027, 1))
        val days = mapOf(LocalDate.of(2026, 11, 20) to 120L, LocalDate.of(2026, 12, 10) to 60L, LocalDate.of(2026, 12, 31) to 90L, LocalDate.of(2027, 1, 1) to 40L)
        assertEquals(days, Usage(ctx).days().mapValues { it.value["n"]!! / 60_000 })

        // Android forgets everything, months go by: totals and days stay the same.
        ShadowUsageStatsManager.reset()
        Usage(ctx).months(at(2027, 1, 20, 10))
        repeat(2) { all = Usage(ctx).months(at(2027, 4, 2, 10 + it)) }
        assertEquals(120L, minutes(all, 2026, 11)); assertEquals(150L, minutes(all, 2026, 12)); assertEquals(40L, minutes(all, 2027, 1))
        assertEquals(days, Usage(ctx).days().mapValues { it.value["n"]!! / 60_000 })
    }
}
