package com.example.arahin.design

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** Stable tag so an instrumented test can aim a two-finger gesture at the map. */
const val MAP_TEST_TAG = "osm-map"

/** Identifies the app to the tile server, as the OSM tile usage policy requires. */
private const val USER_AGENT = "ARAHIN-Android/1.1 (com.example.arahin)"

/** The visible part of the map. Owned by the screen so buttons and gestures act on the same state. */
class MapViewState(lat: Double, lng: Double, zoom: Float) {
    var lat by mutableStateOf(lat)
    var lng by mutableStateOf(lng)

    /** Fractional zoom: 13.4 is a valid level, which is what makes a pinch feel continuous. */
    var zoom by mutableStateOf(zoom)
}

@Composable
fun rememberMapViewState(lat: Double, lng: Double, zoom: Float): MapViewState =
    remember { MapViewState(lat, lng, zoom) }

/** A point of interest drawn on the map. */
data class MapMarker(
    val id: String,
    val lat: Double,
    val lng: Double,
    val color: Color,
    /** Glyph drawn inside the pin; "you" is the device position, "pin" is the neutral fallback. */
    val icon: String = "pin",
)

/**
 * Real OpenStreetMap raster tiles in a Compose canvas: no heavyweight map SDK, and Coil's disk cache
 * means tiles seen once still render with the network off.
 *
 * Gestures are the ones a map is expected to have: drag anywhere to pan, **two fingers anywhere to
 * zoom** (whatever was under the fingers stays under them), and double tap to zoom in. Zoom is
 * fractional, so a pinch is smooth instead of snapping between whole tile levels.
 */
