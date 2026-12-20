package com.example.audio

import java.util.Locale

data class QuranReciter(
    val id: String,
    val displayName: String,
    val shortName: String,
    val arabicName: String,
    val originLabel: String,
    val styleLabel: String,
    val baseUrl: String,
    val fallbackBaseUrl: String? = null,
    val isFeatured: Boolean = false,
    val bundledOfflineSurahs: Set<Int> = emptySet()
) {
    fun buildSurahUrl(surahNumber: Int): String {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val fileName = String.format(Locale.US, "%03d.mp3", safeSurah)
        return "$baseUrl$fileName"
    }

    fun buildFallbackSurahUrl(surahNumber: Int): String? {
        val fallback = fallbackBaseUrl ?: return null
        val safeSurah = surahNumber.coerceIn(1, 114)
        val fileName = String.format(Locale.US, "%03d.mp3", safeSurah)
        return "$fallback$fileName"
    }

    fun fileNameForSurah(surahNumber: Int): String {
        val safeSurah = surahNumber.coerceIn(1, 114)
        return String.format(Locale.US, "%03d.mp3", safeSurah)
    }

    fun isBundledOffline(surahNumber: Int): Boolean {
        return surahNumber in bundledOfflineSurahs
    }

    fun bundledAssetPath(surahNumber: Int): String? {
        val safeSurah = surahNumber.coerceIn(1, 114)
        if (safeSurah !in bundledOfflineSurahs) return null
        val fileName = String.format(Locale.US, "%03d.ogg", safeSurah)
        return "quran_audio/$id/$fileName"
    }

    fun bundledAssetUri(surahNumber: Int): String? {
        return bundledAssetPath(surahNumber)?.let { "asset:///$it" }
    }
}

sealed class ResolvedAudioSource {
    data class LocalDownload(val absolutePath: String) : ResolvedAudioSource()
    data class BundledAsset(val assetUri: String) : ResolvedAudioSource()
    data class OnlineStream(val url: String) : ResolvedAudioSource()
}

/**
 * Verified MP3Quran.net CDN reciter catalog featuring Sheikh Al-Zain Muhammad Ahmad
 * (commonly searched as Muhammad Zain) as the default reciter, plus built-in voice-compressed
 * offline recitations (Al-Fatihah and Juz 29–30) for Noreen Mohammad Siddiq and Mishary Alafasy.
 */
object ReciterCatalog {
    const val DEFAULT_RECITER_ID = "alzain"

    /** Surahs bundled directly inside the APK for zero-download offline playback (Al-Fatihah + Juz 29 & 30). */
    val BUNDLED_SURAH_NUMBERS: Set<Int> = setOf(1) + (67..114).toSet()

    val reciters: List<QuranReciter> = listOf(
        QuranReciter(
            id = "alzain",
            displayName = "Al-Zain Muhammad Ahmad",
            shortName = "Al-Zain (Muhammad Zain)",
            arabicName = "الزين محمد أحمد",
            originLabel = "Sudan",
            styleLabel = "Murattal • Hafs 'an Asim",
            baseUrl = "https://cdn.mp3quran.net/audio/zain-ahmad/r1/",
            fallbackBaseUrl = "https://server9.mp3quran.net/alzain/",
            isFeatured = true
        ),
        QuranReciter(
            id = "noreen",
            displayName = "Noreen Mohammad Siddiq",
            shortName = "Noreen Siddiq",
            arabicName = "نورين محمد صديق",
            originLabel = "Sudan",
            styleLabel = "Murattal • Aldori 'an Abi Amr",
            baseUrl = "https://cdn.mp3quran.net/audio/noreen-siddiq/r1/",
            isFeatured = true,
            bundledOfflineSurahs = BUNDLED_SURAH_NUMBERS
        ),
        QuranReciter(
            id = "alafasy",
            displayName = "Mishary Rashid Alafasy",
            shortName = "Alafasy",
            arabicName = "مشاري راشد العفاسي",
            originLabel = "Kuwait",
            styleLabel = "Murattal • Hafs 'an Asim",
            baseUrl = "https://cdn.mp3quran.net/audio/mishary-alafasy/r1/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/",
            bundledOfflineSurahs = BUNDLED_SURAH_NUMBERS
        ),
        QuranReciter(
            id = "basit",
            displayName = "Abdul Basit Abdul Samad",
            shortName = "Abdul Basit",
            arabicName = "عبدالباسط عبدالصمد",
            originLabel = "Egypt",
            styleLabel = "Murattal • Hafs 'an Asim",
            baseUrl = "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r3/",
            fallbackBaseUrl = "https://server7.mp3quran.net/basit/"
        ),
        QuranReciter(
            id = "maher",
            displayName = "Maher Al-Muaiqly",
            shortName = "Al-Muaiqly",
            arabicName = "ماهر المعيقلي",
            originLabel = "Saudi Arabia",
            styleLabel = "Murattal • Hafs 'an Asim",
            baseUrl = "https://cdn.mp3quran.net/audio/maher-muaiqly/r1/",
            fallbackBaseUrl = "https://server12.mp3quran.net/maher/"
        )
    )

    fun findById(id: String?): QuranReciter {
        if (id.isNullOrBlank()) return reciters.first()
        return reciters.firstOrNull { it.id == id } ?: reciters.first()
    }

    /**
     * Resolves playback source with strict priority:
     * 1. User-downloaded local MP3 file
     * 2. Pre-bundled compressed APK audio asset (`.ogg` Opus)
     * 3. Online CDN MP3 stream
     */
    fun resolveAudioSource(
        reciter: QuranReciter,
        surahNumber: Int,
        downloadedFilePath: String?
    ): ResolvedAudioSource {
        if (!downloadedFilePath.isNullOrBlank()) {
            return ResolvedAudioSource.LocalDownload(downloadedFilePath)
        }
        val bundledUri = reciter.bundledAssetUri(surahNumber)
        if (bundledUri != null) {
            return ResolvedAudioSource.BundledAsset(bundledUri)
        }
        return ResolvedAudioSource.OnlineStream(reciter.buildSurahUrl(surahNumber))
    }
}
