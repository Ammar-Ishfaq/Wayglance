package com.ammarishfaq.wayglance.data.vector

import android.util.Log
import android.util.LruCache
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches OpenMapTiles-schema vector tiles (OpenFreeMap by default) for [VectorFrameRenderer].
 *
 * The TileJSON is resolved once to get the versioned tile URL, and decoded tiles are cached so a
 * moving frame only downloads the tiles it newly needs.
 */
@Singleton
class VectorTileSource @Inject constructor(
    private val settingsRepository: SettingsRepository
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var tileTemplate: String? = null

    private val cache = LruCache<VectorFrameRenderer.TileId, Mvt.Tile>(CACHE_TILES)

    /** Tiles covering the frame, or null if any could not be loaded (caller falls back to raster). */
    suspend fun tilesFor(
        viewport: VectorFrameRenderer.Viewport,
        width: Int,
        height: Int
    ): List<VectorFrameRenderer.TileAt>? = withContext(Dispatchers.IO) {
        try {
            val userAgent = settingsRepository.current().userAgent
            val template = tileTemplate ?: resolveTemplate(userAgent).also { tileTemplate = it }
            VectorFrameRenderer.tilesCovering(viewport, width, height).map { id ->
                val tile = cache.get(id) ?: fetch(template, id, userAgent).also { cache.put(id, it) }
                VectorFrameRenderer.TileAt(id.zoom, id.x, id.y, tile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "vector tiles unavailable: ${t.message}")
            null
        }
    }

    private fun resolveTemplate(userAgent: String): String {
        val json = get(Constants.DEFAULT_VECTOR_TILEJSON_URL, userAgent).toString(Charsets.UTF_8)
        return tileTemplateFrom(json) ?: error("no tile URL in TileJSON")
    }

    private fun fetch(template: String, id: VectorFrameRenderer.TileId, userAgent: String): Mvt.Tile {
        val url = template
            .replace("{z}", id.zoom.toString())
            .replace("{x}", id.x.toString())
            .replace("{y}", id.y.toString())
        return Mvt.decode(get(url, userAgent))
    }

    private fun get(url: String, userAgent: String): ByteArray {
        val request = Request.Builder().url(url).header("User-Agent", userAgent).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code} for $url")
            return response.body?.bytes() ?: error("empty body for $url")
        }
    }

    companion object {
        private const val TAG = "VectorTiles"
        private const val CACHE_TILES = 48

        private val TILES_ARRAY = Regex("\"tiles\"\\s*:\\s*\\[\\s*\"([^\"]+)\"")

        /** First entry of the TileJSON `tiles` array. Regex keeps this testable on the plain JVM. */
        fun tileTemplateFrom(tileJson: String): String? =
            TILES_ARRAY.find(tileJson)?.groupValues?.get(1)?.replace("\\/", "/")
    }
}
