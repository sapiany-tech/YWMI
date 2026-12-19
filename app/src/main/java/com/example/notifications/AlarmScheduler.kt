package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ReminderEntity
import com.example.data.local.YwmiSettings
import com.example.domain.PrayerTimeCalculator
import java.util.Calendar

object AlarmScheduler {

    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_IS_PRE_ALERT = "extra_is_pre_alert"
    const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
    const val EXTRA_SOUND_MODE = "extra_sound_mode"
    const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_BODY = "extra_reminder_body"

    private const val HEART_DHIKR_REQUEST_CODE = 3100

    private val prayerRequestCodes = mapOf(
        "fajr" to 1001,
        "dhuhr" to 1002,
        "asr" to 1003,
        "maghrib" to 1004,
        "isha" to 1005
    )

    private val prayerArabicNames = mapOf(
        "fajr" to "الفجر",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAllPrayers(context: Context, settings: YwmiSettings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Calendar.getInstance()
        val today = PrayerTimeCalculator.calculateForCalendar(
            calendar = now,
            latitude = settings.cityLat,
            longitude = settings.cityLng,
            timezoneHours = settings.cityTimezoneHours,
            methodId = settings.calcMethodId,
            asrJuristic = settings.asrJuristic
        )

        val prayerMap = mapOf(
            "fajr" to (today.fajrMinutes to settings.fajrSoundEnabled),
            "dhuhr" to (today.dhuhrMinutes to settings.dhuhrSoundEnabled),
            "asr" to (today.asrMinutes to settings.asrSoundEnabled),
            "maghrib" to (today.maghribMinutes to settings.maghribSoundEnabled),
            "isha" to (today.ishaMinutes to settings.ishaSoundEnabled)
        )

        prayerMap.forEach { (key, pair) ->
            val (minutes, enabled) = pair
            val baseCode = prayerRequestCodes[key] ?: return@forEach
            val preCode = baseCode + 50
            val name = prayerArabicNames[key] ?: key
            val muezzinId = settings.effectiveMuezzinFor(key)

            val mainIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_KEY, key)
                putExtra(EXTRA_PRAYER_NAME, name)
                putExtra(EXTRA_IS_PRE_ALERT, false)
                putExtra(EXTRA_SOUND_MODE, if (enabled) settings.prayerSoundMode else "silent")
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
            }
            val mainPi = PendingIntent.getBroadcast(
                context,
                baseCode,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (enabled) {
                val triggerCal = nextOccurrenceCalendar(minutes / 60, minutes % 60, now)
                scheduleExactOrFallback(am, triggerCal.timeInMillis, mainPi)
            } else {
                am.cancel(mainPi)
            }

            val preIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_KEY, key)
                putExtra(EXTRA_PRAYER_NAME, name)
                putExtra(EXTRA_IS_PRE_ALERT, true)
                putExtra(EXTRA_PRE_MINUTES, settings.prePrayerMinutes)
                putExtra(EXTRA_SOUND_MODE, "chime")
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
            }
            val prePi = PendingIntent.getBroadcast(
                context,
                preCode,
                preIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (enabled && settings.prePrayerMinutes > 0) {
                val preTotal = (minutes - settings.prePrayerMinutes + 1440) % 1440
                val preCal = nextOccurrenceCalendar(preTotal / 60, preTotal % 60, now)
                scheduleExactOrFallback(am, preCal.timeInMillis, prePi)
            } else {
                am.cancel(prePi)
            }
        }
    }

    fun scheduleHeartDhikr(context: Context, settings: YwmiSettings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HeartDhikrReceiver::class.java).apply {
            action = HeartDhikrReceiver.ACTION_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            HEART_DHIKR_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!settings.heartDhikrEnabled) {
            am.cancel(pi)
            return
        }

        val intervalMs = settings.heartDhikrIntervalMinutes.coerceAtLeast(1) * 60_000L
        val candidateMillis = System.currentTimeMillis() + intervalMs
        val candidateCal = Calendar.getInstance().apply { timeInMillis = candidateMillis }
        val minOfDay = candidateCal.get(Calendar.HOUR_OF_DAY) * 60 + candidateCal.get(Calendar.MINUTE)

        val triggerMillis = if (isInsideWindow(minOfDay, settings.heartDhikrStartMinutes, settings.heartDhikrEndMinutes)) {
            candidateMillis
        } else {
            nextOccurrenceCalendar(settings.heartDhikrStartMinutes / 60, settings.heartDhikrStartMinutes % 60, Calendar.getInstance()).timeInMillis
        }
        scheduleExactOrFallback(am, triggerMillis, pi)
    }

    fun cancelHeartDhikr(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HeartDhikrReceiver::class.java).apply {
            action = HeartDhikrReceiver.ACTION_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            HEART_DHIKR_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun isInsideWindow(minuteOfDay: Int, startMin: Int, endMin: Int): Boolean {
        return if (startMin <= endMin) {
            minuteOfDay in startMin..endMin
        } else {
            // Overnight window (e.g., 22:00 .. 04:00)
            minuteOfDay >= startMin || minuteOfDay <= endMin
        }
    }

    fun scheduleAllReminders(context: Context, reminders: List<ReminderEntity>) {
        reminders.forEach { scheduleReminder(context, it) }
    }

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = 2000 + reminder.id
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(EXTRA_REMINDER_BODY, reminder.body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!reminder.enabled) {
            am.cancel(pi)
            return
        }

        val days = reminder.daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        val nextMillis = computeNextReminderMillis(reminder.hour, reminder.minute, days)
        if (nextMillis != null) {
            scheduleExactOrFallback(am, nextMillis, pi)
        }
    }

    fun cancelReminder(context: Context, reminderId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            2000 + reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    private fun nextOccurrenceCalendar(hour: Int, minute: Int, now: Calendar): Calendar {
        return Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 1500L) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
    }

    private fun computeNextReminderMillis(hour: Int, minute: Int, days: Set<Int>): Long? {
        if (days.isEmpty()) return null
        val now = Calendar.getInstance()
        for (offset in 0..7) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_MONTH, offset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (days.contains(dow) && cal.timeInMillis > now.timeInMillis + 1500L) {
                return cal.timeInMillis
            }
        }
        return null
    }

    private fun scheduleExactOrFallback(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}
