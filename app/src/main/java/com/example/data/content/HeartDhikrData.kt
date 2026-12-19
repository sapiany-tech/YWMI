package com.example.data.content

data class HeartDhikrItem(
    val id: String,
    val title: String,
    val text: String,
    val source: String
)

object HeartDhikrData {
    val items: List<HeartDhikrItem> = listOf(
        HeartDhikrItem(
            id = "salawat",
            title = "الصلاة على النبي ﷺ",
            text = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            source = "صحيح مسلم (408)"
        ),
        HeartDhikrItem(
            id = "istighfar",
            title = "أستغفر الله وأتوب إليه",
            text = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
            source = "صحيح البخاري (6307)"
        ),
        HeartDhikrItem(
            id = "subhanallah",
            title = "سبحان الله وبحمده",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            source = "متفق عليه: البخاري (6406) ومسلم (2694)"
        ),
        HeartDhikrItem(
            id = "tahlil",
            title = "لا إله إلا الله",
            text = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            source = "متفق عليه: البخاري (3293) ومسلم (2691)"
        ),
        HeartDhikrItem(
            id = "hawqala",
            title = "لا حول ولا قوة إلا بالله",
            text = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            source = "متفق عليه: البخاري (4205) ومسلم (2704)"
        ),
        HeartDhikrItem(
            id = "baqiyat",
            title = "سبحان الله والحمد لله والله أكبر",
            text = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَٰهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
            source = "صحيح مسلم (2137)"
        ),
        HeartDhikrItem(
            id = "hasbi",
            title = "حسبي الله ونعم الوكيل",
            text = "حَسْبِيَ اللَّهُ وَنِعْمَ الْوَكِيلُ",
            source = "سورة آل عمران: 173 • صحيح البخاري (4563)"
        ),
        HeartDhikrItem(
            id = "hayyu",
            title = "يا حي يا قيوم",
            text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ",
            source = "النسائي والحاكم وصححه الألباني"
        ),
        HeartDhikrItem(
            id = "aenni",
            title = "اللهم أعني على ذكرك",
            text = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            source = "أبو داود (1522) وصححه الألباني"
        ),
        HeartDhikrItem(
            id = "tasbih_count",
            title = "سبحان الله عدد خلقه",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
            source = "صحيح مسلم (2726)"
        ),
        HeartDhikrItem(
            id = "yunus",
            title = "دعاء ذي النون",
            text = "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            source = "سورة الأنبياء: 87 • الترمذي (3505)"
        ),
        HeartDhikrItem(
            id = "raditu",
            title = "رضيت بالله رباً",
            text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا",
            source = "أبو داود (5072) وصححه الألباني"
        )
    )

    val defaultEnabledCsv: String = items.joinToString(",") { it.id }

    fun enabledItemsFromCsv(csv: String): List<HeartDhikrItem> {
        val ids = csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        return if (ids.isEmpty()) emptyList() else items.filter { ids.contains(it.id) }
    }
}
