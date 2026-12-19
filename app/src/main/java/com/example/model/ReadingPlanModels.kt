package com.example.model

enum class DailySplitMode(val label: String, val subtitle: String) {
    FIVE_PRAYERS(
        label = "Split across 5 Prayers",
        subtitle = "Divide daily reading into Fajr, Dhuhr, Asr, Maghrib & Isha"
    ),
    SINGLE_DAILY(
        label = "Single Daily Goal",
        subtitle = "One daily page target you can mark complete anytime"
    )
}

enum class PrayerSlot(val displayName: String) {
    FAJR("Fajr"),
    DHUHR("Dhuhr"),
    ASR("Asr"),
    MAGHRIB("Maghrib"),
    ISHA("Isha")
}

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    ENGLISH(code = "en", nativeLabel = "English", englishName = "English", isRtl = false),
    AMHARIC(code = "am", nativeLabel = "አማርኛ", englishName = "Amharic", isRtl = false),
    OROMIC(code = "om", nativeLabel = "Afaan Oromoo", englishName = "Oromic", isRtl = false),
    ARABIC(code = "ar", nativeLabel = "العربية", englishName = "Arabic", isRtl = true);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            if (code.isNullOrBlank()) return ENGLISH
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true)
            } ?: ENGLISH
        }
    }
}

enum class CityPreset(
    val label: String,
    val apiCity: String,
    val apiCountry: String
) {
    ADDIS_ABABA("Addis Ababa, Ethiopia", "Addis Ababa", "Ethiopia"),
    MAKKAH("Makkah, Saudi Arabia", "Makkah", "Saudi Arabia"),
    MADINAH("Madinah, Saudi Arabia", "Madinah", "Saudi Arabia"),
    LONDON("London, UK", "London", "United Kingdom"),
    NEW_YORK("New York, USA", "New York", "United States"),
    MANUAL("Manual Entry", "", ""),
    GPS("Detected Location", "", "")
}

data class PrayerTimesCache(
    val locationLabel: String,
    val dateIso: String,
    val timings24h: Map<PrayerSlot, String>,
    val isFromNetwork: Boolean = true
)

data class QuranAyahItem(
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val numberInSurah: Int,
    val arabicText: String,
    val englishText: String? = null,
    val juzNumber: Int = 1
)

data class QuranPageContent(
    val pageNumber: Int,
    val ayahs: List<QuranAyahItem>
)

sealed interface PaceStatus {
    data object Paused : PaceStatus
    data object OnTrack : PaceStatus
    data class Ahead(val pagesAhead: Int) : PaceStatus
    data class Behind(val pagesBehind: Int) : PaceStatus
}

data class RecalibrationPreview(
    val redistributedPagesPerDay: Double,
    val extendedTargetDateIso: String,
    val currentPacePagesPerDay: Double
)

data class ResumePausePreview(
    val pausedDays: Int,
    val recalculatedDailyPages: Double,
    val originalTargetDateIso: String,
    val extendedTargetDateIso: String,
    val comfortableDailyPages: Double
)

enum class JuzCardStatus {
    COMPLETED,
    IN_PROGRESS,
    UPCOMING
}

data class JuzRoadmapItem(
    val juzNumber: Int,
    val khatmNumber: Int,
    val mushafStartPage: Int,
    val mushafEndPage: Int,
    val absoluteStartPage: Int,
    val absoluteEndPage: Int,
    val totalPagesInJuz: Int,
    val pagesReadInJuz: Int,
    val progressFraction: Float,
    val status: JuzCardStatus,
    val estimatedCompletionDateIso: String?
)

enum class GroupCircleType {
    SHARED_JUZ,
    CHALLENGE_30_JUZ
}

enum class ChallengeStatus {
    LOBBY,
    ACTIVE,
    ENDED
}

enum class ChallengeGenderRole {
    BROTHER,
    SISTER
}

enum class ChallengeAntiCheatMode {
    MUSHAF_SPOT_CHECK,
    IN_APP_VERIFIED
}

enum class ChallengeFairPaceMode {
    COMPETE_ON_RANK,
    HONOR_BADGE
}

data class GroupJuzClaim(
    val readerName: String,
    val isCompleted: Boolean = false
)

data class GroupKhatmCircle(
    val circleName: String,
    val claims: Map<Int, GroupJuzClaim>
)

