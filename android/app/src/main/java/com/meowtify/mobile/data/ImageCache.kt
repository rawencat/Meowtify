package com.meowtify.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Non-blocking memory + disk image cache for Spotify covers.
 * - `getMemoryCached(url)` is instant & safe on the Main UI thread (zero disk I/O).
 * - `load(url)` reads disk cache or fetches over HTTPS strictly on `Dispatchers.IO`,
 *   with downsampling so scrolling & tab switches never stutter.
 */
object CoverImageCache {
    private const val MAX_MEM_KB = 32 * 1024 // 32 MB memory cache
    private const val MAX_DECODE_PX = 360
    private var cacheDir: File? = null
    private val inFlight = ConcurrentHashMap<String, Mutex>()

    private val memoryCache = object : LruCache<String, Bitmap>(MAX_MEM_KB) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    fun init(context: Context) {
        val dir = File(context.cacheDir, "covers")
        if (!dir.exists()) dir.mkdirs()
        cacheDir = dir
    }

    /** Instant LruCache lookup ONLY — never touches disk on the UI thread. */
    fun getMemoryCached(url: String): Bitmap? {
        if (url.isBlank()) return null
        return memoryCache.get(url)
    }

    suspend fun load(url: String): Bitmap? {
        if (url.isBlank()) return null
        memoryCache.get(url)?.let { return it }

        val mutex = inFlight.getOrPut(url) { Mutex() }
        return try {
            mutex.withLock {
                memoryCache.get(url)?.let { return@withLock it }
                withContext(Dispatchers.IO) {
                    // 1. Check disk cache asynchronously (remove corrupt files automatically)
                    val file = diskFile(url)
                    if (file != null && file.exists() && file.length() > 0L) {
                        val bmp = runCatching { decodeSampled(file.readBytes()) }.getOrNull()
                        if (bmp != null) {
                            memoryCache.put(url, bmp)
                            return@withContext bmp
                        } else {
                            runCatching { file.delete() }
                        }
                    }
                    // 2. Fetch over HTTPS with retries on transient errors / rate limits
                    var attempt = 0
                    while (attempt < 3) {
                        attempt++
                        var shouldRetry = false
                        val bmp = runCatching {
                            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 10_000
                                readTimeout = 12_000
                                instanceFollowRedirects = true
                                setRequestProperty("User-Agent", "MeowtifyMobile/1.0.0")
                            }
                            val bytes = try {
                                val code = conn.responseCode
                                if (code == 429 || code in 500..599) {
                                    shouldRetry = true
                                    return@runCatching null
                                }
                                if (code !in 200..299) return@runCatching null
                                conn.inputStream.use { it.readBytes() }
                            } finally {
                                conn.disconnect()
                            }
                            if (bytes.isEmpty()) {
                                shouldRetry = true
                                return@runCatching null
                            }
                            val decoded = decodeSampled(bytes) ?: return@runCatching null
                            file?.let { runCatching { it.writeBytes(bytes) } }
                            memoryCache.put(url, decoded)
                            decoded
                        }.onFailure {
                            shouldRetry = true
                        }.getOrNull()
                        if (bmp != null) return@withContext bmp
                        if (!shouldRetry || attempt >= 3) break
                        delay(if (attempt == 1) 250L else 650L)
                    }
                    null
                }
            }
        } finally {
            inFlight.remove(url)
        }
    }

    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sample > MAX_DECODE_PX * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun diskSizeBytes(): Long {
        val dir = cacheDir ?: return 0L
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    /** Computes a muted dominant ARGB color from a cover bitmap for Spotify-style backdrops. */
    fun extractDominantColor(bitmap: Bitmap): Int {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            for (x in 0 until scaled.width) {
                for (y in 0 until scaled.height) {
                    val px = scaled.getPixel(x, y)
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            if (count == 0L) return@runCatching 0xFF3E5263.toInt()
            // Slightly darken for crisp white typography readability
            val r = ((rSum / count) * 0.62f).toInt().coerceIn(22, 130)
            val g = ((gSum / count) * 0.62f).toInt().coerceIn(28, 138)
            val b = ((bSum / count) * 0.62f).toInt().coerceIn(34, 150)
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }.getOrDefault(0xFF3E5263.toInt())
    }

    fun clear() {
        memoryCache.evictAll()
        cacheDir?.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun diskFile(url: String): File? {
        val dir = cacheDir ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        val hex = digest.take(16).joinToString("") { "%02x".format(it) }
        return File(dir, "$hex.img")
    }
}
