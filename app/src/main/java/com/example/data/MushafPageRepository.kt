package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.model.MushafType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class MushafDownloadProgress(
    val editionCode: String,
    val label: String,
    val completed: Int,
    val total: Int,
    val failed: Int = 0
)

/**
 * Fetches, downsamples safely, caches on disk (`filesDir/mushaf_pages/<code>/`),
 * and serves authentic printed Mushaf page images for all scanned editions
 * (Classic Madani 1405, Naskh IndoPak, Madani Tajweed, Madani 1440, Warsh, Qaloon, Shemerly).
 */
class MushafPageRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cacheRoot = File(appContext.filesDir, "mushaf_pages")

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Keep decoded bitmaps bounded (~24 MB max) to prevent OOM during fast scrolling
    private val memoryCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val downloadLocks = mutableMapOf<String, Mutex>()
    private val locksGuard = Any()

    private val _cachedCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cachedCounts: StateFlow<Map<String, Int>> = _cachedCounts.asStateFlow()

    private val _downloadProgress = MutableStateFlow<MushafDownloadProgress?>(null)
    val downloadProgress: StateFlow<MushafDownloadProgress?> = _downloadProgress.asStateFlow()

    private fun pageFile(edition: MushafType, editionPage: Int): File {
        val dir = File(cacheRoot, edition.code)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${editionPage.toString().padStart(3, '0')}.${edition.fileExtension}")
    }

    private fun cacheKey(edition: MushafType, editionPage: Int): String =
        "${edition.code}_$editionPage"

    private fun mutexFor(key: String): Mutex = synchronized(locksGuard) {
        downloadLocks.getOrPut(key) { Mutex() }
    }

    fun getMemoryCachedBitmap(edition: MushafType, editionPage: Int): Bitmap? =
        memoryCache.get(cacheKey(edition, editionPage))

    fun isPageCachedOnDisk(edition: MushafType, editionPage: Int): Boolean {
        val f = pageFile(edition, editionPage)
        return f.exists() && f.length() > 1024L
    }

    suspend fun refreshCachedCounts() = withContext(Dispatchers.IO) {
        val counts = buildMap {
            MushafType.entries.filter { it.isScannedEdition }.forEach { edition ->
                val dir = File(cacheRoot, edition.code)
                val count = dir.listFiles()?.count { it.isFile && it.length() > 1024L } ?: 0
                put(edition.code, count)
            }
        }
        _cachedCounts.value = counts
    }

    /**
     * Loads a real scanned Mushaf page bitmap from memory -> disk -> network (and persists to disk).
     */
    suspend fun loadPageBitmap(
        edition: MushafType,
        editionPage: Int,
        maxWidthPx: Int = 1440
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        if (!edition.isScannedEdition) {
            return@withContext Result.failure(IllegalArgumentException("Unicode edition uses text rendering."))
        }
        val clamped = editionPage.coerceIn(1, edition.totalPages)
        val key = cacheKey(edition, clamped)

        memoryCache.get(key)?.let { return@withContext Result.success(it) }

        mutexFor(key).withLock {
            memoryCache.get(key)?.let { return@withContext Result.success(it) }

            val file = pageFile(edition, clamped)
            if (!file.exists() || file.length() <= 1024L) {
                val url = edition.pageUrlFor(clamped)
                    ?: return@withContext Result.failure(IOException("Missing URL for ${edition.code} page $clamped"))
                try {
                    fetchToFile(url, file)
                    incrementCachedCount(edition.code)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    return@withContext Result.failure(e)
                }
            }

            val decoded = decodeSampledBitmap(file, maxWidthPx, edition)
                ?: run {
                    // Remove corrupt cached file so next retry re-downloads cleanly
                    runCatching { file.delete() }
                    return@withContext Result.failure(IOException("Could not decode page $clamped image."))
                }

            memoryCache.put(key, decoded)
            Result.success(decoded)
        }
    }

    /**
     * Downloads a range of pages for offline reading (e.g., current Juz or entire Mushaf).
     */
    suspend fun downloadPagesOffline(
        edition: MushafType,
        pages: List<Int>,
        label: String,
        onComplete: (downloaded: Int, failed: Int) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        if (!edition.isScannedEdition) return@withContext
        val targets = pages.distinct()
            .map { it.coerceIn(1, edition.totalPages) }
            .filterNot { isPageCachedOnDisk(edition, it) }

        if (targets.isEmpty()) {
            refreshCachedCounts()
            onComplete(0, 0)
            return@withContext
        }

        var done = 0
        var failed = 0
        val semaphore = Semaphore(4)
        _downloadProgress.value = MushafDownloadProgress(
            editionCode = edition.code,
            label = label,
            completed = 0,
            total = targets.size,
            failed = 0
        )

        try {
            coroutineScope {
                targets.map { page ->
                    async {
                        semaphore.withPermit {
                            val file = pageFile(edition, page)
                            val url = edition.pageUrlFor(page)
                            if (url == null) {
                                synchronized(this@MushafPageRepository) { failed++ }
                            } else {
                                try {
                                    mutexFor(cacheKey(edition, page)).withLock {
                                        if (!file.exists() || file.length() <= 1024L) {
                                            fetchToFile(url, file)
                                        }
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (_: Exception) {
                                    synchronized(this@MushafPageRepository) { failed++ }
                                }
                            }
                            synchronized(this@MushafPageRepository) {
                                done++
                                _downloadProgress.value = MushafDownloadProgress(
                                    editionCode = edition.code,
                                    label = label,
                                    completed = done,
                                    total = targets.size,
                                    failed = failed
                                )
                            }
                        }
                    }
                }.awaitAll()
            }
        } finally {
            _downloadProgress.value = null
            refreshCachedCounts()
        }
        onComplete((done - failed).coerceAtLeast(0), failed)
    }

    suspend fun clearEditionCache(edition: MushafType) = withContext(Dispatchers.IO) {
        val dir = File(cacheRoot, edition.code)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        // Evict matching memory cache entries
        val snapshot = memoryCache.snapshot()
        snapshot.keys.filter { it.startsWith("${edition.code}_") }.forEach {
            memoryCache.remove(it)
        }
        refreshCachedCounts()
    }

    private fun incrementCachedCount(code: String) {
        val dir = File(cacheRoot, code)
        val count = dir.listFiles()?.count { it.isFile && it.length() > 1024L } ?: 0
        _cachedCounts.update { it + (code to count) }
    }

    private fun fetchToFile(url: String, dest: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "KhatmFlow-Android/1.0")
            .build()
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} loading Mushaf page")
            }
            val body = response.body ?: throw IOException("Empty response body")
            tmp.outputStream().use { out ->
                body.byteStream().copyTo(out)
            }
            if (tmp.length() <= 1024L) {
                tmp.delete()
                throw IOException("Downloaded page image was unexpectedly empty")
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun decodeSampledBitmap(
        file: File,
        maxWidthPx: Int,
        edition: MushafType
    ): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawW = bounds.outWidth
            if (rawW <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while ((rawW / sample) > maxWidthPx) {
                sample *= 2
            }
            val needsRecolor = edition == MushafType.MADANI_1440 || edition == MushafType.INDOPAK_NASKH
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = needsRecolor
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            if (needsRecolor) {
                harmonizeEditionColors(decoded, edition)
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun harmonizeEditionColors(source: Bitmap, edition: MushafType): Bitmap {
        val target = if (source.isMutable && source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
        }
        val width = target.width
        val height = target.height
        val pixels = IntArray(width * height)
        target.getPixels(pixels, 0, width, 0, 0, width, height)
        for (i in pixels.indices) {
            pixels[i] = recolorPixelForEdition(pixels[i], edition)
        }
        target.setPixels(pixels, 0, width, 0, 0, width, height)
        return target
    }

    companion object {
        /**
         * Recolors decorative frame and medallion pixels so live Madani 1440 and Naskh (Indopak)
         * pages match their selector preview thumbnails while leaving black ink, gray shading,
         * and white paper untouched. Pure Kotlin arithmetic for speed and JVM unit testability.
         */
        internal fun recolorPixelForEdition(pixel: Int, edition: MushafType): Int {
            if (edition != MushafType.MADANI_1440 && edition != MushafType.INDOPAK_NASKH) {
                return pixel
            }
            val a = (pixel ushr 24) and 0xFF
            if (a == 0) return pixel

            val r = ((pixel ushr 16) and 0xFF) / 255f
            val g = ((pixel ushr 8) and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f

            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val delta = maxC - minC
            if (maxC < 0.18f || delta <= 0f) return pixel
            val s = delta / maxC
            if (s < 0.12f) return pixel
            val v = maxC

            var h = when (maxC) {
                r -> ((g - b) / delta) % 6f
                g -> ((b - r) / delta) + 2f
                else -> ((r - g) / delta) + 4f
            } * 60f
            if (h < 0f) h += 360f

            val newH: Float
            val newS: Float
            val newV: Float

            when (edition) {
                MushafType.MADANI_1440 -> {
                    if (h < 75f || h >= 340f) {
                        // Warm gold/brown frame -> turquoise/cyan
                        newH = 193f
                        newS = (s * 1.45f).coerceAtMost(0.82f)
                        newV = (v * 1.04f).coerceAtMost(1f)
                    } else {
                        // Purple/lavender florals -> rose/pink
                        newH = 335f
                        newS = (s * 1.55f).coerceAtMost(0.75f)
                        newV = (v * 1.02f).coerceAtMost(1f)
                    }
                }
                MushafType.INDOPAK_NASKH -> {
                    if (h in 150f..255f) {
                        if (v < 0.72f && s > 0.45f) {
                            // Deep cyan/teal border -> muted warm olive-gold
                            newH = 45f
                            newS = 0.36f
                            newV = (v * 1.08f).coerceAtMost(0.86f)
                        } else {
                            // Light teal border tint -> soft warm parchment-gold
                            newH = 46f
                            newS = (s * 0.65f).coerceAtMost(0.38f)
                            newV = (v * 1.02f).coerceAtMost(0.96f)
                        }
                    } else {
                        return pixel
                    }
                }
                else -> return pixel
            }

            val c = newV * newS
            val hp = newH / 60f
            val x = c * (1f - kotlin.math.abs((hp % 2f) - 1f))
            val m = newV - c

            val (r1, g1, b1) = when {
                hp < 1f -> Triple(c, x, 0f)
                hp < 2f -> Triple(x, c, 0f)
                hp < 3f -> Triple(0f, c, x)
                hp < 4f -> Triple(0f, x, c)
                hp < 5f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }

            val outR = ((r1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val outG = ((g1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val outB = ((b1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            return (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }
    }
}
