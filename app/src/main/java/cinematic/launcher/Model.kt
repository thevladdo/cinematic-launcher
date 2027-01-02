package cinematic.launcher

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.Application
import android.app.LocaleManager
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.ImageDecoder
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cinematic.launcher.data.Art
import cinematic.launcher.data.Edition
import cinematic.launcher.data.HttpError
import cinematic.launcher.data.Lang
import cinematic.launcher.data.News
import cinematic.launcher.data.NewsFeed
import cinematic.launcher.data.Release
import cinematic.launcher.data.ReleaseSource
import cinematic.launcher.data.SaveHours
import cinematic.launcher.data.Source
import cinematic.launcher.data.Taste
import cinematic.launcher.data.Topic
import cinematic.launcher.data.Update
import cinematic.launcher.data.Updates
import cinematic.launcher.data.Usage
import cinematic.launcher.data.Weather
import cinematic.launcher.data.WeatherSource
import cinematic.launcher.data.highlights
import cinematic.launcher.data.sections
import cinematic.launcher.ui.Aid
import cinematic.launcher.ui.Bottom
import cinematic.launcher.ui.Ease
import cinematic.launcher.ui.GREETING
import cinematic.launcher.ui.Moment
import cinematic.launcher.ui.START
import cinematic.launcher.ui.Scene
import cinematic.launcher.ui.Shade
import cinematic.launcher.ui.Shelves
import cinematic.launcher.ui.TextSize
import cinematic.launcher.ui.Top
import cinematic.launcher.ui.brandOf
import cinematic.launcher.ui.brands
import java.io.File
import java.text.Collator
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppEntry(val pkg: String, val component: ComponentName, val label: String, val icon: ImageBitmap, val tint: Color)

val Resources.locale: Locale get() {
    val lang = getString(R.string.language)
    val tablet = configuration.locales
    return (0 until tablet.size()).map(tablet::get).firstOrNull { it.language == lang } ?: Locale.forLanguageTag(lang)
}

/** HyperOS and MIUI launchers, which take the gestures away from any other launcher. */
private val XIAOMI = setOf("com.miui.home", "com.mi.android.globallauncher")

fun duration(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min"
}

enum class Updating(val busy: Boolean = false) { IDLE, CHECKING(true), LATEST, FOUND, DOWNLOADING(true), LOST, REFUSED }

/** Preference shared with [HomeRedirectService]. */
const val LEFT = "left"
private const val HALF_HOUR = 30 * 60_000L
private const val WEEK = 7 * 24 * 60 * 60_000L

class Model(app: Application) : AndroidViewModel(app) {
    private val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    private val prefs = app.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val locales = app.getSystemService(LocaleManager::class.java)
    private val usage = Usage(app)
    private val feed = NewsFeed(app.cacheDir).apply { wide = prefs.getBoolean("tall", false) }
    private val sky = WeatherSource(app)
    private val schedule = ReleaseSource(File(app.cacheDir, "releases.json"))
    val stills = Art(File(app.cacheDir, "releases"))
    val art = Art(File(app.filesDir, "art"))

    var apps by mutableStateOf<List<AppEntry>>(emptyList()); internal set
    val row = mutableStateListOf<String>()
    /** Milliseconds by month and package. Null without usage access. */
    var months by mutableStateOf<Map<YearMonth, Map<String, Long>>?>(emptyMap()); internal set
    var days by mutableStateOf<Map<LocalDate, Map<String, Long>>>(emptyMap()); internal set
    var news by mutableStateOf<List<News>>(emptyList()); internal set
    val ready = mutableStateMapOf<File, Boolean>()
    var weather by mutableStateOf<Weather?>(null); internal set
    var located by mutableStateOf(false); internal set
    private var service by mutableStateOf(serviceOn())
    val redirecting get() = service && !left

    var left by mutableStateOf(prefs.getBoolean(LEFT, false)); private set
    /** The question is on screen. Only with the accessibility service on, otherwise Android asks it. */
    var asking by mutableStateOf(false)
    /** A trip to the settings changed nothing, so Android may have refused the permission. */
    var denied by mutableStateOf(false)

    /** Sorts the row by hours watched. `prefs` still keeps the manual order. */
    var auto by mutableStateOf(prefs.getBoolean("auto", false)); private set

