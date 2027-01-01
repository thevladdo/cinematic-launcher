package cinematic.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.R

data class Charge(val percent: Int, val plugged: Boolean)

/** Null on a device without a battery. */
private fun charge(i: Intent?): Charge? {
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 0) ?: 0
    if (scale <= 0 || !i!!.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true)) return null
    return Charge(i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
}

@Composable
fun rememberCharge(): State<Charge?> {
    val ctx = LocalContext.current
    return produceState(null) {
        val receiver = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { value = charge(i) } }
        value = charge(ctx.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        awaitDispose { ctx.unregisterReceiver(receiver) }
    }
}

private val RED = Color(0xFFFF6B5E)
private val AMBER = Color(0xFFFFB35C)

private fun chargeColor(percent: Int): Color =
    if (percent < 35) lerp(RED, AMBER, ((percent - 15) / 20f).coerceAtLeast(0f)) else lerp(AMBER, Ink, ((percent - 35) / 20f).coerceAtMost(1f))

@Composable
fun Battery(c: Charge, modifier: Modifier) {
    val level by animateFloatAsState(c.percent / 100f, tween(900, easing = ExpoOut), label = "battery")
    val gap by animateFloatAsState(if (c.plugged) 80f else 0f, tween(620, easing = ExpoOut), label = "gap")
    val color by animateColorAsState(chargeColor(c.percent), tween(900), label = "charge")
    val name = stringResource(if (c.plugged) R.string.battery_charging else R.string.battery, c.percent)
    Box(modifier.clearAndSetSemantics { contentDescription = name }.size(76.dp), Alignment.Center) {
        Box(
            Modifier.size(42.dp).drawBehind {
                val line = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                val edge = line.width / 2
                val from = -90 - (180 - gap / 2) * (gap / 80f)
                fun arc(c: Color, part: Float) =
                    drawArc(c, from, (360 - gap) * part, false, Offset(edge, edge), Size(size.width - line.width, size.height - line.width), style = line)
                arc(Ink.copy(alpha = .22f), 1f)
                if (level > 0f) arc(color, level)
            },
            Alignment.Center,
        ) {
            Tight(1.12f) { T("${c.percent}", 17.sp, weight = FontWeight.SemiBold) }
            if (c.plugged) Glyph(Icons.BOLT, 14.dp, Modifier.align(Alignment.BottomCenter).offset(y = 5.dp), fill = true, width = .6f)
        }
    }
}
