package com.example.domain

import com.example.model.PrayerSlot
import org.json.JSONArray
import org.json.JSONObject

data class ReadingBookmark(
    val id: String,
    val label: String,
    val prayerSlot: PrayerSlot? = null,
    val madaniPage: Int,
    val displayPage: Int = madaniPage,
    val surahNumber: Int = 1,
    val ayahNumber: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class RecentReadEntry(
    val madaniPage: Int,
    val surahNumber: Int,
    val surahEnglishName: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Pure JSON codec for persisting reading bookmarks and last-read history in DataStore.
 */
object ReadingBookmarkCodec {

    fun bookmarkIdForSlot(slot: PrayerSlot): String = "slot_${slot.name}"
    fun bookmarkIdForDailyGoal(): String = "daily_goal"
    fun bookmarkIdForAyah(madaniPage: Int, surahNumber: Int, ayahNumber: Int): String =
        "ayah_${madaniPage}_${surahNumber}_${ayahNumber}"
    fun bookmarkIdForGeneralPage(madaniPage: Int): String = "page_$madaniPage"

    fun encodeBookmarks(bookmarks: List<ReadingBookmark>): String {
        val arr = JSONArray()
        bookmarks.sortedByDescending { it.updatedAtMillis }.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("label", b.label)
                    put("prayerSlot", b.prayerSlot?.name ?: "")
                    put("madaniPage", b.madaniPage)
                    put("displayPage", b.displayPage)
                    put("surahNumber", b.surahNumber)
                    if (b.ayahNumber != null) put("ayahNumber", b.ayahNumber)
                    put("updatedAtMillis", b.updatedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun decodeBookmarks(raw: String?): List<ReadingBookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val page = obj.optInt("madaniPage", 0)
                    if (id.isEmpty() || page !in 1..604) continue
                    val slotName = obj.optString("prayerSlot", "")
                    val slot = if (slotName.isNotBlank()) {
                        runCatching { PrayerSlot.valueOf(slotName) }.getOrNull()
                    } else null
                    val ayah = if (obj.has("ayahNumber")) obj.optInt("ayahNumber").takeIf { it > 0 } else null
                    add(
                        ReadingBookmark(
                            id = id,
                            label = obj.optString("label", "Page $page"),
                            prayerSlot = slot,
                            madaniPage = page,
                            displayPage = obj.optInt("displayPage", page).coerceAtLeast(1),
                            surahNumber = obj.optInt("surahNumber", 1).coerceIn(1, 114),
                            ayahNumber = ayah,
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    fun encodeRecentReads(entries: List<RecentReadEntry>): String {
        val arr = JSONArray()
        entries.take(8).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("madaniPage", entry.madaniPage)
                    put("surahNumber", entry.surahNumber)
                    put("surahEnglishName", entry.surahEnglishName)
                    put("updatedAtMillis", entry.updatedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun decodeRecentReads(raw: String?): List<RecentReadEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val page = obj.optInt("madaniPage", 0)
                    val surah = obj.optInt("surahNumber", 0)
                    if (page !in 1..604 || surah !in 1..114) continue
                    add(
                        RecentReadEntry(
                            madaniPage = page,
                            surahNumber = surah,
                            surahEnglishName = obj.optString("surahEnglishName", "Surah $surah"),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }
}