enum class ReaderDisplayMode {
    MUSHAF,
    AYAH_CARDS
}

enum class MushafPageTint {
    PARCHMENT,
    SEPIA,
    NIGHT
}

enum class TefsirLanguage(
    val code: String,
    val displayName: String,
    val attribution: String,
    val isBundledOffline: Boolean
) {
    ENGLISH("en", "English", "Saheeh International", isBundledOffline = true),
    AMHARIC("am", "አማርኛ (Amharic)", "Sadiq & Sani Habib", isBundledOffline = true),
    OROMIC("om", "Afaan Oromoo", "Ghali Apapur", isBundledOffline = false),
    ARABIC_MUYASSAR("ar_muyassar", "تفسير الميسر (Arabic)", "King Fahad Complex", isBundledOffline = false);

    companion object {
        fun fromCode(code: String?): TefsirLanguage {
            return entries.firstOrNull { it.code == code || it.name == code } ?: ENGLISH
        }
    }
}

enum class ArabicFontOption(
    val displayName: String,
    val sampleText: String
) {
    AMIRI("Amiri", "بِسْمِ ٱللَّهِ"),
    SCHEHERAZADE_NEW("Scheherazade New", "بِسْمِ ٱللَّهِ"),
    NOTO_NASKH_ARABIC("Noto Naskh Arabic", "بِسْمِ ٱللَّهِ"),
    LATEEF("Lateef", "بِسْمِ ٱللَّهِ")
}

data class AppSettings(
    val darkModeEnabled: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val cityPreset: CityPreset = CityPreset.ADDIS_ABABA,
    val manualCity: String = "Addis Ababa",
    val manualCountry: String = "Ethiopia",
    val detectedLat: Double? = null,
    val detectedLon: Double? = null,
    val showQuranTranslation: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val userFirstName: String = "",
    val notificationsEnabled: Boolean = true,
    val jumuahKahfReminderEnabled: Boolean = true,
    val missedPrayerReminderEnabled: Boolean = true,
    val readerDisplayMode: ReaderDisplayMode = ReaderDisplayMode.MUSHAF,
    val mushafZoomScale: Float = 1.0f,
    val mushafPageTint: MushafPageTint = MushafPageTint.PARCHMENT,
    val selectedReciterId: String = "alzain",
    val tefsirLanguage: TefsirLanguage = TefsirLanguage.ENGLISH,
    val arabicFont: ArabicFontOption = ArabicFontOption.AMIRI,
    val arabicFontSizeSp: Float = 24f,
    val tefsirFontSizeSp: Float = 15f,
    val autoScrollSpeedLevel: Int = 6
)

data class ReadingPlan(
    val khatmCount: Int,
    val targetDateIso: String,
    val mushafPages: Int,
    val splitMode: DailySplitMode,
    val currentPage: Int = 0,
    val startDateIso: String,
    val originalDailyPages: Double,
    val expectedBaselinePage: Int = 0,
    val dailyAnchorDateIso: String,
    val dailyStartPage: Int = 0,
    val completedPrayers: Set<PrayerSlot> = emptySet(),
    val singleDailyCompleted: Boolean = false,
    val isPaused: Boolean = false,
    val pausedAtDateIso: String? = null
)

data class PrayerReadingAssignment(
    val slot: PrayerSlot,
    val startPage: Int,
    val endPage: Int,
    val pageCount: Int,
    val isCompleted: Boolean
)

data class DashboardSummary(
    val totalPages: Int,
    val currentPage: Int,
    val remainingPages: Int,
    val progressFraction: Float,
    val progressFormatted: String,
    val currentJuz: Int,
    val currentKhatmNumber: Int,
    val pageInCurrentMushaf: Int,
    val daysLeft: Int,
    val daysElapsed: Int,
    val pausedDays: Int,
    val isPaused: Boolean,
    val expectedPageToday: Int,
    val paceStatus: PaceStatus,
    val showRecalibrationBanner: Boolean,
    val recalibrationPreview: RecalibrationPreview?,
    val exactPagesPerDay: Double,
    val todayTargetPages: Int,
    val todayStartPage: Int,
    val todayEndPage: Int,
    val prayerAssignments: List<PrayerReadingAssignment>,
    val isKhatmComplete: Boolean
)
