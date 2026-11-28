package com.example.arahin.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * A map drawing surface whose lambda draws in the design's own viewBox units (e.g. 280x120 for a
 * card thumbnail, 390x844 for a full screen), scaled to whatever box it lands in.
 */
@Composable
fun MapArt(
    modifier: Modifier = Modifier,
    vbW: Float,
    vbH: Float,
    shape: Shape = RoundedCornerShape(0.dp),
    color: Color? = null,
    draw: DrawScope.() -> Unit,
) {
    val p = LocalPalette.current
    Box(modifier.clip(shape).background(color ?: p.map)) {
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / vbW
            val sy = size.height / vbH
            withTransform({ scale(sx, sy, pivot = Offset.Zero) }) { draw() }
        }
    }
}

/** Stroke an SVG path (viewBox units) with the palette colour. */
fun DrawScope.strokePath(d: String, color: Color, width: Float, cap: StrokeCap = StrokeCap.Round, dashed: Boolean = false) {
    drawPath(
        path = Ico.pathData(d),
        color = color,
        style = Stroke(
            width = width,
            cap = cap,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4f, 4f)) else null,
        ),
    )
}

fun DrawScope.fillPath(d: String, color: Color) {
    drawPath(Ico.pathData(d), color)
}

fun DrawScope.dot(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color, r, Offset(cx, cy))
}