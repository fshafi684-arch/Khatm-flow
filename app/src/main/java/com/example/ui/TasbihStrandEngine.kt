package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.model.AppLanguage
import kotlin.math.floor

/**
 * Photorealistic bead materials extracted directly from the reference Tasbih Beads app:
 * - Kuka Wood (walnut wood grain spheres, brushed gold collar & finial, twisted gold cord)
 * - Amber (elongated translucent honey ovals with visible internal cord, gold collar & finial)
 * - Oltu Stone (glossy obsidian-black spheres, brushed silver collar & finial, silver-grey cord)
 */
enum class TasbihMaterial(
    val code: String,
    val beadDrawableRes: Int,
    val dividerDrawableRes: Int,
    val imameDrawableRes: Int,
    val cordDrawableRes: Int,
    val clickSoundRes: Int,
    val clickSoundVariations: List<Int>,
    val dividerSoundRes: Int,
    val reverseSoundRes: Int,
    val accentColor: Color,
    val glowColor: Color,
    val beadHeightToWidth: Float,
    val dividerHeightToWidth: Float,
    val imameHeightToWidth: Float,
    val beadVariantDrawables: List<Int> = listOf(beadDrawableRes)
) {
    KUKA_WOOD(
        code = "kuka_wood",
        beadDrawableRes = R.drawable.tasbih_kuka_bead,
        dividerDrawableRes = R.drawable.tasbih_kuka_divider,
        imameDrawableRes = R.drawable.tasbih_kuka_imame,
        cordDrawableRes = R.drawable.tasbih_kuka_cord,
        clickSoundRes = R.raw.tasbih_kuka_click,
        clickSoundVariations = listOf(
            R.raw.tasbih_kuka_click,
            R.raw.tasbih_kuka_c2,
            R.raw.tasbih_kuka_c3,
            R.raw.tasbih_kuka_c4,
            R.raw.tasbih_kuka_c5,
            R.raw.tasbih_kuka_c6
        ),
        dividerSoundRes = R.raw.tasbih_kuka_divider,
        reverseSoundRes = R.raw.tasbih_kuka_reverse,
        accentColor = Color(0xFFDEA36C),
        glowColor = Color(0xFF140D07),
        beadHeightToWidth = 162f / 175f,
        dividerHeightToWidth = 72f / 230f,
        imameHeightToWidth = 418f / 179f
    ),
    AMBER(
        code = "amber",
        beadDrawableRes = R.drawable.tasbih_amber_bead,
        dividerDrawableRes = R.drawable.tasbih_amber_divider,
        imameDrawableRes = R.drawable.tasbih_amber_imame,
        cordDrawableRes = R.drawable.tasbih_amber_cord,
        clickSoundRes = R.raw.tasbih_amber_click,
        clickSoundVariations = listOf(
            R.raw.tasbih_amber_click,
            R.raw.tasbih_amber_c2,
            R.raw.tasbih_amber_c3,
            R.raw.tasbih_amber_c4,
            R.raw.tasbih_amber_c5
        ),
        dividerSoundRes = R.raw.tasbih_amber_divider,
        reverseSoundRes = R.raw.tasbih_amber_reverse,
        accentColor = Color(0xFFF5AC3E),
        glowColor = Color(0xFF160E05),
        beadHeightToWidth = 217f / 161f,
        dividerHeightToWidth = 90f / 234f,
        imameHeightToWidth = 418f / 179f
    ),
    OLTU_STONE(
        code = "oltu_stone",
        beadDrawableRes = R.drawable.tasbih_oltu_bead,
        dividerDrawableRes = R.drawable.tasbih_oltu_divider,
        imameDrawableRes = R.drawable.tasbih_oltu_imame,
        cordDrawableRes = R.drawable.tasbih_oltu_cord,
        clickSoundRes = R.raw.tasbih_oltu_click,
        clickSoundVariations = listOf(
            R.raw.tasbih_oltu_click,
            R.raw.tasbih_oltu_c2,
            R.raw.tasbih_oltu_c3,
            R.raw.tasbih_oltu_c4,
            R.raw.tasbih_oltu_c5,
            R.raw.tasbih_oltu_c6
        ),
        dividerSoundRes = R.raw.tasbih_oltu_divider,
        reverseSoundRes = R.raw.tasbih_oltu_click,
        accentColor = Color(0xFFE6E5E2),
        glowColor = Color(0xFF111214),
        beadHeightToWidth = 162f / 175f,
        dividerHeightToWidth = 90f / 232f,
        imameHeightToWidth = 418f / 179f
    ),
    TURQUOISE(
        code = "turquoise",
        beadDrawableRes = R.drawable.tasbih_turquoise_bead,
        dividerDrawableRes = R.drawable.tasbih_turquoise_divider,
        imameDrawableRes = R.drawable.tasbih_turquoise_imame,
        cordDrawableRes = R.drawable.tasbih_turquoise_cord,
        clickSoundRes = R.raw.tasbih_turquoise_click,
        clickSoundVariations = listOf(
            R.raw.tasbih_turquoise_click,
            R.raw.tasbih_turquoise_c2,
            R.raw.tasbih_turquoise_c3,
            R.raw.tasbih_turquoise_c4,
            R.raw.tasbih_turquoise_c5,
            R.raw.tasbih_turquoise_c6
        ),
        dividerSoundRes = R.raw.tasbih_turquoise_divider,
        reverseSoundRes = R.raw.tasbih_turquoise_c3,
        accentColor = Color(0xFF34C7F4),
        glowColor = Color(0xFF0A2A3B),
        beadHeightToWidth = 1.0f,
        dividerHeightToWidth = 84f / 240f,
        imameHeightToWidth = 420f / 180f,
        beadVariantDrawables = listOf(
            R.drawable.tasbih_turquoise_bead_0,
            R.drawable.tasbih_turquoise_bead_1,
            R.drawable.tasbih_turquoise_bead_2,
            R.drawable.tasbih_turquoise_bead_3,
            R.drawable.tasbih_turquoise_bead_4,
            R.drawable.tasbih_turquoise_bead_5,
            R.drawable.tasbih_turquoise_bead_6
        )
    );

    fun label(language: AppLanguage): String = when (this) {
        KUKA_WOOD -> when (language) {
            AppLanguage.AMHARIC -> "ኩካ እንጨት"
            AppLanguage.OROMIC -> "Muka Kukaa"
            AppLanguage.ARABIC -> "خشب الكوك"
            AppLanguage.ENGLISH -> "Kuka wood"
        }
        AMBER -> when (language) {
            AppLanguage.AMHARIC -> "አምበር"
            AppLanguage.OROMIC -> "Anbar"
            AppLanguage.ARABIC -> "كهرمان"
            AppLanguage.ENGLISH -> "Amber"
        }
        OLTU_STONE -> when (language) {
            AppLanguage.AMHARIC -> "ኦልቱ ድንጋይ"
            AppLanguage.OROMIC -> "Dhagaa Oltuu"
            AppLanguage.ARABIC -> "حجر أولتو"
            AppLanguage.ENGLISH -> "Oltu stone"
        }
        TURQUOISE -> when (language) {
            AppLanguage.AMHARIC -> "ፌሩዝ ድንጋይ"
            AppLanguage.OROMIC -> "Dhagaa Feeruz"
            AppLanguage.ARABIC -> "فيروز"
            AppLanguage.ENGLISH -> "Turquoise"
        }
    }

    companion object {
        fun fromCode(code: String?): TasbihMaterial =
            entries.firstOrNull { it.code == code } ?: KUKA_WOOD
    }
}

