package com.example.domain

import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.DailySplitMode
import com.example.model.GroupJuzClaim
import com.example.model.GroupKhatmCircle
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.MushafType
import com.example.model.PrayerSlot
import com.example.model.ReaderDisplayMode
import com.example.model.ReaderViewUnit
import com.example.model.ReadingPlan
import com.example.data.TasbihSavedState
import com.example.model.TefsirLanguage
import org.json.JSONArray
import org.json.JSONObject

data class KhatmFlowBackupData(
    val plan: ReadingPlan?,
    val groupKhatm: GroupKhatmCircle,
    val settings: AppSettings,
    val simulatedDayOffset: Int,
    val readingStreak: ReadingStreakSavedData? = null,
    val tasbihState: TasbihSavedState? = null,
    val readingBookmarks: List<ReadingBookmark>? = null,
    val recentReads: List<RecentReadEntry>? = null,
    val duaBookmarkIds: Set<String>? = null,
    val disabledPrayerReminders: Set<String>? = null,
    val readNotificationIds: Set<String>? = null
)

/**
 * Pure JSON backup/restore codec and WhatsApp/Telegram Group Khatm formatter.
 */
object BackupAndGroupHelper {

    fun defaultSampleGroupCircle(): GroupKhatmCircle {
        val sampleClaims = linkedMapOf(
            1 to GroupJuzClaim("Me", isCompleted = true),
            2 to GroupJuzClaim("Mom", isCompleted = true),
            3 to GroupJuzClaim("Ahmed", isCompleted = true),
            5 to GroupJuzClaim("Fatima", isCompleted = true),
            6 to GroupJuzClaim("Dad", isCompleted = true),
            7 to GroupJuzClaim("Aisha", isCompleted = true),
            8 to GroupJuzClaim("Me", isCompleted = false),
            9 to GroupJuzClaim("Yusuf", isCompleted = false),
            10 to GroupJuzClaim("Mom", isCompleted = false),
            30 to GroupJuzClaim("Zainab", isCompleted = false)
        )
        return GroupKhatmCircle(
            circleName = "Family Ramadan Khatm",
            claims = sampleClaims
        )
    }

    fun formatGroupShareText(circle: GroupKhatmCircle, inviteCode: String? = null): String {
        val completed = (1..30).filter { circle.claims[it]?.isCompleted == true }
        val inProgress = (1..30).filter {
            val c = circle.claims[it]
            c != null && !c.isCompleted
        }
        val available = (1..30).filter { circle.claims[it] == null }

        return buildString {
            append("Our ${circle.circleName} is ${completed.size}/30 Juz complete!")
            if (!inviteCode.isNullOrBlank()) {
                append("\nLive Invite Code: $inviteCode")
            }
            if (inProgress.isNotEmpty()) {
                val claimedSummary = inProgress.joinToString(", ") { juz ->
                    val name = circle.claims[juz]?.readerName.orEmpty()
                    "$juz ($name)"
                }
                append("\nIn progress (${inProgress.size}): Juz $claimedSummary")
            }
            if (available.isNotEmpty()) {
                append("\nAvailable Juz (${available.size}): ${available.joinToString(", ")}")
                if (!inviteCode.isNullOrBlank()) {
                    append("\n\nOpen KhatmFlow -> Group Khatm -> Join by Code ($inviteCode) to claim your Juz live!")
                } else {
                    append("\n\nReply with a Juz number to claim your portion!")
                }
            } else if (completed.size == 30) {
                append("\n\nAll 30 Juz are complete! May Allah accept from everyone.")
            } else {
                append("\n\nAll 30 Juz are claimed! May Allah bless our reading.")
            }
        }
    }

    fun exportToJson(backup: KhatmFlowBackupData): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("simulatedDayOffset", backup.simulatedDayOffset)

        val settingsJson = JSONObject().apply {
            put("darkModeEnabled", backup.settings.darkModeEnabled)
            put("hijriOffsetDays", 0)
            put("appLanguage", backup.settings.appLanguage.code)
            put("userFirstName", backup.settings.userFirstName)
            put("notificationsEnabled", backup.settings.notificationsEnabled)
            put("fiveDailyRemindersEnabled", backup.settings.fiveDailyRemindersEnabled)
            put("jumuahKahfReminderEnabled", backup.settings.jumuahKahfReminderEnabled)
            put("missedPrayerReminderEnabled", backup.settings.missedPrayerReminderEnabled)
            put("readerDisplayMode", backup.settings.readerDisplayMode.name)
            put("mushafZoomScale", backup.settings.mushafZoomScale.toDouble())
            put("mushafPageTint", backup.settings.mushafPageTint.name)
            put("selectedReciterId", backup.settings.selectedReciterId)
            put("tefsirLanguage", backup.settings.tefsirLanguage.code)
            put("arabicFont", backup.settings.arabicFont.name)
            put("arabicFontSizeSp", backup.settings.arabicFontSizeSp.toDouble())
            put("tefsirFontSizeSp", backup.settings.tefsirFontSizeSp.toDouble())
            put("autoScrollSpeedLevel", backup.settings.autoScrollSpeedLevel)
            put("mushafType", backup.settings.mushafType.code)
            put("readerViewUnit", backup.settings.readerViewUnit.name)
            put("showArabicText", backup.settings.showArabicText)
            put("showTranslationText", backup.settings.showTranslationText)
            put("showTafsirText", backup.settings.showTafsirText)
            put("tajweedEnabled", backup.settings.tajweedEnabled)
        }
        root.put("settings", settingsJson)

