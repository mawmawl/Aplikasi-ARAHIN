package com.example.arahin.design

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect as UIEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The composable painting everything *behind* the glass on this screen (gradient glows, or a map).
 * Glass surfaces re-draw it, translated and blurred — an optical `backdrop-filter` on API 31+.
 */
val LocalBackdropLayer = staticCompositionLocalOf<GraphicsLayer?> { null }

private val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun BackdropHost(
    backdrop: @Composable () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val layer = rememberGraphicsLayer()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .matchParentSize()
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
        ) { backdrop() }
        CompositionLocalProvider(LocalBackdropLayer provides layer) {
            Box(Modifier.fillMaxSize(), content = content)
        }
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.lg),
    fill: Color,
    border: Color,
    blurRadius: Dp = 24.dp,
    shadowRadius: Dp = 24.dp,
    shadowColor: Color = Color(0x4D0E120F),
    gradient: Brush? = null,
    /**
     * Gradasi vertikal dari daftar warna, digambar dengan tinggi permukaan yang sebenarnya. Lebih aman
     * daripada Brush.verticalGradient/linearGradient ber-offset Infinite: pada beberapa versi Compose
     * offset tak terhingga memampatkan seluruh peralihan ke beberapa piksel pertama, menyisakan warna
     * akhir yang datar — terbaca sebagai kotak dengan warna berbeda di dalam kartu.
     */
    gradientColors: List<Color>? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val layer = LocalBackdropLayer.current
    val density = LocalDensity.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    val useBlur = layer != null && blurSupported && blurRadius > 0.dp
    val rPx = with(density) { blurRadius.toPx() }

    Box(
        modifier = modifier
            .onGloballyPositioned { pos = it.positionInRoot() }
            .then(
                if (shadowRadius > 0.dp) Modifier.shadow(shadowRadius, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
                else Modifier,
            )
            .clip(shape),
    ) {
        // 1. the blurred copy of everything behind this surface (its own layer, so children stay crisp)
        if (useBlur && layer != null) {
            androidx.compose.foundation.Canvas(
                Modifier.matchParentSize().graphicsLayer { setBlur(this, rPx) },
            ) {
                clipRect(-pos.x, -pos.y, -pos.x + size.width, -pos.y + size.height) {
                    translate(-pos.x, -pos.y) { drawLayer(layer) }
                }
            }
        }
        // 2. the optical tint
        if (gradientColors != null) {
            Box(
                Modifier.matchParentSize().drawBehind {
                    drawRect(
                        Brush.verticalGradient(gradientColors, startY = 0f, endY = size.height),
                    )
                },
            )
        } else if (gradient != null) {
            Box(Modifier.matchParentSize().background(gradient))
        } else if (fill != Color.Transparent) {
            Box(Modifier.matchParentSize().background(fill))
        }
        // 3. the crisp foreground
        content()
        // 4. the 1dp rim
        Box(Modifier.matchParentSize().border(1.dp, border, shape))
    }
}

private fun setBlur(scope: GraphicsLayerScope, radiusPx: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        scope.renderEffect = UIEffect(radiusPx, radiusPx, TileMode.Clamp)
    }
}

// ---------------------------------------------------------------- surfaces

@Composable
fun Glass(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.lg),
    // Isi kartu pekat, jadi lapisan blur di belakangnya tidak akan terlihat: dibiarkan 0 agar tidak
    // ada penggambaran yang sia-sia. Kartu yang masih ingin tembus pandang memakai GlassSheet.
    blurRadius: Dp = 0.dp,
    shadowRadius: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape,
        // Isi kartu dibuat pekat di atas warna halaman. Sebelumnya p.glass masih setengah transparan
        // (alpha 65%), sehingga bayangan milik kartu itu sendiri menembus permukaannya dan terbaca
        // sebagai bingkai gelap — "siluet kotak" — di dalam kartu putih.
        fill = p.glass.compositeOver(p.page), border = p.glassBorder,
        blurRadius = blurRadius, shadowRadius = shadowRadius, shadowColor = Color(0x4D0E120F),
        content = content,
    )
}

@Composable
fun GlassSheet(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.hero),
    blurRadius: Dp = 34.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape, fill = p.sheet, border = p.glassBorder,
        blurRadius = blurRadius, shadowRadius = 8.dp, shadowColor = Color(0x4D0E120F),
        content = content,
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.md),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape, fill = p.card, border = p.cardBorder,
        blurRadius = 22.dp, shadowRadius = 8.dp, shadowColor = Color(0x140E120F),
        content = content,
    )
}

