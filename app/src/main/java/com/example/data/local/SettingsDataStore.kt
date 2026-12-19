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
import com.example.data.content.HeartDhikrData
import com.example.data.content.MuezzinCatalog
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
    val hijriDayOffset: Int = 0,
    // ---- New: Muezzin Selection (default + optional per-prayer override) ----
    val defaultMuezzinId: String = MuezzinCatalog.DEFAULT_ID,
    val fajrMuezzinId: String = "",
    val dhuhrMuezzinId: String = "",
    val asrMuezzinId: String = "",
    val maghribMuezzinId: String = "",
    val ishaMuezzinId: String = "",
    // ---- New: «ذكّر قلبك» Dhikr Reminder Settings ----
    val heartDhikrEnabled: Boolean = false,
    val heartDhikrIntervalMinutes: Int = 15,
    val heartDhikrOrderMode: String = "sequential", // "sequential" or "random"
    val heartDhikrStartMinutes: Int = 360, // 06:00
    val heartDhikrEndMinutes: Int = 1320, // 22:00
    val heartDhikrSide: String = "right", // "right" or "left"
    val heartDhikrDurationSeconds: Int = 5,
    val heartDhikrSound: Boolean = false,
    val heartDhikrVibrate: Boolean = false,
    val heartDhikrEnabledIdsCsv: String = HeartDhikrData.defaultEnabledCsv,
    val heartDhikrLastIndex: Int = 0,
    val heartDhikrUseOverlay: Boolean = false
) {
    fun effectiveMuezzinFor(prayerKey: String): String {
        val override = when (prayerKey) {
            "fajr" -> fajrMuezzinId
            "dhuhr" -> dhuhrMuezzinId
            "asr" -> asrMuezzinId
            "maghrib" -> maghribMuezzinId
            "isha" -> ishaMuezzinId
            else -> ""
        }
        return override.ifBlank { defaultMuezzinId.ifBlank { MuezzinCatalog.DEFAULT_ID } }
    }
}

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

        // New Muezzin keys
        val DEFAULT_MUEZZIN = stringPreferencesKey("default_muezzin_id")
        val FAJR_MUEZZIN = stringPreferencesKey("fajr_muezzin_id")
        val DHUHR_MUEZZIN = stringPreferencesKey("dhuhr_muezzin_id")
        val ASR_MUEZZIN = stringPreferencesKey("asr_muezzin_id")
        val MAGHRIB_MUEZZIN = stringPreferencesKey("maghrib_muezzin_id")
        val ISHA_MUEZZIN = stringPreferencesKey("isha_muezzin_id")

        // New Heart Dhikr keys
        val HD_ENABLED = booleanPreferencesKey("hd_enabled")
        val HD_INTERVAL = intPreferencesKey("hd_interval_min")
        val HD_ORDER = stringPreferencesKey("hd_order_mode")
        val HD_START = intPreferencesKey("hd_start_min")
        val HD_END = intPreferencesKey("hd_end_min")
        val HD_SIDE = stringPreferencesKey("hd_side")
        val HD_DURATION = intPreferencesKey("hd_duration_sec")
        val HD_SOUND = booleanPreferencesKey("hd_sound")
        val HD_VIBRATE = booleanPreferencesKey("hd_vibrate")
        val HD_IDS_CSV = stringPreferencesKey("hd_enabled_ids_csv")
        val HD_LAST_IDX = intPreferencesKey("hd_last_index")
        val HD_OVERLAY = booleanPreferencesKey("hd_use_overlay")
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
            hijriDayOffset = prefs[Keys.HIJRI_OFFSET] ?: 0,
            defaultMuezzinId = prefs[Keys.DEFAULT_MUEZZIN] ?: MuezzinCatalog.DEFAULT_ID,
            fajrMuezzinId = prefs[Keys.FAJR_MUEZZIN] ?: "",
            dhuhrMuezzinId = prefs[Keys.DHUHR_MUEZZIN] ?: "",
            asrMuezzinId = prefs[Keys.ASR_MUEZZIN] ?: "",
            maghribMuezzinId = prefs[Keys.MAGHRIB_MUEZZIN] ?: "",
            ishaMuezzinId = prefs[Keys.ISHA_MUEZZIN] ?: "",
            heartDhikrEnabled = prefs[Keys.HD_ENABLED] ?: false,
            heartDhikrIntervalMinutes = prefs[Keys.HD_INTERVAL] ?: 15,
            heartDhikrOrderMode = prefs[Keys.HD_ORDER] ?: "sequential",
            heartDhikrStartMinutes = prefs[Keys.HD_START] ?: 360,
            heartDhikrEndMinutes = prefs[Keys.HD_END] ?: 1320,
            heartDhikrSide = prefs[Keys.HD_SIDE] ?: "right",
            heartDhikrDurationSeconds = prefs[Keys.HD_DURATION] ?: 5,
            heartDhikrSound = prefs[Keys.HD_SOUND] ?: false,
            heartDhikrVibrate = prefs[Keys.HD_VIBRATE] ?: false,
            heartDhikrEnabledIdsCsv = prefs[Keys.HD_IDS_CSV] ?: HeartDhikrData.defaultEnabledCsv,
            heartDhikrLastIndex = prefs[Keys.HD_LAST_IDX] ?: 0,
            heartDhikrUseOverlay = prefs[Keys.HD_OVERLAY] ?: false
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

    // Muezzin setters
    suspend fun setDefaultMuezzin(muezzinId: String) = edit { it[Keys.DEFAULT_MUEZZIN] = muezzinId }
    suspend fun setPrayerMuezzin(prayerKey: String, muezzinId: String) = edit {
        when (prayerKey) {
            "fajr" -> it[Keys.FAJR_MUEZZIN] = muezzinId
            "dhuhr" -> it[Keys.DHUHR_MUEZZIN] = muezzinId
            "asr" -> it[Keys.ASR_MUEZZIN] = muezzinId
            "maghrib" -> it[Keys.MAGHRIB_MUEZZIN] = muezzinId
            "isha" -> it[Keys.ISHA_MUEZZIN] = muezzinId
        }
    }

    // Heart Dhikr setters
    suspend fun setHeartDhikrEnabled(enabled: Boolean) = edit { it[Keys.HD_ENABLED] = enabled }
    suspend fun setHeartDhikrInterval(minutes: Int) = edit { it[Keys.HD_INTERVAL] = minutes.coerceIn(1, 240) }
    suspend fun setHeartDhikrOrderMode(mode: String) = edit { it[Keys.HD_ORDER] = mode }
    suspend fun setHeartDhikrWindow(startMin: Int, endMin: Int) = edit {
        it[Keys.HD_START] = startMin.coerceIn(0, 1439)
        it[Keys.HD_END] = endMin.coerceIn(0, 1439)
    }
    suspend fun setHeartDhikrSide(side: String) = edit { it[Keys.HD_SIDE] = side }
    suspend fun setHeartDhikrDuration(seconds: Int) = edit { it[Keys.HD_DURATION] = seconds.coerceIn(3, 15) }
    suspend fun setHeartDhikrSound(enabled: Boolean) = edit { it[Keys.HD_SOUND] = enabled }
    suspend fun setHeartDhikrVibrate(enabled: Boolean) = edit { it[Keys.HD_VIBRATE] = enabled }
    suspend fun setHeartDhikrEnabledIds(csv: String) = edit { it[Keys.HD_IDS_CSV] = csv }
    suspend fun setHeartDhikrLastIndex(index: Int) = edit { it[Keys.HD_LAST_IDX] = index.coerceAtLeast(0) }
    suspend fun setHeartDhikrUseOverlay(enabled: Boolean) = edit { it[Keys.HD_OVERLAY] = enabled }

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
        it[Keys.DEFAULT_MUEZZIN] = s.defaultMuezzinId
        it[Keys.FAJR_MUEZZIN] = s.fajrMuezzinId
        it[Keys.DHUHR_MUEZZIN] = s.dhuhrMuezzinId
        it[Keys.ASR_MUEZZIN] = s.asrMuezzinId
        it[Keys.MAGHRIB_MUEZZIN] = s.maghribMuezzinId
        it[Keys.ISHA_MUEZZIN] = s.ishaMuezzinId
        it[Keys.HD_ENABLED] = s.heartDhikrEnabled
        it[Keys.HD_INTERVAL] = s.heartDhikrIntervalMinutes
        it[Keys.HD_ORDER] = s.heartDhikrOrderMode
        it[Keys.HD_START] = s.heartDhikrStartMinutes
        it[Keys.HD_END] = s.heartDhikrEndMinutes
        it[Keys.HD_SIDE] = s.heartDhikrSide
        it[Keys.HD_DURATION] = s.heartDhikrDurationSeconds
        it[Keys.HD_SOUND] = s.heartDhikrSound
        it[Keys.HD_VIBRATE] = s.heartDhikrVibrate
        it[Keys.HD_IDS_CSV] = s.heartDhikrEnabledIdsCsv
        it[Keys.HD_LAST_IDX] = s.heartDhikrLastIndex
        it[Keys.HD_OVERLAY] = s.heartDhikrUseOverlay
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.ywmiDataStore.edit(block)
    }
}
