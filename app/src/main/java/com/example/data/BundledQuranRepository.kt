package com.example.data

import android.content.Context
import com.example.model.QuranAyahItem
import com.example.model.QuranPageContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.util.zip.GZIPInputStream

data class BundledQuranIndex(
    val pages: Map<Int, QuranPageContent>,
    val surahStartPages: Map<Int, Int>,
    val juzStartPages: Map<Int, Int>,
    val surahsByJuz: Map<Int, List<Int>>,
    val surahsByPage: Map<Int, List<Int>>,
    val juzByPage: Map<Int, Int>,
    val surahNames: Map<Int, Pair<String, String>>
) {
    fun getPage(pageNumber: Int): QuranPageContent? = pages[pageNumber.coerceIn(1, 604)]

    fun getPages(pageNumbers: List<Int>): Map<Int, QuranPageContent> = buildMap {
        pageNumbers.distinct().forEach { p ->
            val clamped = p.coerceIn(1, 604)
            pages[clamped]?.let { put(clamped, it) }
        }
    }

    fun surahsInJuz(juzNumber: Int): List<Int> = surahsByJuz[juzNumber.coerceIn(1, 30)] ?: emptyList()

    fun surahsOnPage(pageNumber: Int): List<Int> = surahsByPage[pageNumber.coerceIn(1, 604)] ?: emptyList()

    fun startPageForSurah(surahNumber: Int): Int = surahStartPages[surahNumber.coerceIn(1, 114)] ?: 1

    fun startPageForJuz(juzNumber: Int): Int = juzStartPages[juzNumber.coerceIn(1, 30)] ?: 1

    fun juzForPage(pageNumber: Int): Int = juzByPage[pageNumber.coerceIn(1, 604)] ?: 1

    /**
     * Maps Hizb 1..60 to its starting Madani page using the bundled Juz boundaries
     * (2 Hizb per Juz). Odd Hizb start with their Juz; even Hizb start at the midpoint page
     * (preferring the page in the second half that carries the nearest Rub-el-Hizb ۞ marker).
     */
    fun startPageForHizb(hizbNumber: Int): Int {
        val clamped = hizbNumber.coerceIn(1, 60)
        val juz = ((clamped - 1) / 2) + 1
        val juzStart = startPageForJuz(juz)
        if (clamped % 2 == 1) return juzStart
        val nextJuzStart = if (juz < 30) startPageForJuz(juz + 1) else 605
        val midpoint = (juzStart + nextJuzStart) / 2
        val windowStart = (midpoint - 2).coerceAtLeast(juzStart + 1)
        val windowEnd = (midpoint + 2).coerceAtMost(nextJuzStart - 1)
        val rubPage = (windowStart..windowEnd).firstOrNull { p ->
            pages[p]?.ayahs?.any { it.arabicText.contains('\u06DE') } == true
        }
        return (rubPage ?: midpoint).coerceIn(1, 604)
    }

    fun hizbForPage(pageNumber: Int): Int {
        val p = pageNumber.coerceIn(1, 604)
        var current = 1
        for (h in 1..60) {
            if (startPageForHizb(h) <= p) {
                current = h
            } else {
                break
            }
        }
        return current
    }
}

/**
 * Loads the complete bundled 604-page Quran (Uthmani script + Sahih International English +
 * Juz/Surah indices) straight from `assets/quran_full_604.json` for 100% offline reading
 * from the very first launch.
 *
 * Stored as plain `.json` in `src/main/assets` (ZIP-deflated automatically inside the APK)
 * because AGP/aapt strips `.gz` extensions and decompresses `.gz` assets during packaging.
 */
class BundledQuranRepository(private val context: Context) {

    private val mutex = Mutex()
    @Volatile
    private var cachedIndex: BundledQuranIndex? = null

    suspend fun getIndex(): BundledQuranIndex = withContext(Dispatchers.IO) {
        cachedIndex?.let { return@withContext it }
        mutex.withLock {
            cachedIndex?.let { return@withLock it }
            val loaded = context.assets.open(ASSET_NAME).use { stream ->
                parseJsonStream(stream)
            }
            cachedIndex = loaded
            loaded
        }
    }