    var scene by mutableStateOf(saved("scene", Scene.PRISM)); private set
    /** The light that stays all day, null when it follows the hour. */
    var fixed by mutableStateOf(Moment.entries.find { it.name == prefs.getString("moment", null) }); private set
    var photo by mutableStateOf(prefs.getString("photo", null)?.let { File(app.filesDir, it) }); private set
    var top by mutableStateOf(saved("top", Top.LINE)); private set
    var bottom by mutableStateOf(saved("bottom", Bottom.SEATS)); private set
    var shelves by mutableStateOf(saved("shelves", Shelves.CINEMA)); private set
    var tall by mutableStateOf(prefs.getBoolean("tall", false)); private set
    /** The Home with the cards in a column. Only the upright one has it, so lying down [top] and [bottom] stay as they were. */
    var reel by mutableStateOf(prefs.getBoolean("reel", false)); private set
    var size by mutableStateOf(saved("size", TextSize.AUTO)); private set
    var shade by mutableStateOf(saved("shade", Shade.AUTO)); private set
    var aids by mutableStateOf(prefs.getStringSet("aids", null).orEmpty().mapNotNull { n -> Aid.entries.find { it.name == n } }.toSet()); private set
    var welcoming by mutableStateOf(!prefs.getBoolean("welcomed", false)); internal set
    /** Where the first start is. Saved because Android starts Cinematic again when it becomes the default Home. */
    var step by mutableStateOf(prefs.getInt("step", GREETING)); private set
    /** Until the orientation is chosen, the first start follows the way the tablet is held. */
    val turning get() = welcoming && step < START

    var topics by mutableStateOf(prefs.getStringSet("topics", null).let { it ?: setOf(Topic.CINEMA.name) }.mapNotNull { n -> Topic.entries.find { it.name == n } }.toSet())
        private set

    /** In force only upright. */
    val reeling get() = tall && reel
    val panels get() = top == Top.PANELS && !reeling

    /** Only the panel shows the chosen topics. Anywhere else there is room for a single article, and it is about films. */
    private val subjects get() = if (panels) topics else setOf(Topic.CINEMA)

    private var locale by mutableStateOf(app.resources.locale)
    val own get() = Lang.of(locale)
    private var chosen by mutableStateOf(Lang.entries.find { it.name == prefs.getString("custom", null) } ?: Lang.RO)
    val custom get() = if (chosen != own) chosen else listOf(Lang.RO, Lang.EN).first { it != own }
    var source by mutableStateOf(Source.entries.find { it.name == prefs.getString("source", null) } ?: Source.OWN); private set
    val editions get() = when (if (panels) source else Source.OWN) { Source.OWN -> listOf(own); Source.CUSTOM -> listOf(custom); Source.BOTH -> listOf(own, custom) }.map { Edition(it, locale) }

    val xiaomi = app.packageManager.queryIntentActivities(home, PackageManager.ResolveInfoFlags.of(0)).any { it.activityInfo.packageName in XIAOMI }
    /** The gestures edition on a Xiaomi tablet can also open on top of the stock Home instead of replacing it. */
    val gestures = xiaomi && app.packageManager.queryIntentServices(
        Intent(AccessibilityService.SERVICE_INTERFACE).setPackage(app.packageName), PackageManager.ResolveInfoFlags.of(0),
    ).isNotEmpty()
    var default by mutableStateOf(false); internal set

    private val tasteFile = File(app.noBackupFilesDir, "taste.json")
    var taste by mutableStateOf(Taste.load(tasteFile)); private set

    var releases by mutableStateOf<Pair<Release?, Release?>>(null to null); internal set
    private val channels get() = apps.mapNotNull { brandOf(it.pkg)?.channel }.toSet()

    var weatherLost by mutableStateOf(false); private set

    private val updates = Updates(app)
    val version get() = updates.installed
    var updating by mutableStateOf(Updating.IDLE); internal set
    var update by mutableStateOf<Update?>(null); internal set
    var installer by mutableStateOf(false); internal set
    /** The user is on the page of that permission, and the update goes on when they come back. */
    private var allowing = false
    private var updateAt = 0L

    internal var loaded = false
    private var newsAt = 0L
    private var learned = false
    private var weatherAt = 0L
    private var weatherJob: Job? = null
    private var newsJob: Job? = null
    private var artJob: Job? = null
    private var releasesJob: Job? = null
    private var releasesAt = 0L
    private var releasesDay: LocalDate? = null
    private var appsJob: Job? = null
    private val refused = HashMap<File, Long>()

