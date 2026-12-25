package com.example.data

import com.example.model.AppLanguage

enum class DuaCategory(
    val id: String,
    val titleEn: String,
    val titleAm: String,
    val titleAr: String,
    val titleOm: String,
    val bgColorHex: Long,
    val accentHex: Long
) {
    MORNING_EVENING("morning_evening", "Morning & Evening", "ጠዋት እና ማታ", "أذكار الصباح والمساء", "Ganamaa fi Galgala", 0xFF1EC8A5, 0xFF0A6857),
    SALAH("salah", "Salah", "ሶላት", "الصلاة", "Salaata", 0xFF9F84FF, 0xFF4A2BC2),
    HOME_FAMILY("home_family", "Home & Family", "ቤት እና ቤተሰብ", "المنزل والأسرة", "Mana fi Maatii", 0xFF66B36F, 0xFF1D5E29),
    FOOD_DRINK("food_drink", "Food & Drink", "ምግብ እና መጠጥ", "الطعام والشراب", "Nyaata fi Dhugaatii", 0xFFFAD7C8, 0xFFA24B2A),
    GOOD_ETIQUETTE("good_etiquette", "Good Etiquette", "መልካም ስነ-ምግባር", "الآداب والأخلاق", "Naamusa Gaarii", 0xFF28B5FF, 0xFF005B8F),
    PRAISING_ALLAH("praising_allah", "Praising Allah", "አላህን ማወደስ", "التسبيح والحمد", "Allaah Faarsuu", 0xFF8300FF, 0xFFFFFFFF),
    TRAVEL("travel", "Travel", "ጉዞ", "السفر", "Imala", 0xFFDDE1E9, 0xFF455164),
    JOY_DISTRESS("joy_distress", "Joy & Distress", "ደስታ እና ጭንቀት", "الفرح والهم", "Gammachuu fi Dhiphina", 0xFFF5D10D, 0xFF544300),
    NATURE("nature", "Nature", "ተፈጥሮ", "الطبيعة والطقس", "Uumama", 0xFF2CC5E5, 0xFF044454),
    SICKNESS_DEATH("sickness_death", "Sickness & Death", "ህመም እና ሞት", "المرض والموت", "Dhukkuba fi Du'a", 0xFFFF2F5E, 0xFFFFFFFF),
    HAJJ_UMRAH("hajj_umrah", "Hajj & Umrah", "ሐጅ እና ዑምራ", "الحج والعمرة", "Hajjii fi Umraa", 0xFFBDA47D, 0xFF181410);

    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AMHARIC -> titleAm
        AppLanguage.ARABIC -> titleAr
        AppLanguage.OROMIC -> titleOm
        AppLanguage.ENGLISH -> titleEn
    }
}

data class DuaItem(
    val id: String,
    val category: DuaCategory,
    val titleEn: String,
    val titleAm: String,
    val arabic: String,
    val transliteration: String,
    val meaningEn: String,
    val meaningAm: String,
    val reference: String,
    val targetCount: Int = 1
) {
    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.AMHARIC) titleAm else titleEn

    fun localizedMeaning(lang: AppLanguage): String =
        if (lang == AppLanguage.AMHARIC) meaningAm else meaningEn
}

/**
 * Curated authentic Hisnul Muslim (Fortress of the Muslim) supplications and dhikr
 * organized into all 11 categories with Amharic & English meanings.
 */
object DuaDhikrCatalog {