    suspend fun getPage(pageNumber: Int): QuranPageContent? {
        return getIndex().getPage(pageNumber)
    }

    suspend fun getPages(pageNumbers: List<Int>): Map<Int, QuranPageContent> {
        return getIndex().getPages(pageNumbers)
    }

    companion object {
        const val ASSET_NAME = "quran_full_604.json"
        private const val BISMILLAH_PREFIX = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        const val BISMILLAH_DISPLAY = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

        fun parseJsonStream(inputStream: InputStream): BundledQuranIndex {
            val jsonText = inputStream.bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            return parseRawJson(jsonText)
        }

        fun parseGzipStream(inputStream: InputStream): BundledQuranIndex {
            val jsonText = GZIPInputStream(inputStream).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            return parseRawJson(jsonText)
        }

        fun parseRawJson(rawJson: String): BundledQuranIndex {
            val root = JSONObject(rawJson)
            val pagesMap = HashMap<Int, QuranPageContent>(604)
            val surahStartPages = HashMap<Int, Int>(114)
            val juzStartPages = HashMap<Int, Int>(30)
            val surahsByJuzSets = HashMap<Int, MutableSet<Int>>(30)
            val surahsByPageSets = HashMap<Int, MutableSet<Int>>(604)
            val juzByPage = HashMap<Int, Int>(604)
            val surahNames = HashMap<Int, Pair<String, String>>(114)

            for (pageNum in 1..604) {
                val arr = root.optJSONArray(pageNum.toString()) ?: continue
                val pageSurahs = linkedSetOf<Int>()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val sn = obj.optInt("sn", 1)
                        val se = obj.optString("se", "")
                        val sa = obj.optString("sa", "")
                        val ni = obj.optInt("ni", 1)
                        val jz = obj.optInt("jz", 1)
                        val arClean = obj.optString("ar", "").removePrefix("\uFEFF")
                        val en = obj.optString("en", "").takeIf { it.isNotEmpty() }

                        if (i == 0) juzByPage[pageNum] = jz
                        surahStartPages.putIfAbsent(sn, pageNum)
                        juzStartPages.putIfAbsent(jz, pageNum)
                        surahNames.putIfAbsent(sn, se to sa)
                        pageSurahs.add(sn)
                        surahsByJuzSets.getOrPut(jz) { linkedSetOf() }.add(sn)

                        add(
                            QuranAyahItem(
                                surahNumber = sn,
                                surahEnglishName = se,
                                surahArabicName = sa,
                                numberInSurah = ni,
                                arabicText = arClean,
                                englishText = en,
                                juzNumber = jz
                            )
                        )
                    }
                }
                pagesMap[pageNum] = QuranPageContent(pageNumber = pageNum, ayahs = items)
                surahsByPageSets[pageNum] = pageSurahs
            }

            return BundledQuranIndex(
                pages = pagesMap,
                surahStartPages = surahStartPages,
                juzStartPages = juzStartPages,
                surahsByJuz = surahsByJuzSets.mapValues { it.value.sorted() },
                surahsByPage = surahsByPageSets.mapValues { it.value.toList() },
                juzByPage = juzByPage,
                surahNames = surahNames
            )
        }

        /**
         * Strips the repeated Bismillah prefix embedded inside verse 1 of Surahs 2..114 (except 9)
         * so Mushaf Mode can display an ornate centered Bismillah line beneath the Surah banner.
         */
        fun stripLeadingBismillahForMushaf(
            surahNumber: Int,
            numberInSurah: Int,
            rawArabicText: String
        ): String {
            val cleaned = rawArabicText.removePrefix("\uFEFF").trimStart()
            if (numberInSurah != 1 || surahNumber == 1 || surahNumber == 9) return cleaned
            return if (cleaned.startsWith(BISMILLAH_PREFIX)) {
                cleaned.removePrefix(BISMILLAH_PREFIX).trimStart()
            } else {
                cleaned
            }
        }

        fun toArabicIndicDigits(value: Int): String {
            val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
            return value.toString().map { ch ->
                if (ch in '0'..'9') digits[ch - '0'] else ch
            }.joinToString("")
        }
    }
}