enum class StrandPiece {
    BEAD,
    DISK_DIVIDER,
    IMAME
}

internal data class TasbihPhaseText(
    val arabic: String,
    val transliteration: String,
    val meaningEn: String,
    val meaningAm: String,
    val meaningOm: String,
    val meaningAr: String
) {
    fun localizedMeaning(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> meaningAm
        AppLanguage.OROMIC -> meaningOm
        AppLanguage.ARABIC -> meaningAr
        AppLanguage.ENGLISH -> meaningEn
    }
}

internal data class TasbihDhikrItem(
    val id: String,
    val titleEn: String,
    val titleAm: String,
    val titleOm: String,
    val titleAr: String,
    val listSubtitleEn: String,
    val listSubtitleAm: String,
    val listSubtitleOm: String,
    val listSubtitleAr: String,
    val arabicHeader: String,
    val totalTarget: Int, // 0 = Free count (infinite)
    val phases: List<TasbihPhaseText>,
    val isAfterPrayerRitual: Boolean = false
) {
    fun localizedTitle(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> titleAm
        AppLanguage.OROMIC -> titleOm
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
    }

    fun localizedSubtitle(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> listSubtitleAm
        AppLanguage.OROMIC -> listSubtitleOm
        AppLanguage.ARABIC -> listSubtitleAr
        AppLanguage.ENGLISH -> listSubtitleEn
    }
}

