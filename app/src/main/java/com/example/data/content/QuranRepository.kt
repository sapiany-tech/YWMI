package com.example.data.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AyahData(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String, // VERBATIM Uthmani text — NEVER modified!
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int,
    val sajda: Boolean
)

data class SurahData(
    val number: Int,
    val name: String,
    val englishName: String,
    val revelationType: String, // "Meccan" or "Medinan"
    val ayahs: List<AyahData>
) {
    val revelationArabic: String get() = if (revelationType.equals("Meccan", true)) "مكية" else "مدنية"
    val ayahCount: Int get() = ayahs.size
}

data class QuranSearchResult(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahText: String,
    val page: Int
)

data class JuzInfo(
    val number: Int,
    val nameArabic: String,
    val startSurah: Int,
    val startAyah: Int
)

data class Reciter(
    val id: String,
    val nameArabic: String,
    val styleArabic: String,
    val baseUrl: String
) {
    fun surahUrl(surahNum: Int): String = "$baseUrl/$surahNum.mp3"
}

object QuranReciters {
    // Verified HTTP 200 CDN endpoints; architecture allows adding more reciters easily later.
    val available: List<Reciter> = listOf(
        Reciter(
            id = "ar.alafasy",
            nameArabic = "مشاري راشد العفاسي",
            styleArabic = "مرتل • 128 kbps",
            baseUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy"
        ),
        Reciter(
            id = "ar.abdulbasitmurattal",
            nameArabic = "عبدالباسط عبدالصمد",
            styleArabic = "مرتل • 128 kbps",
            baseUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.abdulbasitmurattal"
        )
    )

    fun byId(id: String): Reciter = available.firstOrNull { it.id == id } ?: available.first()
}

class QuranRepository(private val context: Context) {
    private val mutex = Mutex()
    @Volatile
    private var cachedSurahs: List<SurahData>? = null
    @Volatile
    private var cachedJuzList: List<JuzInfo>? = null

    suspend fun getSurahs(): List<SurahData> {
        cachedSurahs?.let { return it }
        return mutex.withLock {
            cachedSurahs?.let { return it }
            withContext(Dispatchers.IO) {
                val jsonText = context.assets.open("quran_uthmani.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = JSONObject(jsonText)
                val surahsArray = root.getJSONArray("surahs")
                val list = ArrayList<SurahData>(surahsArray.length())
                val juzStarts = HashMap<Int, Pair<Int, Int>>()

                for (i in 0 until surahsArray.length()) {
                    val sObj = surahsArray.getJSONObject(i)
                    val sNum = sObj.getInt("num")
                    val ayahsArr = sObj.getJSONArray("ayahs")
                    val ayahs = ArrayList<AyahData>(ayahsArr.length())
                    for (j in 0 until ayahsArr.length()) {
                        val aObj = ayahsArr.getJSONObject(j)
                        val aNum = aObj.getInt("n")
                        val juz = aObj.getInt("j")
                        if (!juzStarts.containsKey(juz)) {
                            juzStarts[juz] = sNum to aNum
                        }
                        ayahs.add(
                            AyahData(
                                numberInSurah = aNum,
                                globalNumber = aObj.getInt("g"),
                                text = aObj.getString("t"),
                                juz = juz,
                                page = aObj.getInt("p"),
                                hizbQuarter = aObj.getInt("h"),
                                sajda = aObj.optBoolean("s", false)
                            )
                        )
                    }
                    list.add(
                        SurahData(
                            number = sNum,
                            name = sObj.getString("name"),
                            englishName = sObj.getString("en"),
                            revelationType = sObj.getString("rev"),
                            ayahs = ayahs
                        )
                    )
                }

                cachedSurahs = list
                cachedJuzList = (1..30).map { j ->
                    val start = juzStarts[j] ?: (1 to 1)
                    JuzInfo(
                        number = j,
                        nameArabic = juzArabicNames.getOrElse(j - 1) { "الجزء $j" },
                        startSurah = start.first,
                        startAyah = start.second
                    )
                }
                list
            }
        }
    }

    suspend fun getSurah(number: Int): SurahData? {
        return getSurahs().firstOrNull { it.number == number }
    }

    suspend fun getJuzList(): List<JuzInfo> {
        cachedJuzList?.let { return it }
        getSurahs()
        return cachedJuzList.orEmpty()
    }

    suspend fun search(query: String): Pair<List<SurahData>, List<QuranSearchResult>> =
        withContext(Dispatchers.Default) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList<SurahData>() to emptyList()
            val normQuery = normalizeArabic(trimmed)
            val surahs = getSurahs()
            val matchingSurahs = surahs.filter {
                normalizeArabic(it.name).contains(normQuery) ||
                    it.englishName.contains(trimmed, ignoreCase = true) ||
                    it.number.toString() == trimmed
            }
            val ayahMatches = ArrayList<QuranSearchResult>()
            if (normQuery.length >= 2) {
                outer@ for (s in surahs) {
                    for (a in s.ayahs) {
                        if (normalizeArabic(a.text).contains(normQuery)) {
                            ayahMatches.add(
                                QuranSearchResult(
                                    surahNumber = s.number,
                                    surahName = s.name,
                                    ayahNumber = a.numberInSurah,
                                    ayahText = a.text,
                                    page = a.page
                                )
                            )
                            if (ayahMatches.size >= 80) break@outer
                        }
                    }
                }
            }
            matchingSurahs to ayahMatches
        }

