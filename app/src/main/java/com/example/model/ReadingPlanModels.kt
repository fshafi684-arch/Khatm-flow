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
            if (code.isNullOrBlank()) return AMHARIC
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true)
            } ?: AMHARIC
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

enum class ReaderViewUnit {
    SURAH,
    PAGE,
    JUZ,
    HIZB;

    companion object {
        fun fromName(raw: String?): ReaderViewUnit =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PAGE
    }
}

enum class MushafType(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val defaultFont: ArabicFontOption,
    val enablesTajweedByDefault: Boolean = false,
    val isScannedEdition: Boolean = false,
    val totalPages: Int = 604,
    val fileExtension: String = "png"
) {
    UNICODE_TEXT(
        code = "unicode",
        displayName = "Mushaf Unicode Text",
        subtitle = "The basic Unicode mushaf with font adjustment options",
        defaultFont = ArabicFontOption.AMIRI_QURAN,
        isScannedEdition = false,
        totalPages = 604
    ),
    CLASSIC_MADANI(
        code = "classic_madani",
        displayName = "Classic Madani Mushaf",
        subtitle = "Hijri 1405 classic Madani script from the King Fahd Quran Complex",
        defaultFont = ArabicFontOption.AMIRI_QURAN,
        isScannedEdition = true,
        totalPages = 604,
        fileExtension = "png"
    ),
    INDOPAK_NASKH(
        code = "indopak_naskh",
        displayName = "Naskh (Indopak)",
        subtitle = "Mushaf, Naskh (Indopak) script, popular in Bangladesh, India, Indonesia, Pakistan",
        defaultFont = ArabicFontOption.NOTO_NASTALIQ_URDU,
        isScannedEdition = true,
        totalPages = 548,
        fileExtension = "webp"
    ),
    MADANI_TAJWEED(
        code = "madani_tajweed",
        displayName = "Madani Mushaf with Tajweed",
        subtitle = "Mushaf, Madani script, with Tajweed colouring",
        defaultFont = ArabicFontOption.AMIRI_QURAN,
        enablesTajweedByDefault = true,
        isScannedEdition = true,
        totalPages = 604,
        fileExtension = "png"
    ),
    MADANI_1440(
        code = "madani_1440",
        displayName = "Madani Mushaf (1440)",
        subtitle = "Hijri 1440 Madani script from the King Fahd Quran Complex",
        defaultFont = ArabicFontOption.SCHEHERAZADE_NEW,
        isScannedEdition = true,
        totalPages = 604,
        fileExtension = "webp"
    ),
    WARSH(
        code = "warsh",
        displayName = "Warsh",
        subtitle = "Important Note: This version is for those who read the riwaya of Warsh. If you don't understand what it means, please download Madani/Naskh Indopak mushaf instead.",
        defaultFont = ArabicFontOption.HARMATTAN,
        isScannedEdition = true,
        totalPages = 604,
        fileExtension = "png"
    ),
    QALOON(
        code = "qaloon",
        displayName = "Qaloon",
        subtitle = "Important Note: This version is for those who read the riwaya of Qaloon. If you don't understand what it means, please download Madani/Naskh Indopak mushaf instead.",
        defaultFont = ArabicFontOption.HARMATTAN,
        isScannedEdition = true,
        totalPages = 604,
        fileExtension = "png"
    ),
    SHEMERLY(
        code = "shemerly",
        displayName = "Shemerly",
        subtitle = "Shemerly print, popular in Egypt and a few other countries.",
        defaultFont = ArabicFontOption.KATIBEH,
        isScannedEdition = true,
        totalPages = 522,
        fileExtension = "png"
    );

    fun pageUrlFor(editionPage: Int): String? {
        val p = editionPage.coerceIn(1, totalPages)
        val padded = p.toString().padStart(3, '0')
        return when (this) {
            UNICODE_TEXT -> null
            CLASSIC_MADANI -> "https://android.quran.com/data/width_1260/page$padded.png"
            INDOPAK_NASKH -> {
                // Release v2 serves 548 pages numbered 002.webp..549.webp
                val assetNum = (p + 1).toString().padStart(3, '0')
                "https://github.com/vincenzoh-gh/16-Line-Quran/releases/download/v2/$assetNum.webp"
            }
            MADANI_TAJWEED -> "https://raw.githubusercontent.com/QuranHub/quran-pages-images/main/ayat/tajweed/$p.png"
            MADANI_1440 -> "https://motakafi-mushaf.pages.dev/images/hafs/$padded.webp"
            WARSH -> "https://android.quran.com/data/warsh/width_1260/page$padded.png"
            QALOON -> "https://android.quran.com/data/qaloon/width_1260/page$padded.png"
            SHEMERLY -> "https://archive.org/download/shamerly/$padded.png"
        }
    }

    /** Maps a standard 1..604 Madani page number onto this edition's page numbering. */
    fun mapFromMadaniPage(madaniPage: Int): Int {
        val clamped = madaniPage.coerceIn(1, 604)
        if (totalPages == 604) return clamped
        return (((clamped - 1) * (totalPages - 1)) / 603 + 1).coerceIn(1, totalPages)
    }

    /** Maps this edition's page number back to the nearest 1..604 Madani page. */
    fun mapToMadaniPage(editionPage: Int): Int {
        val clamped = editionPage.coerceIn(1, totalPages)
        if (totalPages == 604) return clamped
        return (((clamped - 1) * 603) / (totalPages - 1).coerceAtLeast(1) + 1).coerceIn(1, 604)
    }

    companion object {
        fun fromCode(code: String?): MushafType {
            return entries.firstOrNull { it.code == code || it.name == code } ?: UNICODE_TEXT
        }
    }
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
            return entries.firstOrNull { it.code == code || it.name == code } ?: AMHARIC
        }
    }
}

