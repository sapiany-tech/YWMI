package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.YwmiApplication
import com.example.data.content.HeartDhikrData
import com.example.data.content.MuezzinCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isPreAlert = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRE_ALERT, false)
        val preMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_PRE_MINUTES, 10)
        val soundMode = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_MODE) ?: "azan"
        val muezzinId = intent.getStringExtra(AlarmScheduler.EXTRA_MUEZZIN_ID) ?: MuezzinCatalog.DEFAULT_ID
        val prayerKey = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY) ?: "prayer"

        val notifId = 500 + prayerKey.hashCode().and(0xFF) + if (isPreAlert) 50 else 0

        if (isPreAlert) {
            val title = "اقترب موعد صلاة $prayerName"
            val body = "متبقي $preMinutes دقيقة على دخول وقت صلاة $prayerName — استعد للصلاة."
            NotificationHelper.showPrayerNotification(context, notifId, title, body)
            AzanPlaybackService.start(context, prayerName, "chime", muezzinId, notifId)
        } else if (soundMode == "silent") {
            NotificationHelper.showPrayerNotification(
                context,
                notifId,
                "حان الآن موعد صلاة $prayerName",
                "حيّ على الصلاة، حيّ على الفلاح."
            )
        } else {
            // Launch ForegroundService so full Azan completes reliably even when app is closed!
            AzanPlaybackService.start(context, prayerName, soundMode, muezzinId, notifId)
        }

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

class HeartDhikrReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DISMISS) {
            NotificationHelper.cancelHeartDhikrNotification(context)
            HeartDhikrOverlayController.dismiss()
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? YwmiApplication ?: return@launch
                val settings = app.settingsDataStore.getSettingsOnce()
                if (!settings.heartDhikrEnabled) return@launch

                val enabledList = HeartDhikrData.enabledItemsFromCsv(settings.heartDhikrEnabledIdsCsv)
                if (enabledList.isNotEmpty()) {
                    val now = Calendar.getInstance()
                    val minOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                    if (AlarmScheduler.isInsideWindow(minOfDay, settings.heartDhikrStartMinutes, settings.heartDhikrEndMinutes)) {
                        val nextIdx = if (settings.heartDhikrOrderMode == "random") {
                            Random.nextInt(enabledList.size)
                        } else {
                            settings.heartDhikrLastIndex % enabledList.size
                        }
                        val item = enabledList[nextIdx]
                        app.settingsDataStore.setHeartDhikrLastIndex((nextIdx + 1) % enabledList.size)

                        // Optional floating overlay if user enabled AND granted permission; otherwise graceful Heads-up notification!
                        val showedOverlay = if (settings.heartDhikrUseOverlay && HeartDhikrOverlayController.canDrawOverlays(context)) {
                            HeartDhikrOverlayController.show(
                                context = context,
                                dhikrText = item.text,
                                side = settings.heartDhikrSide,
                                durationSeconds = settings.heartDhikrDurationSeconds
                            )
                        } else {
                            false
                        }

                        if (!showedOverlay) {
                            NotificationHelper.showHeartDhikrNotification(
                                context = context,
                                title = "ذكّر قلبك • ${item.title}",
                                dhikrText = item.text,
                                withSound = settings.heartDhikrSound,
                                withVibrate = settings.heartDhikrVibrate,
                                durationSeconds = settings.heartDhikrDurationSeconds
                            )
                        } else {
                            if (settings.heartDhikrVibrate) NotificationHelper.triggerShortVibration(context)
                            if (settings.heartDhikrSound) NotificationHelper.playAlertAudio(context, "chime")
                        }
                    }
                }

                AlarmScheduler.scheduleHeartDhikr(context, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.example.action.HEART_DHIKR_TRIGGER"
        const val ACTION_DISMISS = "com.example.action.HEART_DHIKR_DISMISS"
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
                        AlarmScheduler.scheduleHeartDhikr(context, settings)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
