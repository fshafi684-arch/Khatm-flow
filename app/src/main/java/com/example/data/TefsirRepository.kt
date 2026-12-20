package com.example.data

import android.content.Context
import com.example.model.TefsirLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class TefsirStoreState(
    val downloadedLanguages: Set<TefsirLanguage> = setOf(TefsirLanguage.ENGLISH, TefsirLanguage.AMHARIC),
    val downloadingLanguages: Set<TefsirLanguage> = emptySet(),
    val loadedMaps: Map<TefsirLanguage, Map<String, String>> = emptyMap(),
    val lastError: String? = null
)

/**
 * Provides verse-by-verse Tefsir & Translation text keyed by "surahNumber:numberInSurah".
 * - English (Saheeh International): already bundled inside `quran_full_604.json`.
 * - Amharic (Sadiq & Sani Habib): bundled offline inside `assets/quran_tefsir_am.json`.
 * - Afaan Oromoo (Ghali Apapur) & Arabic Al-Muyassar: download-once and cache in app-private storage.
 */
class TefsirRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val mutex = Mutex()
    private val _state = MutableStateFlow(TefsirStoreState())
    val state: StateFlow<TefsirStoreState> = _state.asStateFlow()

    private val cacheDir: File
        get() = File(context.filesDir, "tefsir_cache").apply { mkdirs() }

    private fun cacheFileFor(language: TefsirLanguage): File =
        File(cacheDir, "${language.code}.json.gz")

    suspend fun refreshAvailable() = withContext(Dispatchers.IO) {
        val available = mutableSetOf(TefsirLanguage.ENGLISH, TefsirLanguage.AMHARIC)
        listOf(TefsirLanguage.OROMIC, TefsirLanguage.ARABIC_MUYASSAR).forEach { lang ->
            if (cacheFileFor(lang).let { it.exists() && it.length() > 10_000L }) {
                available.add(lang)
            }
        }
        _state.update { it.copy(downloadedLanguages = available) }
    }

    suspend fun ensureLoaded(language: TefsirLanguage): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (language == TefsirLanguage.ENGLISH) {
            return@withContext Result.success(emptyMap())
        }
        _state.value.loadedMaps[language]?.let { return@withContext Result.success(it) }

        mutex.withLock {
            _state.value.loadedMaps[language]?.let { return@withLock Result.success(it) }

            val localStreamResult = runCatching {
                when (language) {
                    TefsirLanguage.AMHARIC -> {
                        context.assets.open(AMHARIC_ASSET_NAME).use(::parseCompactJsonMap)
                    }
                    TefsirLanguage.OROMIC, TefsirLanguage.ARABIC_MUYASSAR -> {
                        val f = cacheFileFor(language)
                        if (f.exists() && f.length() > 10_000L) {
                            f.inputStream().use(::parseCompactGzipMap)
                        } else {
                            null
                        }
                    }
                    TefsirLanguage.ENGLISH -> emptyMap()
                }
            }

            val cached = localStreamResult.getOrNull()
            if (cached != null) {
                _state.update {
                    it.copy(
                        loadedMaps = it.loadedMaps + (language to cached),
                        downloadedLanguages = it.downloadedLanguages + language,
                        lastError = null
                    )
                }
                return@withLock Result.success(cached)
            }

            if (language == TefsirLanguage.OROMIC || language == TefsirLanguage.ARABIC_MUYASSAR) {
                return@withLock downloadAndCacheLocked(language)
            }

            Result.failure(localStreamResult.exceptionOrNull() ?: IllegalStateException("Unable to load ${language.displayName}"))
        }
    }

    suspend fun downloadLanguage(language: TefsirLanguage): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (language.isBundledOffline) return@withContext ensureLoaded(language)
        mutex.withLock {
            downloadAndCacheLocked(language)
        }
    }

    private fun downloadAndCacheLocked(language: TefsirLanguage): Result<Map<String, String>> {
        _state.update {
            it.copy(
                downloadingLanguages = it.downloadingLanguages + language,
                lastError = null
            )
        }
        return runCatching {
            val map = when (language) {
                TefsirLanguage.OROMIC -> fetchFawazEdition(OROMO_EDITION_URL)
                TefsirLanguage.ARABIC_MUYASSAR -> fetchAlQuranCloudEdition(ARABIC_MUYASSAR_URL)
                else -> emptyMap()
            }
            if (map.size < 6000) {
                throw IllegalStateException("Incomplete Tefsir download (${map.size} ayahs)")
            }
            val tmp = File(cacheDir, "${language.code}.part")
            val target = cacheFileFor(language)
            val jsonObj = JSONObject()
            map.forEach { (k, v) -> jsonObj.put(k, v) }
            GZIPOutputStream(tmp.outputStream()).bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(jsonObj.toString())
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            _state.update {
                it.copy(
                    loadedMaps = it.loadedMaps + (language to map),
                    downloadedLanguages = it.downloadedLanguages + language,
                    downloadingLanguages = it.downloadingLanguages - language,
                    lastError = null
                )
            }
            map
        }.onFailure { err ->
            _state.update {
                it.copy(
                    downloadingLanguages = it.downloadingLanguages - language,
                    lastError = "Unable to download ${language.displayName}: ${err.message ?: "check internet"}"
                )
            }
        }
    }

    private fun fetchFawazEdition(url: String): Map<String, String> {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw IllegalStateException("Empty body")
            val root = JSONObject(body)
            val arr = root.getJSONArray("quran")
            val map = HashMap<String, String>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ch = obj.optInt("chapter", 0)
                val v = obj.optInt("verse", 0)
                val txt = obj.optString("text", "").trim()
                if (ch in 1..114 && v >= 1 && txt.isNotEmpty()) {
                    map["$ch:$v"] = txt
                }
            }
            return map
        }
    }

    private fun fetchAlQuranCloudEdition(url: String): Map<String, String> {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw IllegalStateException("Empty body")
            val root = JSONObject(body)
            val surahs = root.getJSONObject("data").getJSONArray("surahs")
            val map = HashMap<String, String>(6236)
            for (i in 0 until surahs.length()) {
                val sObj = surahs.optJSONObject(i) ?: continue
                val sn = sObj.optInt("number", 0)
                val ayahs = sObj.optJSONArray("ayahs") ?: continue
                for (j in 0 until ayahs.length()) {
                    val aObj = ayahs.optJSONObject(j) ?: continue
                    val ni = aObj.optInt("numberInSurah", 0)
                    val txt = aObj.optString("text", "").trim()
                    if (sn in 1..114 && ni >= 1 && txt.isNotEmpty()) {
                        map["$sn:$ni"] = txt
                    }
                }
            }
            return map
        }
    }

    companion object {
        const val AMHARIC_ASSET_NAME = "quran_tefsir_am.json"
        const val OROMO_EDITION_URL =
            "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/orm-ghaliapapurapag.min.json"
        const val ARABIC_MUYASSAR_URL =
            "https://api.alquran.cloud/v1/quran/ar.muyassar"

        fun key(surahNumber: Int, numberInSurah: Int): String = "$surahNumber:$numberInSurah"

        fun parseCompactJsonMap(inputStream: InputStream): Map<String, String> {
            val rawJson = inputStream.bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            return parseCompactJsonString(rawJson)
        }

        fun parseCompactGzipMap(inputStream: InputStream): Map<String, String> {
            val rawJson = GZIPInputStream(inputStream).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            return parseCompactJsonString(rawJson)
        }

        private fun parseCompactJsonString(rawJson: String): Map<String, String> {
            val root = JSONObject(rawJson)
            val map = HashMap<String, String>(root.length())
            val iter = root.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                map[k] = root.optString(k, "")
            }
            return map
        }
    }
}
