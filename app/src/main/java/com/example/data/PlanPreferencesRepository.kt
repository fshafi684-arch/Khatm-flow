package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BackupAndGroupHelper
import com.example.domain.DateHelper
import com.example.domain.HijriCalendarHelper
import com.example.domain.KhatmFlowBackupData
import com.example.domain.PacingCalculator
import com.example.domain.PrayerTimesHelper
import com.example.domain.ReadingBookmark
import com.example.domain.ReadingBookmarkCodec
import com.example.domain.RecentReadEntry
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CityPreset
import com.example.model.DailySplitMode
import com.example.model.GroupJuzClaim
import com.example.model.GroupKhatmCircle
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.MushafType
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.ReaderDisplayMode
import com.example.model.ReaderViewUnit
import com.example.model.ReadingPlan
import com.example.model.TefsirLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.khatmFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "khatmflow_plan_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

data class PersistedPlanState(
    val plan: ReadingPlan?,
    val groupKhatm: GroupKhatmCircle,
    val settings: AppSettings,
    val prayerTimesCache: PrayerTimesCache,
    val syncedHijriCache: HijriCalendarHelper.SyncedHijriCache? = null,
    val simulatedDayOffset: Int
)

data class TasbihSavedState(
    val phraseIndex: Int = 0,
    val count: Int = 0,
    val targetCount: Int = 33,
    val totalSets: Int = 0,
    val materialCode: String = "kuka_wood",
    val soundEnabled: Boolean = true,
    val voiceOverEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val tapToCount: Boolean = true,
    val volumeDownToCount: Boolean = false,
    val leftHanded: Boolean = false,
    val keepScreenOn: Boolean = true,
    val todayTotal: Int = 0,
    val todayDateIso: String = "",
    val countsByDhikrEncoded: String = "",
    val targetsByDhikrEncoded: String = ""
)

class PlanPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_PLAN = booleanPreferencesKey("has_plan")
        val KHATM_COUNT = intPreferencesKey("khatm_count")
        val TARGET_DATE_ISO = stringPreferencesKey("target_date_iso")
        val MUSHAF_PAGES = intPreferencesKey("mushaf_pages")
        val SPLIT_MODE = stringPreferencesKey("split_mode")
        val CURRENT_PAGE = intPreferencesKey("current_page")
        val START_DATE_ISO = stringPreferencesKey("start_date_iso")
        val ORIGINAL_DAILY_PAGES = doublePreferencesKey("original_daily_pages")
        val EXPECTED_BASELINE_PAGE = intPreferencesKey("expected_baseline_page")
        val DAILY_ANCHOR_DATE_ISO = stringPreferencesKey("daily_anchor_date_iso")
        val DAILY_START_PAGE = intPreferencesKey("daily_start_page")
        val COMPLETED_PRAYERS = stringPreferencesKey("completed_prayers")
        val SINGLE_DAILY_COMPLETED = booleanPreferencesKey("single_daily_completed")
        val IS_PAUSED = booleanPreferencesKey("is_paused")
        val PAUSED_AT_DATE_ISO = stringPreferencesKey("paused_at_date_iso")
        val SIMULATED_DAY_OFFSET = intPreferencesKey("simulated_day_offset")

        // Step 4: Group Khatm & App Settings
        val GROUP_KHATM_JSON = stringPreferencesKey("group_khatm_json")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")

        // Step 5: Prayer Times, Location & Reader Translation Preference
        val CITY_PRESET = stringPreferencesKey("city_preset")
        val MANUAL_CITY = stringPreferencesKey("manual_city")
        val MANUAL_COUNTRY = stringPreferencesKey("manual_country")
        val DETECTED_LAT = doublePreferencesKey("detected_lat")
        val DETECTED_LON = doublePreferencesKey("detected_lon")
        val SHOW_QURAN_TRANSLATION = booleanPreferencesKey("show_quran_translation")
        val PRAYER_TIMES_JSON = stringPreferencesKey("prayer_times_json")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val USER_FIRST_NAME = stringPreferencesKey("user_first_name")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FIVE_DAILY_REMINDERS_ENABLED = booleanPreferencesKey("five_daily_reminders_enabled")
        val READ_NOTIFICATION_IDS = stringPreferencesKey("read_notification_ids")
        val JUMUAH_KAHF_REMINDER_ENABLED = booleanPreferencesKey("jumuah_kahf_reminder_enabled")
        val MISSED_PRAYER_REMINDER_ENABLED = booleanPreferencesKey("missed_prayer_reminder_enabled")
        val READER_DISPLAY_MODE = stringPreferencesKey("reader_display_mode")
        val MUSHAF_ZOOM_SCALE = floatPreferencesKey("mushaf_zoom_scale")
        val MUSHAF_PAGE_TINT = stringPreferencesKey("mushaf_page_tint")
        val SELECTED_RECITER_ID = stringPreferencesKey("selected_reciter_id")
        val TEFSIR_LANGUAGE = stringPreferencesKey("tefsir_language")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
        val ARABIC_FONT_SIZE_SP = floatPreferencesKey("arabic_font_size_sp")
        val TEFSIR_FONT_SIZE_SP = floatPreferencesKey("tefsir_font_size_sp")
        val AUTO_SCROLL_SPEED_LEVEL = intPreferencesKey("auto_scroll_speed_level")
        val MUSHAF_TYPE = stringPreferencesKey("mushaf_type")
        val READER_VIEW_UNIT = stringPreferencesKey("reader_view_unit")
        val SHOW_ARABIC_TEXT = booleanPreferencesKey("show_arabic_text")
        val SHOW_TRANSLATION_TEXT = booleanPreferencesKey("show_translation_text")
        val SHOW_TAFSIR_TEXT = booleanPreferencesKey("show_tafsir_text")
        val TAJWEED_ENABLED = booleanPreferencesKey("tajweed_enabled")
        val SYNCED_HIJRI_JSON = stringPreferencesKey("synced_hijri_json")
        val MOSQUE_MAP_STYLE = stringPreferencesKey("mosque_map_style")
        val READING_BOOKMARKS_JSON = stringPreferencesKey("reading_bookmarks_json")
        val RECENT_READS_JSON = stringPreferencesKey("recent_reads_json")
        val DUA_BOOKMARK_IDS = stringPreferencesKey("dua_bookmark_ids")
        val TASBIH_PHRASE_INDEX = intPreferencesKey("tasbih_phrase_index")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET_COUNT = intPreferencesKey("tasbih_target_count")
        val TASBIH_TOTAL_SETS = intPreferencesKey("tasbih_total_sets")
        val TASBIH_MATERIAL_CODE = stringPreferencesKey("tasbih_material_code")
        val TASBIH_SOUND_ENABLED = booleanPreferencesKey("tasbih_sound_enabled")
        val TASBIH_VOICE_OVER_ENABLED = booleanPreferencesKey("tasbih_voice_over_enabled")
        val TASBIH_VIBRATION_ENABLED = booleanPreferencesKey("tasbih_vibration_enabled")
        val TASBIH_TAP_TO_COUNT = booleanPreferencesKey("tasbih_tap_to_count")
        val TASBIH_VOLUME_DOWN_COUNT = booleanPreferencesKey("tasbih_volume_down_count")
        val TASBIH_LEFT_HANDED = booleanPreferencesKey("tasbih_left_handed")
        val TASBIH_KEEP_SCREEN_ON = booleanPreferencesKey("tasbih_keep_screen_on")
        val TASBIH_TODAY_TOTAL = intPreferencesKey("tasbih_today_total")
        val TASBIH_TODAY_DATE_ISO = stringPreferencesKey("tasbih_today_date_iso")
        val TASBIH_COUNTS_BY_DHIKR = stringPreferencesKey("tasbih_counts_by_dhikr")
        val TASBIH_TARGETS_BY_DHIKR = stringPreferencesKey("tasbih_targets_by_dhikr")
        val DISABLED_PRAYER_REMINDERS = stringPreferencesKey("disabled_prayer_reminders")
        val READING_STREAK_DATES_CSV = stringPreferencesKey("reading_streak_dates_csv")
        val READING_STREAK_LAST_CELEBRATED = stringPreferencesKey("reading_streak_last_celebrated")
    }

    val persistedStateFlow: Flow<PersistedPlanState> = context.khatmFlowDataStore.data.map { prefs ->
        val simulatedOffset = (prefs[Keys.SIMULATED_DAY_OFFSET] ?: 0).coerceAtLeast(0)
        val cityPreset = runCatching {
            CityPreset.valueOf(prefs[Keys.CITY_PRESET] ?: CityPreset.ADDIS_ABABA.name)
        }.getOrDefault(CityPreset.ADDIS_ABABA)

        val readerMode = runCatching {
            ReaderDisplayMode.valueOf(prefs[Keys.READER_DISPLAY_MODE] ?: ReaderDisplayMode.MUSHAF.name)
        }.getOrDefault(ReaderDisplayMode.MUSHAF)
        val pageTint = runCatching {
            MushafPageTint.valueOf(prefs[Keys.MUSHAF_PAGE_TINT] ?: MushafPageTint.PARCHMENT.name)
        }.getOrDefault(MushafPageTint.PARCHMENT)

        val settings = AppSettings(
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: false,
            hijriOffsetDays = 0,
            cityPreset = cityPreset,
            manualCity = prefs[Keys.MANUAL_CITY] ?: "Addis Ababa",
            manualCountry = prefs[Keys.MANUAL_COUNTRY] ?: "Ethiopia",
            detectedLat = prefs[Keys.DETECTED_LAT],
            detectedLon = prefs[Keys.DETECTED_LON],
            showQuranTranslation = prefs[Keys.SHOW_QURAN_TRANSLATION] ?: true,
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            userFirstName = prefs[Keys.USER_FIRST_NAME] ?: "",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            fiveDailyRemindersEnabled = prefs[Keys.FIVE_DAILY_REMINDERS_ENABLED] ?: true,
            jumuahKahfReminderEnabled = prefs[Keys.JUMUAH_KAHF_REMINDER_ENABLED] ?: true,
            missedPrayerReminderEnabled = prefs[Keys.MISSED_PRAYER_REMINDER_ENABLED] ?: true,
            readerDisplayMode = readerMode,
            mushafZoomScale = (prefs[Keys.MUSHAF_ZOOM_SCALE] ?: 1.0f).coerceIn(1.0f, 2.5f),
            mushafPageTint = pageTint,
            selectedReciterId = prefs[Keys.SELECTED_RECITER_ID] ?: "alzain",
            tefsirLanguage = TefsirLanguage.fromCode(prefs[Keys.TEFSIR_LANGUAGE]),
            arabicFont = runCatching {
                ArabicFontOption.valueOf(prefs[Keys.ARABIC_FONT] ?: ArabicFontOption.AMIRI.name)
            }.getOrDefault(ArabicFontOption.AMIRI),
            arabicFontSizeSp = (prefs[Keys.ARABIC_FONT_SIZE_SP] ?: 24f).coerceIn(18f, 36f),
            tefsirFontSizeSp = (prefs[Keys.TEFSIR_FONT_SIZE_SP] ?: 15f).coerceIn(12f, 22f),
            autoScrollSpeedLevel = (prefs[Keys.AUTO_SCROLL_SPEED_LEVEL] ?: 6).coerceIn(1, 20),
            mushafType = MushafType.fromCode(prefs[Keys.MUSHAF_TYPE]),
            readerViewUnit = ReaderViewUnit.fromName(prefs[Keys.READER_VIEW_UNIT]),
            showArabicText = prefs[Keys.SHOW_ARABIC_TEXT] ?: true,
            showTranslationText = prefs[Keys.SHOW_TRANSLATION_TEXT] ?: (readerMode == ReaderDisplayMode.AYAH_CARDS),
            showTafsirText = prefs[Keys.SHOW_TAFSIR_TEXT] ?: false,
            tajweedEnabled = prefs[Keys.TAJWEED_ENABLED] ?: false
        )
        val groupKhatm = decodeGroupCircle(prefs[Keys.GROUP_KHATM_JSON])
        val realTodayIso = DateHelper.todayIso()
        val prayerTimesCache = decodePrayerTimes(prefs[Keys.PRAYER_TIMES_JSON])
            ?: PrayerTimesHelper.fallbackTimingsForPreset(cityPreset, realTodayIso)
        val syncedHijriCache = decodeSyncedHijri(prefs[Keys.SYNCED_HIJRI_JSON])

        val hasPlan = prefs[Keys.HAS_PLAN] ?: false
        if (!hasPlan) {
            return@map PersistedPlanState(
                plan = null,
                groupKhatm = groupKhatm,
                settings = settings,
                prayerTimesCache = prayerTimesCache,
                syncedHijriCache = syncedHijriCache,
                simulatedDayOffset = simulatedOffset
            )
        }

        val effectiveTodayIso = DateHelper.addDays(realTodayIso, simulatedOffset)
        val khatmCount = (prefs[Keys.KHATM_COUNT] ?: 1).coerceIn(1, 3)
        val targetDateIso = prefs[Keys.TARGET_DATE_ISO] ?: DateHelper.RAMADAN_START_ISO
        val mushafPages = (prefs[Keys.MUSHAF_PAGES] ?: 604).coerceAtLeast(1)
        val splitMode = runCatching {
            DailySplitMode.valueOf(prefs[Keys.SPLIT_MODE] ?: DailySplitMode.FIVE_PRAYERS.name)
        }.getOrDefault(DailySplitMode.FIVE_PRAYERS)
        val totalPages = PacingCalculator.calculateTotalPages(mushafPages, khatmCount)
        val currentPage = (prefs[Keys.CURRENT_PAGE] ?: 0).coerceIn(0, totalPages)
        val dailyAnchorDateIso = prefs[Keys.DAILY_ANCHOR_DATE_ISO] ?: effectiveTodayIso
        val startDateIso = prefs[Keys.START_DATE_ISO] ?: dailyAnchorDateIso
        val expectedBaselinePage = (prefs[Keys.EXPECTED_BASELINE_PAGE] ?: 0).coerceIn(0, totalPages)
        val originalDailyPages = prefs[Keys.ORIGINAL_DAILY_PAGES]
            ?: PacingCalculator.calculateOriginalDailyPages(totalPages, startDateIso, targetDateIso)
        val dailyStartPage = (prefs[Keys.DAILY_START_PAGE] ?: currentPage).coerceIn(0, totalPages)
        val completedPrayers = (prefs[Keys.COMPLETED_PRAYERS] ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { name -> runCatching { PrayerSlot.valueOf(name) }.getOrNull() }
            .toSet()
        val singleDailyCompleted = prefs[Keys.SINGLE_DAILY_COMPLETED] ?: false
        val isPaused = prefs[Keys.IS_PAUSED] ?: false
        val pausedAtDateIso = prefs[Keys.PAUSED_AT_DATE_ISO]?.takeIf { it.isNotBlank() }

        val loaded = ReadingPlan(
            khatmCount = khatmCount,
            targetDateIso = targetDateIso,
            mushafPages = mushafPages,
            splitMode = splitMode,
            currentPage = currentPage,
            startDateIso = startDateIso,
            originalDailyPages = originalDailyPages,
            expectedBaselinePage = expectedBaselinePage,
            dailyAnchorDateIso = dailyAnchorDateIso,
            dailyStartPage = dailyStartPage,
            completedPrayers = completedPrayers,
            singleDailyCompleted = singleDailyCompleted,
            isPaused = isPaused,
            pausedAtDateIso = pausedAtDateIso
        )
        PersistedPlanState(
            plan = PacingCalculator.normalizeForDate(loaded, effectiveTodayIso),
            groupKhatm = groupKhatm,
            settings = settings,
            prayerTimesCache = prayerTimesCache,
            syncedHijriCache = syncedHijriCache,
            simulatedDayOffset = simulatedOffset
        )
    }

    suspend fun savePlan(plan: ReadingPlan) {
        context.khatmFlowDataStore.edit { prefs ->
            writePlanToPrefs(prefs, plan)
        }
    }

    suspend fun saveGroupKhatm(circle: GroupKhatmCircle) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.GROUP_KHATM_JSON] = encodeGroupCircle(circle)
        }
    }

    val readNotificationIdsFlow: Flow<Set<String>> = context.khatmFlowDataStore.data.map { prefs ->
        (prefs[Keys.READ_NOTIFICATION_IDS] ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .toSet()
    }

    suspend fun saveReadNotificationIds(ids: Set<String>) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.READ_NOTIFICATION_IDS] = ids.sorted().joinToString(",")
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.khatmFlowDataStore.edit { prefs ->
            writeSettingsToPrefs(prefs, settings)
        }
    }

    suspend fun savePrayerTimesCache(cache: PrayerTimesCache) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.PRAYER_TIMES_JSON] = encodePrayerTimes(cache)
        }
    }

    suspend fun saveSyncedHijriCache(cache: HijriCalendarHelper.SyncedHijriCache) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.SYNCED_HIJRI_JSON] = encodeSyncedHijri(cache)
        }
    }

    val mosqueMapStyleCodeFlow: Flow<String> = context.khatmFlowDataStore.data.map { prefs ->
        prefs[Keys.MOSQUE_MAP_STYLE] ?: "NORMAL"
    }

    suspend fun saveMosqueMapStyleCode(code: String) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.MOSQUE_MAP_STYLE] = code
        }
    }

    val readingBookmarksFlow: Flow<List<ReadingBookmark>> = context.khatmFlowDataStore.data.map { prefs ->
        ReadingBookmarkCodec.decodeBookmarks(prefs[Keys.READING_BOOKMARKS_JSON])
    }

    suspend fun saveReadingBookmarks(bookmarks: List<ReadingBookmark>) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.READING_BOOKMARKS_JSON] = ReadingBookmarkCodec.encodeBookmarks(bookmarks)
        }
    }

    val recentReadsFlow: Flow<List<RecentReadEntry>> = context.khatmFlowDataStore.data.map { prefs ->
        ReadingBookmarkCodec.decodeRecentReads(prefs[Keys.RECENT_READS_JSON])
    }

    suspend fun saveRecentReads(entries: List<RecentReadEntry>) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.RECENT_READS_JSON] = ReadingBookmarkCodec.encodeRecentReads(entries)
        }
    }

    val duaBookmarkIdsFlow: Flow<Set<String>> = context.khatmFlowDataStore.data.map { prefs ->
        (prefs[Keys.DUA_BOOKMARK_IDS] ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .toSet()
    }

    suspend fun saveDuaBookmarkIds(ids: Set<String>) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.DUA_BOOKMARK_IDS] = ids.sorted().joinToString(",")
        }
    }

    val tasbihStateFlow: Flow<TasbihSavedState> = context.khatmFlowDataStore.data.map { prefs ->
        TasbihSavedState(
            phraseIndex = (prefs[Keys.TASBIH_PHRASE_INDEX] ?: 0).coerceAtLeast(0),
            count = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0),
            targetCount = (prefs[Keys.TASBIH_TARGET_COUNT] ?: 33).coerceAtLeast(0),
            totalSets = (prefs[Keys.TASBIH_TOTAL_SETS] ?: 0).coerceAtLeast(0),
            materialCode = prefs[Keys.TASBIH_MATERIAL_CODE] ?: "kuka_wood",
            soundEnabled = prefs[Keys.TASBIH_SOUND_ENABLED] ?: true,
            voiceOverEnabled = prefs[Keys.TASBIH_VOICE_OVER_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.TASBIH_VIBRATION_ENABLED] ?: true,
            tapToCount = prefs[Keys.TASBIH_TAP_TO_COUNT] ?: true,
            volumeDownToCount = prefs[Keys.TASBIH_VOLUME_DOWN_COUNT] ?: false,
            leftHanded = prefs[Keys.TASBIH_LEFT_HANDED] ?: false,
            keepScreenOn = prefs[Keys.TASBIH_KEEP_SCREEN_ON] ?: true,
            todayTotal = (prefs[Keys.TASBIH_TODAY_TOTAL] ?: 0).coerceAtLeast(0),
            todayDateIso = prefs[Keys.TASBIH_TODAY_DATE_ISO] ?: "",
            countsByDhikrEncoded = prefs[Keys.TASBIH_COUNTS_BY_DHIKR] ?: "",
            targetsByDhikrEncoded = prefs[Keys.TASBIH_TARGETS_BY_DHIKR] ?: ""
        )
    }

    suspend fun saveTasbihState(state: TasbihSavedState) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.TASBIH_PHRASE_INDEX] = state.phraseIndex.coerceAtLeast(0)
            prefs[Keys.TASBIH_COUNT] = state.count.coerceAtLeast(0)
            prefs[Keys.TASBIH_TARGET_COUNT] = state.targetCount.coerceAtLeast(0)
            prefs[Keys.TASBIH_TOTAL_SETS] = state.totalSets.coerceAtLeast(0)
            prefs[Keys.TASBIH_MATERIAL_CODE] = state.materialCode
            prefs[Keys.TASBIH_SOUND_ENABLED] = state.soundEnabled
            prefs[Keys.TASBIH_VOICE_OVER_ENABLED] = state.voiceOverEnabled
            prefs[Keys.TASBIH_VIBRATION_ENABLED] = state.vibrationEnabled
            prefs[Keys.TASBIH_TAP_TO_COUNT] = state.tapToCount
            prefs[Keys.TASBIH_VOLUME_DOWN_COUNT] = state.volumeDownToCount
            prefs[Keys.TASBIH_LEFT_HANDED] = state.leftHanded
            prefs[Keys.TASBIH_KEEP_SCREEN_ON] = state.keepScreenOn
            prefs[Keys.TASBIH_TODAY_TOTAL] = state.todayTotal.coerceAtLeast(0)
            prefs[Keys.TASBIH_TODAY_DATE_ISO] = state.todayDateIso
            prefs[Keys.TASBIH_COUNTS_BY_DHIKR] = state.countsByDhikrEncoded
            prefs[Keys.TASBIH_TARGETS_BY_DHIKR] = state.targetsByDhikrEncoded
        }
    }

    val disabledPrayerRemindersFlow: Flow<Set<String>> = context.khatmFlowDataStore.data.map { prefs ->
        (prefs[Keys.DISABLED_PRAYER_REMINDERS] ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .toSet()
    }

    suspend fun saveDisabledPrayerReminders(disabledKeys: Set<String>) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.DISABLED_PRAYER_REMINDERS] = disabledKeys.sorted().joinToString(",")
        }
    }

    val readingStreakFlow: Flow<com.example.domain.ReadingStreakSavedData> =
        context.khatmFlowDataStore.data.map { prefs ->
            com.example.domain.ReadingStreakSavedData(
                completedDatesIso = com.example.domain.ReadingStreakHelper.decodeDatesCsv(
                    prefs[Keys.READING_STREAK_DATES_CSV] ?: ""
                ),
                lastCelebratedDateIso = prefs[Keys.READING_STREAK_LAST_CELEBRATED] ?: ""
            )
        }

    suspend fun saveReadingStreak(data: com.example.domain.ReadingStreakSavedData) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.READING_STREAK_DATES_CSV] =
                com.example.domain.ReadingStreakHelper.encodeDatesCsv(data.completedDatesIso)
            prefs[Keys.READING_STREAK_LAST_CELEBRATED] = data.lastCelebratedDateIso
        }
    }

    suspend fun setSimulatedDayOffset(offset: Int) {
        context.khatmFlowDataStore.edit { prefs ->
            prefs[Keys.SIMULATED_DAY_OFFSET] = offset.coerceAtLeast(0)
        }
    }

    suspend fun restoreFullBackup(backup: KhatmFlowBackupData) {
        context.khatmFlowDataStore.edit { prefs ->
            // Merge safely instead of prefs.clear() so older backups never wipe Tasbih, streaks, or bookmarks.
            writeSettingsToPrefs(prefs, backup.settings)
            prefs[Keys.SIMULATED_DAY_OFFSET] = backup.simulatedDayOffset.coerceAtLeast(0)
            prefs[Keys.GROUP_KHATM_JSON] = encodeGroupCircle(backup.groupKhatm)
            if (backup.plan != null) {
                writePlanToPrefs(prefs, backup.plan)
            } else {
                prefs[Keys.HAS_PLAN] = false
            }
            backup.readingStreak?.let { streak ->
                prefs[Keys.READING_STREAK_DATES_CSV] =
                    com.example.domain.ReadingStreakHelper.encodeDatesCsv(streak.completedDatesIso)
                prefs[Keys.READING_STREAK_LAST_CELEBRATED] = streak.lastCelebratedDateIso
            }
            backup.tasbihState?.let { state ->
                prefs[Keys.TASBIH_PHRASE_INDEX] = state.phraseIndex.coerceAtLeast(0)
                prefs[Keys.TASBIH_COUNT] = state.count.coerceAtLeast(0)
                prefs[Keys.TASBIH_TARGET_COUNT] = state.targetCount.coerceAtLeast(0)
                prefs[Keys.TASBIH_TOTAL_SETS] = state.totalSets.coerceAtLeast(0)
                prefs[Keys.TASBIH_MATERIAL_CODE] = state.materialCode
                prefs[Keys.TASBIH_SOUND_ENABLED] = state.soundEnabled
                prefs[Keys.TASBIH_VOICE_OVER_ENABLED] = state.voiceOverEnabled
                prefs[Keys.TASBIH_VIBRATION_ENABLED] = state.vibrationEnabled
                prefs[Keys.TASBIH_TAP_TO_COUNT] = state.tapToCount
                prefs[Keys.TASBIH_VOLUME_DOWN_COUNT] = state.volumeDownToCount
                prefs[Keys.TASBIH_LEFT_HANDED] = state.leftHanded
                prefs[Keys.TASBIH_KEEP_SCREEN_ON] = state.keepScreenOn
                prefs[Keys.TASBIH_TODAY_TOTAL] = state.todayTotal.coerceAtLeast(0)
                prefs[Keys.TASBIH_TODAY_DATE_ISO] = state.todayDateIso
                prefs[Keys.TASBIH_COUNTS_BY_DHIKR] = state.countsByDhikrEncoded
                prefs[Keys.TASBIH_TARGETS_BY_DHIKR] = state.targetsByDhikrEncoded
            }
            backup.readingBookmarks?.let { bookmarks ->
                prefs[Keys.READING_BOOKMARKS_JSON] = ReadingBookmarkCodec.encodeBookmarks(bookmarks)
            }
            backup.recentReads?.let { recents ->
                prefs[Keys.RECENT_READS_JSON] = ReadingBookmarkCodec.encodeRecentReads(recents)
            }
            backup.duaBookmarkIds?.let { ids ->
                prefs[Keys.DUA_BOOKMARK_IDS] = ids.sorted().joinToString(",")
            }
            backup.disabledPrayerReminders?.let { keys ->
                prefs[Keys.DISABLED_PRAYER_REMINDERS] = keys.sorted().joinToString(",")
            }
            backup.readNotificationIds?.let { ids ->
                prefs[Keys.READ_NOTIFICATION_IDS] = ids.sorted().joinToString(",")
            }
        }
    }

    suspend fun clearPlan() {
        context.khatmFlowDataStore.edit { prefs ->
            prefs.remove(Keys.HAS_PLAN)
            prefs.remove(Keys.KHATM_COUNT)
            prefs.remove(Keys.TARGET_DATE_ISO)
            prefs.remove(Keys.MUSHAF_PAGES)
            prefs.remove(Keys.SPLIT_MODE)
            prefs.remove(Keys.CURRENT_PAGE)
            prefs.remove(Keys.START_DATE_ISO)
            prefs.remove(Keys.ORIGINAL_DAILY_PAGES)
            prefs.remove(Keys.EXPECTED_BASELINE_PAGE)
            prefs.remove(Keys.DAILY_ANCHOR_DATE_ISO)
            prefs.remove(Keys.DAILY_START_PAGE)
            prefs.remove(Keys.COMPLETED_PRAYERS)
            prefs.remove(Keys.SINGLE_DAILY_COMPLETED)
            prefs.remove(Keys.IS_PAUSED)
            prefs.remove(Keys.PAUSED_AT_DATE_ISO)
            prefs[Keys.SIMULATED_DAY_OFFSET] = 0
        }
    }

    private fun writeSettingsToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        settings: AppSettings
    ) {
        prefs[Keys.DARK_MODE_ENABLED] = settings.darkModeEnabled
        prefs[Keys.HIJRI_OFFSET_DAYS] = 0
        prefs[Keys.CITY_PRESET] = settings.cityPreset.name
        prefs[Keys.MANUAL_CITY] = settings.manualCity
        prefs[Keys.MANUAL_COUNTRY] = settings.manualCountry
        if (settings.detectedLat != null && settings.detectedLon != null) {
            prefs[Keys.DETECTED_LAT] = settings.detectedLat
            prefs[Keys.DETECTED_LON] = settings.detectedLon
        }
        prefs[Keys.SHOW_QURAN_TRANSLATION] = settings.showQuranTranslation
        prefs[Keys.APP_LANGUAGE] = settings.appLanguage.code
        prefs[Keys.USER_FIRST_NAME] = settings.userFirstName.trim().take(24)
        prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
        prefs[Keys.FIVE_DAILY_REMINDERS_ENABLED] = settings.fiveDailyRemindersEnabled
        prefs[Keys.JUMUAH_KAHF_REMINDER_ENABLED] = settings.jumuahKahfReminderEnabled
        prefs[Keys.MISSED_PRAYER_REMINDER_ENABLED] = settings.missedPrayerReminderEnabled
        prefs[Keys.READER_DISPLAY_MODE] = settings.readerDisplayMode.name
        prefs[Keys.MUSHAF_ZOOM_SCALE] = settings.mushafZoomScale.coerceIn(1.0f, 2.5f)
        prefs[Keys.MUSHAF_PAGE_TINT] = settings.mushafPageTint.name
        prefs[Keys.SELECTED_RECITER_ID] = settings.selectedReciterId
        prefs[Keys.TEFSIR_LANGUAGE] = settings.tefsirLanguage.code
        prefs[Keys.ARABIC_FONT] = settings.arabicFont.name
        prefs[Keys.ARABIC_FONT_SIZE_SP] = settings.arabicFontSizeSp.coerceIn(18f, 36f)
        prefs[Keys.TEFSIR_FONT_SIZE_SP] = settings.tefsirFontSizeSp.coerceIn(12f, 22f)
        prefs[Keys.AUTO_SCROLL_SPEED_LEVEL] = settings.autoScrollSpeedLevel.coerceIn(1, 20)
        prefs[Keys.MUSHAF_TYPE] = settings.mushafType.code
        prefs[Keys.READER_VIEW_UNIT] = settings.readerViewUnit.name
        prefs[Keys.SHOW_ARABIC_TEXT] = settings.showArabicText
        prefs[Keys.SHOW_TRANSLATION_TEXT] = settings.showTranslationText
        prefs[Keys.SHOW_TAFSIR_TEXT] = settings.showTafsirText
        prefs[Keys.TAJWEED_ENABLED] = settings.tajweedEnabled
    }

    private fun writePlanToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        plan: ReadingPlan
    ) {
        prefs[Keys.HAS_PLAN] = true
        prefs[Keys.KHATM_COUNT] = plan.khatmCount
        prefs[Keys.TARGET_DATE_ISO] = plan.targetDateIso
        prefs[Keys.MUSHAF_PAGES] = plan.mushafPages
        prefs[Keys.SPLIT_MODE] = plan.splitMode.name
        prefs[Keys.CURRENT_PAGE] = plan.currentPage
        prefs[Keys.START_DATE_ISO] = plan.startDateIso
        prefs[Keys.ORIGINAL_DAILY_PAGES] = plan.originalDailyPages
        prefs[Keys.EXPECTED_BASELINE_PAGE] = plan.expectedBaselinePage
        prefs[Keys.DAILY_ANCHOR_DATE_ISO] = plan.dailyAnchorDateIso
        prefs[Keys.DAILY_START_PAGE] = plan.dailyStartPage
        prefs[Keys.COMPLETED_PRAYERS] = plan.completedPrayers.joinToString(",") { it.name }
        prefs[Keys.SINGLE_DAILY_COMPLETED] = plan.singleDailyCompleted
        prefs[Keys.IS_PAUSED] = plan.isPaused
        prefs[Keys.PAUSED_AT_DATE_ISO] = plan.pausedAtDateIso ?: ""
    }

    private fun encodePrayerTimes(cache: PrayerTimesCache): String {
        val timingsObj = JSONObject()
        cache.timings24h.forEach { (slot, hhmm) ->
            timingsObj.put(slot.name, hhmm)
        }
        return JSONObject().apply {
            put("locationLabel", cache.locationLabel)
            put("dateIso", cache.dateIso)
            put("isFromNetwork", cache.isFromNetwork)
            put("timings", timingsObj)
        }.toString()
    }

    private fun decodePrayerTimes(raw: String?): PrayerTimesCache? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val timingsObj = root.getJSONObject("timings")
            val map = buildMap {
                PrayerSlot.entries.forEach { slot ->
                    val time = timingsObj.optString(slot.name, "")
                    if (time.isNotBlank()) put(slot, time)
                }
            }
            if (map.size < 5) return@runCatching null
            PrayerTimesCache(
                locationLabel = root.optString("locationLabel", "Cached Location"),
                dateIso = root.optString("dateIso", DateHelper.todayIso()),
                timings24h = map,
                isFromNetwork = root.optBoolean("isFromNetwork", true)
            )
        }.getOrNull()
    }

    private fun encodeSyncedHijri(cache: HijriCalendarHelper.SyncedHijriCache): String {
        return JSONObject().apply {
            put("gregorianIso", cache.gregorianIso)
            put("year", cache.hijriDate.year)
            put("month", cache.hijriDate.month)
            put("day", cache.hijriDate.day)
            put("source", cache.source)
            put("syncedAtMillis", cache.syncedAtMillis)
        }.toString()
    }

    private fun decodeSyncedHijri(raw: String?): HijriCalendarHelper.SyncedHijriCache? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val iso = root.optString("gregorianIso", "")
            val year = root.optInt("year", 0)
            val month = root.optInt("month", 0)
            val day = root.optInt("day", 0)
            if (iso.isBlank() || year !in 1300..1600 || month !in 1..12 || day !in 1..30) {
                return@runCatching null
            }
            HijriCalendarHelper.SyncedHijriCache(
                gregorianIso = iso,
                hijriDate = HijriCalendarHelper.HijriDate(year = year, month = month, day = day),
                source = root.optString("source", "Umm al-Qura (Synced)"),
                syncedAtMillis = root.optLong("syncedAtMillis", 0L)
            )
        }.getOrNull()
    }

    private fun encodeGroupCircle(circle: GroupKhatmCircle): String {
        val root = JSONObject()
        root.put("circleName", circle.circleName)
        val arr = JSONArray()
        circle.claims.toSortedMap().forEach { (juz, claim) ->
            arr.put(
                JSONObject().apply {
                    put("juz", juz)
                    put("readerName", claim.readerName)
                    put("isCompleted", claim.isCompleted)
                }
            )
        }
        root.put("claims", arr)
        return root.toString()
    }

    private fun decodeGroupCircle(raw: String?): GroupKhatmCircle {
        if (raw.isNullOrBlank()) return BackupAndGroupHelper.defaultSampleGroupCircle()
        return runCatching {
            val root = JSONObject(raw)
            val name = root.optString("circleName", "Family Ramadan Khatm")
                .ifBlank { "Family Ramadan Khatm" }
            val claimsMap = linkedMapOf<Int, GroupJuzClaim>()
            val arr = root.optJSONArray("claims")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val juz = obj.optInt("juz", -1)
                    val reader = obj.optString("readerName", "").trim()
                    val done = obj.optBoolean("isCompleted", false)
                    if (juz in 1..30 && reader.isNotEmpty()) {
                        claimsMap[juz] = GroupJuzClaim(readerName = reader, isCompleted = done)
                    }
                }
            }
            GroupKhatmCircle(circleName = name, claims = claimsMap)
        }.getOrElse {
            BackupAndGroupHelper.defaultSampleGroupCircle()
        }
    }
}
