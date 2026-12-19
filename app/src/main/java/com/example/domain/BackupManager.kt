package com.example.domain

import com.example.data.local.BookmarkEntity
import com.example.data.local.FavoriteItemEntity
import com.example.data.local.GoodDeedLogEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TasbihRecordEntity
import com.example.data.local.YwmiDao
import com.example.data.local.YwmiSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    private const val BACKUP_VERSION = 1

    suspend fun exportToJson(dao: YwmiDao, settingsStore: SettingsDataStore): String =
        withContext(Dispatchers.IO) {
            val settings = settingsStore.getSettingsOnce()
            val bookmarks = dao.getAllBookmarksOnce()
            val favorites = dao.getAllFavoritesOnce()
            val tasbih = dao.getAllTasbihRecordsOnce()
            val deeds = dao.getAllGoodDeedsOnce()
            val reminders = dao.getAllRemindersOnce()

            val root = JSONObject().apply {
                put("app", "YWMI")
                put("version", BACKUP_VERSION)
                put("exportedAt", System.currentTimeMillis())

                put("settings", JSONObject().apply {
                    put("themeMode", settings.themeMode)
                    put("uiFontScale", settings.uiFontScale.toDouble())
                    put("quranFontSizeSp", settings.quranFontSizeSp.toDouble())
                    put("quranNightMode", settings.quranNightMode)
                    put("lastReadSurah", settings.lastReadSurah)
                    put("lastReadAyah", settings.lastReadAyah)
                    put("dailyWirdTargetPages", settings.dailyWirdTargetPages)
                    put("dailyWirdPagesDone", settings.dailyWirdPagesDone)
                    put("dailyWirdDateKey", settings.dailyWirdDateKey)
                    put("selectedReciterId", settings.selectedReciterId)
                    put("tasbihPhrase", settings.tasbihPhrase)
                    put("tasbihCount", settings.tasbihCount)
                    put("tasbihTarget", settings.tasbihTarget)
                    put("tasbihVibrate", settings.tasbihVibrate)
                    put("cityName", settings.cityName)
                    put("cityLat", settings.cityLat)
                    put("cityLng", settings.cityLng)
                    put("cityTimezoneHours", settings.cityTimezoneHours)
                    put("calcMethodId", settings.calcMethodId)
                    put("asrJuristic", settings.asrJuristic)
                    put("prayerSoundMode", settings.prayerSoundMode)
                    put("fajrSoundEnabled", settings.fajrSoundEnabled)
                    put("dhuhrSoundEnabled", settings.dhuhrSoundEnabled)
                    put("asrSoundEnabled", settings.asrSoundEnabled)
                    put("maghribSoundEnabled", settings.maghribSoundEnabled)
                    put("ishaSoundEnabled", settings.ishaSoundEnabled)
                    put("prePrayerMinutes", settings.prePrayerMinutes)
                    put("hijriDayOffset", settings.hijriDayOffset)
                    put("defaultMuezzinId", settings.defaultMuezzinId)
                    put("fajrMuezzinId", settings.fajrMuezzinId)
                    put("dhuhrMuezzinId", settings.dhuhrMuezzinId)
                    put("asrMuezzinId", settings.asrMuezzinId)
                    put("maghribMuezzinId", settings.maghribMuezzinId)
                    put("ishaMuezzinId", settings.ishaMuezzinId)
                    put("heartDhikrEnabled", settings.heartDhikrEnabled)
                    put("heartDhikrIntervalMinutes", settings.heartDhikrIntervalMinutes)
                    put("heartDhikrOrderMode", settings.heartDhikrOrderMode)
                    put("heartDhikrStartMinutes", settings.heartDhikrStartMinutes)
                    put("heartDhikrEndMinutes", settings.heartDhikrEndMinutes)
                    put("heartDhikrSide", settings.heartDhikrSide)
                    put("heartDhikrDurationSeconds", settings.heartDhikrDurationSeconds)
                    put("heartDhikrSound", settings.heartDhikrSound)
                    put("heartDhikrVibrate", settings.heartDhikrVibrate)
                    put("heartDhikrEnabledIdsCsv", settings.heartDhikrEnabledIdsCsv)
                    put("heartDhikrUseOverlay", settings.heartDhikrUseOverlay)
                })

                put("bookmarks", JSONArray().apply {
                    bookmarks.forEach { b ->
                        put(JSONObject().apply {
                            put("key", b.key)
                            put("surahNum", b.surahNum)
                            put("ayahNum", b.ayahNum)
                            put("surahName", b.surahName)
                            put("ayahPreview", b.ayahPreview)
                            put("createdAt", b.createdAt)
                        })
                    }
                })

                put("favorites", JSONArray().apply {
                    favorites.forEach { f ->
                        put(JSONObject().apply {
                            put("compositeId", f.compositeId)
                            put("itemType", f.itemType)
                            put("itemId", f.itemId)
                            put("title", f.title)
                            put("createdAt", f.createdAt)
                        })
                    }
                })

                put("tasbihRecords", JSONArray().apply {
                    tasbih.forEach { t ->
                        put(JSONObject().apply {
                            put("phrase", t.phrase)
                            put("count", t.count)
                            put("target", t.target)
                            put("timestamp", t.timestamp)
                        })
                    }
                })

                put("goodDeeds", JSONArray().apply {
                    deeds.forEach { d ->
                        put(JSONObject().apply {
                            put("categoryKey", d.categoryKey)
                            put("categoryTitle", d.categoryTitle)
                            put("note", d.note)
                            put("dateKey", d.dateKey)
                            put("createdAt", d.createdAt)
                        })
                    }
                })

                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("title", r.title)
                            put("body", r.body)
                            put("type", r.type)
                            put("hour", r.hour)
                            put("minute", r.minute)
                            put("daysCsv", r.daysCsv)
                            put("enabled", r.enabled)
                        })
                    }
                })
            }

            root.toString(2)
        }

    suspend fun importFromJson(
        jsonString: String,
        dao: YwmiDao,
        settingsStore: SettingsDataStore
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)
            if (root.optString("app") != "YWMI") {
                return@withContext Result.failure(IllegalArgumentException("ملف النسخة الاحتياطية غير صالح لتطبيق يومي."))
            }
            var restoredItems = 0

            root.optJSONObject("settings")?.let { s ->
                val cur = settingsStore.getSettingsOnce()
                settingsStore.applyFullSettings(
                    YwmiSettings(
                        themeMode = s.optString("themeMode", cur.themeMode),
                        uiFontScale = s.optDouble("uiFontScale", cur.uiFontScale.toDouble()).toFloat(),
                        quranFontSizeSp = s.optDouble("quranFontSizeSp", cur.quranFontSizeSp.toDouble()).toFloat(),
                        quranNightMode = s.optBoolean("quranNightMode", cur.quranNightMode),
                        lastReadSurah = s.optInt("lastReadSurah", cur.lastReadSurah),
                        lastReadAyah = s.optInt("lastReadAyah", cur.lastReadAyah),
                        dailyWirdTargetPages = s.optInt("dailyWirdTargetPages", cur.dailyWirdTargetPages),
                        dailyWirdPagesDone = s.optInt("dailyWirdPagesDone", cur.dailyWirdPagesDone),
                        dailyWirdDateKey = s.optString("dailyWirdDateKey", cur.dailyWirdDateKey),
                        selectedReciterId = s.optString("selectedReciterId", cur.selectedReciterId),
                        tasbihPhrase = s.optString("tasbihPhrase", cur.tasbihPhrase),
                        tasbihCount = s.optInt("tasbihCount", cur.tasbihCount),
                        tasbihTarget = s.optInt("tasbihTarget", cur.tasbihTarget),
                        tasbihVibrate = s.optBoolean("tasbihVibrate", cur.tasbihVibrate),
                        cityName = s.optString("cityName", cur.cityName),
                        cityLat = s.optDouble("cityLat", cur.cityLat),
                        cityLng = s.optDouble("cityLng", cur.cityLng),
                        cityTimezoneHours = s.optDouble("cityTimezoneHours", cur.cityTimezoneHours),
                        calcMethodId = s.optString("calcMethodId", cur.calcMethodId),
                        asrJuristic = s.optString("asrJuristic", cur.asrJuristic),
                        prayerSoundMode = s.optString("prayerSoundMode", cur.prayerSoundMode),
                        fajrSoundEnabled = s.optBoolean("fajrSoundEnabled", cur.fajrSoundEnabled),
                        dhuhrSoundEnabled = s.optBoolean("dhuhrSoundEnabled", cur.dhuhrSoundEnabled),
                        asrSoundEnabled = s.optBoolean("asrSoundEnabled", cur.asrSoundEnabled),
                        maghribSoundEnabled = s.optBoolean("maghribSoundEnabled", cur.maghribSoundEnabled),
                        ishaSoundEnabled = s.optBoolean("ishaSoundEnabled", cur.ishaSoundEnabled),
                        prePrayerMinutes = s.optInt("prePrayerMinutes", cur.prePrayerMinutes),
                        hijriDayOffset = s.optInt("hijriDayOffset", cur.hijriDayOffset),
                        defaultMuezzinId = s.optString("defaultMuezzinId", cur.defaultMuezzinId),
                        fajrMuezzinId = s.optString("fajrMuezzinId", cur.fajrMuezzinId),
                        dhuhrMuezzinId = s.optString("dhuhrMuezzinId", cur.dhuhrMuezzinId),
                        asrMuezzinId = s.optString("asrMuezzinId", cur.asrMuezzinId),
                        maghribMuezzinId = s.optString("maghribMuezzinId", cur.maghribMuezzinId),
                        ishaMuezzinId = s.optString("ishaMuezzinId", cur.ishaMuezzinId),
                        heartDhikrEnabled = s.optBoolean("heartDhikrEnabled", cur.heartDhikrEnabled),
                        heartDhikrIntervalMinutes = s.optInt("heartDhikrIntervalMinutes", cur.heartDhikrIntervalMinutes),
                        heartDhikrOrderMode = s.optString("heartDhikrOrderMode", cur.heartDhikrOrderMode),
                        heartDhikrStartMinutes = s.optInt("heartDhikrStartMinutes", cur.heartDhikrStartMinutes),
                        heartDhikrEndMinutes = s.optInt("heartDhikrEndMinutes", cur.heartDhikrEndMinutes),
                        heartDhikrSide = s.optString("heartDhikrSide", cur.heartDhikrSide),
                        heartDhikrDurationSeconds = s.optInt("heartDhikrDurationSeconds", cur.heartDhikrDurationSeconds),
                        heartDhikrSound = s.optBoolean("heartDhikrSound", cur.heartDhikrSound),
                        heartDhikrVibrate = s.optBoolean("heartDhikrVibrate", cur.heartDhikrVibrate),
                        heartDhikrEnabledIdsCsv = s.optString("heartDhikrEnabledIdsCsv", cur.heartDhikrEnabledIdsCsv),
                        heartDhikrUseOverlay = s.optBoolean("heartDhikrUseOverlay", cur.heartDhikrUseOverlay)
                    )
                )
                restoredItems++
            }

            root.optJSONArray("bookmarks")?.let { arr ->
                dao.clearBookmarks()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertBookmark(
                        BookmarkEntity(
                            key = o.getString("key"),
                            surahNum = o.getInt("surahNum"),
                            ayahNum = o.getInt("ayahNum"),
                            surahName = o.getString("surahName"),
                            ayahPreview = o.getString("ayahPreview"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredItems++
                }
            }

            root.optJSONArray("favorites")?.let { arr ->
                dao.clearFavorites()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertFavorite(
                        FavoriteItemEntity(
                            compositeId = o.getString("compositeId"),
                            itemType = o.getString("itemType"),
                            itemId = o.getString("itemId"),
                            title = o.getString("title"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredItems++
                }
            }

            root.optJSONArray("tasbihRecords")?.let { arr ->
                dao.clearTasbihRecords()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertTasbihRecord(
                        TasbihRecordEntity(
                            phrase = o.getString("phrase"),
                            count = o.getInt("count"),
                            target = o.getInt("target"),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                    restoredItems++
                }
            }

            root.optJSONArray("goodDeeds")?.let { arr ->
                dao.clearGoodDeeds()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertGoodDeed(
                        GoodDeedLogEntity(
                            categoryKey = o.getString("categoryKey"),
                            categoryTitle = o.getString("categoryTitle"),
                            note = o.optString("note", ""),
                            dateKey = o.getString("dateKey"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredItems++
                }
            }

            root.optJSONArray("reminders")?.let { arr ->
                dao.clearReminders()
                val list = mutableListOf<ReminderEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        ReminderEntity(
                            title = o.getString("title"),
                            body = o.getString("body"),
                            type = o.optString("type", "custom"),
                            hour = o.getInt("hour"),
                            minute = o.getInt("minute"),
                            daysCsv = o.optString("daysCsv", "1,2,3,4,5,6,7"),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                    restoredItems++
                }
                dao.insertReminders(list)
            }

            Result.success(restoredItems)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
