package com.example.ui

import com.example.model.AppLanguage

/**
 * Localized labels for the Islamic Tools suite (Muslim AI, Qibla, Dua & Dhikr,
 * Bookmarks, Offline Mushaf Hub, and Reader Bookmark/Scroll controls).
 * Kept separate from KhatmFlowStrings to avoid exceeding the JVM 255-slot constructor limit.
 */
object IslamicToolsStrings {

    fun toolsSectionTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ኢስላማዊ መሳሪያዎች"
        AppLanguage.ARABIC -> "الأدوات الإسلامية"
        AppLanguage.OROMIC -> "Meeshaalee Islaamaa"
        AppLanguage.ENGLISH -> "Islamic Tools"
    }

    fun alQuranHubTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ቁርኣን"
        AppLanguage.ARABIC -> "القرآن"
        AppLanguage.OROMIC -> "Qur'aana"
        AppLanguage.ENGLISH -> "Al-Quran"
    }

    fun alQuranHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ቁርኣን / القرآن"
        AppLanguage.ARABIC -> "القرآن الكريم"
        AppLanguage.OROMIC -> "Al-Qur'aan / القرآن"
        AppLanguage.ENGLISH -> "Al-Quran / القرآن"
    }

    fun lastRead(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "መጨረሻ የተነበበ"
        AppLanguage.ARABIC -> "آخر قراءة"
        AppLanguage.OROMIC -> "Dhumaa Dubbifame"
        AppLanguage.ENGLISH -> "Last Read"
    }

    fun quickLinks(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ፈጣን አገናኞች"
        AppLanguage.ARABIC -> "روابط سريعة"
        AppLanguage.OROMIC -> "Geessituu Ariifataa"
        AppLanguage.ENGLISH -> "Quick Links"
    }

    fun searchSurahOrJuz(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ሱራ ወይም ጁዝ ፈልግ..."
        AppLanguage.ARABIC -> "ابحث عن سورة أو جزء..."
        AppLanguage.OROMIC -> "Suuraa ykn Juz barbaadi..."
        AppLanguage.ENGLISH -> "Search Surah or Juz..."
    }

    fun tabSurah(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ሱራ"
        AppLanguage.ARABIC -> "سورة"
        AppLanguage.OROMIC -> "Suuraa"
        AppLanguage.ENGLISH -> "Surah"
    }

    fun tabJuz(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ጁዝ"
        AppLanguage.ARABIC -> "جزء"
        AppLanguage.OROMIC -> "Juz"
        AppLanguage.ENGLISH -> "Juz"
    }

    fun ayatWord(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "አንቀጾች"
        AppLanguage.ARABIC -> "آيات"
        AppLanguage.OROMIC -> "Aayata"
        AppLanguage.ENGLISH -> "Ayat"
    }

    fun muslimAiTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ሙስሊም AI"
        AppLanguage.ARABIC -> "المساعد الإسلامي"
        AppLanguage.OROMIC -> "Muslim AI"
        AppLanguage.ENGLISH -> "Muslim AI"
    }

    fun muslimAiGreeting(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "አሰላሙ ዓለይኩም!"
        AppLanguage.ARABIC -> "السلام عليكم!"
        AppLanguage.OROMIC -> "Assalaamu Aleeykum!"
        AppLanguage.ENGLISH -> "Assalamu Alaykum!"
    }

    fun muslimAiSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዛሬ በምን ልረዳዎት እችላለሁ?"
        AppLanguage.ARABIC -> "كيف يمكنني مساعدتك اليوم؟"
        AppLanguage.OROMIC -> "Har'a maaliin si gargaaruu danda'a?"
        AppLanguage.ENGLISH -> "How could I assist you Today?"
    }

    fun muslimAiSuggestions(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ጥቆማዎች"
        AppLanguage.ARABIC -> "اقتراحات"
        AppLanguage.OROMIC -> "Yaadota"
        AppLanguage.ENGLISH -> "Suggestions"
    }

    fun muslimAiInputPlaceholder(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ጥያቄ ይጠይቁ..."
        AppLanguage.ARABIC -> "اطرح سؤالاً..."
        AppLanguage.OROMIC -> "Gaaffii gaafadhu..."
        AppLanguage.ENGLISH -> "Ask a question..."
    }

    fun muslimAiDisclaimer(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "እባክዎ መልሶችን ከታማኝ ኢስላማዊ ዑለማዎች ጋር ያረጋግጡ።"
        AppLanguage.ARABIC -> "يرجى التحقق من الإجابات مع العلماء الموثوقين."
        AppLanguage.OROMIC -> "Maaloo deebii hayyoota Islaamaa amanamoo waliin mirkaneeffadhaa."
        AppLanguage.ENGLISH -> "Please verify answers with trusted Islamic scholars."
    }

    fun muslimAiSuggestionsList(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.AMHARIC -> listOf(
            "ውዱእ በትክክል እንዴት ይደረጋል?",
            "የሱረቱል ከህፍ ትሩፋት ምንድን ነው?",
            "የረመዳን ጾም መሰረታዊ ህጎችን አብራራ",
            "የጠዋት እና የማታ ዚክር ምሳሌ ስጠኝ"
        )
        AppLanguage.ARABIC -> listOf(
            "كيف أتوضأ بالطريقة الصحيحة؟",
            "ما فضل قراءة سورة الكهف يوم الجمعة؟",
            "اشرح أحكام الصيام في رمضان باختصار",
            "أعطني أذكار الصباح والمساء المأثورة"
        )
        AppLanguage.OROMIC -> listOf(
            "Wuduu'a sirriitti akkamitti godhu?",
            "Faayidaan Suuratul Kahf maalidha?",
            "Seera sooma Ramadaanaa gabaabinaan ibsi",
            "Zikrii ganamaa fi galgalaa naaf kenni"
        )
        AppLanguage.ENGLISH -> listOf(
            "How to perform Wudu correctly?",
            "What is the reward of Surah Al-Kahf?",
            "Explain the essential rules of Ramadan fasting",
            "Give me an authentic morning dua"
        )
    }

    fun qiblaTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ቂብላ"
        AppLanguage.ARABIC -> "القبلة"
        AppLanguage.OROMIC -> "Qiblaa"
        AppLanguage.ENGLISH -> "Qibla"
    }

    fun qiblaHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ቂብላ / قبلة"
        AppLanguage.ARABIC -> "اتجاه القبلة"
        AppLanguage.OROMIC -> "Qiblaa / قبلة"
        AppLanguage.ENGLISH -> "Qibla / قبلة"
    }

    fun qiblaAligned(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ወደ ቂብላ አቅጣጫ ላይ ነዎት"
        AppLanguage.ARABIC -> "أنت تتجه نحو القبلة"
        AppLanguage.OROMIC -> "Gara Qiblaatti qajeeltaniittu"
        AppLanguage.ENGLISH -> "Aligned with Qibla"
    }

    fun qiblaTurnHint(lang: AppLanguage, degrees: Int): String = when (lang) {
        AppLanguage.AMHARIC -> if (degrees >= 0) "ወደ ቀኝ ${degrees}° ያዙሩ" else "ወደ ግራ ${-degrees}° ያዙሩ"
        AppLanguage.ARABIC -> if (degrees >= 0) "استدر لليمين ${degrees}°" else "استدر لليسار ${-degrees}°"
        AppLanguage.OROMIC -> if (degrees >= 0) "Gara mirgaatti ${degrees}° naannessi" else "Gara bitaatti ${-degrees}° naannessi"
        AppLanguage.ENGLISH -> if (degrees >= 0) "Turn right ${degrees}°" else "Turn left ${-degrees}°"
    }

    fun qiblaCalibrationTip(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ትክክለኛ አቅጣጫ ለማግኘት ስልክዎን በ8 ቅርጽ ያንቀሳቅሱ እና ከብረት ነገሮች ያርቁ።"
        AppLanguage.ARABIC -> "حرّك هاتفك على شكل رقم 8 وأبعده عن المعادن لمعايرة البوصلة."
        AppLanguage.OROMIC -> "Kompaasicha sirreessuuf bilbila keessan boca 8tiin sochoosaa."
        AppLanguage.ENGLISH -> "Move your phone in a figure-8 away from metal to calibrate the compass."
    }

    fun qiblaDistanceLabel(lang: AppLanguage, km: Int): String = when (lang) {
        AppLanguage.AMHARIC -> "ወደ መካ ያለው ርቀት፡ $km ኪ.ሜ"
        AppLanguage.ARABIC -> "المسافة إلى مكة: $km كم"
        AppLanguage.OROMIC -> "Fageenya Makkaa: $km km"
        AppLanguage.ENGLISH -> "Distance to Makkah: $km km"
    }

    fun duaDhikrTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዱዓ እና ዚክር"
        AppLanguage.ARABIC -> "الدعاء والذكر"
        AppLanguage.OROMIC -> "Du'aa'ii fi Zikrii"
        AppLanguage.ENGLISH -> "Dua & Dhikr"
    }

    fun duaDhikrHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዱዓ እና ዚክር / الدعاء والذكر"
        AppLanguage.ARABIC -> "الدعاء والذكر (حصن المسلم)"
        AppLanguage.OROMIC -> "Du'aa'ii fi Zikrii / الدعاء والذكر"
        AppLanguage.ENGLISH -> "Dua and Dhikr / الدعاء والذكر"
    }

    fun duaSearchPlaceholder(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዱዓ እና ዚክር ፈልግ..."
        AppLanguage.ARABIC -> "ابحث في الأدعية والأذكار..."
        AppLanguage.OROMIC -> "Du'aa'ii fi zikrii barbaadi..."
        AppLanguage.ENGLISH -> "Search dua & dhikr..."
    }

    fun bookmarksTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዕልባቶች"
        AppLanguage.ARABIC -> "الإشارات المرجعية"
        AppLanguage.OROMIC -> "Mallattoolee"
        AppLanguage.ENGLISH -> "Bookmarks"
    }

    fun bookmarkPageAction(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዕልባት"
        AppLanguage.ARABIC -> "حفظ الصفحة"
        AppLanguage.OROMIC -> "Mallattoo"
        AppLanguage.ENGLISH -> "Bookmark"
    }

    fun resumeFromPage(lang: AppLanguage, page: Int): String = when (lang) {
        AppLanguage.AMHARIC -> "ከገጽ $page ይቀጥሉ"
        AppLanguage.ARABIC -> "متابعة من صفحة $page"
        AppLanguage.OROMIC -> "Fuula $page irraa itti fufi"
        AppLanguage.ENGLISH -> "Resume p. $page"
    }

    fun bookmarkedSavedToast(lang: AppLanguage, page: Int): String = when (lang) {
        AppLanguage.AMHARIC -> "ገጽ $page በዕልባት ተቀምጧል"
        AppLanguage.ARABIC -> "تم حفظ الصفحة $page"
        AppLanguage.OROMIC -> "Fuulli $page mallattoo keessa kaa'ameera"
        AppLanguage.ENGLISH -> "Bookmarked page $page"
    }

    fun bookmarkRemovedToast(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዕልባት ተወግዷል"
        AppLanguage.ARABIC -> "تمت إزالة الإشارة المرجعية"
        AppLanguage.OROMIC -> "Mallattoon haqameera"
        AppLanguage.ENGLISH -> "Bookmark removed"
    }

    fun emptyBookmarksHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የደረሱበትን ገጽ ለማስቀመጥ በቁርኣን ማንበቢያው ውስጥ የዕልባት ምልክቱን ይጫኑ።"
        AppLanguage.ARABIC -> "اضغط على زر الحفظ داخل القارئ لتسجيل الصفحة التي وصلت إليها."
        AppLanguage.OROMIC -> "Fuula geessan kaa'uuf dubbisa Qur'aanaa keessatti mallattoo tuqaa."
        AppLanguage.ENGLISH -> "Tap Bookmark inside the Quran reader to save your page and finish later."
    }

    fun nearbyMosquesTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "መስጂዶች"
        AppLanguage.ARABIC -> "المساجد"
        AppLanguage.OROMIC -> "Masjiidota"
        AppLanguage.ENGLISH -> "Mosques"
    }

    fun tasbihTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ተስቢሕ"
        AppLanguage.ARABIC -> "التسبيح"
        AppLanguage.OROMIC -> "Tasbiih"
        AppLanguage.ENGLISH -> "Tasbih"
    }

    fun tasbihCounterHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የተስቢሕ ቆጣሪ"
        AppLanguage.ARABIC -> "عداد التسبيح"
        AppLanguage.OROMIC -> "Lakkooftuu Tasbiih"
        AppLanguage.ENGLISH -> "Tasbih Counter"
    }

    fun tasbihBannerTag(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "አላህን ያስታውሱ"
        AppLanguage.ARABIC -> "اذكر الله"
        AppLanguage.OROMIC -> "Allaah Yaadadhaa"
        AppLanguage.ENGLISH -> "Remember Allah"
    }

    fun tasbihBannerTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የተስቢሕ ቆጣሪ ይጀምሩ"
        AppLanguage.ARABIC -> "ابدأ عداد التسبيح"
        AppLanguage.OROMIC -> "Lakkooftuu Tasbiih Jalqabi"
        AppLanguage.ENGLISH -> "Start Tasbih\nCounter"
    }

    fun tasbihBannerCta(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "አሁን ይጀምሩ"
        AppLanguage.ARABIC -> "ابدأ الآن"
        AppLanguage.OROMIC -> "Amma Jalqabi"
        AppLanguage.ENGLISH -> "Get Started"
    }

    fun tasbihSetLabel(lang: AppLanguage, setNumber: Int): String = when (lang) {
        AppLanguage.AMHARIC -> "ዙር፡ $setNumber"
        AppLanguage.ARABIC -> "الجولة: $setNumber"
        AppLanguage.OROMIC -> "Marsaa: $setNumber"
        AppLanguage.ENGLISH -> "Set: $setNumber"
    }

    fun tasbihRangeLabel(lang: AppLanguage, target: Int): String = when {
        target <= 0 -> when (lang) {
            AppLanguage.AMHARIC -> "ገደብ፡ ∞"
            AppLanguage.ARABIC -> "الهدف: ∞"
            AppLanguage.OROMIC -> "Galma: ∞"
            AppLanguage.ENGLISH -> "Range: ∞"
        }
        else -> when (lang) {
            AppLanguage.AMHARIC -> "ገደብ፡ $target"
            AppLanguage.ARABIC -> "الهدف: $target"
            AppLanguage.OROMIC -> "Galma: $target"
            AppLanguage.ENGLISH -> "Range: $target"
        }
    }

    fun tasbihTapHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ለመቁጠር ክበቡን ይጫኑ"
        AppLanguage.ARABIC -> "اضغط على الدائرة للتسبيح"
        AppLanguage.OROMIC -> "Lakkaa'uuf gooba tuqaa"
        AppLanguage.ENGLISH -> "Tap anywhere inside the circle to count"
    }

    fun tasbihReset(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዳግም ጀምር"
        AppLanguage.ARABIC -> "إعادة"
        AppLanguage.OROMIC -> "Haaromsuu"
        AppLanguage.ENGLISH -> "Reset"
    }

    fun asmaulHusnaTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "99 ስሞች"
        AppLanguage.ARABIC -> "أسماء الله الحسنى"
        AppLanguage.OROMIC -> "Maqaalee 99"
        AppLanguage.ENGLISH -> "99 Names"
    }

    fun asmaulHusnaHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የአላህ 99 መልካም ስሞች"
        AppLanguage.ARABIC -> "أسماء الله الحسنى (99)"
        AppLanguage.OROMIC -> "Maqaalee Allaah 99"
        AppLanguage.ENGLISH -> "99 Names of Allah"
    }

    fun asmaulHusnaSearch(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ስም ወይም ትርጉም ፈልግ..."
        AppLanguage.ARABIC -> "ابحث عن اسم أو معنى..."
        AppLanguage.OROMIC -> "Maqaa ykn hiika barbaadi..."
        AppLanguage.ENGLISH -> "Search name or meaning..."
    }

    fun copiedToast(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ተቀድቷል"
        AppLanguage.ARABIC -> "تم النسخ"
        AppLanguage.OROMIC -> "Garagalchameera"
        AppLanguage.ENGLISH -> "Copied"
    }

    fun prayerTimesTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የሶላት ሰዓቶች"
        AppLanguage.ARABIC -> "أوقات الصلاة"
        AppLanguage.OROMIC -> "Yeroo Salaataa"
        AppLanguage.ENGLISH -> "Prayer Times"
    }

    fun prayerRemindersSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ለእያንዳንዱ ሶላት ማስታወሻ ያብሩ ወይም ያጥፉ"
        AppLanguage.ARABIC -> "فعّل أو أوقف التنبيه لكل صلاة"
        AppLanguage.OROMIC -> "Yaadachiisa salaata hundaaf bani ykn cufi"
        AppLanguage.ENGLISH -> "Toggle reminders for each prayer window"
    }

    fun prayerReminderOn(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ማስታወሻ በርቷል"
        AppLanguage.ARABIC -> "التنبيه مفعل"
        AppLanguage.OROMIC -> "Yaadachiisni banameera"
        AppLanguage.ENGLISH -> "Reminder on"
    }

    fun prayerReminderOff(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ማስታወሻ ጠፍቷል"
        AppLanguage.ARABIC -> "التنبيه متوقف"
        AppLanguage.OROMIC -> "Yaadachiisni cufameera"
        AppLanguage.ENGLISH -> "Muted"
    }

    fun countdownUntil(lang: AppLanguage, prayerName: String, delta: String): String = when (lang) {
        AppLanguage.AMHARIC -> "$delta እስከ $prayerName ሶላት"
        AppLanguage.ARABIC -> "$delta حتى صلاة $prayerName"
        AppLanguage.OROMIC -> "$delta hanga salaata $prayerName"
        AppLanguage.ENGLISH -> "$delta until $prayerName"
    }

    fun ramadanCountdownTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "እስከ ረመዳን የቀረው ጊዜ"
        AppLanguage.ARABIC -> "العد التنازلي لرمضان"
        AppLanguage.OROMIC -> "Yeroo hanga Ramadaanaatti Hafe"
        AppLanguage.ENGLISH -> "Time until Ramadan"
    }

    fun daysShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ቀን"
        AppLanguage.ARABIC -> "يوم"
        AppLanguage.OROMIC -> "Guyyaa"
        AppLanguage.ENGLISH -> "Days"
    }

    fun hoursShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ሰዓት"
        AppLanguage.ARABIC -> "ساعة"
        AppLanguage.OROMIC -> "Sa'aatii"
        AppLanguage.ENGLISH -> "Hours"
    }

    fun minutesShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ደቂቃ"
        AppLanguage.ARABIC -> "دقيقة"
        AppLanguage.OROMIC -> "Daqiiqaa"
        AppLanguage.ENGLISH -> "Minutes"
    }

    fun secondsShort(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ሰከንድ"
        AppLanguage.ARABIC -> "ثانية"
        AppLanguage.OROMIC -> "Sekondii"
        AppLanguage.ENGLISH -> "Seconds"
    }

    fun duaTabMain(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "ዋና"
        AppLanguage.ARABIC -> "الرئيسية"
        AppLanguage.OROMIC -> "Ijaa"
        AppLanguage.ENGLISH -> "Main"
    }

    fun duaTabSaved(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "የተቀመጡ"
        AppLanguage.ARABIC -> "المحفوظة"
        AppLanguage.OROMIC -> "Kuufaman"
        AppLanguage.ENGLISH -> "Saved"
    }

    fun duaNoSavedHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> "እዚህ ለማግኘት የሚፈልጉትን ዱዓ በልብ/ዕልባት ምልክት ያስቀምጡ።"
        AppLanguage.ARABIC -> "احفظ الأدعية المفضلة لتظهر هنا بسرعة."
        AppLanguage.OROMIC -> "Du'aa'iiwwan filattan asitti arguuf mallatteessaa."
        AppLanguage.ENGLISH -> "Save your favorite duas to revisit them quickly here."
    }

    fun prayerWordLabel(lang: AppLanguage, key: String): String = when (key) {
        "FAJR" -> when (lang) {
            AppLanguage.AMHARIC -> "ፈጅር"
            AppLanguage.ARABIC -> "الفجر"
            AppLanguage.OROMIC -> "Fajrii"
            AppLanguage.ENGLISH -> "Fajr"
        }
        "SUNRISE" -> when (lang) {
            AppLanguage.AMHARIC -> "ፀሐይ መውጫ"
            AppLanguage.ARABIC -> "الشروق"
            AppLanguage.OROMIC -> "Baha Aduu"
            AppLanguage.ENGLISH -> "Sunrise"
        }
        "DHUHR" -> when (lang) {
            AppLanguage.AMHARIC -> "ዙህር"
            AppLanguage.ARABIC -> "الظهر"
            AppLanguage.OROMIC -> "Zuhrii"
            AppLanguage.ENGLISH -> "Dhuhr"
        }
        "ASR" -> when (lang) {
            AppLanguage.AMHARIC -> "ዓስር"
            AppLanguage.ARABIC -> "العصر"
            AppLanguage.OROMIC -> "Asrii"
            AppLanguage.ENGLISH -> "Asr"
        }
        "MAGHRIB" -> when (lang) {
            AppLanguage.AMHARIC -> "መግሪብ"
            AppLanguage.ARABIC -> "المغرب"
            AppLanguage.OROMIC -> "Magrib"
            AppLanguage.ENGLISH -> "Maghrib"
        }
        else -> when (lang) {
            AppLanguage.AMHARIC -> "ዒሻእ"
            AppLanguage.ARABIC -> "العشاء"
            AppLanguage.OROMIC -> "Ishaa'ii"
            AppLanguage.ENGLISH -> "Isha"
        }
    }
}