internal data class TasbihDisplayState(
    val activeArabic: String,
    val activeTransliteration: String,
    val activeMeaning: String,
    val displayCount: Int,
    val displayTarget: Int, // 0 = free count
    val phaseIndex: Int, // 0..2
    val segmentFractions: List<Float>, // 3 slim bars for After prayer / 100 / 33, 1 for Free count cycle
    val isComplete: Boolean,
    val showClosingDua: Boolean
)

internal object TasbihDhikrCatalog {
    const val CLOSING_DUA_ARABIC =
        "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"

    val items: List<TasbihDhikrItem> = listOf(
        TasbihDhikrItem(
            id = "after_prayer",
            titleEn = "After prayer",
            titleAm = "ከሰላት በኋላ",
            titleOm = "Salaata booda",
            titleAr = "أذكار بعد الصلاة",
            listSubtitleEn = "33 Subhanallah, 33 Alhamdulillah, 33 Allahu Akbar",
            listSubtitleAm = "33 ሱብሓነላህ፣ 33 አልሐምዱሊላህ፣ 33 አላሁ አክበር",
            listSubtitleOm = "33 Subhaanallaah, 33 Alhamdulillah, 33 Allaahu Akbar",
            listSubtitleAr = "33 سبحان الله، 33 الحمد لله، 33 الله أكبر",
            arabicHeader = "",
            totalTarget = 99,
            isAfterPrayerRitual = true,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "سُبْحَانَ اللَّهِ",
                    transliteration = "Subhanallah",
                    meaningEn = "Glory be to Allah",
                    meaningAm = "አላህ ጥራት ይገባው",
                    meaningOm = "Allaahn qulqullaa'aadha",
                    meaningAr = "تنزيه الله عن كل نقص"
                ),
                TasbihPhaseText(
                    arabic = "الْحَمْدُ لِلَّهِ",
                    transliteration = "Alhamdulillah",
                    meaningEn = "All praise is for Allah",
                    meaningAm = "ምስጋና ሁሉ ለአላህ ይገባው",
                    meaningOm = "Faaruun hundi kan Allaahi",
                    meaningAr = "الثناء والشكر لله وحده"
                ),
                TasbihPhaseText(
                    arabic = "اللَّهُ أَكْبَرُ",
                    transliteration = "Allahu Akbar",
                    meaningEn = "Allah is the Greatest",
                    meaningAm = "አላህ ከሁሉም ታላቅ ነው",
                    meaningOm = "Allaahn hundarra guddaadha",
                    meaningAr = "الله أكبر من كل شيء"
                )
            )
        ),
        TasbihDhikrItem(
            id = "subhanallah",
            titleEn = "Subhanallah",
            titleAm = "ሱብሓነላህ",
            titleOm = "Subhaanallaah",
            titleAr = "سبحان الله",
            listSubtitleEn = "Glory be to Allah",
            listSubtitleAm = "አላህ ጥራት ይገባው",
            listSubtitleOm = "Allaahn qulqullaa'aadha",
            listSubtitleAr = "تنزيه الله عن كل نقص",
            arabicHeader = "سُبْحَانَ اللَّهِ",
            totalTarget = 33,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "سُبْحَانَ اللَّهِ",
                    transliteration = "Subhanallah",
                    meaningEn = "Glory be to Allah",
                    meaningAm = "አላህ ጥራት ይገባው",
                    meaningOm = "Allaahn qulqullaa'aadha",
                    meaningAr = "تنزيه الله عن كل نقص"
                )
            )
        ),
        TasbihDhikrItem(
            id = "alhamdulillah",
            titleEn = "Alhamdulillah",
            titleAm = "አልሐምዱሊላህ",
            titleOm = "Alhamdulillah",
            titleAr = "الحمد لله",
            listSubtitleEn = "All praise is for Allah",
            listSubtitleAm = "ምስጋና ሁሉ ለአላህ ይገባው",
            listSubtitleOm = "Faaruun hundi kan Allaahi",
            listSubtitleAr = "الثناء والشكر لله وحده",
            arabicHeader = "الْحَمْدُ لِلَّهِ",
            totalTarget = 33,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "الْحَمْدُ لِلَّهِ",
                    transliteration = "Alhamdulillah",
                    meaningEn = "All praise is for Allah",
                    meaningAm = "ምስጋና ሁሉ ለአላህ ይገባው",
                    meaningOm = "Faaruun hundi kan Allaahi",
                    meaningAr = "الثناء والشكر لله وحده"
                )
            )
        ),
        TasbihDhikrItem(
            id = "allahu_akbar",
            titleEn = "Allahu Akbar",
            titleAm = "አላሁ አክበር",
            titleOm = "Allaahu Akbar",
            titleAr = "الله أكبر",
            listSubtitleEn = "Allah is the Greatest",
            listSubtitleAm = "አላህ ከሁሉም ታላቅ ነው",
            listSubtitleOm = "Allaahn hundarra guddaadha",
            listSubtitleAr = "الله أكبر من كل شيء",
            arabicHeader = "اللَّهُ أَكْبَرُ",
            totalTarget = 33,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "اللَّهُ أَكْبَرُ",
                    transliteration = "Allahu Akbar",
                    meaningEn = "Allah is the Greatest",
                    meaningAm = "አላህ ከሁሉም ታላቅ ነው",
                    meaningOm = "Allaahn hundarra guddaadha",
                    meaningAr = "الله أكبر من كل شيء"
                )
            )
        ),
        TasbihDhikrItem(
            id = "la_ilaha_illallah",
            titleEn = "La ilaha illallah",
            titleAm = "ላ ኢላሀ ኢለላህ",
            titleOm = "Laa ilaaha illallaah",
            titleAr = "لا إله إلا الله",
            listSubtitleEn = "There is no god but Allah",
            listSubtitleAm = "ከአላህ በስተቀር የሚመለክ የለም",
            listSubtitleOm = "Allaah malee kan gabbaramu hin jiru",
            listSubtitleAr = "لا معبود بحق إلا الله",
            arabicHeader = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ",
                    transliteration = "La ilaha illallah",
                    meaningEn = "There is no god but Allah",
                    meaningAm = "ከአላህ በስተቀር የሚመለክ የለም",
                    meaningOm = "Allaah malee kan gabbaramu hin jiru",
                    meaningAr = "لا معبود بحق إلا الله"
                )
            )
        ),
        TasbihDhikrItem(
            id = "astaghfirullah",
            titleEn = "Astaghfirullah",
            titleAm = "አስተግፊሩላህ",
            titleOm = "Astaghfirullaah",
            titleAr = "أستغفر الله",
            listSubtitleEn = "I ask Allah for forgiveness",
            listSubtitleAm = "ከአላህ ምሕረትን እጠይቃለሁ",
            listSubtitleOm = "Allaah irraa araarama nan gaafadha",
            listSubtitleAr = "أطلب المغفرة من الله",
            arabicHeader = "أَسْتَغْفِرُ اللَّهَ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "أَسْتَغْفِرُ اللَّهَ",
                    transliteration = "Astaghfirullah",
                    meaningEn = "I ask Allah for forgiveness",
                    meaningAm = "ከአላህ ምሕረትን እጠይቃለሁ",
                    meaningOm = "Allaah irraa araarama nan gaafadha",
                    meaningAr = "أطلب المغفرة من الله"
                )
            )
        ),
        TasbihDhikrItem(
            id = "salawat",
            titleEn = "Allahumma salli ala Muhammad",
            titleAm = "አላሁመ ሰሊ ዓላ ሙሐመድ",
            titleOm = "Allaahumma salli alaa Muhammad",
            titleAr = "اللهم صل على محمد",
            listSubtitleEn = "O Allah, send blessings upon Muhammad",
            listSubtitleAm = "አላህ ሆይ በሙሐመድ ላይ ሰላትን አውርድ",
            listSubtitleOm = "Yaa Allaah Muhammad irratti rahmata buusi",
            listSubtitleAr = "صلاة وسلام على النبي محمد",
            arabicHeader = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
                    transliteration = "Allahumma salli ala Muhammad",
                    meaningEn = "O Allah, send blessings upon Muhammad",
                    meaningAm = "አላህ ሆይ በሙሐመድ ላይ ሰላትን አውርድ",
                    meaningOm = "Yaa Allaah Muhammad irratti rahmata buusi",
                    meaningAr = "صلاة وسلام على النبي محمد"
                )
            )
        ),
        TasbihDhikrItem(
            id = "subhanallahi_wa_bihamdihi",
            titleEn = "Subhanallahi wa bihamdihi",
            titleAm = "ሱብሓነላሂ ወቢሐምዲሂ",
            titleOm = "Subhaanallaahi wa bihamdihii",
            titleAr = "سبحان الله وبحمده",
            listSubtitleEn = "Glory be to Allah, and praise be to Him",
            listSubtitleAm = "አላህ ጥራትና ምስጋና ይገባው",
            listSubtitleOm = "Allaahn qulqulluu fi faarfamaadha",
            listSubtitleAr = "تنزيه الله وحمده",
            arabicHeader = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                    transliteration = "Subhanallahi wa bihamdihi",
                    meaningEn = "Glory be to Allah, and praise be to Him",
                    meaningAm = "አላህ ጥራትና ምስጋና ይገባው",
                    meaningOm = "Allaahn qulqulluu fi faarfamaadha",
                    meaningAr = "تنزيه الله وحمده"
                )
            )
        ),
        TasbihDhikrItem(
            id = "la_hawla",
            titleEn = "La hawla wa la quwwata illa billah",
            titleAm = "ላ ሐውለ ወላ ቁወተ ኢላ ቢላህ",
            titleOm = "Laa hawla walaa quwwata illaa billaah",
            titleAr = "لا حول ولا قوة إلا بالله",
            listSubtitleEn = "There is no power and no strength except with Allah",
            listSubtitleAm = "ብልሃትም ኃይልም በአላህ እንጂ የለም",
            listSubtitleOm = "Humniifi dandeettiin Allaah malee hin jiru",
            listSubtitleAr = "الاستعانة التامة بالله",
            arabicHeader = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                    transliteration = "La hawla wa la quwwata illa billah",
                    meaningEn = "There is no power and no strength except with Allah",
                    meaningAm = "ብልሃትም ኃይልም በአላህ እንጂ የለም",
                    meaningOm = "Humniifi dandeettiin Allaah malee hin jiru",
                    meaningAr = "الاستعانة التامة بالله"
                )
            )
        ),
        TasbihDhikrItem(
            id = "hasbunallah",
            titleEn = "Hasbunallahu wa ni'mal wakil",
            titleAm = "ሐስቡነላሁ ወኒዕመል ወኪል",
            titleOm = "Hasbunallaahu wa ni'mal wakiil",
            titleAr = "حسبنا الله ونعم الوكيل",
            listSubtitleEn = "Allah is enough for us, and He is the best guardian",
            listSubtitleAm = "አላህ በቂያችን ነው እርሱም ምርጥ መጠጊያ ነው",
            listSubtitleOm = "Allaahn nuuf gahaadha; eegaa gaariidhas",
            listSubtitleAr = "الله كافينا وهو خير وكيل",
            arabicHeader = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
            totalTarget = 100,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
                    transliteration = "Hasbunallahu wa ni'mal wakil",
                    meaningEn = "Allah is enough for us, and He is the best guardian",
                    meaningAm = "አላህ በቂያችን ነው እርሱም ምርጥ መጠጊያ ነው",
                    meaningOm = "Allaahn nuuf gahaadha; eegaa gaariidhas",
                    meaningAr = "الله كافينا وهو خير وكيل"
                )
            )
        ),
        TasbihDhikrItem(
            id = "free_count",
            titleEn = "Free count",
            titleAm = "ነፃ ቆጠራ",
            titleOm = "Lakkaa'a bilisaa",
            titleAr = "عداد حر",
            listSubtitleEn = "Count anything, with a marker every 33",
            listSubtitleAm = "በየ 33 ዶቃው ምልክት ያለው ነፃ ቆጠራ",
            listSubtitleOm = "Waan barbaaddan lakkaa'aa; mallattoo 33 irratti",
            listSubtitleAr = "اذكر بحرية مع فاصل كل 33",
            arabicHeader = "",
            totalTarget = 0,
            phases = listOf(
                TasbihPhaseText(
                    arabic = "",
                    transliteration = "Free count",
                    meaningEn = "Marker every 33 beads",
                    meaningAm = "በየ 33 ዶቃው ምልክት",
                    meaningOm = "Mallattoo kollaa 33 irratti",
                    meaningAr = "فاصل كل 33 خرزة"
                )
            )
        )
    )

    fun byIndex(index: Int): TasbihDhikrItem =
        items.getOrElse(index.coerceIn(0, items.lastIndex)) { items.first() }
}

