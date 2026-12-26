package com.annonymous.gambartulis.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class MapTileRepository {
    private val cache = object : LruCache<String, Bitmap>(8) {}

    fun getCached(url: String): Bitmap? = cache.get(url)

    suspend fun loadTile(url: String): Bitmap? {
        cache.get(url)?.let { return it }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    setRequestProperty("User-Agent", "IFLabGPSCamera/2.0 (Android)")
                }
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    connection.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)?.also { bitmap ->
                            cache.put(url, bitmap)
                        }
                    }
                } else {
                    Log.w(TAG, "MapTile HTTP ${connection.responseCode} for $url")
                    null
                }
            } catch (err: Exception) {
                Log.w(TAG, "Failed to download map tile", err)
                null
            } finally {
                connection?.disconnect()
            }
        }
    }

    companion object {
        private const val TAG = "MapTileRepository"
    }
}
