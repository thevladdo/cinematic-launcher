package cinematic.launcher.data

import android.app.AppOpsManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.os.Process
import android.util.Log
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.concurrent.thread
import org.json.JSONObject

data class Ev(val time: Long, val type: Int, val pkg: String = "", val cls: String = "")

/** Milliseconds in the foreground by day and app. An app counts while at least one of its screens is active. */
fun foregroundPerDay(events: List<Ev>, end: Long, zone: ZoneId, home: String = ""): Map<LocalDate, Map<String, Long>> {
    val out = HashMap<LocalDate, HashMap<String, Long>>()
    /** By app, its active screens and when each one started. */
    val active = HashMap<String, HashMap<String, Long>>()
    val since = HashMap<String, Long>()
    var last = 0L

    fun close(pkg: String, until: Long) {
        var from = since.remove(pkg) ?: return
        while (from < until) {
            val day = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
            val to = minOf(until, day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            out.getOrPut(day) { HashMap() }.merge(pkg, to - from, Long::plus)
            from = to
        }
    }
    fun closeAll(until: Long) { since.keys.toList().forEach { close(it, until) }; active.clear() }

    for (e in events) {
        when (e.type) {
            UsageEvents.Event.ACTIVITY_RESUMED -> {
                // If our Home is visible no other app is in front, even one that crashed without an event.
                if (e.pkg == home) closeAll(e.time)
                active.getOrPut(e.pkg) { HashMap() }[e.cls] = e.time
                since.putIfAbsent(e.pkg, e.time)
            }
            UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                val open = active[e.pkg]
                // The next episode may open in an identical screen. The stop of the old one arrives just after and must not end the new one.
                val stale = e.type == UsageEvents.Event.ACTIVITY_STOPPED && e.time - (open?.get(e.cls) ?: 0L) < 15_000
                if (open != null && !stale) { open.remove(e.cls); if (open.isEmpty()) close(e.pkg, e.time) }
            }
            UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> closeAll(e.time)
            // The battery died: count up to the last sign of life, not up to the restart.
            UsageEvents.Event.DEVICE_STARTUP -> closeAll(last)
        }
        last = e.time
    }
    closeAll(end)
    return out
}

class Usage(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("usage", Context.MODE_PRIVATE)

    fun allowed(): Boolean = ctx.getSystemService(AppOpsManager::class.java)
        .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED

    /**
     * Updates and returns the history: milliseconds by month and app. Android only keeps events for a few days, so each day is
     * saved here. Months older than the previous one are merged into a single total.
     */
    fun months(now: Long = System.currentTimeMillis()): Map<YearMonth, Map<String, Long>> = synchronized(Usage::class.java) {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val saved = prefs.all.filterKeys { it != LAST }.mapValuesTo(HashMap()) { JSONObject(it.value as String) }
        val edit = prefs.edit()

        // Starts a day before the last save, so a film across midnight or two months stays whole.
        val from = minOf(prefs.getString(LAST, null)?.let(LocalDate::parse) ?: today.minusDays(30), today).minusDays(1)
        val events = ctx.getSystemService(UsageStatsManager::class.java).queryEvents(from.atStartOfDay(zone).toInstant().toEpochMilli(), now)
        if (events != null) {
            val list = ArrayList<Ev>()
            val e = UsageEvents.Event()
            while (events.getNextEvent(e)) list += Ev(e.timeStamp, e.eventType, e.packageName.orEmpty(), e.className.orEmpty())
            for ((day, apps) in foregroundPerDay(list, now, zone, ctx.packageName)) {
                val d = saved.getOrPut(day.toString()) { JSONObject() }
                // A saved day never shrinks when Android drops its oldest events.
                apps.forEach { (pkg, ms) -> if (pkg != ctx.packageName) d.put(pkg, maxOf(ms, d.optLong(pkg))) }
                edit.putString(day.toString(), d.toString())
            }
            edit.putString(LAST, today.toString())
        }

        val out = HashMap<YearMonth, HashMap<String, Long>>()
        for ((key, apps) in saved) {
            val month = out.getOrPut(YearMonth.parse(key.take(7))) { HashMap() }
            apps.keys().forEach { month.merge(it, apps.getLong(it), Long::plus) }
        }
        val old = YearMonth.from(today).minusMonths(1)
        saved.keys.filter { it.length > 7 && YearMonth.parse(it.take(7)) < old }.forEach {
            edit.remove(it).putString(it.take(7), JSONObject(out.getValue(YearMonth.parse(it.take(7))) as Map<*, *>).toString())
        }
        if (!edit.commit()) Log.w("Cinematic", "hours not saved")
        out
    }

    /** Hours by day of the month, as of the last [months] call. Only for the current month and the one before. */
    fun days(month: YearMonth): Map<Int, Map<String, Long>> = prefs.all.filterKeys { it.startsWith("$month-") }.entries.associate { (day, apps) ->
        val o = JSONObject(apps as String)
        day.takeLast(2).toInt() to o.keys().asSequence().associateWith(o::getLong)
    }

    private companion object { const val LAST = "last" }
}

/** Saves the hours twice a day even if the Home stays closed for days, before Android deletes the events. */
class SaveHours : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            try { Usage(this).run { if (allowed()) months() } } catch (e: RuntimeException) { Log.w("Cinematic", "hours", e) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    companion object {
        fun schedule(ctx: Context) {
            val jobs = ctx.getSystemService(JobScheduler::class.java)
            val service = ComponentName(ctx, SaveHours::class.java)
            // Rescheduling on every start would reset the wait.
            if (jobs.getPendingJob(1)?.service == service) return
            jobs.schedule(JobInfo.Builder(1, service).setPeriodic(12 * 3_600_000L).setPersisted(true).build())
        }
    }
}
