package com.example.arahin.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.arahin.R

/** A radial glow of the spatial backdrop: colour, centre (fractions of the canvas) and radius. */
@Immutable
data class Glow(val color: Color, val cx: Float, val cy: Float, val r: Float)

/**
 * The full Arahin token set. Two instances exist — Warm Forest Smoked Glass and Daylight Frosted
 * Glass — carrying the exact colours of the design source (FigCraft board / HTML studio tokens).
 */
@Immutable
data class ArahinPalette(
    val id: String,
    val isForest: Boolean,
    val ink1: Color,
    val ink2: Color,
    val ink3: Color,
    val baseTop: Color,
    val baseBottom: Color,
    val glows: List<Glow>,
    val glass: Color,
    val glassBorder: Color,
    val sheet: Color,
    val card: Color,
    val cardBorder: Color,
    val sub: Color,
    val divider: Color,
    val pill: Color,
    val pillInk: Color,
    val pillActive: Color,
    val pillActiveInk: Color,
    val dock: Color,
    val dockActive: Color,
    val dockActiveInk: Color,
    val dockInk: Color,
    val badge: Color,
    val badgeInk: Color,
    val metric: Color,
    val map: Color,
    val road: Color,
    val roadMinor: Color,
    val park: Color,
    val route: Color,
    val green: Color,
    val deep: Color,
    val terra: Color,
    val gold: Color,
    val homeBar: Color,
    val statusInk: Color,
    val forestFrom: Color,
    val forestTo: Color,
    val forestBorder: Color,
    val earthFrom: Color,
    val earthTo: Color,
    val earthBorder: Color,
    val whiteTile: Color,
    val whiteInk: Color,
    val whiteInk2: Color,
    val page: Color,
    val onPrimary: Color = Color(0xFFFAFAF7),
)

/** THEME A — Warm Forest Smoked Glass. */
val WarmForestPalette = ArahinPalette(
    id = "smoked",
    isForest = true,
    ink1 = Color(0xFFFAFAF7),
    ink2 = Color(0xFFD8CBB5),
    ink3 = Color(0xFFE5EBDD),
    baseTop = Color(0xFF1B261E),
    baseBottom = Color(0xFF141C16),
    glows = listOf(
        Glow(Color(0xB83F6B4F), 0.16f, 0.10f, 0.46f),
        Glow(Color(0x42B86F52), 0.86f, 0.22f, 0.44f),
        Glow(Color(0xD9294936), 0.22f, 0.88f, 0.52f),
    ),
    glass = Color(0xAD1E2C22),
    glassBorder = Color(0x42D8CBB5),
    sheet = Color(0xE0161F19),
    card = Color(0x14FAFAF7),
    cardBorder = Color(0x33D8CBB5),
    sub = Color(0x17FAFAF7),
    divider = Color(0x29D8CBB5),
    pill = Color(0x1CFAFAF7),
    pillInk = Color(0xFFE5EBDD),
    pillActive = Color(0xFFFAFAF7),
    pillActiveInk = Color(0xFF294936),
    dock = Color(0xC7141C16),
    dockActive = Color(0xFFFAFAF7),
    dockActiveInk = Color(0xFF294936),
    dockInk = Color(0xFFD8CBB5),
    badge = Color(0x2EE5EBDD),
    badgeInk = Color(0xFFE5EBDD),
    metric = Color(0xFFE5EBDD),
    map = Color(0xFF1B241E),
    road = Color(0x47D8CBB5),
    roadMinor = Color(0x1CFAFAF7),
    park = Color(0x703F6B4F),
    route = Color(0xFFE5EBDD),
    green = Color(0xFF3F6B4F),
    deep = Color(0xFF294936),
    terra = Color(0xFFB86F52),
    gold = Color(0xFFC69A55),
    homeBar = Color(0x8CFAFAF7),
    statusInk = Color(0xFFFAFAF7),
    forestFrom = Color(0xE63F6B4F),
    forestTo = Color(0xF2294936),
    forestBorder = Color(0x4DE5EBDD),
    earthFrom = Color(0x42D8CBB5),
    earthTo = Color(0x3DB86F52),
    earthBorder = Color(0x4DD8CBB5),
    whiteTile = Color(0xFFFAFAF7),
    whiteInk = Color(0xFF202420),
    whiteInk2 = Color(0xFF737A73),
    page = Color(0xFF101613),
)