@Composable
fun OsmMap(
    modifier: Modifier = Modifier,
    view: MapViewState,
    markers: List<MapMarker> = emptyList(),
    markersVisible: Boolean = true,
    /** Id of the marker drawn larger, e.g. the place whose sheet is open. */
    selectedMarkerId: String? = null,
    route: List<Pair<Double, Double>> = emptyList(),
    routeColor: Color = Color(0xFF2F6BFF),
    /**
     * Posisi perangkat, digambar sebagai titik biru "kamu". Titik ini menempel pada koordinatnya, bukan
     * pada tengah layar: menggeser peta harus menggeser titiknya bersama jalan di bawahnya, persis seperti
     * pada peta lain — kalau ditambatkan ke tengah layar, titik itu berbohong soal posisi setelah digeser.
     */
    userLatLng: Pair<Double, Double>? = null,
    /** Ketelitian dari platform (meter), digambar sebagai lingkaran lembut di belakang titik biru. */
    userAccuracyM: Float? = null,
    onMarkerClick: (String) -> Unit = {},
    /** Fired on the first pan/pinch/double tap, so a screen can stop recentring the camera. */
    onUserGesture: () -> Unit = {},
    /** Off for thumbnails inside a scrolling list, where a drag belongs to the list. */
    gesturesEnabled: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val tilePx = with(density) { 256.dp.toPx() }

    val gestureModifier = if (!gesturesEnabled) Modifier else Modifier
        // Two detectors on purpose: the tap detector must not swallow the pan/pinch gestures.
        .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { point ->
                    onUserGesture()
                    val target = (view.zoom + 1f).coerceAtMost(MapMath.MAX_ZOOM)
                    val next = MapMath.centreAfterZoom(
                        view.lat, view.lng, view.zoom, target,
                        point.x, point.y, size.width.toFloat(), size.height.toFloat(), tilePx,
                    )
                    view.lat = next.first
                    view.lng = next.second
                    view.zoom = target
                })
            }
        .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    onUserGesture()
                    // Pan first, then zoom around the centroid, so the feature under the fingers stays
                    // under them — the classic failure is a map that runs away while pinching.
                    val panned = MapMath.centreAfterPan(view.lat, view.lng, view.zoom, pan.x, pan.y, tilePx)
                    val target = (view.zoom * gestureZoom).coerceIn(MapMath.MIN_ZOOM, MapMath.MAX_ZOOM)
                    val zoomed = MapMath.centreAfterZoom(
                        panned.first, panned.second, view.zoom, target,
                        centroid.x, centroid.y, size.width.toFloat(), size.height.toFloat(), tilePx,
                    )
                    view.lat = zoomed.first
                    view.lng = zoomed.second
                    view.zoom = target
                }
            }
    BoxWithConstraints(
        modifier
            .testTag(MAP_TEST_TAG)
            .background(Color(0xFFE9EDE6))
            .then(gestureModifier),
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val bounds = MapMath.tiles(view.lat, view.lng, view.zoom, w, h, tilePx)
        val tiles = 1 shl bounds.zBase

        // Baris/kolom yang perlu digambar dihitung dari tepi pandangan yang sebenarnya
        // (originY .. originY + h) ditambah satu ubin cadangan di tiap sisi. Rentang dari
        // MapMath.tiles (ceil(tinggi / ubin)) menyisakan bagian bawah kotak tanpa ubin pada kotak
        // peta yang pendek: kartu Jelajah 104 dp hanya terisi ubin di bagian atas, sisanya warna
        // latar, dan penanda lokasi menggantung tepat di perbatasan itu.
        val barisAwal = floor(bounds.originY / bounds.drawTile).toInt() - 1
        val barisAkhir = ceil((bounds.originY + h) / bounds.drawTile).toInt() + 1
        val kolomAwal = floor(bounds.originX / bounds.drawTile).toInt() - 1
        val kolomAkhir = ceil((bounds.originX + w) / bounds.drawTile).toInt() + 1

        for (ty in barisAwal..barisAkhir) {
            if (ty < 0 || ty >= tiles) continue
            for (tx in kolomAwal..kolomAkhir) {
                val wrappedX = ((tx % tiles) + tiles) % tiles
                Box(
                    Modifier
                        // requiredSize, bukan size: `size` mengikuti batas induk dan bisa menyusut,
                        // dan ubin yang menyusut membuat peta tidak menutup kotaknya.
                        .offset {
                            IntOffset(
                                (tx * bounds.drawTile - bounds.originX).toInt(),
                                (ty * bounds.drawTile - bounds.originY).toInt(),
                            )
                        }
                        .requiredSize(MapMath.tileDp(bounds.drawTile, density.density).dp),
                ) {
                    // OSM's tile policy blocks clients without an identifying User-Agent.
                    val request = remember(bounds.zBase, wrappedX, ty) {
                        ImageRequest.Builder(context)
                            .data("https://tile.openstreetmap.org/${bounds.zBase}/$wrappedX/$ty.png")
                            .addHeader("User-Agent", USER_AGENT)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        if (route.size >= 2) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val path = androidx.compose.ui.graphics.Path()
                route.forEachIndexed { i, point ->
                    val px = MapMath.worldX(point.second, view.zoom, tilePx) - bounds.originX
                    val py = MapMath.worldY(point.first, view.zoom, tilePx) - bounds.originY
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = routeColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 8f * density.density,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                    ),
                )
            }
        }
        if (markersVisible) markers.forEach { marker ->
            val selectedId = selectedMarkerId
            val mx = MapMath.worldX(marker.lng, view.zoom, tilePx) - bounds.originX
            val my = MapMath.worldY(marker.lat, view.zoom, tilePx) - bounds.originY
            if (mx > -40 && my > -40 && mx < w + 40 && my < h + 40) {
                val selected = marker.id == selectedId
                val side = if (selected) 34.dp else 28.dp
                val px = with(density) { side.roundToPx() }
                Box(
                    Modifier
                        .offset { IntOffset(mx.toInt() - px / 2, my.toInt() - px / 2) }
                        .size(side)
                        .shadow(if (selected) 6.dp else 3.dp, RoundedCornerShape(side / 2), clip = false)
                        .clip(RoundedCornerShape(side / 2))
                        .background(Color.White)
                        .border(if (selected) 2.5.dp else 2.dp, marker.color, RoundedCornerShape(side / 2))
                        .tapScale({ onMarkerClick(marker.id) }, label = "Penanda peta"),
                    contentAlignment = Alignment.Center,
                ) {
                    VIcon(marker.icon, if (selected) 17.dp else 14.dp, marker.color, 2.1f)
                }
            }
        }

        // Titik "kamu": ditambatkan ke koordinat, jadi ikut bergeser bersama peta saat digeser/di-zoom.
        userLatLng?.let { posisi ->
            val ux = MapMath.worldX(posisi.second, view.zoom, tilePx) - bounds.originX
            val uy = MapMath.worldY(posisi.first, view.zoom, tilePx) - bounds.originY
            if (ux > -120 && uy > -120 && ux < w + 120 && uy < h + 120) {
                val akurasi = userAccuracyM ?: 0f
                if (akurasi > 0f) {
                    val radiusPx = MapMath.metersToPx(akurasi, posisi.first, view.zoom, tilePx)
                        .coerceIn(18f, 400f)
                    Box(
                        Modifier
                            .offset {
                                IntOffset((ux - radiusPx / 2f).toInt(), (uy - radiusPx / 2f).toInt())
                            }
                            .size(with(density) { radiusPx.toDp() })
                            .clip(CircleShape)
                            .background(Color(0x2E2F6BFF)),
                    )
                }
                val sisi = with(density) { 18.dp.roundToPx() }
                Box(
                    Modifier
                        .offset { IntOffset(ux.toInt() - sisi / 2, uy.toInt() - sisi / 2) }
                        .size(18.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Color(0xFF2F6BFF), CircleShape)
                        .border(2.5.dp, Color.White, CircleShape),
                )
            }
        }

        // ODbL: the credit has to stay visible. Latar putih tipis di belakangnya supaya tetap terbaca
        // di atas ubin yang ramai atau gelap — kredit yang menyatu dengan peta sama saja tidak ada.
        Box(
            Modifier.align(Alignment.BottomStart).padding(6.dp)
                .clip(RoundedCornerShape(6.dp)).background(Color(0xD9FFFFFF))
                .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
        Text(
            "© OpenStreetMap",
            Ts.caption,
                Color(0xFF4B5B4E),
            )
        }
        overlay()
    }
}

