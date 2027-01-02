package cinematic.launcher

import android.Manifest
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import cinematic.launcher.data.enc
import cinematic.launcher.ui.Actions
import cinematic.launcher.ui.Home
import cinematic.launcher.ui.canvas

/** Largest text scale the panels can hold. Android’s own curve applies: small text grows the most, headings hardly at all. */
const val MAX_TEXT = 1.5f

class MainActivity : ComponentActivity() {
    private val model by viewModels<Model>()
    private var active by mutableStateOf(false)
    private var arrivals by mutableIntStateOf(0)
    private var fromLock by mutableStateOf(true)
    private var homePresses by mutableIntStateOf(0)
    private var offAt = 0L
    private var unlockedAt = 0L
    private var askedAt = 0L
    private var stopped = false
    private var wanted: (() -> Boolean)? = null

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_OFF) offAt = SystemClock.elapsedRealtime() else unlockedAt = SystemClock.elapsedRealtime()
        }
    }
    private val location = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        // After two refusals Android denies without asking again, so the app’s info page is the only way left.
        val unseen = SystemClock.elapsedRealtime() - askedAt < 700
        if (ok) model.refresh()
        else if (unseen && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) details(packageName)
    }

    private val picture = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(model::hang) }

    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Android stops asking after a refusal, and some tablets never ask. The settings page is always there.
        if (it.resultCode != RESULT_OK && SystemClock.elapsedRealtime() - askedAt < 700) homeSettings()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        window.isNavigationBarContrastEnforced = false
        registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_USER_PRESENT) })
        val actions = Actions(
            launch = ::launch, link = ::link,
            allNews = {
                val app = packageManager.getLaunchIntentForPackage("com.google.android.apps.magazines")
                if (app != null) start(app) else link("https://news.google.com/home?${model.editions.first().query}")
            },
            weather = { link("https://www.google.com/search?q=${enc(getString(R.string.weather_query))}&hl=${getString(R.string.language)}") },
            askPhoto = { picture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            askUsage = {
                wanted = model::counting
                val here = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", packageName, null))
                if (!start(here, quiet = true)) start(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            },
            askLocation = { askedAt = SystemClock.elapsedRealtime(); location.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            askHome = {
                model.leave(false)
                askedAt = SystemClock.elapsedRealtime()
                if (!requestHome()) homeSettings()
            },
            askRedirect = {
                val back = model.left
                model.leave(false)
                if (!back || !model.redirecting) {
                    wanted = model::serviceOn
                    start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            },
            accessibility = { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            appInfo = { details(it.pkg) }, ownInfo = { details(packageName) },
            leave = { model.leave(true); start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)) },
        )
        turn()
        setContent {
            LaunchedEffect(model.turning, model.tall) { turn() }
            BoxWithConstraints {
                val own = LocalDensity.current
                val canvas = canvas()
                val k = minOf(constraints.maxWidth / canvas.width.value, constraints.maxHeight / canvas.height.value).coerceAtLeast(.1f)
                CompositionLocalProvider(
                    // The canvas shrinks on small tablets, so text starts a little larger there.
                    LocalDensity provides Density(k, maxOf(own.fontScale, model.size.scale).coerceIn(if (resources.configuration.smallestScreenWidthDp < 720) 1.12f else 1f, MAX_TEXT)),
                ) { Home(model, active, arrivals, fromLock, homePresses, actions) }
            }
        }
    }

    private fun turn() {
        requestedOrientation = when {
            model.turning -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            model.tall -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    override fun onStart() {
        super.onStart()
        if (!model.left) return
        if (model.gestures && model.serviceOn()) { model.asking = true; return }
        // Android only offers Cinematic as Home if it can be one.
        model.canBeHome(true)
        requestHome()
    }

    private fun requestHome(): Boolean {
        val roles = getSystemService(RoleManager::class.java)
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return false
        homeRole.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
        return true
    }
    private fun homeSettings() { if (!start(Intent(Settings.ACTION_HOME_SETTINGS), quiet = true)) start(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }

    override fun onResume() {
        super.onResume()
        model.refresh()
        wanted?.let { model.denied = !it() }
        wanted = null
        // Unlocking into another app and coming Home later does not count as arriving from the lock screen.
        fromLock = offAt > 0 && (unlockedAt < offAt || SystemClock.elapsedRealtime() - unlockedAt < 3_000)
        if (stopped) arrivals++
        offAt = 0; stopped = false
        active = true
    }

    override fun onConfigurationChanged(newConfig: Configuration) { super.onConfigurationChanged(newConfig); model.refresh() }
    override fun onPause() { active = false; super.onPause() }
    override fun onStop() { stopped = true; super.onStop() }
    override fun onDestroy() { unregisterReceiver(screen); super.onDestroy() }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The activity is already paused here even if Home was in front. Only onStop tells the two cases apart.
        if (!stopped) homePresses++
    }

    private fun launch(a: AppEntry, from: Rect?): Boolean {
        val o = if (from == null || from.isEmpty) ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
        else ActivityOptions.makeClipRevealAnimation(window.decorView, from.left.toInt(), from.top.toInt(), from.width.toInt(), from.height.toInt())
        return model.open(a, o.toBundle()).also {
            if (!it) Toast.makeText(this, getString(R.string.launch_failed, a.label), Toast.LENGTH_SHORT).show()
        }
    }

    private fun link(url: String) { start(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    private fun details(pkg: String) { start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))) }

    private fun start(i: Intent, quiet: Boolean = false): Boolean = try {
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (e: RuntimeException) {
        if (!quiet) Toast.makeText(this, R.string.no_app_for_page, Toast.LENGTH_SHORT).show()
        false
    }
}
