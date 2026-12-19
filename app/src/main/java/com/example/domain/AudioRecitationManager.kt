package com.example.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.content.QuranReciters
import com.example.data.local.YwmiDao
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

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val isOfflineFile: Boolean = false,
    val currentSurahNum: Int? = null,
    val currentReciterId: String = "ar.alafasy",
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null
)

class AudioRecitationManager(
    private val context: Context,
    private val dao: YwmiDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun playSurah(surahNum: Int, reciterId: String) {
        val current = _state.value
        if (current.currentSurahNum == surahNum && current.currentReciterId == reciterId && mediaPlayer != null) {
            togglePlayPause()
            return
        }

        stop()
        _state.value = AudioPlayerState(
            isLoading = true,
            currentSurahNum = surahNum,
            currentReciterId = reciterId
        )

        scope.launch {
            val localEntry = dao.getDownloadedSurah(reciterId, surahNum)
            val localFile = localEntry?.localPath?.let { File(it) }
            val useLocal = localFile != null && localFile.exists() && localFile.length() > 1000L

            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
            }
            mediaPlayer = mp

            try {
                if (useLocal && localFile != null) {
                    mp.setDataSource(context, Uri.fromFile(localFile))
                } else {
                    val reciter = QuranReciters.byId(reciterId)
                    mp.setDataSource(reciter.surahUrl(surahNum))
                }
                mp.setOnPreparedListener { player ->
                    player.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isLoading = false,
                        isOfflineFile = useLocal,
                        durationMs = player.duration.coerceAtLeast(0),
                        errorMessage = null
                    )
                    startProgressUpdates()
                }
                mp.setOnCompletionListener {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = 0)
                    progressJob?.cancel()
                }
                mp.setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isLoading = false,
                        errorMessage = if (useLocal) {
                            "تعذر تشغيل الملف المحفوظ."
                        } else {
                            "تعذر تشغيل التلاوة — تحقق من الاتصال بالإنترنت أو نزّل السورة للاستماع دون إنترنت."
                        }
                    )
                    true
                }
                mp.prepareAsync()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isLoading = false,
                    errorMessage = "لا يوجد اتصال بالإنترنت لتشغيل السورة غير المحمّلة."
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = _state.value.copy(isPlaying = false)
                progressJob?.cancel()
            } else {
                mp.start()
                _state.value = _state.value.copy(isPlaying = true)
                startProgressUpdates()
            }
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Int) {
        try {
            mediaPlayer?.seekTo(positionMs)
            _state.value = _state.value.copy(positionMs = positionMs)
        } catch (_: Exception) {
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = AudioPlayerState(currentReciterId = _state.value.currentReciterId)
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    try {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition.coerceAtLeast(0),
                            durationMs = mp.duration.coerceAtLeast(0)
                        )
                    } catch (_: Exception) {
                        break
                    }
                }
                delay(500)
            }
        }
    }
}