/**
 * A small, non-interactive real map centred on one place — cards and detail screens use it instead of
 * decorative artwork, so the picture is the street the place is actually on.
 */
@Composable
fun OsmMapThumb(
    lat: Double,
    lng: Double,
    modifier: Modifier = Modifier,
    zoom: Float = 15f,
    markerColor: Color = Color(0xFFB86F52),
) {
    val view = rememberMapViewState(lat, lng, zoom)
    OsmMap(
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        view = view,
        gesturesEnabled = false,
        markers = listOf(MapMarker("thumb", lat, lng, markerColor)),
    )
}

/** Which tiles to draw, and where the view's top-left corner sits in world pixels. */
data class MapTiles(
    val zBase: Int,
    val drawTile: Float,
    val originX: Float,
    val originY: Float,
    val firstCol: Int,
    val lastCol: Int,
    val firstRow: Int,
    val lastRow: Int,
)

/**
 * Slippy-map projection plus the gesture arithmetic. Everything here is pure so the pinch maths can be
 * unit-tested: a wrong focal point is the classic "map jumps away from my fingers" bug, and no
 * screenshot proves it.
 */
object MapMath {
    private const val TILE = 256f
    const val MIN_ZOOM = 3f
    const val MAX_ZOOM = 19f
    const val MIN_ZOOM_INT = 3
    const val MAX_ZOOM_INT = 19

    /** World size in pixels at a fractional zoom. */
    fun worldSize(zoom: Float, tilePx: Float = TILE): Double = tilePx * 2.0.pow(zoom.toDouble())

    fun worldX(lng: Double, zoom: Float, tilePx: Float = TILE): Float =
        ((lng + 180.0) / 360.0 * worldSize(zoom, tilePx)).toFloat()

    fun worldY(lat: Double, zoom: Float, tilePx: Float = TILE): Float {
        val rad = lat * PI / 180.0
        val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
        return (y * worldSize(zoom, tilePx)).toFloat()
    }

    /**
     * Panjang [meters] di layar, dalam piksel. Dipakai untuk lingkaran ketelitian lokasi: 100 m harus
     * tergambar 100 m pada zoom berapa pun, bukan lingkaran berukuran tetap.
     */
    fun metersToPx(meters: Float, lat: Double, zoom: Float, tilePx: Float = TILE): Float {
        val kelilingBumi = 40075016.686
        val meterPerPiksel = kelilingBumi * cos(lat * PI / 180.0) / worldSize(zoom, tilePx)
        return (meters / meterPerPiksel).toFloat()
    }

    /** Whole-number-zoom projection, kept for callers that still think in tile levels. */
    fun world(lat: Double, lng: Double, zoom: Int, tilePx: Float = TILE): Pair<Float, Float> =
        worldX(lng, zoom.toFloat(), tilePx) to worldY(lat, zoom.toFloat(), tilePx)

    fun latLng(wx: Float, wy: Float, zoom: Int, tilePx: Float = TILE): Pair<Double, Double> =
        latLng(wx.toDouble(), wy.toDouble(), zoom.toFloat(), tilePx)

    /** Inverse projection for a fractional zoom. */
    fun latLng(wx: Double, wy: Double, zoom: Float, tilePx: Float = TILE): Pair<Double, Double> {
        val world = worldSize(zoom, tilePx)
        val lng = wx / world * 360.0 - 180.0
        val n = PI - 2.0 * PI * wy / world
        val lat = 180.0 / PI * kotlin.math.atan(0.5 * (kotlin.math.exp(n) - kotlin.math.exp(-n)))
        return lat to lng
    }