/**
 * Pure strand & physics math engine for the full-screen Tasbih experience:
 * - Maps After Prayer's 99-bead ritual cleanly into three 33-bead stages.
 * - Positions the pointed minaret imame right below the cord gap at 0 / 33 / 66 / 99 / target
 *   and reveals it descending from above right before the marker (count 32, 65, 98, ...).
 * - Converts continuous vertical drag deltas into exact discrete bead crossings for pixel-locked scrubbing.
 */
internal object TasbihStrandEngine {

    val TARGET_OPTIONS: List<Int> = listOf(33, 99, 100, 1000, 0) // 0 = No limit

    fun displayState(
        item: TasbihDhikrItem,
        rawCount: Int,
        language: AppLanguage,
        targetOverride: Int? = null
    ): TasbihDisplayState {
        val count = rawCount.coerceAtLeast(0)
        val effectiveTarget = (targetOverride ?: item.totalTarget).coerceAtLeast(0)

        // Broken 3-segment progress bar ONLY for 33-partition multi-stage Salah dhikr (After prayer, target 99)
        if (item.isAfterPrayerRitual && effectiveTarget == 99) {
            val clamped = count.coerceAtMost(99)
            val isComplete = clamped >= 99
            val phaseIndex = when {
                clamped < 33 -> 0
                clamped < 66 -> 1
                else -> 2
            }
            val displayCount = when {
                isComplete -> 33
                clamped < 33 -> clamped
                clamped < 66 -> clamped - 33
                else -> clamped - 66
            }
            val bar1 = (clamped / 33f).coerceIn(0f, 1f)
            val bar2 = ((clamped - 33) / 33f).coerceIn(0f, 1f)
            val bar3 = ((clamped - 66) / 33f).coerceIn(0f, 1f)
            val phase = item.phases[phaseIndex]
            return TasbihDisplayState(
                activeArabic = phase.arabic,
                activeTransliteration = phase.transliteration,
                activeMeaning = phase.localizedMeaning(language),
                displayCount = displayCount,
                displayTarget = 33,
                phaseIndex = phaseIndex,
                segmentFractions = listOf(bar1, bar2, bar3),
                isComplete = isComplete,
                showClosingDua = isComplete
            )
        }

        val phase = item.phases.first()
        val displayTitle = if (item.id == "free_count") item.localizedTitle(language) else phase.transliteration
        if (effectiveTarget == 0) {
            return TasbihDisplayState(
                activeArabic = phase.arabic,
                activeTransliteration = displayTitle,
                activeMeaning = phase.localizedMeaning(language),
                displayCount = count,
                displayTarget = 0,
                phaseIndex = 0,
                segmentFractions = emptyList(),
                isComplete = false,
                showClosingDua = false
            )
        }

        val clamped = count.coerceAtMost(effectiveTarget)
        val isComplete = clamped >= effectiveTarget
        // Continuous single progress bar for ALL non-33-partition dhikrs (33, 99, 100, 1000, etc.)
        return TasbihDisplayState(
            activeArabic = phase.arabic,
            activeTransliteration = displayTitle,
            activeMeaning = phase.localizedMeaning(language),
            displayCount = clamped,
            displayTarget = effectiveTarget,
            phaseIndex = 0,
            segmentFractions = listOf((clamped.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)),
            isComplete = isComplete,
            showClosingDua = item.isAfterPrayerRitual && isComplete
        )
    }

