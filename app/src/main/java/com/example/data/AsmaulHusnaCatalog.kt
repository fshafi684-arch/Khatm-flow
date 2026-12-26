package com.example.data

import com.example.model.AppLanguage

data class AllahName(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val meaningEn: String,
    val meaningAm: String
) {
    fun localizedMeaning(lang: AppLanguage): String =
        if (lang == AppLanguage.AMHARIC) meaningAm else meaningEn
}

/**
 * Complete offline catalog of the 99 Beautiful Names of Allah (Asmaul Husna)
 * with Arabic script, transliteration, Amharic, and English meanings.
 */
object AsmaulHusnaCatalog {

    val names: List<AllahName> = listOf(
        AllahName(1, "الرَّحْمَٰنُ", "Ar-Rahman", "The Entirely Merciful", "እጅግ በጣም ሩኅሩኅ"),
        AllahName(2, "الرَّحِيمُ", "Ar-Rahim", "The Especially Merciful", "ሁሌም አዛኝ"),
        AllahName(3, "الْمَلِكُ", "Al-Malik", "The Sovereign King", "ሁሉን ገዥ ንጉሥ"),
        AllahName(4, "الْقُدُّوسُ", "Al-Quddus", "The Pure One", "ከጉድለት ሁሉ የጠራ"),
        AllahName(5, "السَّلَامُ", "As-Salam", "The Source of Peace", "የሰላም ምንጭ"),
        AllahName(6, "الْمُؤْمِنُ", "Al-Mu'min", "The Granter of Security", "ጸጥታና እምነት ሰጪ"),
        AllahName(7, "الْمُهَيْمِنُ", "Al-Muhaymin", "The Guardian", "ሁሉን ተቆጣጣሪ"),
        AllahName(8, "الْعَزِيزُ", "Al-Aziz", "The Almighty", "ሁሉን አሸናፊ"),
        AllahName(9, "الْجَبَّارُ", "Al-Jabbar", "The Compeller", "ኃያል አስተካካይ"),
        AllahName(10, "الْمُتَكَبِّرُ", "Al-Mutakabbir", "The Supreme", "የታላቅነት ባለቤት"),
        AllahName(11, "الْخَالِقُ", "Al-Khaliq", "The Creator", "ፈጣሪ"),
        AllahName(12, "الْبَارِئُ", "Al-Bari", "The Originator", "ከምንም አስገኚ"),
        AllahName(13, "الْمُصَوِّرُ", "Al-Musawwir", "The Fashioner", "ቅርጽ ሰጪ"),
        AllahName(14, "الْغَفَّارُ", "Al-Ghaffar", "The Perpetual Forgiver", "ብዙ መሐሪ"),
        AllahName(15, "الْقَهَّارُ", "Al-Qahhar", "The Subduer", "ሁሉን የሚያሸንፍ"),
        AllahName(16, "الْوَهَّابُ", "Al-Wahhab", "The Bestower", "ለጋስ ሰጪ"),
        AllahName(17, "الرَّزَّاقُ", "Ar-Razzaq", "The Provider", "ሲሳይ ሰጪ"),
        AllahName(18, "الْفَتَّاحُ", "Al-Fattah", "The Opener", "የበጎ ነገር ከፋች"),
        AllahName(19, "الْعَلِيمُ", "Al-Alim", "The All-Knowing", "ሁሉን ዐዋቂ"),
        AllahName(20, "الْقَابِضُ", "Al-Qabid", "The Withholder", "የሚጨብጥ / የሚከለክል"),
        AllahName(21, "الْبَاسِطُ", "Al-Basit", "The Extender", "የሚዘረጋ / የሚያሰፋ"),
        AllahName(22, "الْخَافِضُ", "Al-Khafid", "The Abaser", "ዝቅ የሚያደርግ"),
        AllahName(23, "الرَّافِعُ", "Ar-Rafi", "The Exalter", "ከፍ የሚያደርግ"),
        AllahName(24, "الْمُعِزُّ", "Al-Mu'izz", "The Honorer", "ክብር ሰጪ"),
        AllahName(25, "الْمُذِلُّ", "Al-Mudhill", "The Dishonorer", "የሚያዋርድ"),
        AllahName(26, "السَّمِيعُ", "As-Sami", "The All-Hearing", "ሁሉን ሰሚ"),
        AllahName(27, "الْبَصِيرُ", "Al-Basir", "The All-Seeing", "ሁሉን ተመልካች"),
        AllahName(28, "الْحَكَمُ", "Al-Hakam", "The Judge", "ትክክለኛ ዳኛ"),
        AllahName(29, "الْعَدْلُ", "Al-Adl", "The Utterly Just", "ፍትሐዊ"),
        AllahName(30, "اللَّطِيفُ", "Al-Latif", "The Subtle One", "እጅግ ለስላሳና ዐዋቂ"),
        AllahName(31, "الْخَبِيرُ", "Al-Khabir", "The All-Aware", "ውስጡን ሁሉ ዐዋቂ"),
        AllahName(32, "الْحَلِيمُ", "Al-Halim", "The Forbearing", "ታጋሽ"),
        AllahName(33, "الْعَظِيمُ", "Al-Azim", "The Magnificent", "እጅግ ታላቅ"),
        AllahName(34, "الْغَفُورُ", "Al-Ghafur", "The Forgiving", "መሐሪ"),
        AllahName(35, "الشَّكُورُ", "Ash-Shakur", "The Appreciative", "አመስጋኝና ተመላሽ"),
        AllahName(36, "الْعَلِيُّ", "Al-Aliyy", "The Most High", "ልዑል"),
        AllahName(37, "الْكَبِيرُ", "Al-Kabir", "The Most Great", "ታላቅ"),
        AllahName(38, "الْحَفِيظُ", "Al-Hafiz", "The Preserver", "ጠባቂ"),
        AllahName(39, "الْمُقِيتُ", "Al-Muqit", "The Sustainer", "መጋቢና ኃያል"),
        AllahName(40, "الْحَسِيبُ", "Al-Hasib", "The Reckoner", "ተመራማሪና በቂ"),
        AllahName(41, "الْجَلِيلُ", "Al-Jalil", "The Majestic", "የግርማ ባለቤት"),
        AllahName(42, "الْكَرِيمُ", "Al-Karim", "The Most Generous", "ቸር"),
        AllahName(43, "الرَّقِيبُ", "Ar-Raqib", "The Watchful", "ተጠባባቂ"),
        AllahName(44, "الْمُجِيبُ", "Al-Mujib", "The Responsive", "ጸሎትን ተቀባይ"),
        AllahName(45, "الْوَاسِعُ", "Al-Wasi", "The All-Encompassing", "ችሎታው ሰፊ"),
        AllahName(46, "الْحَكِيمُ", "Al-Hakim", "The All-Wise", "ጥበበኛ"),
        AllahName(47, "الْوَدُودُ", "Al-Wadud", "The Most Loving", "እጅግ አፍቃሪ"),
        AllahName(48, "الْمَجِيدُ", "Al-Majid", "The Glorious", "የተከበረ"),
        AllahName(49, "الْبَاعِثُ", "Al-Ba'ith", "The Resurrector", "ቀስቃሽ"),
        AllahName(50, "الشَّهِيدُ", "Ash-Shahid", "The Witness", "ምስክር"),
        AllahName(51, "الْحَقُّ", "Al-Haqq", "The Truth", "እውነተኛ"),
        AllahName(52, "الْوَكِيلُ", "Al-Wakil", "The Trustee", "መመኪያ"),
        AllahName(53, "الْقَوِيُّ", "Al-Qawiyy", "The All-Strong", "ብርቱ"),
        AllahName(54, "الْمَتِينُ", "Al-Matin", "The Firm", "ጽኑ"),
        AllahName(55, "الْوَلِيُّ", "Al-Waliyy", "The Protecting Associate", "ረዳትና ወዳጅ"),
        AllahName(56, "الْحَمِيدُ", "Al-Hamid", "The Praiseworthy", "ምስጉን"),
        AllahName(57, "الْمُحْصِي", "Al-Muhsi", "The All-Enumerating", "ሁሉን ቆጣሪ"),
        AllahName(58, "الْمُبْدِئُ", "Al-Mubdi", "The Originator", "መጀመሪያ አስገኚ"),
        AllahName(59, "الْمُعِيدُ", "Al-Mu'id", "The Restorer", "መላሽ"),
        AllahName(60, "الْمُحْيِي", "Al-Muhyi", "The Giver of Life", "ሕያው አድራጊ"),
        AllahName(61, "الْمُمِيتُ", "Al-Mumit", "The Bringer of Death", "ገዳይ"),
        AllahName(62, "الْحَيُّ", "Al-Hayy", "The Ever-Living", "ዘላለም ሕያው"),
        AllahName(63, "الْقَيُّومُ", "Al-Qayyum", "The Sustainer", "ራሱን ቻይ"),
        AllahName(64, "الْوَاجِدُ", "Al-Wajid", "The Perceiver", "ሀብታም / አግኚ"),
        AllahName(65, "الْمَاجِدُ", "Al-Majid", "The Illustrious", "ታላቅና ክቡር"),
        AllahName(66, "الْوَاحِدُ", "Al-Wahid", "The One", "አንድ"),
        AllahName(67, "الْأَحَدُ", "Al-Ahad", "The Unique", "ብቸኛ"),
        AllahName(68, "الصَّمَدُ", "As-Samad", "The Eternal Refuge", "ሁሉ የሚጠጋበት"),
        AllahName(69, "الْقَادِرُ", "Al-Qadir", "The Capable", "ሁሉን ቻይ"),
        AllahName(70, "الْمُقْتَدِرُ", "Al-Muqtadir", "The Omnipotent", "ፍጹም ኃያል"),
        AllahName(71, "الْمُقَدِّمُ", "Al-Muqaddim", "The Expediter", "አስቀዳሚ"),
        AllahName(72, "الْمُؤَخِّرُ", "Al-Mu'akhkhir", "The Delayer", "አዘግዪ"),
        AllahName(73, "الْأَوَّلُ", "Al-Awwal", "The First", "መጀመሪያ"),
        AllahName(74, "الْآخِرُ", "Al-Akhir", "The Last", "መጨረሻ"),
        AllahName(75, "الظَّاهِرُ", "Az-Zahir", "The Manifest", "ግልጽ"),
        AllahName(76, "الْبَاطِنُ", "Al-Batin", "The Hidden", "ስውር"),
        AllahName(77, "الْوَالِي", "Al-Wali", "The Governor", "አስተዳዳሪ"),
        AllahName(78, "الْمُتَعَالِي", "Al-Muta'ali", "The Self-Exalted", "እጅግ ከፍ ያለ"),
        AllahName(79, "الْبَرُّ", "Al-Barr", "The Source of Goodness", "በጎ አድራጊ"),
        AllahName(80, "التَّوَّابُ", "At-Tawwab", "The Accepter of Repentance", "ንስሐን ተቀባይ"),
        AllahName(81, "الْمُنْتَقِمُ", "Al-Muntaqim", "The Avenger", "ተበቃይ"),
        AllahName(82, "الْعَفُوُّ", "Al-Afuww", "The Pardoner", "ይቅር ባይ"),
        AllahName(83, "الرَّءُوفُ", "Ar-Ra'uf", "The Most Kind", "እጅግ አዛኝ"),
        AllahName(84, "مَالِكُ الْمُلْكِ", "Malik-ul-Mulk", "Master of the Kingdom", "የንግሥና ባለቤት"),
        AllahName(85, "ذُو الْجَلَالِ وَالْإِكْرَامِ", "Dhul-Jalali wal-Ikram", "Possessor of Majesty & Honor", "የክብርና የግርማ ባለቤት"),
        AllahName(86, "الْمُقْسِطُ", "Al-Muqsit", "The Equitable", "ፍትሐዊ ፈራጅ"),
        AllahName(87, "الْجَامِعُ", "Al-Jami", "The Gatherer", "ሰብሳቢ"),
        AllahName(88, "الْغَنِيُّ", "Al-Ghaniyy", "The Self-Sufficient", "ሀብታም / ራሱን የቻለ"),
        AllahName(89, "الْمُغْنِي", "Al-Mughni", "The Enricher", "አበልጻጊ"),
        AllahName(90, "الْمَانِعُ", "Al-Mani", "The Withholder", "ከልካይ"),
        AllahName(91, "الضَّارُّ", "Ad-Darr", "The Distresser", "ጉዳትን የሚወስን"),
        AllahName(92, "النَّافِعُ", "An-Nafi", "The Propitious", "ጠቃሚ"),
        AllahName(93, "النُّورُ", "An-Nur", "The Light", "ብርሃን"),
        AllahName(94, "الْهَادِي", "Al-Hadi", "The Guide", "መሪ"),
        AllahName(95, "الْبَدِيعُ", "Al-Badi", "The Incomparable Originator", "አስደናቂ ፈጣሪ"),
        AllahName(96, "الْبَاقِي", "Al-Baqi", "The Everlasting", "ዘላለማዊ"),
        AllahName(97, "الْوَارِثُ", "Al-Warith", "The Inheritor", "ወራሽ"),
        AllahName(98, "الرَّشِيدُ", "Ar-Rashid", "The Guide to the Right Path", "ቅን መሪ"),
        AllahName(99, "الصَّبُورُ", "As-Sabur", "The Patient", "እጅግ ታጋሽ")
    )

    fun filter(query: String): List<AllahName> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return names
        return names.filter {
            it.number.toString() == trimmed ||
                it.arabic.contains(trimmed) ||
                it.transliteration.contains(trimmed, ignoreCase = true) ||
                it.meaningEn.contains(trimmed, ignoreCase = true) ||
                it.meaningAm.contains(trimmed, ignoreCase = true)
        }
    }
}
