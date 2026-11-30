package com.example.arahin.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Arahin stroke-icon set. The path data is byte-identical to the FigCraft board's vector
 * layers (a 24x24 box), so an icon here and its counterpart in the design file are the same shape.
 */
object Ico {

    fun circ(cx: Float, cy: Float, r: Float): String {
        fun f(v: Float) = ((v * 100).toInt() / 100f).toString()
        return "M${f(cx + r)} ${f(cy)} a${f(r)} ${f(r)} 0 1 1 ${f(-2 * r)} 0 a${f(r)} ${f(r)} 0 1 1 ${f(2 * r)} 0"
    }

    /** Arc stroke path; angles in degrees, 0 = 12 o'clock, clockwise. */
    fun arc(cx: Float, cy: Float, r: Float, a0: Float, a1: Float): String {
        fun pt(a: Float): Pair<Float, Float> {
            val t = Math.toRadians(a.toDouble())
            return Pair((cx + r * sin(t)).toFloat(), (cy - r * cos(t)).toFloat())
        }
        val (x0, y0) = pt(a0)
        val (x1, y1) = pt(a1)
        val large = if (kotlin.math.abs(a1 - a0) > 180f) 1 else 0
        val sweep = if (a1 > a0) 1 else 0
        fun f(v: Float) = ((v * 100).toInt() / 100f).toString()
        return "M${f(x0)} ${f(y0)} A${f(r)} ${f(r)} 0 $large $sweep ${f(x1)} ${f(y1)}"
    }