    /**
     * Exact strand slot topology where NEITHER the pointed starter/end imame NOR the flat disk
     * partitions count toward the dhikr total:
     * - slot 0: pointed starter IMAME (beginning of dhikr only)
     * - every 33 counting beads: 33 BEAD slots followed by 1 DISK_DIVIDER slot (block of 34 slots)
     *   - e.g. target 33 -> slots 1..33 BEAD, slot 34 IMAME (0 dividers)
     *   - e.g. target 99 -> dividers at 34, 68; end IMAME at 102
     *   - e.g. target 100 -> dividers at 34, 68, 102; bead #100 at 103; end IMAME at 104
     *   - e.g. target 0 (No limit) -> dividers at 34, 68, 102, ...; no end IMAME
     */
    fun endImameSlot(totalTarget: Int): Int? {
        if (totalTarget <= 0) return null
        val numDividers = (totalTarget - 1) / 33
        return totalTarget + numDividers + 1
    }

    fun maxStrandSlot(totalTarget: Int): Int =
        endImameSlot(totalTarget) ?: Int.MAX_VALUE

    fun pieceAtSlot(slot: Int, totalTarget: Int): StrandPiece {
        if (slot == 0) return StrandPiece.IMAME
        if (slot < 0) return StrandPiece.BEAD
        val endSlot = endImameSlot(totalTarget)
        if (endSlot != null && slot == endSlot) return StrandPiece.IMAME
        if (endSlot != null && slot > endSlot) return StrandPiece.BEAD
        return if (slot % 34 == 0) StrandPiece.DISK_DIVIDER else StrandPiece.BEAD
    }