/** THEME B — Daylight Frosted Glass. */
val DaylightPalette = ArahinPalette(
    id = "daylight",
    isForest = false,
    ink1 = Color(0xFF202420),
    ink2 = Color(0xFF737A73),
    ink3 = Color(0xFF3F6B4F),
    baseTop = Color(0xFFFAFAF7),
    baseBottom = Color(0xFFFAFAF7),
    glows = listOf(
        Glow(Color(0xC7E5EBDD), 0.86f, 0.06f, 0.48f),
        Glow(Color(0x57D8CBB5), 0.12f, 0.38f, 0.52f),
    ),
    glass = Color(0xA6FFFFFF),
    glassBorder = Color(0xC7FFFFFF),
    sheet = Color(0xDBFAFAF7),
    card = Color(0xFFFAFAF7),
    cardBorder = Color(0x8AD8CBB5),
    sub = Color(0xFFF5F4EE),
    divider = Color(0xFFEFECE4),
    pill = Color(0xFFF5F4EE),
    pillInk = Color(0xFF202420),
    pillActive = Color(0xFF3F6B4F),
    pillActiveInk = Color(0xFFFAFAF7),
    dock = Color(0xD1FAFAF7),
    dockActive = Color(0xFFE5EBDD),
    dockActiveInk = Color(0xFF3F6B4F),
    dockInk = Color(0xFF737A73),
    badge = Color(0xFFE5EBDD),
    badgeInk = Color(0xFF3F6B4F),
    metric = Color(0xFF3F6B4F),
    map = Color(0xFFF5F4EE),
    road = Color(0xFFFAFAF7),
    roadMinor = Color(0x73D8CBB5),
    park = Color(0xBCE5EBDD),
    route = Color(0xFF3F6B4F),
    green = Color(0xFF3F6B4F),
    deep = Color(0xFF294936),
    terra = Color(0xFFB86F52),
    gold = Color(0xFFC69A55),
    homeBar = Color(0x4D202420),
    statusInk = Color(0xFF202420),
    forestFrom = Color(0xE03F6B4F),
    forestTo = Color(0xF0294936),
    forestBorder = Color(0x4DE5EBDD),
    earthFrom = Color(0x52D8CBB5),
    earthTo = Color(0x42B86F52),
    earthBorder = Color(0x52D8CBB5),
    whiteTile = Color(0xFFFAFAF7),
    whiteInk = Color(0xFF202420),
    whiteInk2 = Color(0xFF737A73),
    page = Color(0xFFE8E4DC),
)

val LocalPalette = staticCompositionLocalOf { WarmForestPalette }

// ---------------------------------------------------------------- typography

val PlusJakartaSans = FontFamily.Default

/** UI font family, loaded from assets so the type scale never depends on generated R ids. */
@Composable
fun rememberPlusJakarta(): FontFamily {
    val assets = androidx.compose.ui.platform.LocalContext.current.assets
    return androidx.compose.runtime.remember(assets) {
        FontFamily(
            Font("fonts/plus_jakarta_sans_regular.ttf", assets, FontWeight.Normal),
            Font("fonts/plus_jakarta_sans_medium.ttf", assets, FontWeight.Medium),
            Font("fonts/plus_jakarta_sans_semibold.ttf", assets, FontWeight.SemiBold),
            Font("fonts/plus_jakarta_sans_bold.ttf", assets, FontWeight.Bold),
            Font("fonts/plus_jakarta_sans_extrabold.ttf", assets, FontWeight.ExtraBold),
        )
    }
}

val LocalFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

object Ts {
    val display = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 34.sp, lineHeight = 38.8.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-0.03f).em,
    )
    val h1 = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 28.sp, lineHeight = 33.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-0.03f).em,
    )
    val h2 = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 20.sp, lineHeight = 25.6.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02f).em,
    )
    val body = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 15.sp, lineHeight = 22.5.sp,
        fontWeight = FontWeight.Normal, letterSpacing = (-0.005f).em,
    )
    val secondary = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 13.sp, lineHeight = 18.9.sp,
        fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum",
    )
    val caption = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 11.sp, lineHeight = 14.9.sp,
        fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum",
    )
    val btn = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 15.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01f).em,
    )
    val label = TextStyle(
        fontFamily = PlusJakartaSans, fontSize = 12.sp, lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 0.04f.em,
    )
}

/** TextStyle with tabular numerals, at the given size/weight — used for all telemetry figures. */
fun tabular(size: Int, weight: FontWeight = FontWeight.Medium, lineHeight: Float = 1.3f) = TextStyle(
    fontFamily = PlusJakartaSans, fontSize = size.sp, lineHeight = (size * lineHeight).sp,
    fontWeight = weight, fontFeatureSettings = "tnum",
)

// ---------------------------------------------------------------- geometry

object Rs {
    val sm = 12.dp
    val md = 16.dp
    val lg = 22.dp
    val hero = 28.dp
    val nav = 30.dp
    val screen = 42.dp
}

object Dim {
    /** Design canvas: 390 x 844 dp. */
    val canvasW = 390.dp
    val canvasH = 844.dp
    val gutter = 20.dp
    val contentW = 350.dp
    val statusH = 44.dp
    val homeH = 24.dp
    val dockH = 62.dp
    val dockBottom = 22.dp
}
