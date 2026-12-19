package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val key: String, // "$surahNum:$ayahNum"
    val surahNum: Int,
    val ayahNum: Int,
    val surahName: String,
    val ayahPreview: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasbih_records")
data class TasbihRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phrase: String,
    val count: Int,
    val target: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_items")
data class FavoriteItemEntity(
    @PrimaryKey val compositeId: String, // "${itemType}_$itemId"
    val itemType: String, // "dhikr" or "dua"
    val itemId: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "good_deeds")
data class GoodDeedLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryKey: String,
    val categoryTitle: String,
    val note: String = "",
    val dateKey: String, // yyyy-MM-dd
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val body: String,
    val type: String, // "morning_adhkar", "evening_adhkar", "quran_wird", "kahf_friday", "istighfar", "custom"
    val hour: Int,
    val minute: Int,
    val daysCsv: String, // "1,2,3,4,5,6,7" (Calendar.SUNDAY=1 .. Calendar.SATURDAY=7)
    val enabled: Boolean = true
)

@Entity(tableName = "downloaded_surahs")
data class DownloadedSurahEntity(
    @PrimaryKey val compositeKey: String, // "${reciterId}_$surahNum"
    val reciterId: String,
    val surahNum: Int,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_prayer_days")
data class CachedPrayerDayEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val cityName: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val methodId: String,
    val asrJuristic: String
)

@Entity(tableName = "downloaded_muezzins")
data class DownloadedMuezzinEntity(
    @PrimaryKey val muezzinId: String,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis()
)