    val items: List<DuaItem> = listOf(
        // Morning & Evening
        DuaItem(
            id = "me_1",
            category = DuaCategory.MORNING_EVENING,
            titleEn = "Ayatul Kursi (Protection)",
            titleAm = "አያቱል ኩርሲይ (መጠበቂያ)",
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ",
            transliteration = "Allahu la ilaha illa Huwal-Hayyul-Qayyum. La ta'khudhuhu sinatun wa la nawm...",
            meaningEn = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep.",
            meaningAm = "አላህ ከእርሱ በቀር ሌላ አምላክ የለም። ሕያው ራሱን ቻይ ነው። እንቅልፍም ሆነ ማንጎላጀት አይይዘውም።",
            reference = "Surah Al-Baqarah 2:255",
            targetCount = 1
        ),
        DuaItem(
            id = "me_2",
            category = DuaCategory.MORNING_EVENING,
            titleEn = "Sayyidul Istighfar",
            titleAm = "ሰይዱል ኢስቲግፋር (የምሕረት አለቃ)",
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ",
            transliteration = "Allahumma Anta Rabbi la ilaha illa Anta, khalaqtani wa ana 'abduka, wa ana 'ala 'ahdika wa wa'dika mastata'tu...",
            meaningEn = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant, abiding to Your covenant as best I can.",
            meaningAm = "አላህ ሆይ! አንተ ጌታዬ ነህ፣ ካንተ በቀር በእውነት የሚመለክ የለም። ፈጥረኸኛል እኔም ባሪያህ ነኝ፣ በቻልኩት መጠን በቃል ኪዳንህ ላይ ነኝ።",
            reference = "Sahih al-Bukhari 6306",
            targetCount = 1
        ),
        DuaItem(
            id = "me_3",
            category = DuaCategory.MORNING_EVENING,
            titleEn = "Contentment with Islam",
            titleAm = "በኢስላም መውደድ",
            arabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            transliteration = "Raditu billahi Rabban, wa bil-Islami dinan, wa bi-Muhammadin (sallallahu 'alayhi wa sallam) nabiyyan.",
            meaningEn = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (peace be upon him) as my Prophet.",
            meaningAm = "አላህን ጌታዬ፣ ኢስላምን ሃይማኖቴ፣ ሙሐመድን (ሰ.ዐ.ወ) ነብዬ አድርጌ ወድጃለሁ።",
            reference = "Abu Dawud 5072",
            targetCount = 3
        ),
        DuaItem(
            id = "me_4",
            category = DuaCategory.MORNING_EVENING,
            titleEn = "Protection from Harm",
            titleAm = "ከክፉ ነገር መጠበቂያ",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa Huwas-Sami'ul-'Alim.",
            meaningEn = "In the name of Allah, with whose name nothing can harm on earth or in the heavens; He is the All-Hearing, All-Knowing.",
            meaningAm = "በስሙ ምድርም ሰማይም ውስጥ ምንም የማይጎዳ በሆነው የአላህ ስም እጀምራለሁ፤ እርሱም ሰሚና ዐዋቂ ነው።",
            reference = "Tirmidhi 3388",
            targetCount = 3
        ),

        // Salah
        DuaItem(
            id = "sl_1",
            category = DuaCategory.SALAH,
            titleEn = "After Salam (Astaghfirullah)",
            titleAm = "ከሶላት ሰላምታ በኋላ",
            arabic = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Astaghfirullah (3x). Allahumma Antas-Salam wa minkas-salam, tabarakta ya Dhal-Jalali wal-Ikram.",
            meaningEn = "I seek Allah's forgiveness (3x). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
            meaningAm = "አላህን ምሕረት እጠይቃለሁ (3 ጊዜ)። አላህ ሆይ! አንተ ሰላም ነህ ሰላምም ካንተ ነው፤ የክብርና የልዕልና ባለቤት ሆይ ተባርከሃል።",
            reference = "Sahih Muslim 591",
            targetCount = 3
        ),
        DuaItem(
            id = "sl_2",
            category = DuaCategory.SALAH,
            titleEn = "Tasbih Fatimah After Salah",
            titleAm = "ከሶላት በኋላ ተስቢሕ",
            arabic = "سُبْحَانَ اللَّهِ (٣٣) الْحَمْدُ لِلَّهِ (٣٣) اللَّهُ أَكْبَرُ (٣٣)",
            transliteration = "SubhanAllah (33x), Alhamdulillah (33x), Allahu Akbar (33x).",
            meaningEn = "Glory be to Allah (33x), All praise is due to Allah (33x), Allah is the Greatest (33x).",
            meaningAm = "ሱብሐነላህ (33)፣ አልሐምዱሊላህ (33)፣ አላሁ አክበር (33)።",
            reference = "Sahih Muslim 597",
            targetCount = 33
        ),
        DuaItem(
            id = "sl_3",
            category = DuaCategory.SALAH,
            titleEn = "Seeking Help in Worship",
            titleAm = "ለዚክርና ለምስጋና እገዛ መጠየቅ",
            arabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allahumma a'inni 'ala dhikrika wa shukrika wa husni 'ibadatik.",
            meaningEn = "O Allah, help me to remember You, give thanks to You, and worship You in the best manner.",
            meaningAm = "አላህ ሆይ! አንተን በማስታወስ፣ በማመስገን እና በመልካም መንገድ በማምለክ ላይ እርዳኝ።",
            reference = "Abu Dawud 1522",
            targetCount = 1
        ),

        // Home & Family
        DuaItem(
            id = "hf_1",
            category = DuaCategory.HOME_FAMILY,
            titleEn = "Leaving the Home",
            titleAm = "ከቤት ሲወጡ የሚባል ዱዓ",
            arabic = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Bismillah, tawakkaltu 'alallah, wa la hawla wa la quwwata illa billah.",
            meaningEn = "In the name of Allah, I place my trust in Allah, and there is no might nor power except with Allah.",
            meaningAm = "በአላህ ስም፣ በአላህ ላይ ተመካሁ፤ ብልሃትም ኃይልም በአላህ እንጂ የለም።",
            reference = "Tirmidhi 3426",
            targetCount = 1
        ),
        DuaItem(
            id = "hf_2",
            category = DuaCategory.HOME_FAMILY,
            titleEn = "Dua for Parents",
            titleAm = "ለወላጆች የሚደረግ ዱዓ",
            arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-hamhuma kama rabbayani saghira.",
            meaningEn = "My Lord, have mercy upon them both as they brought me up when I was small.",
            meaningAm = "ጌታዬ ሆይ! በሕፃንነቴ እንዳሳደጉኝ ሁሉ እዘንላቸው።",
            reference = "Surah Al-Isra 17:24",
            targetCount = 1
        ),
        DuaItem(
            id = "hf_3",
            category = DuaCategory.HOME_FAMILY,
            titleEn = "Dua for Righteous Family",
            titleAm = "ለመልካም ቤተሰብ ዱዓ",
            arabic = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            transliteration = "Rabbana hab lana min azwajina wa dhurriyyatina qurrata a'yunin waj'alna lil-muttaqina imama.",
            meaningEn = "Our Lord, grant us from among our spouses and offspring comfort to our eyes, and make us leaders for the righteous.",
            meaningAm = "ጌታችን ሆይ! ከሚስቶቻችንና ከዘሮቻችን የዓይን መርጊያን ስጠን፤ ለፈራህያንም መሪ አድርገን።",
            reference = "Surah Al-Furqan 25:74",
            targetCount = 1
        ),

        // Food & Drink
        DuaItem(
            id = "fd_1",
            category = DuaCategory.FOOD_DRINK,
            titleEn = "Before Eating",
            titleAm = "ምግብ ከመመገብ በፊት",
            arabic = "بِسْمِ اللَّهِ",
            transliteration = "Bismillah. (If forgotten: Bismillahi fi awwalihi wa akhirih.)",
            meaningEn = "In the name of Allah.",
            meaningAm = "በአላህ ስም (ከተረሳ፡ ቢስሚላሂ ፊ አወሊሂ ወአኺሪሂ)።",
            reference = "Sahih al-Bukhari 5376",
            targetCount = 1
        ),
        DuaItem(
            id = "fd_2",
            category = DuaCategory.FOOD_DRINK,
            titleEn = "After Eating",
            titleAm = "ምግብ ከተመገቡ በኋላ",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَٰذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            transliteration = "Alhamdulillahil-ladhi at'amani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah.",
            meaningEn = "All praise is due to Allah who fed me this and provided it for me without any might or power from myself.",
            meaningAm = "ይህንን ያበላኝ እና ያለ እኔ ብልሃትና ኃይል የሰጠኝ አላህ ምስጋና ይገባው።",
            reference = "Abu Dawud 4023",
            targetCount = 1
        ),

        // Good Etiquette
        DuaItem(
            id = "ge_1",
            category = DuaCategory.GOOD_ETIQUETTE,
            titleEn = "Seeking Beneficial Knowledge",
            titleAm = "ጠቃሚ እውቀት መጠየቅ",
            arabic = "رَّبِّ زِدْنِي عِلْمًا",
            transliteration = "Rabbi zidni 'ilma.",
            meaningEn = "My Lord, increase me in knowledge.",
            meaningAm = "ጌታዬ ሆይ! ዕውቀትን ጨምርልኝ።",
            reference = "Surah Ta-Ha 20:114",
            targetCount = 1
        ),
        DuaItem(
            id = "ge_2",
            category = DuaCategory.GOOD_ETIQUETTE,
            titleEn = "Entering the Masjid",
            titleAm = "መስጂድ ሲገቡ",
            arabic = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            transliteration = "Allahummaf-tah li abwaba rahmatik.",
            meaningEn = "O Allah, open for me the gates of Your mercy.",
            meaningAm = "አላህ ሆይ! የእዝነትህን በሮች ክፈትልኝ።",
            reference = "Sahih Muslim 713",
            targetCount = 1
        ),

        // Praising Allah
        DuaItem(
            id = "pa_1",
            category = DuaCategory.PRAISING_ALLAH,
            titleEn = "SubhanAllahi wa Bihamdihi",
            titleAm = "ሱብሐነላሂ ወቢሐምዲሂ",
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            transliteration = "SubhanAllahi wa bihamdihi.",
            meaningEn = "Glory be to Allah and praise Him.",
            meaningAm = "አላህ ጥራት ይገባው ምስጋናም ለእርሱ ነው።",
            reference = "Sahih al-Bukhari 6405",
            targetCount = 100
        ),
        DuaItem(
            id = "pa_2",
            category = DuaCategory.PRAISING_ALLAH,
            titleEn = "La ilaha illallah",
            titleAm = "ላ ኢላሀ ኢለላህ",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "La ilaha illallahu wahdahu la sharika lahu, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in Qadir.",
            meaningEn = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            meaningAm = "ከአላህ በቀር በእውነት የሚመለክ የለም፣ ብቸኛ ነው አጋርም የለውም። ንግሥናና ምስጋና ለእርሱ ነው፣ እርሱም በነገሩ ሁሉ ላይ ቻይ ነው።",
            reference = "Sahih al-Bukhari 6403",
            targetCount = 10
        ),

        // Travel
        DuaItem(
            id = "tr_1",
            category = DuaCategory.TRAVEL,
            titleEn = "Dua for Traveling",
            titleAm = "የጉዞ ዱዓ",
            arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَىٰ رَبِّنَا لَمُنقَلِبُونَ",
            transliteration = "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun.",
            meaningEn = "Glory to Him who has subjected this to us, and we could never have had it by our efforts. Surely to our Lord we shall return.",
            meaningAm = "ያ ይህንን ለእኛ የገራልን ጥራት ይገባው፤ እኛም የምንችለው አልነበርንም። እኛም ወደ ጌታችን ተመላሾች ነን።",
            reference = "Surah Az-Zukhruf 43:13–14",
            targetCount = 1
        ),

        // Joy & Distress
        DuaItem(
            id = "jd_1",
            category = DuaCategory.JOY_DISTRESS,
            titleEn = "Dua of Prophet Yunus (Relief)",
            titleAm = "የነብዩ ዩኑስ ዱዓ (ከጭንቀት መውጫ)",
            arabic = "لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
            transliteration = "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin.",
            meaningEn = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
            meaningAm = "ካንተ በቀር አምላክ የለም፣ ጥራት ይገባህ! እኔ ከበዳዮች ነበርኩ።",
            reference = "Surah Al-Anbiya 21:87",
            targetCount = 3
        ),
        DuaItem(
            id = "jd_2",
            category = DuaCategory.JOY_DISTRESS,
            titleEn = "Seeking Ease in Affairs",
            titleAm = "ጉዳዮችን ለማቅለል",
            arabic = "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا",
            transliteration = "Allahumma la sahla illa ma ja'altahu sahlan, wa Anta taj'alul-hazna idha shi'ta sahla.",
            meaningEn = "O Allah, there is no ease except in that which You have made easy, and You make the difficulty easy if You wish.",
            meaningAm = "አላህ ሆይ! አንተ ቀላል ያደረከው እንጂ ቀላል የለም፤ አንተ ከፈለክ ከባዱንም ቀላል ታደርጋለህ።",
            reference = "Sahih Ibn Hibban 974",
            targetCount = 1
        ),

        // Nature
        DuaItem(
            id = "nt_1",
            category = DuaCategory.NATURE,
            titleEn = "When It Rains",
            titleAm = "ዝናብ ሲዘንብ",
            arabic = "اللَّهُمَّ صَيِّبًا نَافِعًا",
            transliteration = "Allahumma sayyiban nafi'a.",
            meaningEn = "O Allah, make it a beneficial downpour.",
            meaningAm = "አላህ ሆይ! ጠቃሚ ዝናብ አድርገው።",
            reference = "Sahih al-Bukhari 1032",
            targetCount = 1
        ),

        // Sickness & Death
        DuaItem(
            id = "sd_1",
            category = DuaCategory.SICKNESS_DEATH,
            titleEn = "Visiting the Sick (Healing)",
            titleAm = "ለታመመ ሰው ፈውስ መጠየቅ",
            arabic = "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ",
            transliteration = "Allahumma Rabban-nas adhhibil-ba's, ishfi wa Antash-Shafi, la shifa'a illa shifa'uk.",
            meaningEn = "O Allah, Lord of mankind, remove the hardship and heal; You are the Healer, and there is no healing except Your healing.",
            meaningAm = "አላህ ሆይ! የሰዎች ጌታ፣ ሕመሙን አስወግድ፣ ፈውስንም ስጥ፤ ካንተ ፈውስ በቀር ፈውስ የለም።",
            reference = "Sahih al-Bukhari 5675",
            targetCount = 3
        ),

        // Hajj & Umrah
        DuaItem(
            id = "hu_1",
            category = DuaCategory.HAJJ_UMRAH,
            titleEn = "The Talbiyah",
            titleAm = "ተልቢያ",
            arabic = "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ",
            transliteration = "Labbayk Allahumma labbayk, labbayka la sharika laka labbayk. Innal-hamda wan-ni'mata laka wal-mulk, la sharika lak.",
            meaningEn = "Here I am, O Allah, here I am. You have no partner, here I am. Surely all praise, blessings, and sovereignty belong to You.",
            meaningAm = "አላህ ሆይ! አቤት! አጋር የሌለህ ሆይ አቤት! ምስጋና፣ ጸጋ እና ንግሥና ሁሉ ያንተ ነው፤ አጋር የለህም።",
            reference = "Sahih al-Bukhari 1549",
            targetCount = 3
        )
    )

    fun itemsForCategory(category: DuaCategory): List<DuaItem> =
        items.filter { it.category == category }

    fun search(query: String): List<DuaItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return items
        return items.filter {
            it.titleEn.lowercase().contains(q) ||
                it.titleAm.lowercase().contains(q) ||
                it.meaningEn.lowercase().contains(q) ||
                it.meaningAm.lowercase().contains(q) ||
                it.transliteration.lowercase().contains(q) ||
                it.arabic.contains(q) ||
                it.category.titleEn.lowercase().contains(q) ||
                it.category.titleAm.lowercase().contains(q)
        }
    }
}
