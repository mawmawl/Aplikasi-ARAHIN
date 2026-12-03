package com.example.arahin.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clearance for the real system status bar.
 *
 * The board drew a fake iOS row ("9:41" + signal + battery), but a real phone already paints its own
 * status bar — so this only reserves the inset and draws nothing.
 */
@Composable
fun StatusBar() {
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
}

/**
 * Clearance for the real navigation / gesture bar.
 *
 * Same reasoning as [StatusBar]: Android draws its own home indicator, so no bar is painted here.
 */
@Composable
fun HomeIndicator() {
    Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars))
}

private val dockTabs = listOf("home" to "Home", "compass" to "Explore", "route" to "Plan", "map" to "Map", "user" to "Profile")

/** What each tab reads on screen; the key stays English because screens pass `dock = "Home"`. */
private val dockLabels = mapOf(
    "Home" to "Beranda", "Explore" to "Jelajah", "Plan" to "Rencana",
    "Map" to "Peta", "Profile" to "Profil",
)

/** Where each dock tab goes; the dock is the app's primary navigation, so every tab must react. */
private val dockRoutes = mapOf(
    "Home" to "04", "Explore" to "05", "Plan" to "11", "Map" to "12", "Profile" to "15",
)

/** 30dp-radius floating glass dock, 358x62dp, active tab in a 62x46dp pill. */
@Composable
fun BottomDock(active: String, onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            GlassSurface(
                Modifier.fillMaxWidth().height(Dim.dockH),
                shape = RoundedCornerShape(Rs.nav),
                fill = p.dock,
                border = p.glassBorder,
                blurRadius = 32.dp,
                shadowRadius = 12.dp,
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    dockTabs.forEach { (icon, label) ->
                        val on = label == active
                        Box(
                            Modifier
                                .size(62.dp, 46.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .then(if (on) Modifier.background(p.dockActive) else Modifier)
                                .clickable(enabled = !on) {
                                    dockRoutes[label]?.let(onNavigate)
                                }
                                .semantics { contentDescription = "Tab ${dockLabels[label] ?: label}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                VIcon(
                                    icon, 18.dp,
                                    if (on) p.dockActiveInk else p.dockInk,
                                    if (on) 1.8f else 1.7f,
                                )
                                VSpace(2.dp)
                                Text(
                                    dockLabels[label] ?: label,
                                    tabular(10, if (on) FontWeight.Bold else FontWeight.Medium, 1.1f),
                                    if (on) p.dockActiveInk else p.dockInk,
                                )
                            }
                        }
                    }
                }
            }
        }
        HomeIndicator()
    }
}

/** Theme backdrop: vertical base gradient + the palette's radial glows, drawn across the canvas. */
@Composable
fun GradientBackdrop() {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.baseTop, p.baseBottom)))) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            p.glows.forEach { g ->
                // Radius in width-fractions, like the design's radial-gradient(circle at x y, … r).
                val radius = size.width * g.r
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(g.color, g.color.copy(alpha = 0f)),
                        center = Offset(size.width * g.cx, size.height * g.cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(size.width * g.cx, size.height * g.cy),
                )
            }
        }
    }
}

/** Map backdrop: flat map colour + the drawing lambda (roads, parks, route, pins). */
@Composable
fun MapBackdrop(draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    val p = LocalPalette.current
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().background(p.map)) { draw() }
}

/**
 * One screen: the backdrop, the status bar, the body and (optionally) the dock. Every screen in the
 * app is composed through this so the chrome can never drift between screens.
 */
@Composable
fun ScreenScaffold(
    backdrop: @Composable () -> Unit,
    dock: String? = null,
    onNavigate: (String) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    BackdropHost(backdrop = backdrop) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                StatusBar()
                Box(Modifier.weight(1f)) { content() }
                if (dock != null) {
                    BottomDock(dock, onNavigate)
                } else {
                    HomeIndicator()
                }
            }
        }
    }
}

/** Content column for scrollable/static bodies: 20dp gutters, 350dp of usable width at 390dp. */
@Composable
fun Body(
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    gap: Dp = 16.dp,
    horizontal: Alignment.Horizontal = Alignment.Start,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dim.gutter, vertical = topPadding),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = horizontal,
        content = content,
    )
}

