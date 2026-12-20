package com.example.audio

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class DownloadTaskState(
    val reciterId: String,
    val surahNumber: Int,
    val progress: Float = 0f,
    val errorMessage: String? = null
)

data class OfflineAudioStorageSnapshot(
    /** Map of reciterId -> Map of surahNumber -> file size in bytes */
    val downloadedByReciter: Map<String, Map<Int, Long>> = emptyMap(),
    /** Map of "reciterId:surahNumber" -> active download state */
    val activeDownloads: Map<String, DownloadTaskState> = emptyMap(),
    val lastError: String? = null
) {
    fun isDownloaded(reciterId: String, surahNumber: Int): Boolean {
        return downloadedByReciter[reciterId]?.containsKey(surahNumber) == true
    }

    fun isBundled(reciterId: String, surahNumber: Int): Boolean {
        return ReciterCatalog.findById(reciterId).isBundledOffline(surahNumber)
    }

    fun isOfflineAvailable(reciterId: String, surahNumber: Int): Boolean {
        return isDownloaded(reciterId, surahNumber) || isBundled(reciterId, surahNumber)
    }

    fun downloadedSurahs(reciterId: String): Set<Int> {
        return downloadedByReciter[reciterId]?.keys ?: emptySet()
    }

    fun offlineSurahs(reciterId: String): Set<Int> {
        return downloadedSurahs(reciterId) + ReciterCatalog.findById(reciterId).bundledOfflineSurahs
    }

    fun totalBytesForReciter(reciterId: String): Long {
        return downloadedByReciter[reciterId]?.values?.sum() ?: 0L
    }

    fun totalBytesAll(): Long {
        return downloadedByReciter.values.sumOf { map -> map.values.sum() }
    }

    fun activeProgress(reciterId: String, surahNumber: Int): Float? {
        return activeDownloads[key(reciterId, surahNumber)]?.progress
    }

    companion object {
        fun key(reciterId: String, surahNumber: Int): String = "$reciterId:$surahNumber"
    }
}

/**
 * Downloads Surah MP3 files atomically into app-private storage (zero storage permissions needed)
 * so reciter audio works 100% offline.
 */
class OfflineAudioDownloadManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val fileMutex = Mutex()
    private val jobs = mutableMapOf<String, Job>()

    private val _state = MutableStateFlow(OfflineAudioStorageSnapshot())
    val state: StateFlow<OfflineAudioStorageSnapshot> = _state.asStateFlow()

    private val rootDir: File
        get() = File(context.filesDir, "quran_audio").apply { mkdirs() }

    private fun reciterDir(reciterId: String): File {
        return File(rootDir, reciterId).apply { mkdirs() }
    }

    fun localFileFor(reciterId: String, surahNumber: Int): File {
        val reciter = ReciterCatalog.findById(reciterId)
        return File(reciterDir(reciter.id), reciter.fileNameForSurah(surahNumber))
    }

    fun getDownloadedFileIfReady(reciterId: String, surahNumber: Int): File? {
        val file = localFileFor(reciterId, surahNumber)
        return if (file.exists() && file.length() > 10_000L) file else null
    }

    suspend fun refreshIndex() = withContext(Dispatchers.IO) {
        val snapshotMap = mutableMapOf<String, Map<Int, Long>>()
        ReciterCatalog.reciters.forEach { reciter ->
            val dir = File(rootDir, reciter.id)
            if (dir.exists() && dir.isDirectory) {
                val surahSizes = mutableMapOf<Int, Long>()
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.endsWith(".mp3") && file.length() > 10_000L) {
                        val surahNum = file.nameWithoutExtension.toIntOrNull()
                        if (surahNum != null && surahNum in 1..114) {
                            surahSizes[surahNum] = file.length()
                        }
                    }
                }
                if (surahSizes.isNotEmpty()) {
                    snapshotMap[reciter.id] = surahSizes
                }
            }
        }
        _state.update { it.copy(downloadedByReciter = snapshotMap) }
    }

    suspend fun downloadSurahs(
        reciterId: String,
        surahNumbers: List<Int>,
        onAllFinished: (downloadedCount: Int, failedCount: Int) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        val reciter = ReciterCatalog.findById(reciterId)
        val targets = filterDownloadTargets(
            reciter = reciter,
            requestedSurahs = surahNumbers,
            alreadyDownloaded = downloadedSurahsInDisk(reciter.id)
        )

        if (targets.isEmpty()) {
            onAllFinished(0, 0)
            return@withContext
        }

        _state.update { it.copy(lastError = null) }
        var okCount = 0
        var failCount = 0

        for (surah in targets) {
            val taskKey = OfflineAudioStorageSnapshot.key(reciter.id, surah)
            if (_state.value.activeDownloads.containsKey(taskKey)) continue
            val success = downloadSingleSurah(reciter, surah)
            if (success) okCount += 1 else failCount += 1
        }
        refreshIndex()
        onAllFinished(okCount, failCount)
    }

    private suspend fun downloadSingleSurah(reciter: QuranReciter, surahNumber: Int): Boolean {
        val taskKey = OfflineAudioStorageSnapshot.key(reciter.id, surahNumber)
        _state.update { current ->
            current.copy(
                activeDownloads = current.activeDownloads + (taskKey to DownloadTaskState(reciter.id, surahNumber, 0f))
            )
        }

        val finalFile = localFileFor(reciter.id, surahNumber)
        val partFile = File(finalFile.parentFile, "${finalFile.name}.part")

        val urls = listOfNotNull(
            reciter.buildSurahUrl(surahNumber),
            reciter.buildFallbackSurahUrl(surahNumber)
        )

        var lastException: Throwable? = null
        var succeeded = false

        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "KhatmFlow-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} for Surah $surahNumber")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty audio response")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var read = input.read(buffer)
                            var lastEmitted = 0f
                            while (read != -1) {
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (totalBytes > 0) {
                                    val progress = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                    if (progress - lastEmitted >= 0.03f) {
                                        lastEmitted = progress
                                        _state.update { current ->
                                            current.copy(
                                                activeDownloads = current.activeDownloads + (
                                                    taskKey to DownloadTaskState(reciter.id, surahNumber, progress)
                                                )
                                            )
                                        }
                                    }
                                }
                                read = input.read(buffer)
                            }
                            output.flush()
                        }
                    }
                }

                if (partFile.length() < 10_000L) {
                    throw IllegalStateException("Audio file was incomplete")
                }

                fileMutex.withLock {
                    if (finalFile.exists()) finalFile.delete()
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                }
                succeeded = true
                break
            } catch (ce: CancellationException) {
                partFile.delete()
                _state.update { current ->
                    current.copy(activeDownloads = current.activeDownloads - taskKey)
                }
                throw ce
            } catch (err: Throwable) {
                partFile.delete()
                lastException = err
            }
        }

        _state.update { current ->
            val updatedActive = current.activeDownloads - taskKey
            val updatedMap = if (succeeded) {
                val reciterMap = (current.downloadedByReciter[reciter.id] ?: emptyMap()).toMutableMap()
                reciterMap[surahNumber] = finalFile.length()
                current.downloadedByReciter + (reciter.id to reciterMap)
            } else {
                current.downloadedByReciter
            }
            current.copy(
                downloadedByReciter = updatedMap,
                activeDownloads = updatedActive,
                lastError = if (succeeded) current.lastError else (
                    lastException?.localizedMessage ?: "Download failed. Check your connection."
                )
            )
        }
        return succeeded
    }

    suspend fun deleteSurah(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val file = localFileFor(reciterId, surahNumber)
            if (file.exists()) file.delete()
            val part = File(file.parentFile, "${file.name}.part")
            if (part.exists()) part.delete()
        }
        refreshIndex()
    }

    suspend fun deleteSurahs(reciterId: String, surahNumbers: List<Int>) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            surahNumbers.distinct().forEach { surah ->
                val file = localFileFor(reciterId, surah)
                if (file.exists()) file.delete()
                val part = File(file.parentFile, "${file.name}.part")
                if (part.exists()) part.delete()
            }
        }
        refreshIndex()
    }

    suspend fun deleteAllForReciter(reciterId: String) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val dir = File(rootDir, reciterId)
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
        refreshIndex()
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    private fun downloadedSurahsInDisk(reciterId: String): Set<Int> {
        val dir = File(rootDir, reciterId)
        if (!dir.exists() || !dir.isDirectory) return emptySet()
        return dir.listFiles()?.mapNotNull { file ->
            if (file.isFile && file.name.endsWith(".mp3") && file.length() > 10_000L) {
                file.nameWithoutExtension.toIntOrNull()?.takeIf { it in 1..114 }
            } else {
                null
            }
        }?.toSet() ?: emptySet()
    }

    companion object {
        /** Excludes already-downloaded and pre-bundled APK Surahs so batch downloads never waste bandwidth. */
        fun filterDownloadTargets(
            reciter: QuranReciter,
            requestedSurahs: List<Int>,
            alreadyDownloaded: Set<Int>
        ): List<Int> {
            return requestedSurahs
                .map { it.coerceIn(1, 114) }
                .distinct()
                .filter { surah ->
                    surah !in alreadyDownloaded && !reciter.isBundledOffline(surah)
                }
        }

        fun formatBytes(bytes: Long): String {
            return when {
                bytes <= 0L -> "0 MB"
                bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1)} KB"
                bytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
                else -> String.format("%.2f GB", bytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
            }
        }
    }
}
