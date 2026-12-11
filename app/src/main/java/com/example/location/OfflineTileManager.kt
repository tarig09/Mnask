package com.example.location

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class MapRegionPack(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val titleFr: String,
    val titleUr: String,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double,
    val zoomLevels: List<Int>
)

class OfflineTileManager(context: Context) {
    private val tilesRoot = File(context.filesDir, "map_tiles").apply { mkdirs() }
    private val memoryCache = LruCache<String, Bitmap>(96)
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    val regions = listOf(
        MapRegionPack(
            id = "MAKKAH_HARAM",
            titleAr = "مكة المكرمة والحرم",
            titleEn = "Makkah & Masjid al-Haram",
            titleFr = "La Mecque & Haram",
            titleUr = "مکہ اور مسجد الحرام",
            minLat = 21.400,
            maxLat = 21.445,
            minLon = 39.805,
            maxLon = 39.855,
            zoomLevels = listOf(13, 14, 15)
        ),
        MapRegionPack(
            id = "MASHAER",
            titleAr = "المشاعر المقدسة (منى، مزدلفة، عرفة)",
            titleEn = "Mashaer (Mina, Muzdalifah, Arafat)",
            titleFr = "Machaer (Mina, Mouzdalifah, Arafat)",
            titleUr = "مشاعر مقدسہ (منیٰ، مزدلفہ، عرفات)",
            minLat = 21.335,
            maxLat = 21.430,
            minLon = 39.865,
            maxLon = 40.005,
            zoomLevels = listOf(13, 14)
        ),
        MapRegionPack(
            id = "MADINAH_NABAWI",
            titleAr = "المدينة المنورة والمسجد النبوي",
            titleEn = "Madinah & Masjid an-Nabawi",
            titleFr = "Médine & Masjid an-Nabawi",
            titleUr = "مدینہ اور مسجد نبوی",
            minLat = 24.435,
            maxLat = 24.505,
            minLon = 39.575,
            maxLon = 39.635,
            zoomLevels = listOf(13, 14, 15)
        )
    )

    fun getCachedTile(z: Int, x: Int, y: Int): Bitmap? {
        val key = "$z/$x/$y"
        memoryCache.get(key)?.let { return it }
        val file = File(tilesRoot, "$z/$x/$y.png")
        if (!file.exists()) return null
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        memoryCache.put(key, bitmap)
        return bitmap
    }

    suspend fun downloadRegion(
        region: MapRegionPack,
        onProgress: (downloaded: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val coords = mutableListOf<Triple<Int, Int, Int>>()
        for (z in region.zoomLevels) {
            val (xMin, yMax) = latLonToTile(region.minLat, region.minLon, z)
            val (xMax, yMin) = latLonToTile(region.maxLat, region.maxLon, z)
            for (x in minOf(xMin, xMax)..maxOf(xMin, xMax)) {
                for (y in minOf(yMin, yMax)..maxOf(yMin, yMax)) {
                    coords.add(Triple(z, x, y))
                }
            }
        }
        var count = 0
        val total = coords.size.coerceAtLeast(1)
        for ((z, x, y) in coords) {
            val target = File(tilesRoot, "$z/$x/$y.png")
            if (!target.exists()) {
                target.parentFile?.mkdirs()
                val req = Request.Builder()
                    .url("https://tile.openstreetmap.org/$z/$x/$y.png")
                    .header("User-Agent", "ManasikPilgrimApp/1.0")
                    .build()
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.bytes()?.let { bytes ->
                                target.writeBytes(bytes)
                            }
                        }
                    }
                }
            }
            count++
            onProgress(count, total)
        }
        count
    }

    fun cachedTileCount(): Int {
        return tilesRoot.walkTopDown().count { it.isFile && it.extension == "png" }
    }

    companion object {
        fun latLonToTile(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
            val n = 2.0.pow(zoom)
            val x = floor((lon + 180.0) / 360.0 * n).toInt()
            val latRad = Math.toRadians(lat)
            val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
            return x to y
        }

        fun tileToLatLon(x: Int, y: Int, zoom: Int): Pair<Double, Double> {
            val n = 2.0.pow(zoom)
            val lon = x / n * 360.0 - 180.0
            val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
            val lat = Math.toDegrees(latRad)
            return lat to lon
        }

        fun latLonToWorldFraction(lat: Double, lon: Double): Pair<Double, Double> {
            val x = (lon + 180.0) / 360.0
            val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
            val y = (1.0 - asinh(tan(latRad)) / PI) / 2.0
            return x to y
        }
    }
}