    companion object {
        const val BASMALA_DISPLAY = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

        /**
         * Splits the Basmala strictly for visual header rendering on Surah 2..114 (except Surah 9)
         * because Tanzil Uthmani prefixes it on ayah 1. Does NOT modify stored Quranic text.
         */
        fun splitDisplayBasmala(surahNum: Int, ayahNum: Int, originalText: String): String {
            if (surahNum == 1 || surahNum == 9 || ayahNum != 1) return originalText
            return if (originalText.startsWith("$BASMALA_DISPLAY ")) {
                originalText.removePrefix("$BASMALA_DISPLAY ")
            } else {
                originalText
            }
        }

        fun toArabicDigits(value: Int): String {
            val arabic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
            return value.toString().map { ch ->
                if (ch in '0'..'9') arabic[ch - '0'] else ch
            }.joinToString("")
        }

        fun normalizeArabic(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                when (ch) {
                    // Strip tashkeel & Uthmani annotation marks solely for search matching
                    in '\u0610'..'\u061A',
                    in '\u064B'..'\u065F',
                    '\u0670',
                    in '\u06D6'..'\u06ED',
                    '\u0640',
                    '\uFEFF' -> Unit
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ى' -> sb.append('ي')
                    'ة' -> sb.append('ه')
                    'ؤ' -> sb.append('و')
                    'ئ' -> sb.append('ي')
                    else -> sb.append(ch)
                }
            }
            return sb.toString().replace("\\s+".toRegex(), " ").trim().lowercase()
        }

        private val juzArabicNames = listOf(
            "الجزء الأول (آلم)",
            "الجزء الثاني (سيقول)",
            "الجزء الثالث (تلك الرسل)",
            "الجزء الرابع (لن تنالوا)",
            "الجزء الخامس (والمحصنات)",
            "الجزء السادس (لا يحب الله)",
            "الجزء السابع (وإذا سمعوا)",
            "الجزء الثامن (ولو أننا)",
            "الجزء التاسع (قال الملأ)",
            "الجزء العاشر (واعلموا)",
            "الجزء الحادي عشر (يعتذرون)",
            "الجزء الثاني عشر (وما من دابة)",
            "الجزء الثالث عشر (وما أبرئ)",
            "الجزء الرابع عشر (ربما)",
            "الجزء الخامس عشر (سبحان الذي)",
            "الجزء السادس عشر (قال ألم)",
            "الجزء السابع عشر (اقترب للناس)",
            "الجزء الثامن عشر (قد أفلح)",
            "الجزء التاسع عشر (وقال الذين)",
            "الجزء العشرون (أمن خلق)",
            "الجزء الحادي والعشرون (اتل ما أوحي)",
            "الجزء الثاني والعشرون (ومن يقنت)",
            "الجزء الثالث والعشرون (وما لي)",
            "الجزء الرابع والعشرون (فمن أظلم)",
            "الجزء الخامس والعشرون (إليه يرد)",
            "الجزء السادس والعشرون (حم)",
            "الجزء السابع والعشرون (قال فما خطبكم)",
            "الجزء الثامن والعشرون (قد سمع الله)",
            "الجزء التاسع والعشرون (تبارك الذي)",
            "الجزء الثلاثون (عمّ)"
        )
    }
}
