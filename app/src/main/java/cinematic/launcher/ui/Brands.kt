package cinematic.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import cinematic.launcher.AppEntry
import cinematic.launcher.R
import kotlin.math.sqrt

/**
 * An app about films. The card goes [from] one colour [to] another behind the [logo], and [color] is the one that stands for the app
 * in the charts. [scenes] are TVmaze image paths, and the card rotates through them. [channel] is the name of the service on TVmaze.
 */
class Brand(
    val packages: List<String>, val scenes: List<String>, val color: Color, val from: Color, val to: Color,
    val captioned: Boolean = false, val diary: Boolean = false, val channel: String? = null, val logo: @Composable () -> Unit,
) {
    /** The card shows many posters at once instead of one scene. */
    val wall get() = scenes === POSTERS
}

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

/** Logos of any shape take up about the same area, so none looks bigger than the others. */
@Composable
private fun Wordmark(id: Int) {
    val logo = painterResource(id)
    val ratio = logo.intrinsicSize.run { width / height }
    Image(logo, null, Modifier.width(sqrt(14_500 * ratio).coerceAtMost(210f).dp), contentScale = ContentScale.FillWidth)
}

/** For the services without a logo that can be included. */
@Composable
private fun Name(text: String) = BasicText(
    text, Modifier.width(210.dp).height(120.dp).wrapContentHeight(), style(56.sp, weight = FontWeight.Bold).copy(textAlign = TextAlign.Center, letterSpacing = (-.03).em, lineHeight = 1.em),
    maxLines = text.count { it == '\n' } + 1, softWrap = false, autoSize = TextAutoSize.StepBased(24.sp, 56.sp),
)

/** Series that people who love films keep talking about. */
private val POSTERS = listOf(
    "548/1371406", "397/992910", "487/1219631", "504/1262352", "500/1252264", "506/1265637", "629/1574642", "490/1226764",
    "453/1134275", "504/1260189", "501/1253519", "564/1411764", "192/482341", "564/1411766", "536/1340287",
)

private fun service(
    vararg packages: String, color: Long, from: Long, to: Long, logo: Int = 0, name: String = "", scenes: List<String> = POSTERS, channel: String? = null, diary: Boolean = false,
) = Brand(packages.toList(), scenes, Color(color), Color(from), Color(to), diary = diary, channel = channel) { if (logo != 0) Wordmark(logo) else Name(name) }

/** An app to rate, review and keep track of films. Time spent there is not time spent watching. */
private fun diary(pkg: String, color: Long, from: Long, to: Long, logo: Int = 0, name: String = "") = service(pkg, color = color, from = from, to = to, logo = logo, name = name, diary = true)

