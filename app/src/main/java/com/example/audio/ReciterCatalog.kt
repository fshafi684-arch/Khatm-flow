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
    val isFeatured: Boolean = false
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
}

/**
 * Verified MP3Quran.net CDN reciter catalog featuring Sheikh Al-Zain Muhammad Ahmad
 * (commonly searched as Muhammad Zain) as the default reciter.
 */
object ReciterCatalog {
    const val DEFAULT_RECITER_ID = "alzain"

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
            isFeatured = true
        ),
        QuranReciter(
            id = "alafasy",
            displayName = "Mishary Rashid Alafasy",
            shortName = "Alafasy",
            arabicName = "مشاري راشد العفاسي",
            originLabel = "Kuwait",
            styleLabel = "Murattal • Hafs 'an Asim",
            baseUrl = "https://cdn.mp3quran.net/audio/mishary-alafasy/r1/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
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
}
