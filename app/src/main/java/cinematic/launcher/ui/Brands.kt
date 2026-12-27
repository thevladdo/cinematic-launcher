package cinematic.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cinematic.launcher.AppEntry
import cinematic.launcher.R

/** [scenes] are TVmaze image paths. The card rotates through them. */
class Brand(
    val packages: List<String>, val color: Color, val from: Color, val to: Color, val scenes: List<String>,
    val captioned: Boolean = false, val logo: @Composable () -> Unit,
)

private fun shape(d: String) = PathParser().parsePathString(d).toPath()

@Composable
fun NetflixN(width: Dp, modifier: Modifier = Modifier) {
    val bars = remember { shape("M0 0h38v200h-38zM73 0h38v200h-38z") }
    val diagonal = remember { shape("M0 0h38l73 200h-38z") }
    Canvas(modifier.size(width, width * 200 / 111)) {
        scale(size.width / 111f, Offset.Zero) { drawPath(bars, Color(0xFFB1060F)); drawPath(diagonal, Color(0xFFE50914)) }
    }
}

@Composable
private fun YouTubeLogo() {
    val play = remember { shape("M36 18l24 14-24 14z") }
    Canvas(Modifier.size(96.dp, 68.dp)) {
        scale(size.width / 90f, Offset.Zero) {
            drawRoundRect(Color(0xFFFF0033), size = Size(90f, 64f), cornerRadius = CornerRadius(17f))
            drawPath(play, Color.White)
        }
    }
}

@Composable
private fun DisneyLogo() = Box(Modifier.width(238.dp), Alignment.Center) {
    val arc = remember { shape("M56 62C78 -2 176 -6 197 72") }
    Image(painterResource(R.drawable.logo_disney), null, Modifier.width(238.dp), contentScale = ContentScale.FillWidth)
    Canvas(Modifier.offset(y = (-30).dp).size(230.dp, 80.dp)) {
        scale(size.width / 230f, Offset.Zero) {
            drawPath(arc, Brush.linearGradient(listOf(Color(0x00BBFFFF), Color(0xFFE9FFFF)), Offset(56f, 0f), Offset(197f, 0f)), style = Stroke(5f))
        }
    }
}

@Composable
private fun Wordmark(id: Int, width: Dp) = Image(painterResource(id), null, Modifier.width(width), contentScale = ContentScale.FillWidth)

val brands = listOf(
    Brand(
        listOf("com.netflix.mediaclient"),
        Color(0xFFE50914), Color(0xFF0B0B0E), Color(0xFF3A0410),
        listOf("423/1059627", "549/1373097", "231/577584", "70/175854", "400/1000750"), true,
    ) { NetflixN(66.dp) },
    Brand(
        listOf("com.amazon.avod.thirdpartyclient", "com.amazon.avod"),
        Color(0xFF1A98FF), Color(0xFF032A66), Color(0xFF0B63CF),
        listOf("396/991700", "514/1285813", "245/613127", "444/1110109", "422/1057442"),
    ) { Wordmark(R.drawable.logo_prime, 158.dp) },
    Brand(
        listOf("com.disney.disneyplus"),
        Color(0xFF27D3E6), Color(0xFF03202F), Color(0xFF0D8699),
        listOf("412/1030745", "619/1548114", "388/970215", "218/547389", "494/1236319"),
    ) { DisneyLogo() },
    Brand(
        listOf("com.wbd.stream", "com.hbo.hbonow"),
        Color(0xFF8B45FF), Color(0xFF260750), Color(0xFF6A2BE0),
        listOf("443/1108600", "218/547436", "219/547657", "213/533549", "559/1398247"),
    ) { Wordmark(R.drawable.logo_hbo, 172.dp) },
    Brand(
        listOf("com.google.android.youtube"),
        Color(0xFFFF4D5E), Color(0xFF121016), Color(0xFF8D1026),
        emptyList(), true,
    ) { YouTubeLogo() },
)

fun brandOf(pkg: String) = brands.firstOrNull { pkg in it.packages }

/** The brand’s colour or, for an unknown app, the brightest one in its icon. */
fun toneOf(app: AppEntry) = brandOf(app.pkg)?.color ?: app.tint