/** Small glass circle button used across the toolbars (40dp or 36dp). */
@Composable
fun CircleGlassButton(
    icon: String,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
    sheet: Boolean = false,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit = {},
) {
    val p = LocalPalette.current
    val color = if (tint == Color.Unspecified) p.ink1 else tint
    if (sheet) {
        GlassSheet(
            Modifier.size(size).tapScale(onClick, label = iconLabel(icon)),
            shape = RoundedCornerShape(size / 2), blurRadius = 30.dp,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { VIcon(icon, iconSize, color) }
        }
    } else {
        Glass(
            Modifier.size(size).tapScale(onClick, label = iconLabel(icon)),
            shape = RoundedCornerShape(size / 2), blurRadius = 24.dp, shadowRadius = 8.dp,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { VIcon(icon, iconSize, color) }
        }
    }
}

/** Spacer that takes the remaining space in a column. */
@Composable
fun androidx.compose.foundation.layout.ColumnScope.Grow() = Spacer(Modifier.weight(1f))

/** Spacer that takes the remaining space in a row. */
@Composable
fun androidx.compose.foundation.layout.RowScope.Grow() = Spacer(Modifier.weight(1f))

@Composable
fun FixedSpace(size: Dp) = Spacer(Modifier.width(size))

/** Satu baris menu: ikon, judul, keterangan kecil, dan tujuan navigasi. */
data class MenuRow(
    val icon: String,
    val label: String,
    val note: String,
    val target: String,
)

/**
 * Menu utama (tombol garis di kiri atas Beranda): scrim gelap + lembar kaca berisi pintasan.
 *
 * Sebelumnya tombol itu membuka Peta, padahal Peta sudah ada di dock, sementara dua layar —
 * Riwayat Perjalanan dan Pengaturan — tidak punya tombol masuk sama sekali.
 */
@Composable
fun MenuSheet(rows: List<MenuRow>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(Color(0x5910130F))
                .clickable(interactionSource = MutableInteractionSource(), indication = null) { onDismiss() },
        )
        Column(Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
            GlassSheet(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), blurRadius = 34.dp) {
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Menu", tabular(15, FontWeight.SemiBold), p.ink1, Modifier.weight(1f))
                        Box(
                            Modifier.size(28.dp).clip(RoundedCornerShape(14.dp))
                                .clickable(interactionSource = MutableInteractionSource(), indication = null) { onDismiss() },
                            contentAlignment = Alignment.Center,
                        ) { VIcon("close", 14.dp, p.ink2, 1.8f) }
                    }
                    rows.forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(row.target); onDismiss() }
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(p.badge, p.badge.copy(alpha = 0.55f)))),
                                contentAlignment = Alignment.Center,
                            ) { VIcon(row.icon, 17.dp, p.badgeInk, 1.8f) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(row.label, tabular(14, FontWeight.SemiBold), p.ink1)
                                Text(row.note, tabular(11), p.ink2)
                            }
                            VIcon("chevronRight", 15.dp, p.ink2, 1.8f)
                        }
                    }
                    HomeIndicator()
                }
            }
        }
    }
}

/**
 * Modal chooser used by Settings: a dimmed scrim plus a bottom glass sheet of options.
 * Placed inside a screen's root box; taps outside or on an option close it.
 */
@Composable
fun OptionSheet(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(Color(0x5910130F))
                .clickable(interactionSource = MutableInteractionSource(), indication = null) { onDismiss() },
        )
        Column(
            Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) {
            GlassSheet(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                blurRadius = 34.dp,
            ) {
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    Text(
                        title, tabular(15, FontWeight.SemiBold), p.ink1,
                        Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                    options.forEach { option ->
                        val on = option == selected
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelect(option); onDismiss() }
                                .padding(horizontal = 18.dp).height(48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(option, tabular(14), if (on) p.metric else p.ink1, Modifier.weight(1f))
                            if (on) VIcon("check", 16.dp, p.metric, 2f)
                        }
                    }
                    HomeIndicator()
                }
            }
        }
    }
}

/** Small confirmation dialog (About, delete, …). */
@Composable
fun InfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(Color(0x5910130F))
                .clickable(interactionSource = MutableInteractionSource(), indication = null) { onDismiss() },
        )
        GlassSheet(Modifier.fillMaxWidth().padding(28.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text(title, tabular(16, FontWeight.SemiBold), p.ink1)
                Text(body, Ts.secondary, p.ink2, Modifier.padding(top = 8.dp))
                if (actionLabel != null && onAction != null) {
                    PrimaryButton(actionLabel, Modifier.fillMaxWidth().padding(top = 14.dp), height = 44.dp) { onAction() }
                    SecondaryButton("Batal", Modifier.fillMaxWidth().padding(top = 8.dp), height = 44.dp) { onDismiss() }
                } else {
                    PrimaryButton("Tutup", Modifier.fillMaxWidth().padding(top = 14.dp), height = 44.dp) { onDismiss() }
                }
            }
        }
    }
}
