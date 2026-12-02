package com.example.arahin

import com.example.arahin.design.MapMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The map maths, tested because a pinch cannot be verified by a screenshot: if the focal point is
 * wrong the map slides away under the fingers, and if the tile grid is wrong the place names land on
 * the wrong streets.
 */
class MapMathTest {

    private val tilePx = 256f
    private val viewW = 1080f
    private val viewH = 2400f

    @Test
    fun `projection and inverse agree`() {
        listOf(
            -7.4249 to 109.2396,   // Purwokerto
            -7.3150 to 109.2289,   // Baturraden
            -7.4127411 to 109.2527681, // Mie Gacoan
        ).forEach { (lat, lng) ->
            val x = MapMath.worldX(lng, 14f, tilePx)
            val y = MapMath.worldY(lat, 14f, tilePx)
            val back = MapMath.latLng(x.toDouble(), y.toDouble(), 14f, tilePx)
            // World pixels are Float (they are drawing offsets), so a pixel is worth about 1e-4
            // degrees at city zoom; 1e-4 deg is ~11 m, which is the resolution of the canvas.
            assertEquals("lat round-trip", lat, back.first, 1e-4)
            assertEquals("lng round-trip", lng, back.second, 1e-4)
        }
    }

    @Test
    fun `a pinch keeps the point under the fingers`() {
        // Focal point deliberately off-centre: a missing half-view offset only shows up when the
        // fingers are not in the middle of the screen.
        val focalX = 320f
        val focalY = 1800f
        val viewLat = -7.42
        val viewLng = 109.24
        // Whatever coordinate is under the fingers before the pinch…
        val anchor = MapMath.latLng(
            (MapMath.worldX(viewLng, 14f, tilePx) - viewW / 2f + focalX).toDouble(),
            (MapMath.worldY(viewLat, 14f, tilePx) - viewH / 2f + focalY).toDouble(),
            14f, tilePx,
        )
        val before = MapMath.screenOf(anchor.first, anchor.second, viewLat, viewLng, 14f, viewW, viewH, tilePx)
        assertEquals("test setup: the anchor starts under the fingers", focalX, before.first, 0.05f)
        assertEquals("test setup: the anchor starts under the fingers", focalY, before.second, 0.05f)

        val zoomed = MapMath.centreAfterZoom(
            viewLat, viewLng, 14f, 15.4f, focalX, focalY, viewW, viewH, tilePx,
        )
        val after = MapMath.screenOf(anchor.first, anchor.second, zoomed.first, zoomed.second, 15.4f, viewW, viewH, tilePx)
        assertEquals("the anchor must stay under the fingers (x)", focalX, after.first, 0.5f)
        assertEquals("the anchor must stay under the fingers (y)", focalY, after.second, 0.5f)
    }

    @Test
    fun `zooming out keeps the anchor too`() {
        val focalX = 900f
        val focalY = 300f
        val anchor = MapMath.latLng(
            (MapMath.worldX(109.2302834, 15f, tilePx) + (focalX - viewW / 2f)).toDouble(),
            (MapMath.worldY(-7.4258922, 15f, tilePx) + (focalY - viewH / 2f)).toDouble(),
            15f, tilePx,
        )
        val before = MapMath.screenOf(anchor.first, anchor.second, -7.4258922, 109.2302834, 15f, viewW, viewH, tilePx)
        val zoomed = MapMath.centreAfterZoom(
            -7.4258922, 109.2302834, 15f, 13.2f, before.first, before.second, viewW, viewH, tilePx,
        )
        val after = MapMath.screenOf(anchor.first, anchor.second, zoomed.first, zoomed.second, 13.2f, viewW, viewH, tilePx)
        assertEquals(before.first, after.first, 0.5f)
        assertEquals(before.second, after.second, 0.5f)
    }

    @Test
    fun `dragging moves the centre the way the finger went`() {
        val start = -7.4249 to 109.2396
        val dragged = MapMath.centreAfterPan(start.first, start.second, 14f, dx = 120f, dy = 60f, tilePx = tilePx)
        // Dragging the map to the right shows what was left of the centre, and dragging down shows
        // what was above it: the centre moves the opposite way.
        assertTrue("centre must move west when the map moves east", dragged.second < start.second)
        assertTrue("centre must move north when the map moves south", dragged.first > start.first)
        // And the shift is small at city zoom but not zero.
        assertTrue(dragged.second in (start.second - 0.05)..<start.second)
    }

