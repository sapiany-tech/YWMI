package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        TasbihRecordEntity::class,
        FavoriteItemEntity::class,
        GoodDeedLogEntity::class,
        ReminderEntity::class,
        DownloadedSurahEntity::class,
        CachedPrayerDayEntity::class,
        DownloadedMuezzinEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class YwmiDatabase : RoomDatabase() {
    abstract fun ywmiDao(): YwmiDao

    companion object {
        @Volatile
        private var INSTANCE: YwmiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `downloaded_muezzins` (
                        `muezzinId` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `downloadedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`muezzinId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): YwmiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    YwmiDatabase::class.java,
                    "ywmi_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