        val groupJson = JSONObject().apply {
            put("circleName", backup.groupKhatm.circleName)
            val claimsArray = JSONArray()
            backup.groupKhatm.claims.toSortedMap().forEach { (juz, claim) ->
                claimsArray.put(
                    JSONObject().apply {
                        put("juz", juz)
                        put("readerName", claim.readerName)
                        put("isCompleted", claim.isCompleted)
                    }
                )
            }
            put("claims", claimsArray)
        }
        root.put("groupKhatm", groupJson)

        if (backup.plan != null) {
            val p = backup.plan
            val planJson = JSONObject().apply {
                put("khatmCount", p.khatmCount)
                put("targetDateIso", p.targetDateIso)
                put("mushafPages", p.mushafPages)
                put("splitMode", p.splitMode.name)
                put("currentPage", p.currentPage)
                put("startDateIso", p.startDateIso)
                put("originalDailyPages", p.originalDailyPages)
                put("expectedBaselinePage", p.expectedBaselinePage)
                put("dailyAnchorDateIso", p.dailyAnchorDateIso)
                put("dailyStartPage", p.dailyStartPage)
                put("completedPrayers", JSONArray(p.completedPrayers.map { it.name }))
                put("singleDailyCompleted", p.singleDailyCompleted)
                put("isPaused", p.isPaused)
                put("pausedAtDateIso", p.pausedAtDateIso ?: "")
            }
            root.put("plan", planJson)
        }

        backup.readingStreak?.let { streak ->
            root.put(
                "readingStreak",
                JSONObject().apply {
                    put("completedDatesCsv", ReadingStreakHelper.encodeDatesCsv(streak.completedDatesIso))
                    put("lastCelebratedDateIso", streak.lastCelebratedDateIso)
                }
            )
        }

        backup.tasbihState?.let { t ->
            root.put(
                "tasbihState",
                JSONObject().apply {
                    put("phraseIndex", t.phraseIndex)
                    put("count", t.count)
                    put("targetCount", t.targetCount)
                    put("totalSets", t.totalSets)
                    put("materialCode", t.materialCode)
                    put("soundEnabled", t.soundEnabled)
                    put("voiceOverEnabled", t.voiceOverEnabled)
                    put("vibrationEnabled", t.vibrationEnabled)
                    put("tapToCount", t.tapToCount)
                    put("volumeDownToCount", t.volumeDownToCount)
                    put("leftHanded", t.leftHanded)
                    put("keepScreenOn", t.keepScreenOn)
                    put("todayTotal", t.todayTotal)
                    put("todayDateIso", t.todayDateIso)
                    put("countsByDhikrEncoded", t.countsByDhikrEncoded)
                    put("targetsByDhikrEncoded", t.targetsByDhikrEncoded)
                }
            )
        }

        backup.readingBookmarks?.let { bookmarks ->
            root.put("readingBookmarksJson", ReadingBookmarkCodec.encodeBookmarks(bookmarks))
        }
        backup.recentReads?.let { recents ->
            root.put("recentReadsJson", ReadingBookmarkCodec.encodeRecentReads(recents))
        }
        backup.duaBookmarkIds?.let { ids ->
            root.put("duaBookmarkIds", JSONArray(ids.sorted()))
        }
        backup.disabledPrayerReminders?.let { keys ->
            root.put("disabledPrayerReminders", JSONArray(keys.sorted()))
        }
        backup.readNotificationIds?.let { ids ->
            root.put("readNotificationIds", JSONArray(ids.sorted()))
        }

