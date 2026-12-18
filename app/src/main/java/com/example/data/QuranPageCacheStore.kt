package com.example.data

import android.content.Context
import com.example.model.QuranAyahItem
import com.example.model.QuranPageContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persistent local JSON cache for fetched Quran Uthmani + English pages so opened pages
 * remain available completely offline.
 */
class QuranPageCacheStore(private val context: Context) {

    private val mutex = Mutex()
    private val cacheFile: File
        get() = File(context.filesDir, "khatmflow_quran_pages_cache.json")

    suspend fun getCachedPage(pageNumber: Int): QuranPageContent? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val root = readRootLocked()
            val pageObj = root.optJSONObject(pageNumber.toString()) ?: return@withContext null
            decodePage(pageNumber, pageObj)
        }
    }

    suspend fun savePage(content: QuranPageContent) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val root = readRootLocked()
            root.put(content.pageNumber.toString(), encodePage(content))
            cacheFile.writeText(root.toString())
        }
    }

    suspend fun getCachedPages(pageNumbers: List<Int>): Map<Int, QuranPageContent> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val root = readRootLocked()
                buildMap {
                    pageNumbers.distinct().forEach { pageNum ->
                        root.optJSONObject(pageNum.toString())?.let { obj ->
                            put(pageNum, decodePage(pageNum, obj))
                        }
                    }
                }
            }
        }

    private fun readRootLocked(): JSONObject {
        val file = cacheFile
        if (!file.exists()) return JSONObject()
        return runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
    }

    private fun encodePage(content: QuranPageContent): JSONObject {
        val ayahsArr = JSONArray()
        content.ayahs.forEach { ayah ->
            ayahsArr.put(
                JSONObject().apply {
                    put("surahNumber", ayah.surahNumber)
                    put("surahEnglishName", ayah.surahEnglishName)
                    put("surahArabicName", ayah.surahArabicName)
                    put("numberInSurah", ayah.numberInSurah)
                    put("arabicText", ayah.arabicText)
                    if (ayah.englishText != null) {
                        put("englishText", ayah.englishText)
                    }
                }
            )
        }
        return JSONObject().apply {
            put("pageNumber", content.pageNumber)
            put("ayahs", ayahsArr)
        }
    }

    private fun decodePage(pageNumber: Int, obj: JSONObject): QuranPageContent {
        val arr = obj.optJSONArray("ayahs") ?: JSONArray()
        val ayahs = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    QuranAyahItem(
                        surahNumber = item.optInt("surahNumber", 1),
                        surahEnglishName = item.optString("surahEnglishName", ""),
                        surahArabicName = item.optString("surahArabicName", ""),
                        numberInSurah = item.optInt("numberInSurah", 1),
                        arabicText = item.optString("arabicText", ""),
                        englishText = item.optString("englishText", "").takeIf { it.isNotEmpty() }
                    )
                )
            }
        }
        return QuranPageContent(pageNumber = pageNumber, ayahs = ayahs)
    }
}
