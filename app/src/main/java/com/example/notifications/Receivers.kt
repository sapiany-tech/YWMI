package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.YwmiApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isPreAlert = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRE_ALERT, false)
        val preMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_PRE_MINUTES, 10)
        val soundMode = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_MODE) ?: "azan"
        val prayerKey = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY) ?: "prayer"

        val notifId = 500 + prayerKey.hashCode().and(0xFF) + if (isPreAlert) 50 else 0
        val title = if (isPreAlert) "اقترب موعد صلاة $prayerName" else "حان الآن موعد أذان $prayerName"
        val body = if (isPreAlert) {
            "متبقي $preMinutes دقيقة على دخول وقت صلاة $prayerName — استعد للصلاة."
        } else {
            "حيّ على الصلاة، حيّ على الفلاح."
        }

        NotificationHelper.showPrayerNotification(context, notifId, title, body)
        NotificationHelper.playAlertAudio(context, if (isPreAlert) "chime" else soundMode)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? YwmiApplication
                if (app != null) {
                    val settings = app.settingsDataStore.getSettingsOnce()
                    AlarmScheduler.scheduleAllPrayers(context, settings)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val reminderId = intent.getIntExtra(AlarmScheduler.EXTRA_REMINDER_ID, 0)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_TITLE) ?: "تذكير من يومي"
        val body = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_BODY) ?: "لا تنسَ وردك اليومي من الذكر والطاعة."

        NotificationHelper.showReminderNotification(context, 700 + reminderId, title, body)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? YwmiApplication
                if (app != null) {
                    val all = app.database.ywmiDao().getAllRemindersOnce()
                    all.firstOrNull { it.id == reminderId }?.let {
                        AlarmScheduler.scheduleReminder(context, it)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? YwmiApplication
                    if (app != null) {
                        val settings = app.settingsDataStore.getSettingsOnce()
                        val reminders = app.database.ywmiDao().getAllRemindersOnce()
                        AlarmScheduler.scheduleAllPrayers(context, settings)
                        AlarmScheduler.scheduleAllReminders(context, reminders)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
