package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AzanAudioEngine

/**
 * Foreground mediaPlayback service so Azan finishes playing reliably even when the app is closed or screen is off.
 */
class AzanPlaybackService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_AZAN) {
            AzanAudioEngine.stop()
            stopForegroundAndRelease()
            return START_NOT_STICKY
        }

        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val soundMode = intent?.getStringExtra(EXTRA_SOUND_MODE) ?: "azan"
        val muezzinId = intent?.getStringExtra(EXTRA_MUEZZIN_ID) ?: "ahmad_al_nafees"
        val notifId = intent?.getIntExtra(EXTRA_NOTIF_ID, 505) ?: 505

        NotificationHelper.createChannels(this)
        val notification = buildAzanNotification(prayerName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(notifId, notification)
        }

        acquireWakeLock()

        if (soundMode == "azan") {
            AzanAudioEngine.playMuezzin(
                context = this,
                muezzinId = muezzinId,
                isAlarmMode = true,
                onCompleted = { stopForegroundAndRelease() }
            )
        } else if (soundMode == "chime") {
            AzanAudioEngine.playChime(
                context = this,
                isAlarmMode = true,
                onCompleted = { stopForegroundAndRelease() }
            )
        } else {
            stopForegroundAndRelease()
        }

        return START_NOT_STICKY
    }

    private fun buildAzanNotification(prayerName: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            510,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            511,
            Intent(this, AzanPlaybackService::class.java).apply { action = ACTION_STOP_AZAN },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_PRAYER_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد أذان $prayerName")
            .setContentText("حيّ على الصلاة، حيّ على الفلاح")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "إيقاف الأذان", stopIntent)
            .build()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ywmi:azan_playback").apply {
                setReferenceCounted(false)
                acquire(5 * 60 * 1000L) // Max 5 minutes safety timeout
            }
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundAndRelease() {
        try {
            wakeLock?.takeIf { it.isHeld }?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        AzanAudioEngine.stop()
        try {
            wakeLock?.takeIf { it.isHeld }?.release()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP_AZAN = "com.example.action.STOP_AZAN"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_SOUND_MODE = "extra_sound_mode"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"

        fun start(
            context: Context,
            prayerName: String,
            soundMode: String,
            muezzinId: String,
            notifId: Int
        ) {
            val intent = Intent(context, AzanPlaybackService::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_SOUND_MODE, soundMode)
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(EXTRA_NOTIF_ID, notifId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