    /**
     * Exact number of counting BEADs crossed when the last piece sitting on the lower stack is [slot].
     * Moving a DISK_DIVIDER or the start/end IMAME leaves the returned count unchanged!
     */
    fun countForSlot(slot: Int, totalTarget: Int): Int {
        if (slot <= 0) return 0
        val endSlot = endImameSlot(totalTarget)
        if (endSlot != null && slot >= endSlot) return totalTarget
        val dividersPassed = slot / 34
        val beads = slot - dividersPassed
        return if (totalTarget > 0) beads.coerceIn(0, totalTarget) else beads.coerceAtLeast(0)
    }

    /**
     * Maps a saved counting-bead count back to its exact strand slot index (the slot of that bead,
     * or 0 for the starting imame).
     */
    fun countingBeadsToSlot(count: Int, totalTarget: Int): Int {
        val clamped = if (totalTarget > 0) count.coerceIn(0, totalTarget) else count.coerceAtLeast(0)
        if (clamped <= 0) return 0
        return clamped + (clamped - 1) / 33
    }

    fun isImameCount(count: Int, totalTarget: Int): Boolean {
        if (count <= 0) return true
        return totalTarget > 0 && count >= totalTarget
    }

    fun isDiskDividerCount(count: Int, totalTarget: Int): Boolean {
        if (count <= 0) return false
        if (totalTarget > 0 && count >= totalTarget) return false
        return count % 33 == 0
    }

