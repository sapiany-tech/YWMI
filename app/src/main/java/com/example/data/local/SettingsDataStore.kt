package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ywmiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ywmi_settings")

data class YwmiSettings(
    val themeMode: String = "dark", // "dark", "light", "system"
    val uiFontScale: Float = 1.0f,
    val quranFontSizeSp: Float = 27f,
    val quranNightMode: Boolean = true,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val dailyWirdTargetPages: Int = 4,
    val dailyWirdPagesDone: Int = 0,
    val dailyWirdDateKey: String = "",
    val selectedReciterId: String = "ar.alafasy",
    val tasbihPhrase: String = "سبحان الله",
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihVibrate: Boolean = true,
    val cityName: String = "المعرص - الحديدة",
    val cityLat: Double = 15.6933,
    val cityLng: Double = 43.1600,
    val cityTimezoneHours: Double = 3.0,
    val calcMethodId: String = "umm_al_qura",
    val asrJuristic: String = "shafi", // "shafi" or "hanafi"
    val prayerSoundMode: String = "azan", // "azan", "chime", "silent"
    val fajrSoundEnabled: Boolean = true,
    val dhuhrSoundEnabled: Boolean = true,
    val asrSoundEnabled: Boolean = true,
    val maghribSoundEnabled: Boolean = true,
    val ishaSoundEnabled: Boolean = true,
    val prePrayerMinutes: Int = 10,
    val hijriDayOffset: Int = 0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UI_FONT_SCALE = floatPreferencesKey("ui_font_scale")
        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val QURAN_NIGHT_MODE = booleanPreferencesKey("quran_night_mode")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val WIRD_TARGET = intPreferencesKey("daily_wird_target")
        val WIRD_DONE = intPreferencesKey("daily_wird_done")
        val WIRD_DATE = stringPreferencesKey("daily_wird_date")
        val RECITER_ID = stringPreferencesKey("selected_reciter_id")
        val TASBIH_PHRASE = stringPreferencesKey("tasbih_phrase")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_VIBRATE = booleanPreferencesKey("tasbih_vibrate")
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LNG = doublePreferencesKey("city_lng")
        val CITY_TZ = doublePreferencesKey("city_tz")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_JURISTIC = stringPreferencesKey("asr_juristic")
        val PRAYER_SOUND_MODE = stringPreferencesKey("prayer_sound_mode")
        val SOUND_FAJR = booleanPreferencesKey("sound_fajr")
        val SOUND_DHUHR = booleanPreferencesKey("sound_dhuhr")
        val SOUND_ASR = booleanPreferencesKey("sound_asr")
        val SOUND_MAGHRIB = booleanPreferencesKey("sound_maghrib")
        val SOUND_ISHA = booleanPreferencesKey("sound_isha")
        val PRE_PRAYER_MIN = intPreferencesKey("pre_prayer_min")
        val HIJRI_OFFSET = intPreferencesKey("hijri_day_offset")
    }

    val settingsFlow: Flow<YwmiSettings> = context.ywmiDataStore.data.map { prefs ->
        YwmiSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            uiFontScale = prefs[Keys.UI_FONT_SCALE] ?: 1.0f,
            quranFontSizeSp = prefs[Keys.QURAN_FONT_SIZE] ?: 27f,
            quranNightMode = prefs[Keys.QURAN_NIGHT_MODE] ?: true,
            lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
            dailyWirdTargetPages = prefs[Keys.WIRD_TARGET] ?: 4,
            dailyWirdPagesDone = prefs[Keys.WIRD_DONE] ?: 0,
            dailyWirdDateKey = prefs[Keys.WIRD_DATE] ?: "",
            selectedReciterId = prefs[Keys.RECITER_ID] ?: "ar.alafasy",
            tasbihPhrase = prefs[Keys.TASBIH_PHRASE] ?: "سبحان الله",
            tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
            tasbihTarget = prefs[Keys.TASBIH_TARGET] ?: 33,
            tasbihVibrate = prefs[Keys.TASBIH_VIBRATE] ?: true,
            cityName = prefs[Keys.CITY_NAME] ?: "المعرص - الحديدة",
            cityLat = prefs[Keys.CITY_LAT] ?: 15.6933,
            cityLng = prefs[Keys.CITY_LNG] ?: 43.1600,
            cityTimezoneHours = prefs[Keys.CITY_TZ] ?: 3.0,
            calcMethodId = prefs[Keys.CALC_METHOD] ?: "umm_al_qura",
            asrJuristic = prefs[Keys.ASR_JURISTIC] ?: "shafi",
            prayerSoundMode = prefs[Keys.PRAYER_SOUND_MODE] ?: "azan",
            fajrSoundEnabled = prefs[Keys.SOUND_FAJR] ?: true,
            dhuhrSoundEnabled = prefs[Keys.SOUND_DHUHR] ?: true,
            asrSoundEnabled = prefs[Keys.SOUND_ASR] ?: true,
            maghribSoundEnabled = prefs[Keys.SOUND_MAGHRIB] ?: true,
            ishaSoundEnabled = prefs[Keys.SOUND_ISHA] ?: true,
            prePrayerMinutes = prefs[Keys.PRE_PRAYER_MIN] ?: 10,
            hijriDayOffset = prefs[Keys.HIJRI_OFFSET] ?: 0
        )
    }

    suspend fun getSettingsOnce(): YwmiSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: String) = edit { it[Keys.THEME_MODE] = mode }
    suspend fun setUiFontScale(scale: Float) = edit { it[Keys.UI_FONT_SCALE] = scale.coerceIn(0.85f, 1.3f) }
    suspend fun setQuranFontSize(sizeSp: Float) = edit { it[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(18f, 42f) }
    suspend fun setQuranNightMode(enabled: Boolean) = edit { it[Keys.QURAN_NIGHT_MODE] = enabled }

    suspend fun setLastRead(surah: Int, ayah: Int) = edit {
        it[Keys.LAST_READ_SURAH] = surah
        it[Keys.LAST_READ_AYAH] = ayah
    }

    suspend fun setDailyWird(target: Int, done: Int, dateKey: String) = edit {
        it[Keys.WIRD_TARGET] = target.coerceAtLeast(1)
        it[Keys.WIRD_DONE] = done.coerceAtLeast(0)
        it[Keys.WIRD_DATE] = dateKey
    }

    suspend fun setReciterId(reciterId: String) = edit { it[Keys.RECITER_ID] = reciterId }

    suspend fun saveTasbihState(phrase: String, count: Int, target: Int, vibrate: Boolean) = edit {
        it[Keys.TASBIH_PHRASE] = phrase
        it[Keys.TASBIH_COUNT] = count.coerceAtLeast(0)
        it[Keys.TASBIH_TARGET] = target.coerceAtLeast(1)
        it[Keys.TASBIH_VIBRATE] = vibrate
    }

    suspend fun setCity(name: String, lat: Double, lng: Double, tzHours: Double) = edit {
        it[Keys.CITY_NAME] = name
        it[Keys.CITY_LAT] = lat
        it[Keys.CITY_LNG] = lng
        it[Keys.CITY_TZ] = tzHours
    }

    suspend fun setCalcMethod(methodId: String) = edit { it[Keys.CALC_METHOD] = methodId }
    suspend fun setAsrJuristic(juristic: String) = edit { it[Keys.ASR_JURISTIC] = juristic }
    suspend fun setPrayerSoundMode(mode: String) = edit { it[Keys.PRAYER_SOUND_MODE] = mode }

    suspend fun setPrayerSoundEnabled(prayerKey: String, enabled: Boolean) = edit {
        when (prayerKey) {
            "fajr" -> it[Keys.SOUND_FAJR] = enabled
            "dhuhr" -> it[Keys.SOUND_DHUHR] = enabled
            "asr" -> it[Keys.SOUND_ASR] = enabled
            "maghrib" -> it[Keys.SOUND_MAGHRIB] = enabled
            "isha" -> it[Keys.SOUND_ISHA] = enabled
        }
    }

    suspend fun setPrePrayerMinutes(minutes: Int) = edit { it[Keys.PRE_PRAYER_MIN] = minutes.coerceIn(0, 60) }
    suspend fun setHijriDayOffset(offset: Int) = edit { it[Keys.HIJRI_OFFSET] = offset.coerceIn(-2, 2) }

    suspend fun applyFullSettings(s: YwmiSettings) = edit {
        it[Keys.THEME_MODE] = s.themeMode
        it[Keys.UI_FONT_SCALE] = s.uiFontScale
        it[Keys.QURAN_FONT_SIZE] = s.quranFontSizeSp
        it[Keys.QURAN_NIGHT_MODE] = s.quranNightMode
        it[Keys.LAST_READ_SURAH] = s.lastReadSurah
        it[Keys.LAST_READ_AYAH] = s.lastReadAyah
        it[Keys.WIRD_TARGET] = s.dailyWirdTargetPages
        it[Keys.WIRD_DONE] = s.dailyWirdPagesDone
        it[Keys.WIRD_DATE] = s.dailyWirdDateKey
        it[Keys.RECITER_ID] = s.selectedReciterId
        it[Keys.TASBIH_PHRASE] = s.tasbihPhrase
        it[Keys.TASBIH_COUNT] = s.tasbihCount
        it[Keys.TASBIH_TARGET] = s.tasbihTarget
        it[Keys.TASBIH_VIBRATE] = s.tasbihVibrate
        it[Keys.CITY_NAME] = s.cityName
        it[Keys.CITY_LAT] = s.cityLat
        it[Keys.CITY_LNG] = s.cityLng
        it[Keys.CITY_TZ] = s.cityTimezoneHours
        it[Keys.CALC_METHOD] = s.calcMethodId
        it[Keys.ASR_JURISTIC] = s.asrJuristic
        it[Keys.PRAYER_SOUND_MODE] = s.prayerSoundMode
        it[Keys.SOUND_FAJR] = s.fajrSoundEnabled
        it[Keys.SOUND_DHUHR] = s.dhuhrSoundEnabled
        it[Keys.SOUND_ASR] = s.asrSoundEnabled
        it[Keys.SOUND_MAGHRIB] = s.maghribSoundEnabled
        it[Keys.SOUND_ISHA] = s.ishaSoundEnabled
        it[Keys.PRE_PRAYER_MIN] = s.prePrayerMinutes
        it[Keys.HIJRI_OFFSET] = s.hijriDayOffset
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.ywmiDataStore.edit(block)
    }
}
