package cinematic.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

private fun square(x: Float, y: Float) = "M${x + 1.6f} ${y}h3.2a1.6 1.6 0 0 1 1.6 1.6v3.2a1.6 1.6 0 0 1-1.6 1.6h-3.2a1.6 1.6 0 0 1-1.6-1.6v-3.2a1.6 1.6 0 0 1 1.6-1.6z"

object Icons {
    const val HOME = "M3.5 10.8 12 3.6l8.5 7.2v8.7a1.2 1.2 0 0 1-1.2 1.2h-4.6v-6h-5.4v6H4.7a1.2 1.2 0 0 1-1.2-1.2z"
    const val NEWS = "M5.5 4.5h13a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1-2.5 2.5h-13a2.5 2.5 0 0 1-2.5-2.5v-10a2.5 2.5 0 0 1 2.5-2.5zM6.8 8.5h4v4h-4zM14 8.7h3.6M14 12.2h3.6M6.8 15.8h10.8"
    const val CLOUD = "M7.2 18.5a4.2 4.2 0 0 1-.5-8.4 5.6 5.6 0 0 1 10.8 1.1 3.7 3.7 0 0 1-.4 7.3z"
    val GRID = square(4f, 4f) + square(13.6f, 4f) + square(4f, 13.6f) + square(13.6f, 13.6f)
    const val GEAR = "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2zM15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0z"
    const val SEARCH = "M17.5 11a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0zM16 16l4.5 4.5"
    const val NEXT = "M9 5l7 7-7 7"
    const val CHECK = "M5 12.5l4.5 4.5L19 7.5"
    const val BOLT = "M13.5 2.5 5 13.5h6l-1 8 8.5-11h-6z"
    const val PLUS = "M12 5v14M5 12h14"
    const val PIN = "M12 22s7.5-6.8 7.5-12.3a7.5 7.5 0 0 0-15 0C4.5 15.2 12 22 12 22zM14.8 9.7a2.8 2.8 0 1 1-5.6 0a2.8 2.8 0 1 1 5.6 0z"
}

@Composable
fun Glyph(path: String, size: Dp, modifier: Modifier = Modifier, color: Color = Ink, fill: Boolean = false, width: Float = 1.7f) {
    val p = remember(path) { PathParser().parsePathString(path).toPath().apply { fillType = PathFillType.EvenOdd } }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, androidx.compose.ui.geometry.Offset.Zero) {
            if (fill) drawPath(p, color)
            drawPath(p, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