    @Test
    fun `zoom stays fractional and inside the allowed range`() {
        val a = MapMath.tiles(-7.42, 109.24, 13.0f, viewW, viewH, tilePx)
        val b = MapMath.tiles(-7.42, 109.24, 13.5f, viewW, viewH, tilePx)
        assertEquals(13, a.zBase)
        assertEquals(13, b.zBase)
        assertEquals("half a level doubles the tile scale by sqrt(2)", (a.drawTile * 1.41421f), b.drawTile, 0.5f)

        val low = MapMath.tiles(-7.42, 109.24, 0.5f, viewW, viewH, tilePx)
        assertEquals("zoom is clamped to the minimum", MapMath.MIN_ZOOM_INT, low.zBase)
        val high = MapMath.tiles(-7.42, 109.24, 25f, viewW, viewH, tilePx)
        assertEquals("zoom is clamped to the maximum", MapMath.MAX_ZOOM_INT, high.zBase)
    }

    @Test
    fun `the tile range covers the whole viewport`() {
        val t = MapMath.tiles(-7.42, 109.24, 14.3f, viewW, viewH, tilePx)
        assertTrue("first column starts at or before the left edge", t.firstCol * t.drawTile <= t.originX)
        assertTrue(
            "last column reaches past the right edge",
            (t.lastCol - 1) * t.drawTile >= t.originX + viewW - t.drawTile,
        )
        assertTrue("first row starts at or before the top edge", t.firstRow * t.drawTile <= t.originY)
        assertTrue(
            "last row reaches past the bottom edge",
            (t.lastRow - 1) * t.drawTile >= t.originY + viewH - t.drawTile,
        )
    }

    @Test
    fun `a marker lands where the tiles put it`() {
        // Marker placement and tile placement must use the same origin, or pins float off the roads.
        val lat = -7.4201039
        val lng = 109.2443550
        val t = MapMath.tiles(lat, lng, 15f, viewW, viewH, tilePx)
        val screen = MapMath.screenOf(lat, lng, lat, lng, 15f, viewW, viewH, tilePx)
        // The centre coordinate must sit in the middle of the viewport.
        assertEquals(viewW / 2f, screen.first, 0.01f)
        assertEquals(viewH / 2f, screen.second, 0.01f)
        // And the tile grid must place the containing tile around that same point.
        val column = kotlin.math.floor(screen.first / t.drawTile).toInt() + t.firstCol
        val tileLeft = column * t.drawTile - t.originX
        assertTrue(tileLeft <= screen.first && screen.first <= tileLeft + t.drawTile)
    }

    @Test
    fun `the accuracy halo follows the zoom level`() {
        // 100 m di Purwokerto ~10,5 px pada z14; dua kali lebih besar tiap naik satu tingkat zoom.
        val lat = -7.4249
        val z14 = MapMath.metersToPx(100f, lat, 14f)
        val z13 = MapMath.metersToPx(100f, lat, 13f)
        val z15 = MapMath.metersToPx(100f, lat, 15f)
        assertEquals(10.55f, z14, 0.3f)
        assertEquals(z14 / 2f, z13, 0.2f)
        assertEquals(z14 * 2f, z15, 0.2f)
        // Nol meter berarti tanpa lingkaran sama sekali.
        assertEquals(0f, MapMath.metersToPx(0f, lat, 14f), 1e-6f)
    }

    @Test
    fun `a tile keeps its pixel size when the layout asks for dp`() {
        // The map used to divide by the density twice, so a 672 px tile was laid out at 256 px and the
        // screen showed separate squares with background between them.
        val density = 2.625f
        for (drawPx in listOf(256f, 331.4f, 672f, 1078.9f)) {
            val dp = MapMath.tileDp(drawPx, density)
            assertEquals("tile ${drawPx}px -> ${dp}dp", drawPx, dp * density, 0.01f)
        }
        // Degenerate density must not blow up the layout.
        assertEquals(512f, MapMath.tileDp(512f, 0f), 1e-6f)
    }
}
