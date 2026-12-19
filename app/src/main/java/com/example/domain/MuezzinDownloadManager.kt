package com.example.domain

import android.content.Context
import com.example.data.content.Muezzin
import com.example.data.local.DownloadedMuezzinEntity
import com.example.data.local.YwmiDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class MuezzinDownloadStatus {
    IDLE, DOWNLOADING, PAUSED, DOWNLOADED, ERROR
}

data class MuezzinDownloadState(
    val muezzinId: String,
    val status: MuezzinDownloadStatus = MuezzinDownloadStatus.IDLE,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val percentInt: Int get() = (progress * 100f).toInt()
}

/**
 * Resumable HTTP Range downloader for authentic Muezzin Azan MP3 files.
 * Never re-downloads completed files; supports Pause, Resume, and Delete.
 */
class MuezzinDownloadManager(
    private val context: Context,
    private val dao: YwmiDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val activeJobs = HashMap<String, Job>()
    private val activeCalls = HashMap<String, okhttp3.Call>()

    private val _states = MutableStateFlow<Map<String, MuezzinDownloadState>>(emptyMap())
    val states: StateFlow<Map<String, MuezzinDownloadState>> = _states.asStateFlow()

    private val _eventMessage = MutableStateFlow<String?>(null)
    val eventMessage: StateFlow<String?> = _eventMessage.asStateFlow()

    fun clearEventMessage() {
        _eventMessage.value = null
    }

    private fun azanDir(): File = File(context.filesDir, "azan_audio").apply { mkdirs() }
    fun finalFileFor(id: String): File = File(azanDir(), "$id.mp3")
    private fun partFileFor(id: String): File = File(azanDir(), "$id.part")

    fun getLocalFileIfReady(id: String): File? {
        val f = finalFileFor(id)
        return if (f.exists() && f.length() > 10_000L) f else null
    }

    fun syncInitialPartStates(muezzins: List<Muezzin>, downloadedEntities: List<DownloadedMuezzinEntity>) {
        val doneMap = downloadedEntities.associateBy { it.muezzinId }
        val next = _states.value.toMutableMap()
        for (m in muezzins) {
            if (activeJobs[m.id]?.isActive == true) continue
            val done = doneMap[m.id]
            val localFile = getLocalFileIfReady(m.id)
            if (m.isBundled || (done != null && localFile != null)) {
                next[m.id] = MuezzinDownloadState(
                    muezzinId = m.id,
                    status = MuezzinDownloadStatus.DOWNLOADED,
                    downloadedBytes = localFile?.length() ?: m.estimatedSizeBytes,
                    totalBytes = localFile?.length() ?: m.estimatedSizeBytes
                )
            } else {
                val part = partFileFor(m.id)
                if (part.exists() && part.length() > 0L) {
                    next[m.id] = MuezzinDownloadState(
                        muezzinId = m.id,
                        status = MuezzinDownloadStatus.PAUSED,
                        downloadedBytes = part.length(),
                        totalBytes = m.estimatedSizeBytes
                    )
                } else if (next[m.id]?.status != MuezzinDownloadStatus.ERROR) {
                    next[m.id] = MuezzinDownloadState(
                        muezzinId = m.id,
                        status = MuezzinDownloadStatus.IDLE,
                        totalBytes = m.estimatedSizeBytes
                    )
                }
            }
        }
        _states.value = next
    }

    fun startOrResume(muezzin: Muezzin) {
        if (muezzin.isBundled) {
            _eventMessage.value = "صوت ${muezzin.nameArabic} مدمج جاهز دون إنترنت."
            return
        }
        if (getLocalFileIfReady(muezzin.id) != null) {
            _eventMessage.value = "تم تنزيل هذا الصوت مسبقاً ويعمل دون إنترنت."
            return
        }
        if (activeJobs[muezzin.id]?.isActive == true) return

        val job = scope.launch {
            val part = partFileFor(muezzin.id)
            val target = finalFileFor(muezzin.id)
            val existingBytes = if (part.exists()) part.length() else 0L

            updateState(
                MuezzinDownloadState(
                    muezzinId = muezzin.id,
                    status = MuezzinDownloadStatus.DOWNLOADING,
                    downloadedBytes = existingBytes,
                    totalBytes = muezzin.estimatedSizeBytes
                )
            )

            try {
                val reqBuilder = Request.Builder().url(muezzin.url)
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }
                val call = client.newCall(reqBuilder.build())
                activeCalls[muezzin.id] = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        updateState(
                            MuezzinDownloadState(
                                muezzinId = muezzin.id,
                                status = MuezzinDownloadStatus.ERROR,
                                downloadedBytes = existingBytes,
                                totalBytes = muezzin.estimatedSizeBytes,
                                errorMessage = "تعذر التنزيل (رمز ${resp.code})"
                            )
                        )
                        _eventMessage.value = "تعذر تنزيل صوت ${muezzin.nameArabic} — تأكد من الاتصال."
                        return@launch
                    }

                    val body = resp.body ?: throw IllegalStateException("Empty body")
                    val append = existingBytes > 0L && resp.code == 206
                    val startOffset = if (append) existingBytes else 0L
                    val total = if (body.contentLength() > 0L) {
                        startOffset + body.contentLength()
                    } else {
                        muezzin.estimatedSizeBytes
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(part, append).use { output ->
                            val buffer = ByteArray(8 * 1024)
                            var written = startOffset
                            var read: Int
                            var lastEmit = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                written += read
                                if (written - lastEmit >= 32_768L) {
                                    lastEmit = written
                                    updateState(
                                        MuezzinDownloadState(
                                            muezzinId = muezzin.id,
                                            status = MuezzinDownloadStatus.DOWNLOADING,
                                            downloadedBytes = written,
                                            totalBytes = total
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (target.exists()) target.delete()
                    if (!part.renameTo(target)) {
                        part.copyTo(target, overwrite = true)
                        part.delete()
                    }
                    dao.insertDownloadedMuezzin(
                        DownloadedMuezzinEntity(
                            muezzinId = muezzin.id,
                            localPath = target.absolutePath,
                            sizeBytes = target.length()
                        )
                    )
                    updateState(
                        MuezzinDownloadState(
                            muezzinId = muezzin.id,
                            status = MuezzinDownloadStatus.DOWNLOADED,
                            downloadedBytes = target.length(),
                            totalBytes = target.length()
                        )
                    )
                    _eventMessage.value = "تم تنزيل أذان ${muezzin.nameArabic} بنجاح — يعمل الآن دون إنترنت."
                }
            } catch (_: CancellationException) {
                val pausedBytes = if (part.exists()) part.length() else 0L
                updateState(
                    MuezzinDownloadState(
                        muezzinId = muezzin.id,
                        status = MuezzinDownloadStatus.PAUSED,
                        downloadedBytes = pausedBytes,
                        totalBytes = muezzin.estimatedSizeBytes
                    )
                )
                _eventMessage.value = "تم إيقاف التنزيل مؤقتاً."
            } catch (e: Exception) {
                val pausedBytes = if (part.exists()) part.length() else 0L
                updateState(
                    MuezzinDownloadState(
                        muezzinId = muezzin.id,
                        status = if (pausedBytes > 0L) MuezzinDownloadStatus.PAUSED else MuezzinDownloadStatus.ERROR,
                        downloadedBytes = pausedBytes,
                        totalBytes = muezzin.estimatedSizeBytes,
                        errorMessage = "انقطع الاتصال — يمكنك الاستكمال لاحقاً."
                    )
                )
                _eventMessage.value = "تعذر إكمال التنزيل — تحقق من الإنترنت ثم اضغط استكمال."
            } finally {
                activeCalls.remove(muezzin.id)
                activeJobs.remove(muezzin.id)
            }
        }
        activeJobs[muezzin.id] = job
    }

    fun pause(muezzinId: String) {
        activeCalls[muezzinId]?.cancel()
        activeJobs[muezzinId]?.cancel()
    }

    suspend fun delete(muezzin: Muezzin) {
        pause(muezzin.id)
        if (muezzin.isBundled) {
            _eventMessage.value = "هذا الصوت مدمج مع التطبيق ولا يمكن حذفه."
            return
        }
        finalFileFor(muezzin.id).delete()
        partFileFor(muezzin.id).delete()
        dao.deleteDownloadedMuezzin(muezzin.id)
        updateState(
            MuezzinDownloadState(
                muezzinId = muezzin.id,
                status = MuezzinDownloadStatus.IDLE,
                downloadedBytes = 0L,
                totalBytes = muezzin.estimatedSizeBytes
            )
        )
        _eventMessage.value = "تم حذف أذان ${muezzin.nameArabic} وتحرير المساحة."
    }

    private fun updateState(state: MuezzinDownloadState) {
        _states.value = _states.value + (state.muezzinId to state)
    }
}
