package com.example.data.content

data class Muezzin(
    val id: String,
    val nameArabic: String,
    val titleArabic: String,
    val url: String,
    val estimatedSizeBytes: Long,
    val isBundled: Boolean = false
) {
    val estimatedSizeMbText: String
        get() = String.format("%.1f MB", estimatedSizeBytes / (1024f * 1024f))
}

/**
 * Verified HTTP 200 OK authentic Muezzin recordings sourced from AlAdhan / Islamic Network CDN.
 * Ahmad al-Nafees is bundled inside res/raw/azan_default.mp3 for immediate offline use.
 */
object MuezzinCatalog {
    const val DEFAULT_ID = "ahmad_al_nafees"

    val list: List<Muezzin> = listOf(
        Muezzin(
            id = "ahmad_al_nafees",
            nameArabic = "أحمد النفيس",
            titleArabic = "مدمج في التطبيق • جاهز دون إنترنت",
            url = "https://cdn.aladhan.com/audio/adhans/a1.mp3",
            estimatedSizeBytes = 3_418_938L,
            isBundled = true
        ),
        Muezzin(
            id = "mansour_al_zahrani",
            nameArabic = "منصور الزهراني",
            titleArabic = "أذان خاشع • متاح للتنزيل والاستخدام أوفلاين",
            url = "https://cdn.aladhan.com/audio/adhans/a11-mansour-al-zahrani.mp3",
            estimatedSizeBytes = 3_358_625L
        ),
        Muezzin(
            id = "alafasy_1",
            nameArabic = "مشاري راشد العفاسي",
            titleArabic = "تسجيل هادئ • الكويت",
            url = "https://cdn.aladhan.com/audio/adhans/a9.mp3",
            estimatedSizeBytes = 4_114_842L
        ),
        Muezzin(
            id = "alafasy_dubai",
            nameArabic = "مشاري راشد العفاسي",
            titleArabic = "تسجيل تلفزيون دبي",
            url = "https://cdn.aladhan.com/audio/adhans/a4.mp3",
            estimatedSizeBytes = 5_375_044L
        ),
        Muezzin(
            id = "alafasy_2",
            nameArabic = "مشاري راشد العفاسي",
            titleArabic = "تسجيل مميز • نبرة مؤثرة",
            url = "https://cdn.aladhan.com/audio/adhans/a7.mp3",
            estimatedSizeBytes = 3_881_483L
        ),
        Muezzin(
            id = "mustafa_ozcan",
            nameArabic = "حافظ مصطفى أوزجان",
            titleArabic = "الأذان بالمقام التركي • إسطنبول",
            url = "https://cdn.aladhan.com/audio/adhans/a2.mp3",
            estimatedSizeBytes = 3_805_132L
        )
    )

    fun byId(id: String): Muezzin = list.firstOrNull { it.id == id } ?: list.first()
}
