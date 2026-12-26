package com.annonymous.gambartulis.util

import com.annonymous.gambartulis.BuildConfig
import com.annonymous.gambartulis.model.MapTileInfo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

object MapTileCalculator {
    const val ZOOM = 17
    private const val MAX_MERCATOR_LAT = 85.05112878

    fun getMapTile(
        lat: Double,
        lng: Double,
        apiKey: String = BuildConfig.MAPTILER_API_KEY
    ): MapTileInfo {
        val clampedLat = lat.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)
        val n = 2.0.pow(ZOOM)
        val xExact = ((lng + 180.0) / 360.0) * n
        val latRad = Math.toRadians(clampedLat)
        val yExact = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n

        val x = floor(xExact).toInt().coerceIn(0, n.toInt() - 1)
        val y = floor(yExact).toInt().coerceIn(0, n.toInt() - 1)

        val xFraction = (xExact - floor(xExact)).toFloat().coerceIn(0f, 1f)
        val yFraction = (yExact - floor(yExact)).toFloat().coerceIn(0f, 1f)

        val url = "https://api.maptiler.com/tiles/satellite-v2/$ZOOM/$x/$y.jpg?key=$apiKey"
        return MapTileInfo(url = url, xFraction = xFraction, yFraction = yFraction)
    }
}
