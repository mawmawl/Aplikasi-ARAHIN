package com.example.arahin.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material3.Text as M3Text

/** Design-system text: Plus Jakarta Sans, palette-aware colour, tabular figures where asked. */
@Composable
fun Text(
    text: String,
    style: TextStyle = Ts.body,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    val p = LocalPalette.current
    M3Text(
        text = text,
        modifier = modifier,
        style = style.copy(fontFamily = LocalFontFamily.current),
        color = if (color == Color.Unspecified) p.ink1 else color,
        maxLines = maxLines,
        textAlign = textAlign,
        softWrap = softWrap,
    )
}

@Composable
fun DividerLine(color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.height(1.dp).fillMaxWidth().background(if (color == Color.Unspecified) p.divider else color))
}

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))

/** A horizontal row, vertically centred, with a gap between children. */
@Composable
fun HRow(
    gap: Dp = 8.dp,
    modifier: Modifier = Modifier,
    vertical: Alignment.Vertical = Alignment.CenterVertically,
    horizontal: Alignment.Horizontal = Alignment.Start,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap, alignment = horizontal),
        verticalAlignment = vertical,
        content = content,
    )
}

@Composable
fun VCol(
    gap: Dp = 8.dp,
    modifier: Modifier = Modifier,
    horizontal: Alignment.Horizontal = Alignment.Start,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = horizontal,
        content = content,
    )
}

/** Fixed square helper for icon slots. */
@Composable
fun IconSlot(name: String, size: Dp, color: Color = Color.Unspecified, stroke: Float = 1.7f) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        VIcon(name, size, color, stroke)
    }
}

/**
 * Editable field styled like the board's search pills. Screens bind it to `ArahinState` so typing
 * actually filters what is on screen.
 */
@Composable
fun ArahinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 15,
    placeholder: String? = null,
    masked: Boolean = false,
    /** Decimal keypad for numbers such as litres and kilometres. */
    number: Boolean = false,
) {
    val p = LocalPalette.current
    val base = TextStyle(
        fontFamily = LocalFontFamily.current,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.SemiBold,
        color = p.ink1,
    )
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty() && placeholder != null) {
            Text(placeholder, base.copy(fontWeight = FontWeight.Normal), p.ink2)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = base,
            cursorBrush = SolidColor(p.green),
            keyboardOptions = KeyboardOptions(
                keyboardType = when {
                    masked -> KeyboardType.Password
                    number -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
            ),
            visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Tap target with tactile feedback: the surface dips slightly while pressed.
 *
 * A real app needs to acknowledge a touch, but the design has no Material ripple — so this scales
 * instead of splashing, and it also carries a content description for screen readers.
 */
@Composable
fun Modifier.tapScale(
    onClick: () -> Unit,
    label: String? = null,
    pressedScale: Float = 0.97f,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, label = "press")
    var m = this.graphicsLayer { scaleX = scale; scaleY = scale }
    if (label != null) m = m.semantics { contentDescription = label }
    return m.clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/** Human labels for the icon buttons, so TalkBack says something useful. */
fun iconLabel(icon: String): String = when (icon) {
    "back" -> "Kembali"
    "close" -> "Tutup"
    "menu" -> "Menu"
    "search" -> "Cari"
    "bell" -> "Notifikasi"
    "heart" -> "Simpan tempat"
    "share" -> "Bagikan"
    "crosshair" -> "Pusatkan peta"
    "layers" -> "Lapisan peta"
    "plus" -> "Tambah"
    "minus" -> "Kurangi"
    "offline" -> "Peta offline"
    "bookmark" -> "Tandai"
    "check" -> "Terpilih"
    "route" -> "Rute"
    "navigate" -> "Navigasi"
    "trash" -> "Hapus"
    "clock" -> "Riwayat"
    "map" -> "Peta"
    "user" -> "Profil"
    "home" -> "Beranda"
    "compass" -> "Jelajahi"
    "pin" -> "Lokasi"
    else -> icon.replaceFirstChar { it.uppercase() }
}

/**
 * The ARAHIN mark, as shipped in `assets/logo/arahin_mark.png`.
 *
 * The mark carries no lettering, so screens pair it with the "ARAHIN" wordmark — that keeps the brand
 * name readable while every logo position in the app shows the real artwork.
 */
@Composable
fun ArahinMark(size: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        model = "file:///android_asset/logo/arahin_mark.png",
        contentDescription = "Logo ARAHIN",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/** Mark + wordmark lockup used in the splash, login and profile headers. */
@Composable
fun ArahinLockup(markSize: Dp = 26.dp, textStyle: TextStyle = Ts.h2) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ArahinMark(markSize)
        HSpace(8.dp)
        Text("ARAHIN", textStyle)
    }
}