    /** Centre after dragging the map by (dx, dy) pixels. */
    fun pan(
        lat: Double,
        lng: Double,
        zoom: Int,
        dx: Float,
        dy: Float,
        tilePx: Float = TILE,
    ): Pair<Double, Double> = centreAfterPan(lat, lng, zoom.toFloat(), dx, dy, tilePx)

    fun centreAfterPan(
        lat: Double,
        lng: Double,
        zoom: Float,
        dx: Float,
        dy: Float,
        tilePx: Float = TILE,
    ): Pair<Double, Double> {
        val x = worldX(lng, zoom, tilePx)
        val y = worldY(lat, zoom, tilePx)
        return latLng((x - dx).toDouble(), (y - dy).toDouble(), zoom, tilePx)
    }

    /**
     * Centre after zooming from [zoomOld] to [zoomNew] with the fingers at ([focalX], [focalY]) in view
     * pixels: whatever was under the fingers stays under the fingers.
     */
    fun centreAfterZoom(
        lat: Double,
        lng: Double,
        zoomOld: Float,
        zoomNew: Float,
        focalX: Float,
        focalY: Float,
        viewW: Float,
        viewH: Float,
        tilePx: Float = TILE,
    ): Pair<Double, Double> {
        if (zoomNew == zoomOld) return lat to lng
        val ratio = worldSize(zoomNew, tilePx) / worldSize(zoomOld, tilePx)
        val originXOld = worldX(lng, zoomOld, tilePx) - viewW / 2f
        val originYOld = worldY(lat, zoomOld, tilePx) - viewH / 2f
        // The anchor's world position scales with the zoom; put it back under the focal pixel…
        val anchorX = (originXOld + focalX) * ratio
        val anchorY = (originYOld + focalY) * ratio
        val originXNew = anchorX - focalX
        val originYNew = anchorY - focalY
        // …then convert that new top-left corner into a centre. Omitting the half-view here is what
        // makes a pinch throw the map half a screen away from the fingers.
        return latLng(
            (originXNew + viewW / 2f).toDouble(),
            (originYNew + viewH / 2f).toDouble(),
            zoomNew,
            tilePx,
        )
    }

    /**
     * Tile side in dp for a tile drawn [drawTilePx] wide at [density]. The single place px is turned
     * into dp for the tile layer, because doing it inline divided by the density twice.
     */
    fun tileDp(drawTilePx: Float, density: Float): Float =
        if (density <= 0f) drawTilePx else drawTilePx / density

    /** Where a coordinate lands on screen for a viewport; the tests use it as the yardstick. */
    fun screenOf(
        lat: Double,
        lng: Double,
        viewLat: Double,
        viewLng: Double,
        zoom: Float,
        viewW: Float,
        viewH: Float,
        tilePx: Float = TILE,
    ): Pair<Float, Float> {
        val originX = worldX(viewLng, zoom, tilePx) - viewW / 2f
        val originY = worldY(viewLat, zoom, tilePx) - viewH / 2f
        return (worldX(lng, zoom, tilePx) - originX) to (worldY(lat, zoom, tilePx) - originY)
    }

    /**
     * Tiles to draw for a viewport. The base level is the whole part of the zoom and the tiles are
     * scaled by the remainder, which is what makes a pinch continuous.
     */
    fun tiles(
        lat: Double,
        lng: Double,
        zoom: Float,
        viewW: Float,
        viewH: Float,
        tilePx: Float = TILE,
    ): MapTiles {
        val clamped = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val zBase = floor(clamped).toInt().coerceIn(MIN_ZOOM_INT, MAX_ZOOM_INT)
        val drawTile = (tilePx * 2.0.pow((clamped - zBase).toDouble())).toFloat()
        val originX = worldX(lng, clamped, tilePx) - viewW / 2f
        val originY = worldY(lat, clamped, tilePx) - viewH / 2f
        return MapTiles(
            zBase = zBase,
            drawTile = drawTile,
            originX = originX,
            originY = originY,
            firstCol = floor(originX / drawTile).toInt(),
            lastCol = floor(originX / drawTile).toInt() + ceil(viewW / drawTile).toInt() + 1,
            firstRow = floor(originY / drawTile).toInt(),
            lastRow = floor(originY / drawTile).toInt() + ceil(viewH / drawTile).toInt() + 1,
        )
    }
}
