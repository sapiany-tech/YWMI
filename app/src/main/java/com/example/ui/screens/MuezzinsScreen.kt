package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.Muezzin
import com.example.data.content.MuezzinCatalog
import com.example.domain.MuezzinDownloadState
import com.example.domain.MuezzinDownloadStatus
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import kotlinx.coroutines.delay
import java.util.Locale

private val prayerSlots = listOf(
    "fajr" to "الفجر",
    "dhuhr" to "الظهر",
    "asr" to "العصر",
    "maghrib" to "المغرب",
    "isha" to "العشاء"
)

@Composable
fun MuezzinsScreen(
    viewModel: YwmiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloadStates by viewModel.muezzinDownloadStates.collectAsStateWithLifecycle()
    val downloadedList by viewModel.downloadedMuezzins.collectAsStateWithLifecycle()
    val playback by viewModel.azanPlaybackState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var volumeStatus by remember { mutableStateOf(viewModel.getDeviceVolumeStatus()) }
    var editingPrayerKey by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            volumeStatus = viewModel.getDeviceVolumeStatus()
            delay(1500L)
        }
    }

    val totalDownloadedBytes = remember(downloadedList) {
        downloadedList.sumOf { it.sizeBytes }
    }
    val totalDownloadedMb = String.format(Locale.US, "%.1f MB", totalDownloadedBytes / (1024f * 1024f))
    val defaultMuezzin = remember(settings.defaultMuezzinId) { MuezzinCatalog.byId(settings.defaultMuezzinId) }
    val isTestingDefault = (playback.isPlaying || playback.isLoading) &&
        (playback.activeSourceId == settings.defaultMuezzinId || playback.activeSourceId == "chime")

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "أصوات المؤذنين والأذان",
            subtitle = "استمع، نزّل لمرة واحدة، واعمل دون إنترنت",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Audio Diagnostics & Quick Test Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (volumeStatus.isAlarmMuted) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (volumeStatus.isAlarmMuted) Icons.Rounded.WarningAmber else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (volumeStatus.isAlarmMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "فحص صوت الجهاز واختبار الأذان",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (volumeStatus.isAlarmMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VolumePill(
                                label = "صوت المنبه",
                                percent = volumeStatus.alarmPercent,
                                muted = volumeStatus.isAlarmMuted,
                                modifier = Modifier.weight(1f)
                            )
                            VolumePill(
                                label = "صوت الوسائط",
                                percent = volumeStatus.mediaPercent,
                                muted = volumeStatus.isMediaMuted,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (volumeStatus.isAlarmMuted) {
                            Text(
                                text = "تنبيه: مستوى صوت المنبه في جهازك منخفض إلى الصفر. عند موعد الصلاة سيحاول التطبيق التشغيل عبر الوسائط تلقائياً، ولكن يُفضّل رفع صوت المنبه لضمان السماع.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else {
                            Text(
                                text = "المؤذن الافتراضي الحالي: ${defaultMuezzin.nameArabic}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleTestAzan() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("muezzins_test_audio_button")
                            ) {
                                if (playback.isLoading && isTestingDefault) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isTestingDefault) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isTestingDefault) "إيقاف الاختبار" else "اختبار صوت الأذان الآن")
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("muezzins_sound_settings_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "إعدادات صوت الهاتف")
                            }
                        }
                    }
                }
            }

            // Storage summary card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("المساحة المستخدمة للأصوات المحمّلة:", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = totalDownloadedMb,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Muezzins Catalog
            item {
                Text(
                    text = "قائمة المؤذنين المعتمدين",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(MuezzinCatalog.list, key = { it.id }) { muezzin ->
                val dlState = downloadStates[muezzin.id] ?: MuezzinDownloadState(
                    muezzinId = muezzin.id,
                    status = if (muezzin.isBundled) MuezzinDownloadStatus.DOWNLOADED else MuezzinDownloadStatus.IDLE,
                    downloadedBytes = if (muezzin.isBundled) muezzin.estimatedSizeBytes else 0L,
                    totalBytes = muezzin.estimatedSizeBytes
                )
                val isDefault = settings.defaultMuezzinId == muezzin.id
                val isThisPlaying = playback.isPlaying && playback.activeSourceId == muezzin.id
                val isThisLoading = playback.isLoading && playback.activeSourceId == muezzin.id

                MuezzinCard(
                    muezzin = muezzin,
                    downloadState = dlState,
                    isDefault = isDefault,
                    isPlaying = isThisPlaying,
                    isLoading = isThisLoading,
                    onPreviewClick = { viewModel.previewMuezzin(muezzin) },
                    onDownloadOrResume = { viewModel.startOrResumeMuezzinDownload(muezzin) },
                    onPause = { viewModel.pauseMuezzinDownload(muezzin.id) },
                    onDelete = { viewModel.deleteMuezzinDownload(muezzin) },
                    onSetDefault = {
                        if (dlState.status == MuezzinDownloadStatus.DOWNLOADED || muezzin.isBundled) {
                            viewModel.setDefaultMuezzin(muezzin.id)
                        } else {
                            viewModel.emitToast("نزّل صوت المؤذن أولاً ليشتغل تلقائياً دون إنترنت عند الأذان.")
                            viewModel.startOrResumeMuezzinDownload(muezzin)
                        }
                    }
                )
            }

            // Optional Per-Prayer Muezzin Assignment
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تخصيص مؤذن لكل صلاة (اختياري)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "يمكنك استخدام المؤذن الافتراضي لجميع الصلوات أو اختيار مؤذن مختلف لكل صلاة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        prayerSlots.forEach { (key, name) ->
                            val overrideId = when (key) {
                                "fajr" -> settings.fajrMuezzinId
                                "dhuhr" -> settings.dhuhrMuezzinId
                                "asr" -> settings.asrMuezzinId
                                "maghrib" -> settings.maghribMuezzinId
                                "isha" -> settings.ishaMuezzinId
                                else -> ""
                            }
                            val label = if (overrideId.isBlank()) {
                                "الافتراضي (${defaultMuezzin.nameArabic})"
                            } else {
                                MuezzinCatalog.byId(overrideId).nameArabic
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingPrayerKey = key to name }
                                    .testTag("muezzin_prayer_slot_$key")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPrayerKey?.let { (prayerKey, prayerTitle) ->
        AlertDialog(
            onDismissRequest = { editingPrayerKey = null },
            title = { Text("اختر مؤذن صلاة $prayerTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = when (prayerKey) {
                            "fajr" -> settings.fajrMuezzinId.isBlank()
                            "dhuhr" -> settings.dhuhrMuezzinId.isBlank()
                            "asr" -> settings.asrMuezzinId.isBlank()
                            "maghrib" -> settings.maghribMuezzinId.isBlank()
                            "isha" -> settings.ishaMuezzinId.isBlank()
                            else -> true
                        },
                        onClick = {
                            viewModel.setPrayerMuezzin(prayerKey, "")
                            editingPrayerKey = null
                        },
                        label = { Text("استخدام الافتراضي (${defaultMuezzin.nameArabic})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    MuezzinCatalog.list.forEach { m ->
                        val ready = m.isBundled || downloadStates[m.id]?.status == MuezzinDownloadStatus.DOWNLOADED
                        val isSelected = when (prayerKey) {
                            "fajr" -> settings.fajrMuezzinId == m.id
                            "dhuhr" -> settings.dhuhrMuezzinId == m.id
                            "asr" -> settings.asrMuezzinId == m.id
                            "maghrib" -> settings.maghribMuezzinId == m.id
                            "isha" -> settings.ishaMuezzinId == m.id
                            else -> false
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (ready) {
                                    viewModel.setPrayerMuezzin(prayerKey, m.id)
                                    editingPrayerKey = null
                                } else {
                                    viewModel.emitToast("نزّل صوت ${m.nameArabic} أولاً لتعيينه لهذه الصلاة.")
                                }
                            },
                            label = {
                                Text(
                                    text = "${m.nameArabic}${if (ready) "" else " (يتطلب تنزيلاً)"}",
                                    color = if (ready) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingPrayerKey = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun VolumePill(
    label: String,
    percent: Int,
    muted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (muted) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (muted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
            Text(
                text = if (muted) "مكتوم" else "$percent%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (muted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MuezzinCard(
    muezzin: Muezzin,
    downloadState: MuezzinDownloadState,
    isDefault: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPreviewClick: () -> Unit,
    onDownloadOrResume: () -> Unit,
    onPause: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit
) {
    val isReady = muezzin.isBundled || downloadState.status == MuezzinDownloadStatus.DOWNLOADED
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDefault) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isDefault) 1.5.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("muezzin_card_${muezzin.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = muezzin.nameArabic,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = muezzin.nameArabic,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isDefault) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "الافتراضي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${muezzin.titleArabic} • ${muezzin.estimatedSizeMbText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onPreviewClick,
                    modifier = Modifier.testTag("muezzin_preview_${muezzin.id}")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف المعاينة" else "معاينة صوت ${muezzin.nameArabic}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Progress bar while downloading or paused
            if (downloadState.status == MuezzinDownloadStatus.DOWNLOADING ||
                downloadState.status == MuezzinDownloadStatus.PAUSED
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { downloadState.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val doneMb = String.format(Locale.US, "%.1f", downloadState.downloadedBytes / (1024f * 1024f))
                        val totalMb = String.format(Locale.US, "%.1f", downloadState.totalBytes.coerceAtLeast(1L) / (1024f * 1024f))
                        Text(
                            text = if (downloadState.status == MuezzinDownloadStatus.PAUSED) {
                                "متوقف مؤقتاً ($doneMb / $totalMb MB)"
                            } else {
                                "جارٍ التنزيل ($doneMb / $totalMb MB)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${downloadState.percentInt}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (downloadState.status == MuezzinDownloadStatus.ERROR && !downloadState.errorMessage.isNullOrBlank()) {
                Text(
                    text = downloadState.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isReady -> {
                        if (!isDefault) {
                            Button(
                                onClick = onSetDefault,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("muezzin_set_default_${muezzin.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تعيين افتراضي")
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (muezzin.isBundled) "مدمج وجاهز أوفلاين" else "محمّل ويعمل أوفلاين",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (!muezzin.isBundled) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("muezzin_delete_${muezzin.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف أذان ${muezzin.nameArabic}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    downloadState.status == MuezzinDownloadStatus.DOWNLOADING -> {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("muezzin_pause_${muezzin.id}")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إيقاف مؤقت")
                        }
                    }

                    downloadState.status == MuezzinDownloadStatus.PAUSED -> {
                        Button(
                            onClick = onDownloadOrResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("muezzin_resume_${muezzin.id}")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استكمال التنزيل")
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("muezzin_cancel_part_${muezzin.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "إلغاء التنزيل الجزئي",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = onDownloadOrResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("muezzin_download_${muezzin.id}")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تنزيل للاستخدام أوفلاين")
                        }
                    }
                }
            }
        }
    }
}