    fun isMarkerCount(count: Int, totalTarget: Int): Boolean =
        isImameCount(count, totalTarget) || isDiskDividerCount(count, totalTarget)

    fun pieceForSlot(slot: Int, totalTarget: Int): StrandPiece =
        pieceAtSlot(slot, totalTarget)

    /**
     * Lower (pulled) stack ordered TOP -> DOWN starting at [strandPos].
     * Continues rendering round loop beads behind the pointed starter imame (slots < 0)
     * so there is never an empty void behind the start or end imame.
     */
    fun lowerStackBySlot(strandPos: Int, totalTarget: Int, maxVisible: Int = 7): List<StrandPiece> {
        val result = mutableListOf<StrandPiece>()
        var s = strandPos.coerceAtLeast(0)
        val endSlot = endImameSlot(totalTarget)
        if (endSlot != null && s > endSlot) s = endSlot
        while (result.size < maxVisible) {
            result.add(pieceAtSlot(s, totalTarget))
            s -= 1
        }
        return result
    }

    /**
     * Upper (waiting) stack ordered BOTTOM -> UP starting directly above the exposed cord gap ([strandPos] + 1).
     * Continues rendering round loop beads beyond the ending imame (slots > endSlot)
     * so the strand always looks like a real closed tasbih loop.
     */
    fun upperStackBySlot(strandPos: Int, totalTarget: Int, maxVisible: Int = 7): List<StrandPiece> {
        val result = mutableListOf<StrandPiece>()
        var s = strandPos.coerceAtLeast(0) + 1
        while (result.size < maxVisible) {
            result.add(pieceAtSlot(s, totalTarget))
            s += 1
        }
        return result
    }

