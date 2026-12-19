package com.example.domain

import android.content.Context
import com.example.data.content.QuranReciters
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.YwmiDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class QuranDownloadManager(
    private val context: Context,
    private val dao: YwmiDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    // Key: "${reciterId}_$surahNum" -> progress 0f..1f
    private val _progressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progressMap: StateFlow<Map<String, Float>> = _progressMap.asStateFlow()

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()

    fun clearError() {
        _errorState.value = null
    }

    suspend fun downloadSurah(surahNum: Int, reciterId: String): Boolean = withContext(Dispatchers.IO) {
        val key = "${reciterId}_$surahNum"
        if (_progressMap.value.containsKey(key)) return@withContext false

        val reciter = QuranReciters.byId(reciterId)
        val url = reciter.surahUrl(surahNum)
        val targetDir = File(context.filesDir, "quran_audio/$reciterId").apply { mkdirs() }
        val tempFile = File(targetDir, "$surahNum.tmp")
        val finalFile = File(targetDir, "$surahNum.mp3")

        _progressMap.value = _progressMap.value + (key to 0.01f)
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    _errorState.value = "تعذر تنزيل السورة (رمز الاستجابة ${response.code})."
                    return@withContext false
                }
                val body = response.body ?: run {
                    _errorState.value = "ملف الصوت غير متاح حالياً."
                    return@withContext false
                }
                val totalBytes = body.contentLength().coerceAtLeast(-1L)
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var read: Int
                        var downloaded = 0L
                        var lastEmit = 0f
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = (downloaded.toFloat() / totalBytes).coerceIn(0f, 0.99f)
                                if (pct - lastEmit >= 0.03f) {
                                    _progressMap.value = _progressMap.value + (key to pct)
                                    lastEmit = pct
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (finalFile.exists()) finalFile.delete()
            tempFile.renameTo(finalFile)
            dao.insertDownloadedSurah(
                DownloadedSurahEntity(
                    compositeKey = key,
                    reciterId = reciterId,
                    surahNum = surahNum,
                    localPath = finalFile.absolutePath,
                    sizeBytes = finalFile.length()
                )
            )
            true
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            _errorState.value = "تعذر التنزيل — يرجى التأكد من اتصال الإنترنت."
            false
        } finally {
            _progressMap.value = _progressMap.value - key
        }
    }

    suspend fun deleteDownloadedSurah(entity: DownloadedSurahEntity) = withContext(Dispatchers.IO) {
        val file = File(entity.localPath)
        if (file.exists()) file.delete()
        dao.deleteDownloadedSurah(entity.compositeKey)
    }
}
