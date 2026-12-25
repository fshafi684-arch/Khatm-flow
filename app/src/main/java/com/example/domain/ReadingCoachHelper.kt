package com.example.domain

import com.example.model.AppLanguage
import com.example.model.DashboardSummary
import com.example.model.PaceStatus
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.ReadingPlan
import java.util.Calendar

data class CoachingAdviceBanner(
    val greeting: String,
    val message: String,
    val isFridayKahf: Boolean
)

/**
 * Generates personalized "Assalamu Alaikum, [Name]" advice and notification copy
 * in English, Amharic, Oromic, and Arabic.
 */
object ReadingCoachHelper {

    fun isFriday(): Boolean {
        return Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    fun resolveDisplayFirstName(savedFirstName: String, signedInName: String?): String {
        val candidate = savedFirstName.trim().ifBlank {
            signedInName?.trim()?.substringBefore(" ")?.substringBefore("@").orEmpty()
        }
        return candidate.take(24)
    }

    fun missedPrayersSoFarToday(
        plan: ReadingPlan,
        prayerTimes: PrayerTimesCache,
        nowMinutes: Int
    ): List<PrayerSlot> {
        if (plan.isPaused) return emptyList()
        return PrayerSlot.entries.filter { slot ->
            val raw = prayerTimes.timings24h[slot] ?: return@filter false
            val slotMinutes = PrayerTimesHelper.parseMinutesOfDay(raw) ?: return@filter false
            // Count as missed once 25 minutes have elapsed after prayer start and slot isn't checked
            nowMinutes >= (slotMinutes + 25) && slot !in plan.completedPrayers
        }
    }

    fun buildTodayCoachBanner(
        language: AppLanguage,
        firstName: String,
        summary: DashboardSummary,
        missedPrayers: List<PrayerSlot>,
        isFridayToday: Boolean = isFriday()
    ): CoachingAdviceBanner {
        val namePart = if (firstName.isNotBlank()) ", $firstName" else ""
        val greeting = when (language) {
            AppLanguage.ENGLISH -> "Assalamu Alaikum$namePart"
            AppLanguage.AMHARIC -> "አሰላሙ አለይኩም$namePart"
            AppLanguage.OROMIC -> "Assalaamu Aleykum$namePart"
            AppLanguage.ARABIC -> "السلام عليكم$namePart"
        }

        if (isFridayToday) {
            val kahfMsg = when (language) {
                AppLanguage.ENGLISH ->
                    "It's Jumu'ah! Reading Surah Al-Kahf (Pages 293–304) brings light between two Fridays and adds 12 pages to your Khatm."
                AppLanguage.AMHARIC ->
                    "ዛሬ ጁሙዓ ነው! ሱረቱል ከህፍን (ገጽ 293–304) ማንበብ በሁለት ጁሙዓዎች መካከል ብርሃን ያመጣል፣ 12 ገጾችንም ይጨምርልዎታል።"
                AppLanguage.OROMIC ->
                    "Har'a Jumu'aa dha! Suuraa Al-Kahf (Fuula 293–304) dubbisuun ifa Jumu'aa lamaa gidduu fida, fuula 12 immoo siif dabala."
                AppLanguage.ARABIC ->
                    "اليوم الجمعة! قراءة سورة الكهف (صفحة ٢٩٣–٣٠٤) نور ما بين الجمعتين وتضيف ١٢ صفحة إلى ختمتك."
            }
            return CoachingAdviceBanner(greeting = greeting, message = kahfMsg, isFridayKahf = true)
        }

        val message = when {
            summary.isPaused -> when (language) {
                AppLanguage.ENGLISH -> "Take the rest you need. Your reading plan stays safely waiting for you."
                AppLanguage.AMHARIC -> "የሚፈልጉትን እረፍት ይውሰዱ። ዕቅድዎ በሰላም ይጠብቅዎታል።"
                AppLanguage.OROMIC -> "Boqonnaa barbaaddu fudhadhu. Karoorri kee nagaan si eega."
                AppLanguage.ARABIC -> "خذ راحتك التي تحتاجها. خطتك محفوظة بأمان بانتظار عودتك."
            }

            missedPrayers.isNotEmpty() -> {
                val slotsText = missedPrayers.joinToString(", ") { localizedSlotName(language, it) }
                when (language) {
                    AppLanguage.ENGLISH ->
                        "You still have $slotsText reading left today. Tip: read 2 pages before and 2 pages after your next prayer to catch up calmly."
                    AppLanguage.AMHARIC ->
                        "የ$slotsText ንባብዎ ገና አልተጠናቀቀም። ምክር፡ ከቀጣዩ ሶላት በፊት 2 እና በኋላ 2 ገጾችን በማንበብ በቀላሉ ይድረሱ።"
                    AppLanguage.OROMIC ->
                        "Dubbisni $slotsText kan har'aa hafeera. Gorsa: salaata itti aanu dura fuula 2 fi booda fuula 2 dubbisuun salphaatti dhaqqabi."
                    AppLanguage.ARABIC ->
                        "ما زال لديك ورد $slotsText اليوم. نصيحة: اقرأ صفحتين قبل الصلاة القادمة وصفحتين بعدها لتلحق بهدوء."
                }
            }

            summary.paceStatus is PaceStatus.Behind -> when (language) {
                AppLanguage.ENGLISH ->
                    "Tip: Pairing just 5 quiet minutes right after Fajr or Isha adds 3–4 pages effortlessly and closes the gap."
                AppLanguage.AMHARIC ->
                    "ምክር፡ ከፈጅር ወይም ከኢሻ በኋላ 5 ደቂቃ ብቻ ማንበብ 3–4 ገጾችን ያለድካም ይጨምርልዎታል።"
                AppLanguage.OROMIC ->
                    "Gorsa: Fajri ykn Ishaa booda daqiiqaa 5 qofa dubbisuun fuula 3–4 salphaatti siif dabala."
                AppLanguage.ARABIC ->
                    "نصيحة: القراءة لمدة ٥ دقائق هادئة بعد الفجر أو العشاء تضيف ٣–٤ صفحات بيسر وتُعوّض الفائت."
            }

            summary.paceStatus is PaceStatus.Ahead -> when (language) {
                AppLanguage.ENGLISH ->
                    "Masha'Allah, you're ahead of pace! Keep your streak steady with 2 pages before and 2 after each Salah."
                AppLanguage.AMHARIC ->
                    "ማሻ አላህ፣ ከዕቅድዎ ቀድመዋል! ከእያንዳንዱ ሶላት በፊትና በኋላ 2 ገጾችን በማንበብ ይቀጥሉ።"
                AppLanguage.OROMIC ->
                    "Maashaa Allaah, saffisa dursitee jirta! Salaata hunda duraa fi booda fuula 2 dubbisuun itti fufi."
                AppLanguage.ARABIC ->
                    "ما شاء الله، أنت متقدم عن الجدول! حافظ على وتيرتك بقراءة صفحتين قبل كل صلاة وبعدها."
            }

            else -> when (language) {
                AppLanguage.ENGLISH ->
                    "2 pages before + 2 pages after each of the 5 prayers equals 1 full Juz (20 pages) every single day."
                AppLanguage.AMHARIC ->
                    "ከ5ቱ ሶላቶች በፊት 2 ገጽ እና በኋላ 2 ገጽ ማንበብ በቀን 1 ሙሉ ጁዝ (20 ገጾች) ያስጨርስዎታል።"
                AppLanguage.OROMIC ->
                    "Salaata 5n dura fuula 2 fi booda fuula 2 dubbisuun guyyaatti Juz 1 guutuu (fuula 20) si xumursiisa."
                AppLanguage.ARABIC ->
                    "صفحتان قبل كل صلاة وصفحتان بعدها تساوي جزءاً كاملاً (٢٠ صفحة) كل يوم بيسر."
            }
        }

        return CoachingAdviceBanner(greeting = greeting, message = message, isFridayKahf = false)
    }

    fun buildJumuahNotificationCopy(
        language: AppLanguage,
        firstName: String
    ): Pair<String, String> {
        val namePart = if (firstName.isNotBlank()) ", $firstName" else ""
        return when (language) {
            AppLanguage.ENGLISH ->
                "Jumu'ah Mubarak$namePart" to
                    "Assalamu Alaikum$namePart! Read Surah Al-Kahf (Pages 293–304) today for light between two Fridays and +12 pages toward your Khatm."
            AppLanguage.AMHARIC ->
                "ጁሙዓ ሙባረክ$namePart" to
                    "አሰላሙ አለይኩም$namePart! ዛሬ ሱረቱል ከህፍን (ገጽ 293–304) ያንብቡ — ብርሃን እና +12 ገጾች ወደ ኸትምዎ ይጨምራል።"
            AppLanguage.OROMIC ->
                "Jumu'aa Mubaarak$namePart" to
                    "Assalaamu Aleykum$namePart! Har'a Suuraa Al-Kahf (Fuula 293–304) dubbisi — ifaa fi fuula +12 Khatm keef argatta."
            AppLanguage.ARABIC ->
                "جمعة مباركة$namePart" to
                    "السلام عليكم$namePart! اقرأ سورة الكهف اليوم (صفحة ٢٩٣–٣٠٤) تنر لك ما بين الجمعتين وتضيف ١٢ صفحة لختمتك."
        }
    }

    fun buildMissedReadingNotificationCopy(
        language: AppLanguage,
        firstName: String,
        missedPrayers: List<PrayerSlot>,
        remainingTodayPages: Int
    ): Pair<String, String> {
        val namePart = if (firstName.isNotBlank()) ", $firstName" else ""
        val slotsText = missedPrayers.joinToString(", ") { localizedSlotName(language, it) }
        return when (language) {
            AppLanguage.ENGLISH ->
                "Assalamu Alaikum$namePart" to
                    if (missedPrayers.isNotEmpty()) {
                        "You missed your $slotsText reading ($remainingTodayPages pages left today). Even 5 quiet minutes now will bring you right back on track!"
                    } else {
                        "You still have $remainingTodayPages pages left in today's reading goal. Finish strong before rest!"
                    }
            AppLanguage.AMHARIC ->
                "አሰላሙ አለይኩም$namePart" to
                    if (missedPrayers.isNotEmpty()) {
                        "የ$slotsText ንባብዎ ቀርቷል (ዛሬ $remainingTodayPages ገጾች ይቀራሉ)። አሁን ለ5 ደቂቃ በማንበብ መስመርዎን ይጠብቁ!"
                    } else {
                        "ለዛሬው የንባብ ግብ $remainingTodayPages ገጾች ይቀሩዎታል። ከመተኛትዎ በፊት ይጨርሱ!"
                    }
            AppLanguage.OROMIC ->
                "Assalaamu Aleykum$namePart" to
                    if (missedPrayers.isNotEmpty()) {
                        "Dubbisni $slotsText hafeera (har'a fuula $remainingTodayPages hafe). Daqiiqaa 5 qofa dubbisuun gara karooraatti deebi'i!"
                    } else {
                        "Galma dubbisaa har'aaf fuula $remainingTodayPages si hafeera. Osoo hin rafin dura xumuri!"
                    }
            AppLanguage.ARABIC ->
                "السلام عليكم$namePart" to
                    if (missedPrayers.isNotEmpty()) {
                        "لم تُكمل ورد $slotsText بعد (متبقٍ $remainingTodayPages صفحة اليوم). ٥ دقائق هادئة الآن تعيدك إلى مسارك!"
                    } else {
                        "تبقى لك $remainingTodayPages صفحة لإتمام ورد اليوم. أتمّه بخير قبل النوم!"
                    }
        }
    }

    fun buildPrayerSlotNotificationCopy(
        language: AppLanguage,
        firstName: String,
        slot: PrayerSlot,
        pagesRangeLabel: String?,
        completedCount: Int,
        totalSlots: Int = 5
    ): Pair<String, String> {
        val namePart = if (firstName.isNotBlank()) ", $firstName" else ""
        val slotName = localizedSlotName(language, slot)
        val progress = "$completedCount/$totalSlots"
        return when (language) {
            AppLanguage.ENGLISH -> {
                val pagesPart = if (!pagesRangeLabel.isNullOrBlank()) " (Pages $pagesRangeLabel)" else ""
                "Time for $slotName Quran Reading$namePart" to
                    "Reminder ($progress today): Read your $slotName portion$pagesPart right after prayer—just 2 pages before & 2 after builds a lifelong habit."
            }
            AppLanguage.AMHARIC -> {
                val pagesPart = if (!pagesRangeLabel.isNullOrBlank()) " (ገጽ $pagesRangeLabel)" else ""
                "የ$slotName የቁርዓን ንባብ ሰዓት$namePart" to
                    "ማስታወሻ (ዛሬ $progress)፡ ከ$slotName ሶላት በኋላ የዕለት ድርሻዎን$pagesPart ያንብቡ።"
            }
            AppLanguage.OROMIC -> {
                val pagesPart = if (!pagesRangeLabel.isNullOrBlank()) " (Fuula $pagesRangeLabel)" else ""
                "Yeroo Dubbisa Qur'aanaa $slotName$namePart" to
                    "Yaadachiisa (har'a $progress): Salaata $slotName booda kutaa kee$pagesPart dubbisi."
            }
            AppLanguage.ARABIC -> {
                val pagesPart = if (!pagesRangeLabel.isNullOrBlank()) " (صفحة $pagesRangeLabel)" else ""
                "حان وقت ورد $slotName$namePart" to
                    "تذكير ($progress اليوم): اقرأ ورد $slotName$pagesPart بعد الصلاة—المداومة على ٥ أوقات يومياً تبني عادة راسخة."
            }
        }
    }

    private fun localizedSlotName(language: AppLanguage, slot: PrayerSlot): String = when (language) {
        AppLanguage.ENGLISH -> when (slot) {
            PrayerSlot.FAJR -> "Fajr"
            PrayerSlot.DHUHR -> "Dhuhr"
            PrayerSlot.ASR -> "Asr"
            PrayerSlot.MAGHRIB -> "Maghrib"
            PrayerSlot.ISHA -> "Isha"
        }
        AppLanguage.AMHARIC -> when (slot) {
            PrayerSlot.FAJR -> "ፈጅር"
            PrayerSlot.DHUHR -> "ዙህር"
            PrayerSlot.ASR -> "አስር"
            PrayerSlot.MAGHRIB -> "መግሪብ"
            PrayerSlot.ISHA -> "ኢሻ"
        }
        AppLanguage.OROMIC -> when (slot) {
            PrayerSlot.FAJR -> "Fajri"
            PrayerSlot.DHUHR -> "Zuhr"
            PrayerSlot.ASR -> "Asr"
            PrayerSlot.MAGHRIB -> "Maghrib"
            PrayerSlot.ISHA -> "Ishaa"
        }
        AppLanguage.ARABIC -> when (slot) {
            PrayerSlot.FAJR -> "الفجر"
            PrayerSlot.DHUHR -> "الظهر"
            PrayerSlot.ASR -> "العصر"
            PrayerSlot.MAGHRIB -> "المغرب"
            PrayerSlot.ISHA -> "العشاء"
        }
    }
}