    private val packages = object : LauncherApps.Callback() {
        override fun onPackageRemoved(p: String, u: UserHandle) {
            // Removing the clone of an app must not take the original out of the row.
            if (u == Process.myUserHandle() && row.remove(p)) saveRow()
            loadApps()
        }
        override fun onPackageAdded(p: String, u: UserHandle) = loadApps()
        override fun onPackageChanged(p: String, u: UserHandle) = loadApps()
        override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) = loadApps()
        override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) = loadApps()
    }

    private val installs = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            updating = when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_SUCCESS -> return
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Updating.FOUND
                }
                PackageInstaller.STATUS_FAILURE_ABORTED -> Updating.FOUND
                else -> Updating.REFUSED
            }
        }
    }

    init {
        launcherApps.registerCallback(packages)
        app.registerReceiver(installs, IntentFilter(Updates.RESULT), Context.RECEIVER_NOT_EXPORTED)
        SaveHours.schedule(app)
        ease()
        loadApps()
        quietly("cache") {
            val (n, w) = withContext(Dispatchers.IO) { feed.cached(sections(subjects, editions), taste) to sky.cached() }
            if (news.isEmpty()) show(n)
            if (weather == null) weather = w
        }
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(packages)
        getApplication<Application>().unregisterReceiver(installs)
    }

    /** Logs the error and keeps the previous data: an external service must never block the Home. */
    private fun quietly(what: String, block: suspend () -> Unit) = viewModelScope.launch {
        try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("Cinematic", what, e) }
    }

    private fun loadApps() {
        appsJob?.cancel()
        appsJob = quietly("apps") {
            val list = withContext(Dispatchers.Default) {
                val order = Collator.getInstance(locale)
                launcherApps.getActivityList(null, Process.myUserHandle())
                    .filter { it.applicationInfo.packageName != getApplication<Application>().packageName }
                    .mapNotNull { i -> runCatching { entry(i) }.onFailure { Log.w("Cinematic", "icon ${i.componentName}", it) }.getOrNull() }
                    .sortedWith { a, b -> order.compare(a.label, b.label) }
            }
            fill(list)
            loaded = true
            loadArt()
            loadReleases()
        }
    }

    internal fun fill(list: List<AppEntry>) {
        val installed = list.map { it.pkg }.toSet()
        apps = list
        row.retainAll(installed)
        val saved = savedRow()
        if (saved == null && row.isEmpty()) row += brands.mapNotNull { b -> b.packages.firstOrNull { it in installed } }
        saved?.forEachIndexed { i, p -> if (p in installed && p !in row) row.add(minOf(i, row.size), p) }
        if (saved == null && row.isNotEmpty()) saveRow()
        if (auto) arrange()
    }

    fun paint(chosen: Scene) { scene = chosen; keep("scene", chosen) }
    fun light(chosen: Moment?) { fixed = chosen; keep("moment", chosen) }
    fun dress(chosen: Top) = rearrange { top = chosen; keep("top", chosen) }
    fun roll(on: Boolean) = rearrange { reel = on; prefs.edit().putBoolean("reel", on).apply() }
    fun stand(up: Boolean) {
        if (up == tall) return
        feed.wide = up
        rearrange { tall = up; prefs.edit().putBoolean("tall", up).apply() }
        rankNews()
    }
    private fun rearrange(change: () -> Unit) {
        val before = sections(subjects, editions)
        change()
        if (sections(subjects, editions) != before) changeNews()
    }
    fun dress(chosen: Bottom) { bottom = chosen; keep("bottom", chosen) }
    fun dress(chosen: Shelves) { shelves = chosen; keep("shelves", chosen) }
    fun write(chosen: TextSize) { size = chosen; keep("size", chosen) }
    fun darken(chosen: Shade) { shade = chosen; keep("shade", chosen); ease() }
    fun aid(which: Aid, on: Boolean) {
        aids = if (on) aids + which else aids - which
        prefs.edit().putStringSet("aids", aids.map { it.name }.toSet()).apply()
        ease()
    }

    /** The tablet can only ask for more help than what was chosen here, never take it away. */
    private fun ease() {
        val app = getApplication<Application>()
        val tablet = when {
            Build.VERSION.SDK_INT >= 36 && app.getSystemService(AccessibilityManager::class.java).isHighContrastTextEnabled -> Shade.DARK
            Build.VERSION.SDK_INT < 34 -> Shade.AUTO
            else -> app.getSystemService(UiModeManager::class.java).contrast.let { if (it >= 1f) Shade.DARK else if (it >= .5f) Shade.HALF else Shade.AUTO }
        }
        Ease.shade = maxOf(shade.amount, tablet.amount)
        Ease.aids = if (tablet == Shade.AUTO) aids else aids + Aid.LIGHT + Aid.SOLID
    }

    fun goTo(next: Int) { step = next; prefs.edit().putInt("step", next).apply() }
    fun welcomed() { welcoming = false; prefs.edit().putBoolean("welcomed", true).apply() }

    private fun keep(key: String, value: Enum<*>?) = prefs.edit().putString(key, value?.name).apply()
    private inline fun <reified T : Enum<T>> saved(key: String, default: T) = enumValues<T>().find { it.name == prefs.getString(key, null) } ?: default

    fun hang(picture: Uri) = quietly("photo") {
        val ctx = getApplication<Application>()
        // A new name each time, or the old picture would stay on screen.
        val file = File(ctx.filesDir, "photo-${System.currentTimeMillis()}.jpg")
        val done = withContext(Dispatchers.IO) {
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, picture)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                d.setTargetSampleSize((minOf(info.size.width / 2560, info.size.height / 1600)).coerceAtLeast(1))
            }
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        }
        if (!done) return@quietly
        photo?.delete()
        photo = file
        prefs.edit().putString("photo", file.name).apply()
    }

    fun order(byHours: Boolean) {
        auto = byHours
        prefs.edit().putBoolean("auto", byHours).apply()
        arrange()
    }

    /** The current month counts first. Ties, so also the first day of a month, go to past months and then to the saved order. */
    internal fun arrange() {
        val saved = savedRow() ?: return
        val now = YearMonth.now()
        val (current, past) = months.orEmpty().entries.partition { it.key == now }
        fun minutes(of: List<Map.Entry<YearMonth, Map<String, Long>>>, pkg: String) = of.sumOf { it.value[pkg] ?: 0L } / 60_000
        val byPlace = compareBy<String> { saved.indexOf(it) }
        val sorted = row.sortedWith(
            if (auto) compareByDescending<String> { minutes(current, it) }.thenByDescending { minutes(past, it) }.then(byPlace) else byPlace,
        )
        if (sorted != row.toList()) { row.clear(); row += sorted }
    }

    private fun savedRow() = prefs.getString("row", null)?.split(",")?.filter { it.isNotEmpty() }

    private fun entry(i: LauncherActivityInfo): AppEntry {
        val d = i.getIcon(0)
        val size = 192
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        if (d is AdaptiveIconDrawable) {
            // Adaptive layers are 108 units wide with 72 visible. The grid clips them all to the same shape.
            val extra = size / 4
            listOf(d.background, d.foreground).forEach { it?.setBounds(-extra, -extra, size + extra, size + extra); it?.draw(c) }
        } else {
            d.setBounds(0, 0, size, size); d.draw(c)
        }
        return AppEntry(i.applicationInfo.packageName, i.componentName, i.label.toString(), bmp.asImageBitmap(), tint(bmp))
    }

    private fun tint(b: Bitmap): Color {
        val s = b.scale(8, 8)
        val hsv = FloatArray(3)
        val best = (0 until 64).map { s.getPixel(it % 8, it / 8) }.filter { AColor.alpha(it) > 200 }
            .maxByOrNull { AColor.colorToHSV(it, hsv); hsv[1] * hsv[2] } ?: return Color(0xFF6D7BFF)
        AColor.colorToHSV(best, hsv)
        hsv[2] = hsv[2].coerceAtLeast(0.6f)
        return Color(AColor.HSVToColor(hsv))
    }

    fun app(pkg: String) = apps.firstOrNull { it.pkg == pkg }

    fun open(a: AppEntry, options: Bundle?) = try {
        launcherApps.startMainActivity(a.component, Process.myUserHandle(), null, options); true
    } catch (e: RuntimeException) { Log.w("Cinematic", "open ${a.pkg}", e); false }

    fun toggleRow(pkg: String) { if (!row.remove(pkg)) row.add(pkg); saveRow(); if (auto) arrange(); loadArt() }
    fun move(from: Int, to: Int) { row.add(to, row.removeAt(from)) }
    /** Also keeps disabled apps, so they return to their place once enabled again. */
    fun saveRow() {
        val saved = savedRow().orEmpty()
        val next = if (auto) saved.filter { it in row || app(it) == null } + (row - saved.toSet())
        else row + (saved.filter { app(it) == null } - row.toSet())
        prefs.edit().putString("row", next.joinToString(",")).apply()
    }

    fun refresh() {
        val ctx = getApplication<Application>()
        language = spoken()
        if (locale != ctx.resources.locale) {
            locale = ctx.resources.locale
            weatherAt = 0
            loadApps(); changeNews()
        }
        val now = System.currentTimeMillis()
        located = ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        service = serviceOn()
        installer = ctx.packageManager.canRequestPackageInstalls()
        ease()
        if (allowing) { allowing = false; if (installer) installUpdate() }
        default = ctx.packageManager.resolveActivity(home, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            ?.activityInfo?.packageName == ctx.packageName
        if (default && left) leave(false)
        quietly("hours") {
            val (all, daily) = withContext(Dispatchers.IO) {
                if (usage.allowed()) usage.months() to usage.days() else null to emptyMap()
            }
            months = all; days = daily
            if (auto) arrange()
        }
        if (weatherAt > 0 && now - weatherAt > 12 * 60 * 60_000L) weather = null
        if (located && old(weatherAt) && weatherJob?.isActive != true) weatherJob = quietly("weather") {
            try { withContext(Dispatchers.IO) { sky.download() }?.let { weather = it; weatherAt = now } } finally { weatherLost = weather == null }
        }
        if (old(newsAt) && newsJob?.isActive != true) loadNews() else if (learned) rankNews()
        loadArt()
        loadReleases()
        watchUpdates()
    }

    /** Saves the date only when there is nothing new. With an update waiting it looks again after a restart, and the badge comes back. */
    private fun watchUpdates() {
        val now = System.currentTimeMillis()
        if (welcoming || update != null || updating.busy || !old(updateAt) || now - prefs.getLong("checked", 0) in 0..WEEK) return
        updateAt = now
        quietly("update") {
            update = withContext(Dispatchers.IO) { updates.latest() }
            if (update == null) prefs.edit().putLong("checked", now).apply() else updating = Updating.FOUND
        }
    }

    fun checkUpdate() = update(Updating.CHECKING) {
        update = withContext(Dispatchers.IO) { updates.latest() }
        updating = if (update == null) Updating.LATEST else Updating.FOUND
    }

    fun installUpdate() {
        val ctx = getApplication<Application>()
        val page = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Without that page the install starts anyway, and Android asks along the way.
        allowing = !installer && runCatching { ctx.startActivity(page) }.isSuccess
        if (!allowing) update(Updating.DOWNLOADING) { withContext(Dispatchers.IO) { updates.install(updates.download(update!!)) } }
    }

    private fun update(what: Updating, block: suspend () -> Unit) {
        if (updating.busy) return
        updating = what
        quietly("update") { try { block() } catch (e: Exception) { updating = Updating.LOST; throw e } }
    }

    fun counting() = usage.allowed()

    fun serviceOn() = Settings.Secure.getString(getApplication<Application>().contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        .contains("cinematic.launcher.HomeRedirectService")

    fun leave(yes: Boolean) {
        left = yes
        prefs.edit().putBoolean(LEFT, yes).apply()
        canBeHome(!yes)
    }

    fun canBeHome(yes: Boolean) {
        val ctx = getApplication<Application>()
        ctx.packageManager.setComponentEnabledSetting(
            ComponentName(ctx, "cinematic.launcher.HomeScreen"),
            if (yes) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
        )
    }

    /** A time in the future counts as old. It happens when the tablet sets its clock back. */
    private fun old(at: Long) = System.currentTimeMillis() - at !in 0..HALF_HOUR

    /** Language picked by hand for the app, null if it follows the tablet. Android stores it and lists it in its own settings too. */
    var language by mutableStateOf(spoken()); private set
    private fun spoken() = locales.applicationLocales.takeIf { !it.isEmpty }?.let { Lang.of(it[0]) }
    fun speak(l: Lang?) {
        language = l
        locales.applicationLocales = if (l == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(l.code)
    }

    fun toggleTopic(t: Topic) {
        topics = if (t in topics) topics - t else topics + t
        prefs.edit().putStringSet("topics", topics.map { it.name }.toSet()).apply()
        changeNews()
    }

    fun newsFrom(s: Source) {
        source = s
        prefs.edit().putString("source", s.name).apply()
        changeNews()
    }

    fun customize(l: Lang) {
        chosen = l
        prefs.edit().putString("custom", l.name).apply()
        if (source != Source.OWN) changeNews()
    }

    private fun changeNews() {
        newsJob?.cancel()
        newsAt = 0
        // Several choices in a row start a single download.
        loadNews(wait = 700)
    }

    /** Learns from an opened article. The order changes on the next return Home, not under the finger. */
    fun read(n: News) {
        taste = taste.after(n, System.currentTimeMillis())
        learned = true
        // On this thread: a late save from another one could bring back a taste that was just cleared.
        runCatching { taste.save(tasteFile) }.onFailure { Log.w("Cinematic", "taste", it) }
    }

    fun forgetTaste() {
        taste = Taste()
        tasteFile.delete()
        learned = true
        rankNews()
    }

    /** Sorts the news already downloaded. A download in progress sorts them anyway when it ends. */
    private fun rankNews() {
        if (old(newsAt)) return
        newsJob?.cancel()
        loadNews(download = false)
    }

    private fun loadNews(wait: Long = 0, download: Boolean = true) {
        newsJob = quietly("news") {
            delay(wait)
            val chosen = sections(subjects, editions)
            suspend fun ranked() = taste.let { t -> withContext(Dispatchers.IO) { feed.cached(chosen, t) } }
            if (download) try {
                feed.download(chosen) { if (news.isEmpty()) show(ranked()) }
                newsAt = System.currentTimeMillis()
            } catch (e: HttpError) {
                // Google said no: asking again every minute makes it worse.
                newsAt = System.currentTimeMillis() - HALF_HOUR + 5 * 60_000L
                throw e
            }
            learned = false
            val list = ranked()
            withContext(Dispatchers.IO) { feed.prune(list) }
            show(list)
            for (n in list.filter { !it.image.exists() }) {
                // One at a time: Google answers 429 when requests come too close together.
                val ok = withContext(Dispatchers.IO) { runCatching { feed.loadImage(n) }.getOrDefault(false) }
                if (ok) ready[n.image] = true
                delay(1_500)
            }
        }
    }

    internal fun show(list: List<News>) {
        // A deleted picture has to be marked as missing, or nobody notices when it is downloaded again.
        list.forEach { if (it.image.exists()) ready[it.image] = true else ready.remove(it.image) }
        news = list
    }

    private fun loadReleases() {
        val today = LocalDate.now()
        if (!loaded || top == Top.PANELS || releasesDay == today || releasesJob?.isActive == true) return
        releasesJob = quietly("releases") {
            var all = withContext(Dispatchers.IO) { schedule.cached(today) }
            if (all == null) {
                if (!old(releasesAt)) return@quietly
                releasesAt = System.currentTimeMillis()
                all = withContext(Dispatchers.IO) { schedule.download(today, brands.mapNotNull { it.channel }.toSet(), channels) }
            }
            val shown = highlights(all, channels, today)
            val scenes = shown.toList().mapNotNull { it?.picture }
            withContext(Dispatchers.IO) {
                stills.prune(scenes)
                scenes.filter { !stills.file(it).exists() }.forEach { runCatching { stills.download(it, if (tall) 1920 else 1000) } }
            }
            releases = shown
            releasesDay = today
        }
    }

    private fun loadArt() {
        if (artJob?.isActive == true) return
        artJob = quietly("art") {
            val home = row.mapNotNull(::brandOf)
            val drawer = apps.mapNotNull { brandOf(it.pkg) } - home.toSet()
            val scenes = home.flatMap { b -> b.scenes.map { it to b } } + drawer.flatMap { b -> (if (b.wall) b.scenes else b.scenes.take(1)).map { it to b } }
            for ((scene, width) in scenes.map { (s, b) -> s to if (b.wall) 240 else 1000 }) {
                val f = art.file(scene)
                if (ready[f] == true) continue
                if (!f.exists()) {
                    if (System.currentTimeMillis() - (refused[f] ?: 0L) < HALF_HOUR) continue
                    val got = withContext(Dispatchers.IO) { runCatching { art.download(scene, width) } }
                    // Offline is worth retrying soon. A refusal from the server is not.
                    if (got.getOrNull() == false || got.exceptionOrNull() is HttpError) refused[f] = System.currentTimeMillis()
                }
                if (f.exists()) ready[f] = true
            }
        }
    }
}