/** Deep Forest optical tile. */
@Composable
fun ForestTile(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.lg),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape, fill = Color.Transparent, border = p.forestBorder,
        // verticalGradient mengikuti tinggi kartu, jadi gradasinya rata dari atas ke bawah. Versi
        // linearGradient(Offset.Zero, Offset.Infinite) memampatkan seluruh peralihan warna ke beberapa
        // piksel pertama dan menyisakan warna kedua yang datar — itulah "siluet kotak" yang terlihat.
        // Sama seperti EarthTile: alpha 90/95% pada palet membuat peralihan hijau nyaris tak terlihat.
        // Gradasi dipertegas sedikit supaya kartu terbaca bergradasi, bukan satu bidang hijau datar.
        gradientColors = listOf(
            p.forestFrom.copy(alpha = 0.94f).compositeOver(Color(0xFF4F7D60)),
            p.forestTo.copy(alpha = 0.97f).compositeOver(Color(0xFF25442E)),
        ),
        blurRadius = 30.dp, shadowRadius = 10.dp, shadowColor = Color(0x66122017),
        content = content,
    )
}

/** Warm earth optical tile (cream → terracotta). */
@Composable
fun EarthTile(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.lg),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape, fill = Color.Transparent, border = p.earthBorder,
        // Alpha 25% pada palet membuat gradasinya nyaris tak terlihat: kartu terbaca sebagai satu
        // bidang tan datar dengan tepi tegas. Di sini gradasi dibuat lebih pekat agar peralihannya jelas.
        gradientColors = listOf(
            p.earthFrom.copy(alpha = 0.88f).compositeOver(Color(0xFFFBF7F0)),
            p.earthTo.copy(alpha = 0.62f).compositeOver(Color(0xFFF6EFE4)),
        ),
        blurRadius = 30.dp, shadowRadius = 10.dp, shadowColor = Color(0x42181210),
        content = content,
    )
}

/** High-contrast solid Warm White tile. */
@Composable
fun WhiteTile(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Rs.lg),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier, shape = shape, fill = p.whiteTile, border = Color(0x60FAFAF7),
        blurRadius = 0.dp, shadowRadius = 12.dp, shadowColor = Color(0x33101411),
        content = content,
    )
}

@Composable
fun Badge(text: String, modifier: Modifier = Modifier, textColor: Color? = null) {
    val p = LocalPalette.current
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(p.badge)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, tabular(11, FontWeight.SemiBold), textColor ?: p.badgeInk)
    }
}

@Composable
fun PillChip(
    text: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    fontSize: Int = 13,
    horizontalPadding: Dp = 15.dp,
    onClick: () -> Unit = {},
) {
    val p = LocalPalette.current
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(100.dp))
            .background(if (active) p.pillActive else p.pill)
            .then(
                if (active) Modifier else Modifier.border(1.dp, p.glassBorder, RoundedCornerShape(100.dp)),
            )
            .then(if (active) Modifier else Modifier.tapScale(onClick, label = text)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            tabular(fontSize, FontWeight.SemiBold),
            if (active) p.pillActiveInk else p.pillInk,
            Modifier.padding(horizontal = horizontalPadding),
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    icon: String? = null,
    iconSize: Dp = 17.dp,
    shape: Shape = RoundedCornerShape(Rs.md),
    fontSize: Int = 15,
    onClick: () -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier.height(height).tapScale(onClick, label = text), shape = shape, fill = p.green,
        border = Color(0x3DFFFFFF), blurRadius = 0.dp, shadowRadius = 10.dp,
        shadowColor = Color(0x70294936),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            if (icon != null) {
                VIcon(icon, iconSize, p.onPrimary, 1.7f)
                HSpace(8.dp)
            }
            Text(text, tabular(fontSize, FontWeight.SemiBold), p.onPrimary)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    icon: String? = null,
    iconSize: Dp = 16.dp,
    shape: Shape = RoundedCornerShape(Rs.md),
    fontSize: Int = 15,
    onClick: () -> Unit = {},
) {
    val p = LocalPalette.current
    GlassSurface(
        modifier = modifier.height(height).tapScale(onClick, label = text), shape = shape, fill = p.pill,
        border = p.cardBorder, blurRadius = 18.dp, shadowRadius = 0.dp,
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            if (icon != null) {
                VIcon(icon, iconSize, p.ink1, 1.8f)
                HSpace(8.dp)
            }
            Text(text, tabular(fontSize, FontWeight.SemiBold), p.ink1)
        }
    }
}