/** In the order they take on Home the first time. */
val brands = listOf(
    Brand(
        listOf("com.netflix.mediaclient"), listOf("423/1059627", "549/1373097", "231/577584", "70/175854", "400/1000750"),
        Color(0xFFE50914), Color(0xFF0B0B0E), Color(0xFF3A0410), captioned = true, channel = "Netflix",
    ) { NetflixN(66.dp) },
    Brand(
        listOf("com.amazon.avod.thirdpartyclient", "com.amazon.avod"), listOf("396/991700", "514/1285813", "245/613127", "444/1110109", "422/1057442"),
        Color(0xFF1A98FF), Color(0xFF032A66), Color(0xFF0B63CF), channel = "Prime Video",
    ) { Wordmark(R.drawable.logo_prime) },
    Brand(
        listOf("com.disney.disneyplus"), listOf("412/1030745", "619/1548114", "388/970215", "218/547389", "494/1236319"),
        Color(0xFF27D3E6), Color(0xFF03202F), Color(0xFF0D8699), channel = "Disney+",
    ) { DisneyLogo() },
    Brand(
        listOf("com.wbd.stream", "com.hbo.hbonow"), listOf("443/1108600", "218/547436", "219/547657", "213/533549", "559/1398247"),
        Color(0xFF8B45FF), Color(0xFF260750), Color(0xFF6A2BE0), channel = "HBO Max",
    ) { Wordmark(R.drawable.logo_hbo) },
    Brand(
        listOf("com.google.android.youtube"), emptyList(), Color(0xFFFF4D5E), Color(0xFF121016), Color(0xFF8D1026), captioned = true,
    ) { YouTubeLogo() },

    // Worldwide
    service("com.apple.atve.androidtv.appletv", "com.apple.atve.sony.appletv", color = 0xFFC9CCD6, from = 0xFF08080A, to = 0xFF3B3D45, logo = R.drawable.logo_appletv, scenes = listOf("397/992687", "471/1178812"), channel = "Apple TV"),
    service("com.cbs.ca", "com.cbs.app", color = 0xFF2E7BFF, from = 0xFF001A5C, to = 0xFF0064FF, name = "Paramount+", scenes = listOf("408/1021720", "541/1353629"), channel = "Paramount+"),
    service("com.crunchyroll.crunchyroid", color = 0xFFFF6A00, from = 0xFF4A1A00, to = 0xFFF06400, logo = R.drawable.logo_crunchyroll, scenes = listOf("525/1313477", "298/747476", "374/936586", "521/1302869"), channel = "Crunchyroll"),
    service("com.discovery.discoveryplus.mobile", "com.discovery.dplay", color = 0xFF4D7DFF, from = 0xFF05070F, to = 0xFF142A6B, logo = R.drawable.logo_discovery, scenes = listOf("222/556384", "80/201960"), channel = "discovery+"),
    service("com.viki.android", color = 0xFF3FA0FF, from = 0xFF041C3A, to = 0xFF0C7BE0, name = "Viki", scenes = listOf("296/741369", "219/548119"), channel = "Viki"),
    service("com.iqiyi.i18n", color = 0xFF00CC4C, from = 0xFF02200F, to = 0xFF00893A, logo = R.drawable.logo_iqiyi, scenes = listOf("646/1616164", "425/1064368"), channel = "iQIYI"),
    service("com.dramafever.shudder", color = 0xFFE8412F, from = 0xFF0A0606, to = 0xFF5E0F0A, logo = R.drawable.logo_shudder, scenes = listOf("218/547194"), channel = "Shudder"),
    service("com.curiosity.curiositystream", color = 0xFFF5A623, from = 0xFF0B0E14, to = 0xFF5C3A06, logo = R.drawable.logo_curiosity),

    // North America
    service("com.hulu.plus", color = 0xFF1CE783, from = 0xFF04120C, to = 0xFF0B4A2E, logo = R.drawable.logo_hulu, scenes = listOf("553/1384143", "317/792816"), channel = "Hulu"),
    service("com.peacocktv.peacockandroid", color = 0xFFFCCC12, from = 0xFF060607, to = 0xFF2A2A33, logo = R.drawable.logo_peacock, scenes = listOf("451/1128166"), channel = "Peacock"),
    service("com.bydeluxe.d3.android.program.starz", color = 0xFF35B8B0, from = 0xFF031414, to = 0xFF0B5F5B, logo = R.drawable.logo_starz, scenes = listOf("219/547532", "223/557606", "220/551899"), channel = "STARZ"),
    service("com.epix.epix.now", color = 0xFFD8A84A, from = 0xFF0C0905, to = 0xFF5A4215, logo = R.drawable.logo_mgm, scenes = listOf("229/574782", "408/1022357"), channel = "MGM+"),
    service("com.amcplus.amcfullepisodes", color = 0xFFA9B4C6, from = 0xFF07080B, to = 0xFF343C4C, name = "AMC+", scenes = listOf("423/1059078", "4/12052", "5/14648", "413/1033377"), channel = "AMC+"),
    service("com.britbox.us", color = 0xFF4C7DFF, from = 0xFF060B24, to = 0xFF1B3BA8, logo = R.drawable.logo_britbox, scenes = listOf("222/556148", "223/557681", "14/36331")),
    service("ca.bellmedia.cravetv", color = 0xFF19B5FE, from = 0xFF02172B, to = 0xFF0777B8, logo = R.drawable.logo_crave, scenes = listOf("597/1494637", "88/221151", "219/547796"), channel = "Crave"),

    // Italy
    service("it.rainet", color = 0xFF0A9CFF, from = 0xFF03122E, to = 0xFF0B3F96, logo = R.drawable.logo_raiplay, scenes = listOf("307/767946", "224/561801", "220/550691")),
    service("it.fabbricadigitale.android.videomediaset", color = 0xFF9B4DFF, from = 0xFF07060F, to = 0xFF1D1440, logo = R.drawable.logo_infinity, scenes = listOf("603/1507780", "227/569908")),
    service("com.nowtv.it", "com.bskyb.nowtv.beta", color = 0xFF14C8B4, from = 0xFF011F22, to = 0xFF007C80, logo = R.drawable.logo_now, scenes = listOf("223/557943", "530/1325858", "441/1103560")),
    service("it.sky.anywhere", color = 0xFF2F8CFF, from = 0xFF030A1C, to = 0xFF0A2E6E, logo = R.drawable.logo_skygo, scenes = listOf("530/1325858", "223/557943")),
    service("it.telecomitalia.cubovision", color = 0xFFFF3148, from = 0xFF070B2C, to = 0xFF1A2A9C, logo = R.drawable.logo_timvision, scenes = listOf("317/792816", "219/547646")),
    service("com.mgmedia.androidApp", color = 0xFFFF4438, from = 0xFF3A0505, to = 0xFFD3211B, name = "CHILI"),

    // France
    service("fr.tf1.mytf1", color = 0xFF5B6CFF, from = 0xFF05052E, to = 0xFF1B22B8, logo = R.drawable.logo_tf1, scenes = listOf("308/771040", "223/558038"), channel = "TF1+"),
    service("fr.m6.m6replay", color = 0xFFFFE600, from = 0xFF0A0A0C, to = 0xFF34343C, logo = R.drawable.logo_m6, scenes = listOf("341/854344", "226/566497")),
    service("fr.francetv.pluzz", color = 0xFFFF6A5A, from = 0xFF080B14, to = 0xFF1D2B4A, logo = R.drawable.logo_francetv, scenes = listOf("223/559274", "223/558384")),
    service("com.canal.android.canal", color = 0xFFD5D7DE, from = 0xFF050506, to = 0xFF3A3B42, logo = R.drawable.logo_canal, scenes = listOf("222/556522", "219/549549")),
    service("tv.arte.plus7", color = 0xFFFF5A2B, from = 0xFF4A1200, to = 0xFFF2481A, logo = R.drawable.logo_arte, scenes = listOf("295/739653", "223/558003")),
    service("tv.molotov.app", color = 0xFFFFC531, from = 0xFF14100A, to = 0xFF6E4B00, name = "Molotov"),

    // Spain and Latin America
    service("com.a3.sgt", color = 0xFFFF2D6B, from = 0xFF0C0610, to = 0xFF4A0D2C, logo = R.drawable.logo_atresplayer, scenes = listOf("383/958343", "249/624540")),
    service("rtve.tablet.android", color = 0xFFFF7A1A, from = 0xFF0B0808, to = 0xFF33160A, logo = R.drawable.logo_rtve, scenes = listOf("280/702242", "220/551353", "229/572999")),
    service("com.mitelelite", color = 0xFF9B4DFF, from = 0xFF07060F, to = 0xFF1D1440, logo = R.drawable.logo_infinity, scenes = listOf("408/1022242", "449/1124523")),
    service("com.movistarplus.androidtv", color = 0xFF2FB4FF, from = 0xFF012338, to = 0xFF0089CF, logo = R.drawable.logo_movistar, scenes = listOf("477/1194137", "279/697992")),
    service("com.filmin.filmin", color = 0xFF19D3B0, from = 0xFF03201B, to = 0xFF07806A, name = "Filmin"),
    service("com.dla.android", color = 0xFFFF4236, from = 0xFF3A0404, to = 0xFFC81E14, logo = R.drawable.logo_claro, scenes = listOf("223/558516")),
    service("com.univision.prendetv", color = 0xFFFF8A1F, from = 0xFF3D1400, to = 0xFFE8590C, name = "ViX"),
    service("com.globo.globotv", color = 0xFFFF3355, from = 0xFF3B0210, to = 0xFFE3123F, logo = R.drawable.logo_globoplay, scenes = listOf("394/987408")),

    // Germany and Austria
    service("de.prosiebensat1digital.seventv", color = 0xFFC77BFF, from = 0xFF1B0638, to = 0xFF7B2CD6, logo = R.drawable.logo_joyn, scenes = listOf("220/550488", "227/569892")),
    service("de.rtli.tvnow", color = 0xFFFF5A6E, from = 0xFF0C0716, to = 0xFF5A1244, logo = R.drawable.logo_rtl, scenes = listOf("382/956206"), channel = "RTL+"),
    service("de.swr.avp.ard", color = 0xFF4C8DFF, from = 0xFF020D33, to = 0xFF0A3EA8, name = "ARD\nMediathek", scenes = listOf("222/556147", "226/565238")),
    service("com.zdf.android.mediathek", color = 0xFFFA7D19, from = 0xFF0B0D12, to = 0xFF2E3440, logo = R.drawable.logo_zdf, scenes = listOf("449/1122687")),
    service("com.nousguide.android.orftvthek", color = 0xFFFF4A55, from = 0xFF0B0D14, to = 0xFF4A1118, logo = R.drawable.logo_orf, scenes = listOf("242/606842")),

    // United Kingdom and Australia
    service("bbc.iplayer.android", color = 0xFFFF4C98, from = 0xFF08060A, to = 0xFF3A0F26, logo = R.drawable.logo_iplayer, scenes = listOf("90/226570", "222/556171"), channel = "BBC iPlayer"),
    service("air.ITVMobilePlayer", color = 0xFFD6F03A, from = 0xFF06131A, to = 0xFF0F5160, name = "ITVX", scenes = listOf("405/1014389", "221/554785", "92/232151"), channel = "ITVX"),
    service("com.channel4.ondemand", color = 0xFFA8F04A, from = 0xFF071108, to = 0xFF24551A, name = "Channel 4", scenes = listOf("222/556152", "219/549187")),
    service("au.com.stan.and", color = 0xFF1E8CFF, from = 0xFF021B40, to = 0xFF0072F0, logo = R.drawable.logo_stan, scenes = listOf("382/957326", "438/1096697", "286/716597"), channel = "Stan"),

    // Netherlands and Belgium
    service("nl.uitzendinggemist", color = 0xFFFF7A1F, from = 0xFF170A02, to = 0xFFA84300, logo = R.drawable.logo_npo, scenes = listOf("227/569840", "223/559182")),
    service("nl.rtl.videoland.v2", color = 0xFFFF4A5C, from = 0xFF14060A, to = 0xFF7A0F22, name = "Videoland", scenes = listOf("225/563275"), channel = "Videoland"),
    service("be.vrt.vrtnu", color = 0xFF6FE8C8, from = 0xFF041A1C, to = 0xFF0D5C5A, name = "VRT MAX"),

    // Northern Europe
    service("com.viaplay.android", color = 0xFFF0386B, from = 0xFF12040A, to = 0xFF7A0F33, logo = R.drawable.logo_viaplay, scenes = listOf("198/495929"), channel = "Viaplay"),
    service("com.skyshowtime.skyshowtime.google", color = 0xFFA06BFF, from = 0xFF0A0524, to = 0xFF4A1FA8, logo = R.drawable.logo_skyshowtime, scenes = listOf("451/1128166", "219/547523", "394/986671"), channel = "SkyShowtime"),
    service("se.svt.android.svtplay", color = 0xFF35C46A, from = 0xFF03170C, to = 0xFF0B6B36, name = "SVT Play", scenes = listOf("13/34361", "292/731038"), channel = "SVT Play"),
    service("no.nrk.tv", color = 0xFF4F8DFF, from = 0xFF040A1F, to = 0xFF123A9C, logo = R.drawable.logo_nrk, scenes = listOf("225/564751"), channel = "NRK TV"),

    // Romania
    service("ro.antenaplay.app", color = 0xFFFF3B45, from = 0xFF3A0408, to = 0xFFD3141F, logo = R.drawable.logo_antena),
    service("net.cme.voyo.ro", color = 0xFF8A72FF, from = 0xFF12093A, to = 0xFF5B45D6, logo = R.drawable.logo_voyo, scenes = listOf("224/561785")),

    // India
    service("in.startv.hotstar", color = 0xFF3F8CFF, from = 0xFF050A24, to = 0xFF12309C, name = "JioHotstar", channel = "JioHotstar"),

    // Films to buy or rent, free channels, film clubs and sport
    service("com.mubi", color = 0xFF5C7CFF, from = 0xFF03082A, to = 0xFF0A2BD6, logo = R.drawable.logo_mubi),
    service("com.criterionchannel", color = 0xFFC9CDD6, from = 0xFF0A0B0E, to = 0xFF3E424D, name = "Criterion\nChannel"),
    service("com.google.android.videos", color = 0xFF5B9BFF, from = 0xFF08090C, to = 0xFF232A38, logo = R.drawable.logo_googletv),
    service("tv.wuaki", color = 0xFFFF4040, from = 0xFF3A0202, to = 0xFFBF0A0A, logo = R.drawable.logo_rakuten),
    service("tv.pluto.android", color = 0xFFFFF200, from = 0xFF08080A, to = 0xFF2B2A14, logo = R.drawable.logo_pluto),
    service("com.tubitv", color = 0xFFA24DFF, from = 0xFF1E0148, to = 0xFF7408FF, logo = R.drawable.logo_tubi),
    service("com.dazn", color = 0xFFE9F24A, from = 0xFF07090C, to = 0xFF2A3340, logo = R.drawable.logo_dazn, scenes = emptyList()),

    // Players for your own films
    service("com.plexapp.android", color = 0xFFE5A00D, from = 0xFF0C0A06, to = 0xFF3E2E08, logo = R.drawable.logo_plex),
    service("org.jellyfin.mobile", color = 0xFF8F7CFF, from = 0xFF0A0A1E, to = 0xFF3B3FA8, name = "Jellyfin"),
    service("com.mb.android", color = 0xFF52C95A, from = 0xFF04140A, to = 0xFF1C6B2A, name = "Emby"),
    service("com.stremio.one", color = 0xFF9B7BFF, from = 0xFF100A2E, to = 0xFF5A3FC0, name = "Stremio"),
    service("org.xbmc.kodi", color = 0xFF2FB2E8, from = 0xFF03141E, to = 0xFF0C5C80, logo = R.drawable.logo_kodi),
    service("org.videolan.vlc", color = 0xFFFF8A1A, from = 0xFF2E1200, to = 0xFFD96400, name = "VLC"),

    // Diaries
    diary("com.letterboxd.letterboxd", 0xFF00D85A, 0xFF0B0F13, 0xFF2C3440, R.drawable.logo_letterboxd),
    diary("tv.trakt.trakt", 0xFFC04DFF, 0xFF14061F, 0xFF6A1B9A, R.drawable.logo_trakt),
    diary("com.imdb.mobile", 0xFFF5C518, 0xFF0B0B0C, 0xFF33301C, R.drawable.logo_imdb),
    diary("com.tozelabs.tvshowtime", 0xFFFFD400, 0xFF0C0B06, 0xFF544600, name = "TV Time"),
    diary("com.serializdmobile", 0xFF4FD6B0, 0xFF04161A, 0xFF14595C, name = "Serializd"),
    diary("com.simkl.lists", 0xFFAEB6C4, 0xFF08090B, 0xFF383D48, name = "Simkl"),
    diary("com.moviebase", 0xFF5C9DFF, 0xFF060D1E, 0xFF1C4C9C, name = "Moviebase"),
    diary("com.michaldrabik.showly2", 0xFFFF5C6C, 0xFF16080B, 0xFF7A1F2C, name = "Showly"),
    diary("com.justwatch.justwatch", 0xFFFBC500, 0xFF06090D, 0xFF1C3146, R.drawable.logo_justwatch),
    diary("com.it.mymovies", 0xFFFF9A2E, 0xFF1C0C02, 0xFF9C4A06, name = "MYmovies"),
)

fun brandOf(pkg: String) = brands.firstOrNull { pkg in it.packages }

/** The brand’s colour or, without one, the brightest in the icon. */
fun toneOf(app: AppEntry) = brandOf(app.pkg)?.color ?: app.tint
