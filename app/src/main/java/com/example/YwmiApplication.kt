package com.example

import android.app.Application
import com.example.data.content.MuezzinCatalog
import com.example.data.content.QuranRepository
import com.example.data.local.ReminderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.YwmiDatabase
import com.example.domain.AudioRecitationManager
import com.example.domain.MuezzinDownloadManager
import com.example.domain.QuranDownloadManager
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class YwmiApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: YwmiDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var quranRepository: QuranRepository
        private set
    lateinit var downloadManager: QuranDownloadManager
        private set
    lateinit var audioManager: AudioRecitationManager
        private set
    lateinit var muezzinDownloadManager: MuezzinDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = YwmiDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        quranRepository = QuranRepository(this)
        downloadManager = QuranDownloadManager(this, database.ywmiDao())
        audioManager = AudioRecitationManager(this, database.ywmiDao())
        muezzinDownloadManager = MuezzinDownloadManager(this, database.ywmiDao())

        NotificationHelper.createChannels(this)

        applicationScope.launch {
            seedDefaultRemindersIfNeeded()
            val downloadedMuezzins = database.ywmiDao().getAllDownloadedMuezzins().first()
            muezzinDownloadManager.syncInitialPartStates(MuezzinCatalog.list, downloadedMuezzins)

            val settings = settingsDataStore.getSettingsOnce()
            val reminders = database.ywmiDao().getAllRemindersOnce()
            AlarmScheduler.scheduleAllPrayers(this@YwmiApplication, settings)
            AlarmScheduler.scheduleAllReminders(this@YwmiApplication, reminders)
            AlarmScheduler.scheduleHeartDhikr(this@YwmiApplication, settings)
        }
    }

    private suspend fun seedDefaultRemindersIfNeeded() {
        val dao = database.ywmiDao()
        if (dao.countReminders() == 0) {
            dao.insertReminders(
                listOf(
                    ReminderEntity(
                        title = "أذكار الصباح",
                        body = "حافظ على أذكار الصباح، فهي حصن المسلم في يومه.",
                        type = "morning_adhkar",
                        hour = 6,
                        minute = 0,
                        daysCsv = "1,2,3,4,5,6,7",
                        enabled = true
                    ),
                    ReminderEntity(
                        title = "أذكار المساء",
                        body = "لا تنسَ أذكار المساء لتنعم بالسكينة والحفظ بإذن الله.",
                        type = "evening_adhkar",
                        hour = 17,
                        minute = 0,
                        daysCsv = "1,2,3,4,5,6,7",
                        enabled = true
                    ),
                    ReminderEntity(
                        title = "ورد القرآن اليومي",
                        body = "خصص دقائق لقراءة وردك اليومي من كتاب الله.",
                        type = "quran_wird",
                        hour = 20,
                        minute = 30,
                        daysCsv = "1,2,3,4,5,6,7",
                        enabled = true
                    ),
                    ReminderEntity(
                        title = "سورة الكهف – يوم الجمعة",
                        body = "اليوم جمعة؛ لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ.",
                        type = "kahf_friday",
                        hour = 9,
                        minute = 0,
                        daysCsv = "6",
                        enabled = true
                    ),
                    ReminderEntity(
                        title = "الاستغفار والذكر",
                        body = "أستغفر الله العظيم وأتوب إليه — رطب لسانك بالذكر.",
                        type = "istighfar",
                        hour = 13,
                        minute = 30,
                        daysCsv = "1,2,3,4,5,6,7",
                        enabled = false
                    )
                )
            )
        }
    }
}
