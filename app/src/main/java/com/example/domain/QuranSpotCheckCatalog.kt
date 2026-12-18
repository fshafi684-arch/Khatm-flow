package com.example.domain

import kotlin.random.Random

data class SurahStartInfo(
    val number: Int,
    val englishName: String,
    val arabicName: String,
    val startPage: Int
)

data class MushafSpotCheckQuestion(
    val targetPage: Int,
    val madaniPage: Int,
    val correctSurah: SurahStartInfo,
    val options: List<SurahStartInfo>
)

/**
 * 114-Surah Madani Mushaf index for Jumu'ah Surah Al-Kahf shortcuts and anti-cheat spot checks.
 */
object QuranSpotCheckCatalog {

    const val SURAH_AL_KAHF_START_PAGE = 293
    const val SURAH_AL_KAHF_END_PAGE = 304

    val surahs: List<SurahStartInfo> = listOf(
        SurahStartInfo(1, "Al-Fatihah", "الفاتحة", 1),
        SurahStartInfo(2, "Al-Baqarah", "البقرة", 2),
        SurahStartInfo(3, "Ali 'Imran", "آل عمران", 50),
        SurahStartInfo(4, "An-Nisa", "النساء", 77),
        SurahStartInfo(5, "Al-Ma'idah", "المائدة", 106),
        SurahStartInfo(6, "Al-An'am", "الأنعام", 128),
        SurahStartInfo(7, "Al-A'raf", "الأعراف", 151),
        SurahStartInfo(8, "Al-Anfal", "الأنفال", 177),
        SurahStartInfo(9, "At-Tawbah", "التوبة", 187),
        SurahStartInfo(10, "Yunus", "يونس", 208),
        SurahStartInfo(11, "Hud", "هود", 221),
        SurahStartInfo(12, "Yusuf", "يوسف", 235),
        SurahStartInfo(13, "Ar-Ra'd", "الرعد", 249),
        SurahStartInfo(14, "Ibrahim", "إبراهيم", 255),
        SurahStartInfo(15, "Al-Hijr", "الحجر", 262),
        SurahStartInfo(16, "An-Nahl", "النحل", 267),
        SurahStartInfo(17, "Al-Isra", "الإسراء", 282),
        SurahStartInfo(18, "Al-Kahf", "الكهف", 293),
        SurahStartInfo(19, "Maryam", "مريم", 305),
        SurahStartInfo(20, "Taha", "طه", 312),
        SurahStartInfo(21, "Al-Anbiya", "الأنبياء", 322),
        SurahStartInfo(22, "Al-Hajj", "الحج", 332),
        SurahStartInfo(23, "Al-Mu'minun", "المؤمنون", 342),
        SurahStartInfo(24, "An-Nur", "النور", 350),
        SurahStartInfo(25, "Al-Furqan", "الفرقان", 359),
        SurahStartInfo(26, "Ash-Shu'ara", "الشعراء", 367),
        SurahStartInfo(27, "An-Naml", "النمل", 377),
        SurahStartInfo(28, "Al-Qasas", "القصص", 385),
        SurahStartInfo(29, "Al-Ankabut", "العنكبوت", 396),
        SurahStartInfo(30, "Ar-Rum", "الروم", 404),
        SurahStartInfo(31, "Luqman", "لقمان", 411),
        SurahStartInfo(32, "As-Sajdah", "السجدة", 415),
        SurahStartInfo(33, "Al-Ahzab", "الأحزاب", 418),
        SurahStartInfo(34, "Saba", "سبأ", 428),
        SurahStartInfo(35, "Fatir", "فاطر", 434),
        SurahStartInfo(36, "Ya-Sin", "يس", 440),
        SurahStartInfo(37, "As-Saffat", "الصافات", 446),
        SurahStartInfo(38, "Sad", "ص", 453),
        SurahStartInfo(39, "Az-Zumar", "الزمر", 458),
        SurahStartInfo(40, "Ghafir", "غافر", 467),
        SurahStartInfo(41, "Fussilat", "فصلت", 477),
        SurahStartInfo(42, "Ash-Shuraa", "الشورى", 483),
        SurahStartInfo(43, "Az-Zukhruf", "الزخرف", 489),
        SurahStartInfo(44, "Ad-Dukhan", "الدخان", 496),
        SurahStartInfo(45, "Al-Jathiyah", "الجاثية", 499),
        SurahStartInfo(46, "Al-Ahqaf", "الأحقاف", 502),
        SurahStartInfo(47, "Muhammad", "محمد", 507),
        SurahStartInfo(48, "Al-Fath", "الفتح", 511),
        SurahStartInfo(49, "Al-Hujurat", "الحجرات", 515),
        SurahStartInfo(50, "Qaf", "ق", 518),
        SurahStartInfo(51, "Adh-Dhariyat", "الذاريات", 520),
        SurahStartInfo(52, "At-Tur", "الطور", 523),
        SurahStartInfo(53, "An-Najm", "النجم", 526),
        SurahStartInfo(54, "Al-Qamar", "القمر", 528),
        SurahStartInfo(55, "Ar-Rahman", "الرحمن", 531),
        SurahStartInfo(56, "Al-Waqi'ah", "الواقعة", 534),
        SurahStartInfo(57, "Al-Hadid", "الحديد", 537),
        SurahStartInfo(58, "Al-Mujadila", "المجادلة", 542),
        SurahStartInfo(59, "Al-Hashr", "الحشر", 545),
        SurahStartInfo(60, "Al-Mumtahanah", "الممتحنة", 549),
        SurahStartInfo(61, "As-Saf", "الصف", 551),
        SurahStartInfo(62, "Al-Jumu'ah", "الجمعة", 553),
        SurahStartInfo(63, "Al-Munafiqun", "المنافقون", 554),
        SurahStartInfo(64, "At-Taghabun", "التغابن", 556),
        SurahStartInfo(65, "At-Talaq", "الطلاق", 558),
        SurahStartInfo(66, "At-Tahrim", "التحريم", 560),
        SurahStartInfo(67, "Al-Mulk", "الملك", 562),
        SurahStartInfo(68, "Al-Qalam", "القلم", 564),
        SurahStartInfo(69, "Al-Haqqah", "الحاقة", 566),
        SurahStartInfo(70, "Al-Ma'arij", "المعارج", 568),
        SurahStartInfo(71, "Nuh", "نوح", 570),
        SurahStartInfo(72, "Al-Jinn", "الجن", 572),
        SurahStartInfo(73, "Al-Muzzammil", "المزمل", 574),
        SurahStartInfo(74, "Al-Muddaththir", "المدثر", 575),
        SurahStartInfo(75, "Al-Qiyamah", "القيامة", 577),
        SurahStartInfo(76, "Al-Insan", "الإنسان", 578),
        SurahStartInfo(77, "Al-Mursalat", "المرسلات", 580),
        SurahStartInfo(78, "An-Naba", "النبأ", 582),
        SurahStartInfo(79, "An-Nazi'at", "النازعات", 583),
        SurahStartInfo(80, "'Abasa", "عبس", 585),
        SurahStartInfo(81, "At-Takwir", "التكوير", 586),
        SurahStartInfo(82, "Al-Infitar", "الانفطار", 587),
        SurahStartInfo(83, "Al-Mutaffifin", "المطففين", 587),
        SurahStartInfo(84, "Al-Inshiqaq", "الانشقاق", 589),
        SurahStartInfo(85, "Al-Buruj", "البروج", 590),
        SurahStartInfo(86, "At-Tariq", "الطارق", 591),
        SurahStartInfo(87, "Al-A'la", "الأعلى", 591),
        SurahStartInfo(88, "Al-Ghashiyah", "الغاشية", 592),
        SurahStartInfo(89, "Al-Fajr", "الفجر", 593),
        SurahStartInfo(90, "Al-Balad", "البلد", 594),
        SurahStartInfo(91, "Ash-Shams", "الشمس", 595),
        SurahStartInfo(92, "Al-Layl", "الليل", 595),
        SurahStartInfo(93, "Ad-Duhaa", "الضحى", 596),
        SurahStartInfo(94, "Ash-Sharh", "الشرح", 596),
        SurahStartInfo(95, "At-Tin", "التين", 597),
        SurahStartInfo(96, "Al-'Alaq", "العلق", 597),
        SurahStartInfo(97, "Al-Qadr", "القدر", 598),
        SurahStartInfo(98, "Al-Bayyinah", "البينة", 598),
        SurahStartInfo(99, "Az-Zalzalah", "الزلزلة", 599),
        SurahStartInfo(100, "Al-'Adiyat", "العاديات", 599),
        SurahStartInfo(101, "Al-Qari'ah", "القارعة", 600),
        SurahStartInfo(102, "At-Takathur", "التكاثر", 600),
        SurahStartInfo(103, "Al-'Asr", "العصر", 601),
        SurahStartInfo(104, "Al-Humazah", "الهمزة", 601),
        SurahStartInfo(105, "Al-Fil", "الفيل", 601),
        SurahStartInfo(106, "Quraysh", "قريش", 602),
        SurahStartInfo(107, "Al-Ma'un", "الماعون", 602),
        SurahStartInfo(108, "Al-Kawthar", "الكوثر", 602),
        SurahStartInfo(109, "Al-Kafirun", "الكافرون", 603),
        SurahStartInfo(110, "An-Nasr", "النصر", 603),
        SurahStartInfo(111, "Al-Masad", "المسد", 603),
        SurahStartInfo(112, "Al-Ikhlas", "الإخلاص", 604),
        SurahStartInfo(113, "Al-Falaq", "الفلق", 604),
        SurahStartInfo(114, "An-Nas", "الناس", 604)
    )

