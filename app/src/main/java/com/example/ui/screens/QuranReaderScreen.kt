package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.QuranReciters
import com.example.data.content.QuranRepository
import com.example.ui.YwmiViewModel
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldDeepest
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import com.example.ui.theme.InkDark
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.SuccessGreen

@Composable
fun QuranReaderScreen(
    viewModel: YwmiViewModel,
    surahNum: Int,
    startAyah: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()

    val surah = remember(surahs, surahNum) { surahs.firstOrNull { it.number == surahNum } }
    val bookmarkKeys = remember(bookmarks) { bookmarks.map { it.key }.toSet() }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showFontDialog by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }

    val nightMode = settings.quranNightMode
    val readerBg = if (nightMode) EmeraldDeepest else IvoryLight
    val readerText = if (nightMode) IvoryLight else InkDark
    val readerAccent = if (nightMode) GoldBright else Color(0xFF0A3D30)
    val readerCard = if (nightMode) Color(0xFF0A2E25) else Color(0xFFF3ECE0)

    val dlKey = "${settings.selectedReciterId}_$surahNum"
    val isDownloaded = downloaded.any { it.compositeKey == dlKey }
    val dlProg = downloadProgress[dlKey]
    val isThisSurahPlaying = audioState.currentSurahNum == surahNum && audioState.isPlaying

    LaunchedEffect(surah, startAyah) {
        if (surah != null && startAyah > 1) {
            listState.scrollToItem(index = startAyah.coerceAtMost(surah.ayahs.size))
        }
        viewModel.saveLastRead(surahNum, startAyah.coerceAtLeast(1))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(readerBg)
    ) {
        YwmiTopBar(
            title = surah?.name ?: "القرآن الكريم",
            subtitle = surah?.let { "${it.revelationArabic} • ${QuranRepository.toArabicDigits(it.ayahCount)} آية • الرسم العثماني" },
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showFontDialog = true },
                    modifier = Modifier.testTag("reader_font_button")
                ) {
                    Icon(Icons.Rounded.FormatSize, contentDescription = "حجم الخط", tint = readerAccent)
                }
                IconButton(
                    onClick = { viewModel.setQuranNightMode(!nightMode) },
                    modifier = Modifier.testTag("reader_theme_toggle")
                ) {
                    Icon(
                        if (nightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "تبديل وضع القراءة",
                        tint = readerAccent
                    )
                }
            }
        )

        if (surah == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = readerAccent)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Ornate Surah Header Banner
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(readerCard, RoundedCornerShape(22.dp))
                            .border(1.dp, GoldAntique.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = surah.name,
                            fontFamily = AmiriFontFamily,
                            fontSize = 30.sp,
                            color = readerAccent,
                            textAlign = TextAlign.Center
                        )
                        GoldOrnamentDivider(color = GoldAntique.copy(alpha = 0.55f))
                        if (surah.number != 1 && surah.number != 9) {
                            Text(
                                text = QuranRepository.BASMALA_DISPLAY,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = (settings.quranFontSizeSp * 0.96f).sp,
                                color = readerText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Verses list — EXACT verbatim Uthmani text from Tanzil!
                items(surah.ayahs, key = { it.numberInSurah }) { ayah ->
                    val bKey = "${surah.number}:${ayah.numberInSurah}"
                    val isBookmarked = bookmarkKeys.contains(bKey)
                    val displayText = QuranRepository.splitDisplayBasmala(surah.number, ayah.numberInSurah, ayah.text)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(readerCard.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable { viewModel.saveLastRead(surah.number, ayah.numberInSurah) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$displayText  ﴿${QuranRepository.toArabicDigits(ayah.numberInSurah)}﴾",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = settings.quranFontSizeSp.sp,
                            lineHeight = (settings.quranFontSizeSp * 1.95f).sp,
                            color = readerText,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ج${QuranRepository.toArabicDigits(ayah.juz)} • ص${QuranRepository.toArabicDigits(ayah.page)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = readerAccent.copy(alpha = 0.8f)
                                )
                                if (ayah.sajda) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldAntique.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "سجدة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = readerAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        viewModel.toggleBookmark(surah.number, ayah.numberInSurah, surah.name, ayah.text)
                                        viewModel.saveLastRead(surah.number, ayah.numberInSurah)
                                    },
                                    modifier = Modifier.testTag("ayah_bookmark_${ayah.numberInSurah}")
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "علامة مرجعية",
                                        tint = readerAccent
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("${ayah.text} [${surah.name}: ${ayah.numberInSurah}]"))
                                        viewModel.emitToast("تم نسخ الآية")
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "نسخ الآية",
                                        tint = readerText.copy(alpha = 0.65f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${ayah.text}\n[${surah.name}: ${ayah.numberInSurah}]\n— تطبيق يومي – YWMI")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة الآية"))
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "مشاركة الآية",
                                        tint = readerText.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Integrated Audio Player Bar
            Surface(
                color = readerCard,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldAntique.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.playSurah(surah.number) },
                            modifier = Modifier.testTag("reader_play_pause_button")
                        ) {
                            if (audioState.isLoading && audioState.currentSurahNum == surah.number) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = readerAccent)
                            } else {
                                Icon(
                                    imageVector = if (isThisSurahPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isThisSurahPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
                                    tint = readerAccent
                                )
                            }
                        }
                        if (audioState.currentSurahNum == surah.number) {
                            IconButton(onClick = { viewModel.audioManager.stop() }) {
                                Icon(Icons.Rounded.Stop, contentDescription = "إيقاف", tint = readerText.copy(alpha = 0.7f))
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showReciterDialog = true }
                                .padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = QuranReciters.byId(settings.selectedReciterId).nameArabic,
                                style = MaterialTheme.typography.labelLarge,
                                color = readerAccent
                            )
                            Text(
                                text = if (isDownloaded) "محمّلة • تعمل دون إنترنت" else "اضغط لتغيير القارئ أو التنزيل",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDownloaded) SuccessGreen else readerText.copy(alpha = 0.7f)
                            )
                        }
                        if (dlProg != null) {
                            CircularProgressIndicator(
                                progress = { dlProg },
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = readerAccent
                            )
                        } else {
                            IconButton(
                                onClick = {
                                    if (!isDownloaded) viewModel.downloadSurah(surah.number)
                                    else viewModel.emitToast("السورة محفوظة مسبقاً للاستماع دون إنترنت")
                                },
                                modifier = Modifier.testTag("reader_download_button")
                            ) {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    contentDescription = "تنزيل للاستماع دون إنترنت",
                                    tint = if (isDownloaded) SuccessGreen else readerAccent
                                )
                            }
                        }
                    }

                    if (audioState.currentSurahNum == surah.number && audioState.durationMs > 0) {
                        Slider(
                            value = audioState.positionMs.toFloat().coerceIn(0f, audioState.durationMs.toFloat()),
                            onValueChange = { viewModel.audioManager.seekTo(it.toInt()) },
                            valueRange = 0f..audioState.durationMs.toFloat()
                        )
                    }
                }
            }
        }
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            title = { Text("حجم خط المصحف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = QuranRepository.BASMALA_DISPLAY,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = settings.quranFontSizeSp.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = settings.quranFontSizeSp,
                        onValueChange = { viewModel.setQuranFontSize(it) },
                        valueRange = 20f..40f
                    )
                    Text("الحجم الحالي: ${settings.quranFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showFontDialog = false }) { Text("تم") } }
        )
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = { Text("اختيار القارئ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuranReciters.available.forEach { reciter ->
                        FilterChip(
                            selected = settings.selectedReciterId == reciter.id,
                            onClick = {
                                viewModel.setReciter(reciter.id)
                                showReciterDialog = false
                            },
                            label = { Text("${reciter.nameArabic} — ${reciter.styleArabic}") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = "يمكن إضافة المزيد من القراء لاحقاً من خلال قائمة القراء.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") } }
        )
    }
}
