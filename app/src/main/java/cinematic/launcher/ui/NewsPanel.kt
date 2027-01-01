package cinematic.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cinematic.launcher.Model
import cinematic.launcher.R
import cinematic.launcher.data.News
import cinematic.launcher.data.ago
import cinematic.launcher.locale

@Composable
fun NewsPanel(m: Model, e: Entrance, modifier: Modifier, link: (String) -> Unit, all: () -> Unit) = Box(modifier) {
    val locale = LocalResources.current.locale
    fun open(n: News) { m.read(n); link(n.link) }
    Row(Modifier.fillMaxWidth().padding(30.dp, 26.dp), verticalAlignment = Alignment.CenterVertically) {
        GoogleG(42.dp); Spacer(Modifier.width(20.dp)); T("Google News", 25.sp, weight = FontWeight.Medium)
        Spacer(Modifier.weight(1f)); T(stringResource(R.string.news_all), 21.sp, Modifier.press(onClick = all), Soft)
    }
    val large = LocalDensity.current.fontScale > 1.2f
    val pages = m.news.chunked(3)
    if (pages.isEmpty()) T(stringResource(R.string.news_empty), 23.sp, Modifier.align(Alignment.Center), Soft)
    else {
        val pager = rememberPagerState { pages.size }
        LaunchedEffect(m.news) { pager.scrollToPage(0) }
        HorizontalPager(pager, Modifier.offset(y = 90.dp).height(216.dp)) { i ->
            val p = pages[i]
            Box(Modifier.fillMaxSize()) {
                Photo(
                    m, p[0],
                    Modifier.fillMaxSize().padding(start = 28.dp, end = 324.dp).press(stringResource(R.string.news_open), 0.98f) { open(p[0]) },
                ) { img ->
                    if (img != null) Thumb(img, Modifier.size(194.dp, 206.dp), 20.dp) { 1.35f - .35f * e.p(.85f, 1.6f) }
                    val x = if (img != null) 218.dp else 0.dp
                    val big = if (img != null) 25 else 31
                    T(
                        p[0].title, big.sp, Modifier.offset(x, 4.dp).width(430.dp - x), weight = FontWeight.Medium,
                        lines = if (img != null && !large) 5 else 4, lineHeight = (big * 1.24f).sp,
                    )
                    T("${ago(p[0].time, locale)}, ${p[0].source}", 18.sp, Modifier.offset(x, 180.dp).width(430.dp - x), Dim)
                }
                Box(Modifier.offset(474.dp, 2.dp).size(1.5.dp, 204.dp).background(Ink.copy(alpha = .16f)))
                p.drop(1).forEachIndexed { k, n ->
                    Photo(
                        m, n,
                        Modifier.offset(500.dp, (k * 112).dp).size(262.dp, 104.dp).enter(e, 1.1f + k * .08f, .7f, dx = 26.dp)
                            .press(stringResource(R.string.news_open), 0.97f) { open(n) },
                    ) { img ->
                        if (img != null) Thumb(img, Modifier.size(84.dp), 18.dp) { 1f }
                        Column(Modifier.padding(start = if (img != null) 102.dp else 0.dp), Arrangement.spacedBy(3.dp)) {
                            T(n.title, 19.sp, weight = FontWeight.Medium, lines = if (large) 2 else 3, lineHeight = 23.sp)
                            T("${ago(n.time, locale)}, ${n.source}", 17.sp, color = Dim)
                        }
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), Arrangement.spacedBy(14.dp)) {
            repeat(pages.size) {
                val on = pager.currentPage == it
                val w by animateDpAsState(if (on) 26.dp else 10.dp, spring(0.8f, 500f), label = "dot")
                Box(Modifier.size(w, 10.dp).background(if (on) Ink else Ink.copy(alpha = .32f), RoundedCornerShape(5.dp)))
            }
        }
    }
}

@Composable
private fun Photo(m: Model, n: News, modifier: Modifier, content: @Composable (ImageBitmap?) -> Unit) = Crossfade(
    rememberImage(n.image.takeIf { m.ready[it] == true }), modifier, tween(500), "photo",
) { Box(Modifier.fillMaxSize()) { content(it) } }

@Composable
private fun Thumb(img: ImageBitmap, modifier: Modifier, radius: Dp, zoom: () -> Float) = Box(modifier.clip(RoundedCornerShape(radius))) {
    Image(img, null, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom(); scaleY = scaleX }, contentScale = ContentScale.Crop)
}

@Composable
private fun GoogleG(size: Dp) {
    val parts = remember {
        listOf(
            0xFF4285F4 to "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z",
            0xFF34A853 to "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z",
            0xFFFBBC05 to "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z",
            0xFFEA4335 to "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z",
        ).map { (c, d) -> Color(c) to PathParser().parsePathString(d).toPath() }
    }
    Canvas(Modifier.size(size)) { scale(this.size.width / 24f, Offset.Zero) { parts.forEach { (c, p) -> drawPath(p, c) } } }
}