    val paths: Map<String, String> = mapOf(
        "home" to "M3 10.5 L12 3 L21 10.5 M5 9.5 V20 H19 V9.5",
        "compass" to circ(12f, 12f, 9f) + " M15.5 8.5 L13.5 13.5 L8.5 15.5 L10.5 10.5 Z",
        "route" to circ(6f, 19f, 2.5f) + " " + circ(18f, 5f, 2.5f) +
            " M8.5 19 H12 a3 3 0 0 0 3 -3 V8 a3 3 0 0 1 3 -3",
        "map" to "M3 6 L9 3 L15 6 L21 3 V18 L15 21 L9 18 L3 21 Z M9 3 V18 M15 6 V21",
        "user" to circ(12f, 8f, 4f) + " M4.5 20 a7.5 7.5 0 0 1 15 0",
        "search" to circ(11f, 11f, 7f) + " M20 20 L16.2 16.2",
        "pin" to "M12 21 s-6 -5.33 -6 -10 a6 6 0 1 1 12 0 c0 4.67 -6 10 -6 10 " + circ(12f, 11f, 2.2f),
        "navigate" to "M3 11 L22 2 L13 21 L11 13 Z",
        "bell" to "M18 8 A6 6 0 0 0 6 8 c0 7 -3 9 -3 9 h18 s-3 -2 -3 -9 M13.73 21 a2 2 0 0 1 -3.46 0",
        "offline" to "M21 15 v4 a2 2 0 0 1 -2 2 H5 a2 2 0 0 1 -2 -2 v-4 M7 10 L12 15 L17 10 M12 15 V3",
        "menu" to "M4 8 H20 M4 16 H15",
        "back" to "M15 18 L9 12 L15 6",
        "chevronRight" to "M9 18 L15 12 L9 6",
        "plus" to "M12 5 V19 M5 12 H19",
        "minus" to "M5 12 H19",
        "clock" to circ(12f, 12f, 9f) + " M12 7 V12 L15 14",
        "crosshair" to circ(12f, 12f, 7f) + " M12 2 V5 M12 19 V22 M2 12 H5 M19 12 H22 " + circ(12f, 12f, 2f),
        "layers" to "M12 2 L2 7 L12 12 L22 7 Z M2 12 L12 17 L22 12 M2 17 L12 22 L22 17",
        "share" to circ(18f, 5f, 3f) + " " + circ(6f, 12f, 3f) + " " + circ(18f, 19f, 3f) +
            " M8.6 13.5 L15.4 17.5 M15.4 6.5 L8.6 10.5",
        "heart" to "M20.8 4.6 a5.5 5.5 0 0 0 -7.8 0 L12 5.6 l-1 -1 a5.5 5.5 0 0 0 -7.8 7.8 l1 1 L12 21 l7.8 -7.6 l1 -1 a5.5 5.5 0 0 0 0 -7.8 z",
        "star" to "M12 2 L15.09 8.26 L22 9.27 L17 14.14 L18.18 21.02 L12 17.77 L5.82 21.02 L7 14.14 L2 9.27 L8.91 8.26 Z",
        "check" to "M20 6 L9 17 L4 12",
        "mail" to "M3 5 H21 V19 H3 Z M3 7 L12 13 L21 7",
        "lock" to "M5 11 H19 V21 H5 Z M8 11 V7 a4 4 0 0 1 8 0 V11",
        "trash" to "M3 6 H5 H21 M19 6 l-1 14 a2 2 0 0 1 -2 2 H8 a2 2 0 0 1 -2 -2 L5 6 M10 11 V17 M14 11 V17",
        "upDown" to "M7 15 L12 20 L17 15 M7 9 L12 4 L17 9",
        "arrowUp" to "M12 19 L12 5 M6 11 L12 5 L18 11",
        "arrowRight" to "M5 12 H19 M13 6 L19 12 L13 18",
        "arrowDown" to "M12 5 V19 M6 13 L12 19 L18 13",
        "cloudOff" to "M22.61 16.95 A5 5 0 0 0 18 10 h-1.26 a8 8 0 0 0 -7.05 -6 M5 5 a8 8 0 0 0 4 15 h9 a5 5 0 0 0 1.7 -0.3 M1 1 L23 23",
        "bookmark" to "M19 21 l-7 -5 l-7 5 V5 a2 2 0 0 1 2 -2 h10 a2 2 0 0 1 2 2 z",
        "signal" to "M0 7 H3 V11 H0 Z M4.3 5 H7.3 V11 H4.3 Z M8.6 2.5 H11.6 V11 H8.6 Z M13 0 H16 V11 H13 Z",
        "close" to "M18 6 L6 18 M6 6 L18 18",
        // Turn-by-turn glyphs: shaft from the bottom, bend, arrowhead at the manoeuvre.
        "turnLeft" to "M14 20 V13 A5 5 0 0 0 9 8 H5 M9 4 L5 8 L9 12",
        "turnRight" to "M10 20 V13 A5 5 0 0 1 15 8 H19 M15 4 L19 8 L15 12",
        "uturn" to "M8 20 V10 A4 4 0 0 1 16 10 V16 M12 12 L16 16 L20 12",
        "roundabout" to "M12 3 A9 9 0 1 1 3 12 M12 0 L12 6 M9 3 L12 0 L15 3",
        "flag" to "M6 21 V3 h9 l-2 4 l2 4 H6",
        // Category glyphs for map markers: a pin that shows what kind of place it is, instead of a
        // coloured dot every place shares.
        "cup" to "M6 8 h9 v6 a4.5 4.5 0 0 1 -4.5 4.5 H10.5 A4.5 4.5 0 0 1 6 14 Z M15 9.5 h1.8 " +
            "a2.6 2.6 0 0 1 0 5.2 H15 M4.5 21.5 h13",
        "mountain" to "M2.5 20 L9 8.5 L13 15 L16 10 L21.5 20 Z",
        "bus" to "M5.5 4.5 h13 a1.5 1.5 0 0 1 1.5 1.5 v9.5 H4 V6 a1.5 1.5 0 0 1 1.5 -1.5 Z " +
            "M4 11 h16 M8 19.5 a1.6 1.6 0 1 0 0.1 0 M16 19.5 a1.6 1.6 0 1 0 0.1 0",
        "bag" to "M5.5 8 h13 l1 13 H4.5 Z M9 8 a3 3 0 0 1 6 0",
        "school" to "M12 4 L22 9 L12 14 L2 9 Z M6 11.5 V16 c0 2.2 12 2.2 12 0 v-4.5",
        "bread" to "M4 12.5 a2.5 2.5 0 0 1 2.5 -2.5 h11 a2.5 2.5 0 0 1 2.5 2.5 V21 H4 Z " +
            "M8 10 V7.5 M12 10 V7.5 M16 10 V7.5",
        "ball" to circ(12f, 12f, 9f) + " M12 3 V9 M12 21 V15 M3.6 9.5 L8.6 12.5 M20.4 9.5 L15.4 12.5",
        "health" to "M10 4 h4 v6 h6 v4 h-6 v6 h-4 v-6 H4 v-4 h6 Z",
        "mosque" to "M12 3 a4.2 4.2 0 0 1 4.2 4.2 V20.5 H7.8 V7.2 A4.2 4.2 0 0 1 12 3 Z " +
            "M4.5 21 V13 a2.2 2.2 0 0 1 3.3 0 M19.5 21 V13 a2.2 2.2 0 0 0 -3.3 0",
        "building" to "M5 21 V6 h8 V21 M13 21 V10.5 h6 V21 M8 9.5 h2 M8 13.5 h2 M16 14 h1.5 M16 17.5 h1.5",
        "you" to circ(12f, 12f, 4f) + " " + circ(12f, 12f, 8.5f),
        // Travel-mode glyphs for the route selector.
        "car" to "M4 15 l1.6 -5 A2 2 0 0 1 7.5 8.5 h9 a2 2 0 0 1 1.9 1.5 L20 15 v3 h-2 " +
            "M6 18 H4 Z M6 18 h12 M7.5 15.5 h9 M4 15 h16",
        "motorcycle" to circ(5.5f, 17f, 3.2f) + " " + circ(18.5f, 17f, 3.2f) +
            " M8.5 16.5 L12 9 h3 M12 9 l-2.5 -2.5 M15 9 l3.5 5.5 M6.5 14 h6",
        "walk" to circ(13f, 4.5f, 1.9f) + " M13 8 l-2.5 5 3 2.5 1 4.5 M10.5 13 l-3 1.5 M14.5 11 l3 2",
    )

    private val filledNames = setOf("signal", "star", "navigate")
    private val cache = HashMap<String, Path>()

    fun path(name: String): Path = cache.getOrPut(name) {
        val d = paths[name] ?: paths.getValue("pin")
        PathParser.createPathFromPathData(d).asComposePath()
    }

    fun isFilled(name: String) = name in filledNames

    private val rawCache = HashMap<String, Path>()

    /** Parse any SVG path data (24-box or canvas coordinates) into a Compose Path, cached. */
    fun pathData(d: String): Path = rawCache.getOrPut(d) {
        PathParser.createPathFromPathData(d).asComposePath()
    }
}

@Composable
fun VIcon(
    name: String,
    size: Dp = 18.dp,
    color: Color = Color.Unspecified,
    stroke: Float = 1.7f,
    modifier: Modifier = Modifier,
) {
    val tint = if (color == Color.Unspecified) LocalPalette.current.ink1 else color
    val p = Ico.path(name)
    val filled = Ico.isFilled(name)
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension / 24f
        withTransform({ scale(side, side, pivot = Offset.Zero) }) {
            if (filled) {
                drawPath(p, tint)
            } else {
                drawPath(p, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
