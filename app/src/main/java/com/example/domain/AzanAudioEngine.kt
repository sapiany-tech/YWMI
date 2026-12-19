package com.example.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.data.content.MuezzinCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class AzanPlaybackState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val activeSourceId: String? = null, // muezzinId, "chime", or "test"
    val isOffline: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null
)

data class DeviceVolumeStatus(
    val alarmVolume: Int,
    val alarmMax: Int,
    val mediaVolume: Int,
    val mediaMax: Int
) {
    val alarmPercent: Int get() = if (alarmMax > 0) (alarmVolume * 100) / alarmMax else 0
    val mediaPercent: Int get() = if (mediaMax > 0) (mediaVolume * 100) / mediaMax else 0
    val isAlarmMuted: Boolean get() = alarmVolume <= 0
    val isMediaMuted: Boolean get() = mediaVolume <= 0
}

/**
 * Reliable, fixed Azan audio engine.
 * Fixes the root cause of silent Azan playback:
 * 1) Always sets AudioAttributes BEFORE setDataSource() and prepareAsync() (never after MediaPlayer.create()).
 * 2) Properly requests & abandons AudioFocus (API 26+ AudioFocusRequest + legacy fallback).
 * 3) Uses USAGE_MEDIA for manual previews (so users hear it even if alarm volume is muted) and USAGE_ALARM
 *    for scheduled prayer alarms (falling back to USAGE_MEDIA only if alarm stream volume is 0).
 * 4) Never swallows playback errors silently — emits clear StateFlow feedback & auto-resets UI state.
 */
object AzanAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var audioManagerRef: AudioManager? = null
    private var onCompleteCallback: (() -> Unit)? = null

    private val _state = MutableStateFlow(AzanPlaybackState())
    val state: StateFlow<AzanPlaybackState> = _state.asStateFlow()

    fun getVolumeStatus(context: Context): DeviceVolumeStatus {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return DeviceVolumeStatus(
            alarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM),
            alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM),
            mediaVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC),
            mediaMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        )
    }

    fun playMuezzin(
        context: Context,
        muezzinId: String,
        localFilePath: String? = null,
        isAlarmMode: Boolean = false,
        onCompleted: (() -> Unit)? = null
    ) {
        stop()
        val appCtx = context.applicationContext
        val muezzin = MuezzinCatalog.byId(muezzinId)
        val localFile = localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 10_000L }
        val fallbackLocal = File(appCtx.filesDir, "azan_audio/${muezzin.id}.mp3")
            .takeIf { it.exists() && it.length() > 10_000L }
        val resolvedFile = localFile ?: fallbackLocal
        val useBundled = muezzin.isBundled || (isAlarmMode && resolvedFile == null)
        val isOffline = resolvedFile != null || useBundled

        startInternal(
            context = appCtx,
            sourceId = muezzin.id,
            rawResId = if (resolvedFile == null && useBundled) R.raw.azan_default else null,
            file = resolvedFile,
            streamUrl = if (resolvedFile == null && !useBundled) muezzin.url else null,
            isOffline = isOffline,
            isAlarmMode = isAlarmMode,
            onCompleted = onCompleted
        )
    }

    fun playChime(
        context: Context,
        isAlarmMode: Boolean = false,
        onCompleted: (() -> Unit)? = null
    ) {
        stop()
        startInternal(
            context = context.applicationContext,
            sourceId = "chime",
            rawResId = R.raw.prayer_chime,
            file = null,
            streamUrl = null,
            isOffline = true,
            isAlarmMode = isAlarmMode,
            onCompleted = onCompleted
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
        abandonFocus()
        onCompleteCallback = null
        _state.value = AzanPlaybackState()
    }

    private fun startInternal(
        context: Context,
        sourceId: String,
        rawResId: Int?,
        file: File?,
        streamUrl: String?,
        isOffline: Boolean,
        isAlarmMode: Boolean,
        onCompleted: (() -> Unit)?
    ) {
        onCompleteCallback = onCompleted
        _state.value = AzanPlaybackState(
            isLoading = true,
            activeSourceId = sourceId,
            isOffline = isOffline
        )

        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManagerRef = am
        val vol = getVolumeStatus(context)

        // Crucial fix: preview ALWAYS uses USAGE_MEDIA so user hears it even if alarm volume is 0.
        // Alarm mode uses USAGE_ALARM, falling back to USAGE_MEDIA if device alarm stream is muted.
        val usage = if (isAlarmMode && !vol.isAlarmMuted) {
            AudioAttributes.USAGE_ALARM
        } else {
            AudioAttributes.USAGE_MEDIA
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        requestFocus(am, attrs)

        try {
            val mp = MediaPlayer()
            // MUST be set BEFORE setDataSource()!
            mp.setAudioAttributes(attrs)
            mp.setVolume(1.0f, 1.0f)

            when {
                file != null -> mp.setDataSource(context, Uri.fromFile(file))
                rawResId != null -> {
                    val afd = context.resources.openRawResourceFd(rawResId)
                        ?: throw IllegalStateException("تعذر فتح ملف الصوت المدمج.")
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                !streamUrl.isNullOrBlank() -> mp.setDataSource(streamUrl)
                else -> throw IllegalStateException("لا يوجد مصدر صوت صالح.")
            }

            mp.setOnPreparedListener { player ->
                try {
                    player.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isLoading = false,
                        durationMs = player.duration.coerceAtLeast(0),
                        errorMessage = null
                    )
                    startProgressPolling()
                } catch (e: Exception) {
                    handleFailure("تعذر بدء تشغيل الصوت: ${e.localizedMessage ?: ""}")
                }
            }

            mp.setOnCompletionListener {
                val cb = onCompleteCallback
                stop()
                cb?.invoke()
            }

            mp.setOnErrorListener { _, what, extra ->
                val msg = if (!isOffline) {
                    "تعذر تشغيل المقطع — تحقق من الاتصال بالإنترنت أو نزّل صوت المؤذن أولاً."
                } else {
                    "تعذر تشغيل الملف الصوتي (رمز $what/$extra)."
                }
                handleFailure(msg)
                true
            }

            mediaPlayer = mp
            mp.prepareAsync()
        } catch (e: Exception) {
            handleFailure(
                if (!isOffline) "لا يوجد اتصال بالإنترنت لتشغيل المقطع التجريبي."
                else "تعذر تشغيل الصوت: ${e.localizedMessage ?: "خطأ غير معروف"}"
            )
        }
    }

    private fun handleFailure(message: String) {
        val cb = onCompleteCallback
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        abandonFocus()
        onCompleteCallback = null
        _state.value = AzanPlaybackState(errorMessage = message)
        cb?.invoke()
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer ?: break
                try {
                    if (mp.isPlaying) {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition.coerceAtLeast(0),
                            durationMs = mp.duration.coerceAtLeast(0)
                        )
                    }
                } catch (_: Exception) {
                    break
                }
                delay(400L)
            }
        }
    }

    private fun requestFocus(am: AudioManager, attrs: AudioAttributes) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS) {
                            stop()
                        }
                    }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    if (attrs.usage == AudioAttributes.USAGE_ALARM) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonFocus() {
        val am = audioManagerRef ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
        focusRequest = null
    }
}
