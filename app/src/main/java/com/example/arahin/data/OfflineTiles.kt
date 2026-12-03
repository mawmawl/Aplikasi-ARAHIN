package com.example.arahin.data

import android.content.Context
import coil.Coil
import coil.request.ImageRequest
import com.example.arahin.design.MapMath
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.floor

/**
 * Ubin peta yang benar-benar disimpan ke cache agar tetap terbaca tanpa sinyal.
 *
 * Layar peta offline sebelumnya menjalankan bilah kemajuan sendiri (0 → 100% dengan jeda 60 ms)
 * dan menulis "Mengunduh paket offline..." walau tidak ada yang diunduh — angka di layar tidak
 * berasal dari apa pun. Sekarang jumlah ubin dihitung dari kotak area, diunduh sungguhan lewat
 * cache Coil (cache inilah yang dipakai peta saat offline), dan kemajuan di layar adalah jumlah
 * ubin yang selesai dibagi totalnya.
 */
object OfflineTiles {
    const val MIN_Z = 12
    const val MAX_Z = 14
    private const val USER_AGENT = "ARAHIN-Android/1.1 (com.example.arahin)"
    private const val TILE = 256f
    private const val TENGGAT_MS = 40_000L

    /** Berapa tingkat zoom yang disimpan, untuk label di layar. */
    val rentangZoom: String get() = "z$MIN_Z–z$MAX_Z"

    /** Ubin (z, x, y) yang menutupi kotak area. */
    fun tiles(lat: Double, lng: Double, spanDeg: Double): List<Triple<Int, Int, Int>> {
        val daftar = mutableListOf<Triple<Int, Int, Int>>()
        for (z in MIN_Z..MAX_Z) {
            val kiri = floor(MapMath.worldX(lng - spanDeg, z.toFloat(), TILE) / TILE).toInt()
            val kanan = floor(MapMath.worldX(lng + spanDeg, z.toFloat(), TILE) / TILE).toInt()
            val atas = floor(MapMath.worldY(lat + spanDeg, z.toFloat(), TILE) / TILE).toInt()
            val bawah = floor(MapMath.worldY(lat - spanDeg, z.toFloat(), TILE) / TILE).toInt()
            val sisi = 1 shl z
            for (x in kiri..kanan) {
                for (y in atas..bawah) {
                    if (y < 0 || y >= sisi) continue
                    daftar += Triple(z, ((x % sisi) + sisi) % sisi, y)
                }
            }
        }
        return daftar
    }

    /** Hasil satu kali penyimpanan: berapa ubin berhasil masuk cache dan berapa yang gagal. */
    data class Hasil(val sukses: Int, val gagal: Int, val total: Int) {
        /** Paket dianggap tersimpan kalau hampir semua ubinnya benar-benar ada, bukan kalau gagal. */
        val tersimpan: Boolean get() = total > 0 && sukses * 100 >= total * 80
    }

    /**
     * Unduh ubin area ke cache dan laporkan hasilnya. [onProgress] menerima (selesai, total), dengan
     * "selesai" menghitung ubin yang sudah diproses — berhasil maupun gagal — supaya bilahnya tetap
     * bergerak, sementara keputusan "tersimpan" diambil dari jumlah yang benar-benar berhasil.
     */
    suspend fun simpan(context: Context, area: OfflineArea, onProgress: (Int, Int) -> Unit): Hasil {
        val ubin = tiles(area.lat, area.lng, area.spanDeg)
        val selesai = AtomicInteger(0)
        val gagal = AtomicInteger(0)
        onProgress(0, ubin.size)
        val loader = Coil.imageLoader(context)
        ubin.forEach { (z, x, y) ->
            val request = ImageRequest.Builder(context)
                .data("https://tile.openstreetmap.org/$z/$x/$y.png")
                .addHeader("User-Agent", USER_AGENT)
                .listener(
                    onSuccess = { _, _ -> selesai.incrementAndGet() },
                    onError = { _, hasil ->
                        gagal.incrementAndGet()
                        android.util.Log.w("OfflineTiles", "ubin $z/$x/$y gagal: ${hasil.throwable.message}")
                        selesai.incrementAndGet()
                    },
                )
                .build()
            loader.enqueue(request)
        }
        val tenggat = System.currentTimeMillis() + TENGGAT_MS
        while (selesai.get() < ubin.size && System.currentTimeMillis() < tenggat) {
            delay(120)
            onProgress(selesai.get(), ubin.size)
        }
        android.util.Log.i(
            "OfflineTiles",
            "area ${area.id}: ${ubin.size - gagal.get()}/${ubin.size} ubin tersimpan, gagal ${gagal.get()}",
        )
        return Hasil(sukses = ubin.size - gagal.get(), gagal = gagal.get(), total = ubin.size)
    }
}
