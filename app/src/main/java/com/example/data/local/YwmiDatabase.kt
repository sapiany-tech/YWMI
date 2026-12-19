package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        TasbihRecordEntity::class,
        FavoriteItemEntity::class,
        GoodDeedLogEntity::class,
        ReminderEntity::class,
        DownloadedSurahEntity::class,
        CachedPrayerDayEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class YwmiDatabase : RoomDatabase() {
    abstract fun ywmiDao(): YwmiDao

    companion object {
        @Volatile
        private var INSTANCE: YwmiDatabase? = null

        fun getInstance(context: Context): YwmiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    YwmiDatabase::class.java,
                    "ywmi_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