        return root.toString()
    }

    fun importFromJson(rawJson: String): Result<KhatmFlowBackupData> = runCatching {
        val root = JSONObject(rawJson.trim())
        val simulatedOffset = root.optInt("simulatedDayOffset", 0).coerceAtLeast(0)

        val settingsObj = root.optJSONObject("settings")
        val settings = AppSettings(
            darkModeEnabled = settingsObj?.optBoolean("darkModeEnabled", false) ?: false,
            hijriOffsetDays = 0,
            appLanguage = AppLanguage.fromCode(settingsObj?.optString("appLanguage", "am")),
            userFirstName = settingsObj?.optString("userFirstName", "")?.take(24) ?: "",
            notificationsEnabled = settingsObj?.optBoolean("notificationsEnabled", true) ?: true,
            fiveDailyRemindersEnabled = settingsObj?.optBoolean("fiveDailyRemindersEnabled", true) ?: true,
            jumuahKahfReminderEnabled = settingsObj?.optBoolean("jumuahKahfReminderEnabled", true) ?: true,
            missedPrayerReminderEnabled = settingsObj?.optBoolean("missedPrayerReminderEnabled", true) ?: true,
            readerDisplayMode = runCatching {
                ReaderDisplayMode.valueOf(settingsObj?.optString("readerDisplayMode", ReaderDisplayMode.MUSHAF.name) ?: ReaderDisplayMode.MUSHAF.name)
            }.getOrDefault(ReaderDisplayMode.MUSHAF),
            mushafZoomScale = (settingsObj?.optDouble("mushafZoomScale", 1.0)?.toFloat() ?: 1.0f).coerceIn(1.0f, 2.5f),
            mushafPageTint = runCatching {
                MushafPageTint.valueOf(settingsObj?.optString("mushafPageTint", MushafPageTint.PARCHMENT.name) ?: MushafPageTint.PARCHMENT.name)
            }.getOrDefault(MushafPageTint.PARCHMENT),
            selectedReciterId = settingsObj?.optString("selectedReciterId", "alzain")?.ifBlank { "alzain" } ?: "alzain",
            tefsirLanguage = TefsirLanguage.fromCode(settingsObj?.optString("tefsirLanguage", "am")),
            arabicFont = runCatching {
                ArabicFontOption.valueOf(settingsObj?.optString("arabicFont", ArabicFontOption.AMIRI.name) ?: ArabicFontOption.AMIRI.name)
            }.getOrDefault(ArabicFontOption.AMIRI),
            arabicFontSizeSp = (settingsObj?.optDouble("arabicFontSizeSp", 24.0)?.toFloat() ?: 24f).coerceIn(18f, 36f),
            tefsirFontSizeSp = (settingsObj?.optDouble("tefsirFontSizeSp", 15.0)?.toFloat() ?: 15f).coerceIn(12f, 22f),
            autoScrollSpeedLevel = (settingsObj?.optInt("autoScrollSpeedLevel", 6) ?: 6).coerceIn(1, 20),
            mushafType = MushafType.fromCode(settingsObj?.optString("mushafType", MushafType.UNICODE_TEXT.code)),
            readerViewUnit = ReaderViewUnit.fromName(settingsObj?.optString("readerViewUnit", ReaderViewUnit.PAGE.name)),
            showArabicText = settingsObj?.optBoolean("showArabicText", true) ?: true,
            showTranslationText = settingsObj?.optBoolean("showTranslationText", false) ?: false,
            showTafsirText = settingsObj?.optBoolean("showTafsirText", false) ?: false,
            tajweedEnabled = settingsObj?.optBoolean("tajweedEnabled", false) ?: false
        )

        val groupObj = root.optJSONObject("groupKhatm")
        val groupCircle = if (groupObj != null) {
            val name = groupObj.optString("circleName", "Family Ramadan Khatm")
                .ifBlank { "Family Ramadan Khatm" }
            val claimsMap = linkedMapOf<Int, GroupJuzClaim>()
            val claimsArr = groupObj.optJSONArray("claims")
            if (claimsArr != null) {
                for (i in 0 until claimsArr.length()) {
                    val item = claimsArr.optJSONObject(i) ?: continue
                    val juz = item.optInt("juz", -1)
                    val reader = item.optString("readerName", "").trim()
                    val done = item.optBoolean("isCompleted", false)
                    if (juz in 1..30 && reader.isNotEmpty()) {
                        claimsMap[juz] = GroupJuzClaim(readerName = reader, isCompleted = done)
                    }
                }
            }
            GroupKhatmCircle(circleName = name, claims = claimsMap)
        } else {
            defaultSampleGroupCircle()
        }

        val planObj = root.optJSONObject("plan")
        val plan = if (planObj != null) {
            val khatmCount = planObj.optInt("khatmCount", 1).coerceIn(1, 3)
            val mushafPages = planObj.optInt("mushafPages", 604).coerceAtLeast(1)
            val totalPages = PacingCalculator.calculateTotalPages(mushafPages, khatmCount)
            val targetDateIso = planObj.optString("targetDateIso", DateHelper.RAMADAN_START_ISO)
            val splitModeName = planObj.optString("splitMode", DailySplitMode.FIVE_PRAYERS.name)
            val splitMode = runCatching { DailySplitMode.valueOf(splitModeName) }
                .getOrDefault(DailySplitMode.FIVE_PRAYERS)
            val startDateIso = planObj.optString("startDateIso", DateHelper.todayIso())
            val originalDaily = planObj.optDouble(
                "originalDailyPages",
                PacingCalculator.calculateOriginalDailyPages(totalPages, startDateIso, targetDateIso)
            )
            val prayersArr = planObj.optJSONArray("completedPrayers")
            val prayersSet = buildSet {
                if (prayersArr != null) {
                    for (i in 0 until prayersArr.length()) {
                        runCatching { PrayerSlot.valueOf(prayersArr.getString(i)) }.getOrNull()
                            ?.let(::add)
                    }
                }
            }
            ReadingPlan(
                khatmCount = khatmCount,
                targetDateIso = targetDateIso,
                mushafPages = mushafPages,
                splitMode = splitMode,
                currentPage = planObj.optInt("currentPage", 0).coerceIn(0, totalPages),
                startDateIso = startDateIso,
                originalDailyPages = originalDaily,
                expectedBaselinePage = planObj.optInt("expectedBaselinePage", 0).coerceIn(0, totalPages),
                dailyAnchorDateIso = planObj.optString("dailyAnchorDateIso", DateHelper.todayIso()),
                dailyStartPage = planObj.optInt("dailyStartPage", 0).coerceIn(0, totalPages),
                completedPrayers = prayersSet,
                singleDailyCompleted = planObj.optBoolean("singleDailyCompleted", false),
                isPaused = planObj.optBoolean("isPaused", false),
                pausedAtDateIso = planObj.optString("pausedAtDateIso", "").takeIf { it.isNotBlank() }
            )
        } else {
            null
        }

        val readingStreak = root.optJSONObject("readingStreak")?.let { s ->
            ReadingStreakSavedData(
                completedDatesIso = ReadingStreakHelper.decodeDatesCsv(s.optString("completedDatesCsv", "")),
                lastCelebratedDateIso = s.optString("lastCelebratedDateIso", "")
            )
        }

        val tasbihState = root.optJSONObject("tasbihState")?.let { t ->
            TasbihSavedState(
                phraseIndex = t.optInt("phraseIndex", 0).coerceAtLeast(0),
                count = t.optInt("count", 0).coerceAtLeast(0),
                targetCount = t.optInt("targetCount", 33).coerceAtLeast(0),
                totalSets = t.optInt("totalSets", 0).coerceAtLeast(0),
                materialCode = t.optString("materialCode", "kuka_wood").ifBlank { "kuka_wood" },
                soundEnabled = t.optBoolean("soundEnabled", true),
                voiceOverEnabled = t.optBoolean("voiceOverEnabled", true),
                vibrationEnabled = t.optBoolean("vibrationEnabled", true),
                tapToCount = t.optBoolean("tapToCount", true),
                volumeDownToCount = t.optBoolean("volumeDownToCount", false),
                leftHanded = t.optBoolean("leftHanded", false),
                keepScreenOn = t.optBoolean("keepScreenOn", true),
                todayTotal = t.optInt("todayTotal", 0).coerceAtLeast(0),
                todayDateIso = t.optString("todayDateIso", ""),
                countsByDhikrEncoded = t.optString("countsByDhikrEncoded", ""),
                targetsByDhikrEncoded = t.optString("targetsByDhikrEncoded", "")
            )
        }

        val readingBookmarks = if (root.has("readingBookmarksJson")) {
            ReadingBookmarkCodec.decodeBookmarks(root.optString("readingBookmarksJson", ""))
        } else {
            null
        }
        val recentReads = if (root.has("recentReadsJson")) {
            ReadingBookmarkCodec.decodeRecentReads(root.optString("recentReadsJson", ""))
        } else {
            null
        }
        val duaBookmarkIds = root.optJSONArray("duaBookmarkIds")?.let { arr ->
            buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        val disabledPrayerReminders = root.optJSONArray("disabledPrayerReminders")?.let { arr ->
            buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        val readNotificationIds = root.optJSONArray("readNotificationIds")?.let { arr ->
            buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

        KhatmFlowBackupData(
            plan = plan,
            groupKhatm = groupCircle,
            settings = settings,
            simulatedDayOffset = simulatedOffset,
            readingStreak = readingStreak,
            tasbihState = tasbihState,
            readingBookmarks = readingBookmarks,
            recentReads = recentReads,
            duaBookmarkIds = duaBookmarkIds,
            disabledPrayerReminders = disabledPrayerReminders,
            readNotificationIds = readNotificationIds
        )
    }
}