    /** Legacy count-based helpers retained for unit test compatibility. */
    fun lowerStackTopToDown(count: Int, totalTarget: Int, maxVisible: Int = 5): List<StrandPiece> =
        lowerStackBySlot(countingBeadsToSlot(count, totalTarget), totalTarget, maxVisible)

    fun upperStackBottomToUp(count: Int, totalTarget: Int, maxVisible: Int = 5): List<StrandPiece> =
        upperStackBySlot(countingBeadsToSlot(count, totalTarget), totalTarget, maxVisible)

    fun consumeScrubDelta(accumulatedPx: Float, beadPitchPx: Float): Pair<Int, Float> {
        if (beadPitchPx <= 1f) return 0 to 0f
        val steps = floor(accumulatedPx / beadPitchPx).toInt()
        val remainder = accumulatedPx - steps * beadPitchPx
        return steps to remainder
    }

    fun encodeCountsMap(counts: Map<String, Int>): String =
        counts.entries
            .filter { it.value > 0 }
            .joinToString(",") { "${it.key}:${it.value}" }

    fun decodeCountsMap(encoded: String): MutableMap<String, Int> {
        val map = mutableMapOf<String, Int>()
        if (encoded.isBlank()) return map
        encoded.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val value = parts[1].toIntOrNull()
                if (value != null && value > 0) {
                    map[parts[0]] = value
                }
            }
        }
        return map
    }

    fun encodeTargetsMap(targets: Map<String, Int>): String =
        targets.entries
            .filter { it.value >= 0 }
            .joinToString(",") { "${it.key}:${it.value}" }

    fun decodeTargetsMap(encoded: String): MutableMap<String, Int> {
        val map = mutableMapOf<String, Int>()
        if (encoded.isBlank()) return map
        encoded.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val value = parts[1].toIntOrNull()
                if (value != null && value >= 0) {
                    map[parts[0]] = value
                }
            }
        }
        return map
    }
}
