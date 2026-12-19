package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AzanAudioEngine

object NotificationHelper {
    const val CHANNEL_PRAYER_ID = "ywmi_prayer_channel_v2"
    const val CHANNEL_REMINDER_ID = "ywmi_reminder_channel"
    const val CHANNEL_HEART_DHIKR_SILENT_ID = "ywmi_heart_dhikr_silent"
    const val CHANNEL_HEART_DHIKR_SOUND_ID = "ywmi_heart_dhikr_sound"

    const val HEART_DHIKR_NOTIFICATION_ID = 9100

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Prayer channel is silent at the notification-sound layer so AzanPlaybackService controls
            // full muezzin playback cleanly without double audio collision!
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER_ID,
                context.getString(R.string.notification_channel_prayer_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_prayer_desc)
                enableVibration(true)
                setSound(null, null)
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDER_ID,
                context.getString(R.string.notification_channel_reminder_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_reminder_desc)
                enableVibration(true)
            }

            // Heart Dhikr silent heads-up channel (no sound, no vibrate unless requested)
            val hdSilent = NotificationChannel(
                CHANNEL_HEART_DHIKR_SILENT_ID,
                "ذكّر قلبك (صامت)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات ذكر الله والصلاة على النبي الهادئة دون صوت أو اهتزاز"
                setSound(null, null)
                enableVibration(false)
            }

            // Heart Dhikr optional soft-chime channel
            val hdSound = NotificationChannel(
                CHANNEL_HEART_DHIKR_SOUND_ID,
                "ذكّر قلبك (مع تنبيه صوتي لطيف)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات ذكر الله والصلاة على النبي مع نغمة قصيرة هادئة"
                setSound(
                    Uri.parse("android.resource://${context.packageName}/${R.raw.prayer_chime}"),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                enableVibration(false)
            }

            nm.createNotificationChannel(prayerChannel)
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(hdSilent)
            nm.createNotificationChannel(hdSound)
        }
    }

    fun showPrayerNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!canPostNotifications(context)) return
        createChannels(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PRAYER_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, notification)
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!canPostNotifications(context)) return
        createChannels(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, notification)
    }

    fun showHeartDhikrNotification(
        context: Context,
        title: String,
        dhikrText: String,
        withSound: Boolean,
        withVibrate: Boolean,
        durationSeconds: Int
    ) {
        if (!canPostNotifications(context)) return
        createChannels(context)
        val channelId = if (withSound) CHANNEL_HEART_DHIKR_SOUND_ID else CHANNEL_HEART_DHIKR_SILENT_ID

        // Tapping cancels/dismisses cleanly without opening extra screens
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            HEART_DHIKR_NOTIFICATION_ID,
            Intent(context, HeartDhikrReceiver::class.java).apply {
                action = HeartDhikrReceiver.ACTION_DISMISS
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(dhikrText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(dhikrText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setTimeoutAfter((durationSeconds.coerceIn(3, 15)) * 1000L)
            .setContentIntent(dismissIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Fixed ID prevents stacking/overlapping previous reminders
        nm.notify(HEART_DHIKR_NOTIFICATION_ID, notification)

        if (withVibrate) {
            triggerShortVibration(context)
        }
    }

    fun cancelHeartDhikrNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(HEART_DHIKR_NOTIFICATION_ID)
    }

    fun triggerShortVibration(context: Context) {
        try {
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(90L)
            }
        } catch (_: Exception) {
        }
    }

    fun playAlertAudio(context: Context, mode: String, muezzinId: String = "ahmad_al_nafees") {
        if (mode == "silent") {
            AzanAudioEngine.stop()
            return
        }
        if (mode == "azan") {
            AzanAudioEngine.playMuezzin(context, muezzinId = muezzinId, isAlarmMode = false)
        } else {
            AzanAudioEngine.playChime(context, isAlarmMode = false)
        }
    }

    fun stopAlertAudio() {
        AzanAudioEngine.stop()
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