    fun surahsOnMadaniPage(madaniPage: Int): List<SurahStartInfo> {
        val clamped = madaniPage.coerceIn(1, 604)
        val exactStarts = surahs.filter { it.startPage == clamped }
        if (exactStarts.isNotEmpty()) {
            val preceding = surahs.lastOrNull { it.startPage < clamped }
            // On pages where a previous Surah ends and a new one starts, either is valid;
            // pick the primary Surah starting on that page or the ongoing Surah.
            return if (preceding != null && clamped > 1) {
                (listOf(preceding) + exactStarts).distinctBy { it.number }
            } else {
                exactStarts
            }
        }
        val active = surahs.lastOrNull { it.startPage <= clamped } ?: surahs.first()
        return listOf(active)
    }

    fun generateSpotCheckQuestion(
        enteredPage: Int,
        challengeMushafPages: Int,
        seed: Int = enteredPage
    ): MushafSpotCheckQuestion {
        val madaniPage = PrayerTimesHelper.mapToMadaniPage(enteredPage, challengeMushafPages)
        val onPage = surahsOnMadaniPage(madaniPage)
        // Prefer the Surah that dominates/starts cleanly on that page (last starting if new surah starts, else active)
        val correct = onPage.last()
        val forbiddenNumbers = onPage.map { it.number }.toSet()

        val rng = Random(seed * 31 + madaniPage)
        val candidates = surahs.filter { it.number !in forbiddenNumbers }
        val distractors = candidates.shuffled(rng).take(3)
        val options = (listOf(correct) + distractors).shuffled(Random(seed + 17))

        return MushafSpotCheckQuestion(
            targetPage = enteredPage,
            madaniPage = madaniPage,
            correctSurah = correct,
            options = options
        )
    }
}
