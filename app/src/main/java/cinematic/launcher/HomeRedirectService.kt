package cinematic.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Xiaomi tablets only. HyperOS turns off its gestures when the default launcher is not its own, so the default stays
 * Xiaomi’s and this service opens Cinematic whenever that Home shows up. Other tablets just set Cinematic as default.
 */
class HomeRedirectService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!isStockHome(event.className?.toString().orEmpty(), event.text.joinToString(" "))) return
        if (getSharedPreferences("launcher", MODE_PRIVATE).getBoolean(LEFT, false)) return
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }

    override fun onInterrupt() = Unit
}

/** True only for the Home itself. Recent apps, dialogs and folders stay with HyperOS. */
fun isStockHome(cls: String, text: String): Boolean =
    cls.endsWith(".Launcher") && listOf("recent", "récent", "recient").none { text.contains(it, ignoreCase = true) }