enum class ArabicFontOption(
    val displayName: String,
    val styleTag: String,
    val sampleText: String,
    val lineHeightMultiplier: Float = 2.25f
) {
    AMIRI_QURAN("Amiri Quran", "Uthmani Mushaf", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.35f),
    AMIRI("Amiri", "Classic Naskh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.25f),
    SCHEHERAZADE_NEW("Scheherazade New", "Clear Madani Naskh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.3f),
    NOTO_NASTALIQ_URDU("Noto Nastaliq", "Indo-Pak Flowing", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.85f),
    ALKALAMI("Alkalami", "African Manuscript", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.4f),
    HARMATTAN("Harmattan", "Maghribi / Warsh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.25f),
    REEM_KUFI("Reem Kufi", "Geometric Kufi", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.25f),
    AREF_RUQAA("Aref Ruqaa", "Ruq'ah Calligraphy", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.45f),
    KATIBEH("Katibeh", "Bold Display Naskh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.3f),
    NOTO_NASKH_ARABIC("Noto Naskh Arabic", "Modern Clean Naskh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.2f),
    LATEEF("Lateef", "Soft Extended Naskh", "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 2.25f)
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
    val appLanguage: AppLanguage = AppLanguage.AMHARIC,
    val userFirstName: String = "",
    val notificationsEnabled: Boolean = true,
    val fiveDailyRemindersEnabled: Boolean = true,
    val jumuahKahfReminderEnabled: Boolean = true,
    val missedPrayerReminderEnabled: Boolean = true,
    val readerDisplayMode: ReaderDisplayMode = ReaderDisplayMode.MUSHAF,
    val mushafZoomScale: Float = 1.0f,
    val mushafPageTint: MushafPageTint = MushafPageTint.PARCHMENT,
    val selectedReciterId: String = "alzain",
    val tefsirLanguage: TefsirLanguage = TefsirLanguage.AMHARIC,
    val arabicFont: ArabicFontOption = ArabicFontOption.AMIRI,
    val arabicFontSizeSp: Float = 24f,
    val tefsirFontSizeSp: Float = 15f,
    val autoScrollSpeedLevel: Int = 6,
    val mushafType: MushafType = MushafType.UNICODE_TEXT,
    val readerViewUnit: ReaderViewUnit = ReaderViewUnit.PAGE,
    val showArabicText: Boolean = true,
    val showTranslationText: Boolean = false,
    val showTafsirText: Boolean = false,
    val tajweedEnabled: Boolean = false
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
