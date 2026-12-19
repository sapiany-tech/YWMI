package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.QuranReciters
import com.example.data.content.QuranRepository
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.SuccessGreen

@Composable
fun QuranScreen(
    viewModel: YwmiViewModel,
    onOpenSurah: (surahNum: Int, startAyah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val juzList by viewModel.juzList.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val loading by viewModel.quranLoading.collectAsStateWithLifecycle()
    val searchSurahs by viewModel.searchSurahs.collectAsStateWithLifecycle()
    val searchAyahs by viewModel.searchAyahs.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val todayKey = remember { YwmiViewModel.todayDateKey() }
    val wirdDone = if (settings.dailyWirdDateKey == todayKey) settings.dailyWirdPagesDone else 0
    val downloadedKeys = remember(downloaded) { downloaded.map { it.compositeKey }.toSet() }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "القرآن الكريم",
            subtitle = "الرسم العثماني (مصدر تنزيل) • ١١٤ سورة كاملة دون إنترنت"
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                viewModel.searchQuran(it)
            },
            placeholder = { Text("ابحث في السور أو الآيات...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = {
                        searchQuery = ""
                        viewModel.searchQuran("")
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("quran_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (searchQuery.isNotBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (searchSurahs.isNotEmpty()) {
                    item {
                        Text("السور المطابقة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(searchSurahs, key = { "ss_${it.number}" }) { s ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSurah(s.number, 1) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.name, fontFamily = AmiriFontFamily, style = MaterialTheme.typography.titleLarge)
                                Text("${s.revelationArabic} • ${s.ayahCount} آية", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (searchAyahs.isNotEmpty()) {
                    item {
                        Text(
                            "الآيات المطابقة (${searchAyahs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(searchAyahs, key = { "sa_${it.surahNumber}_${it.ayahNumber}" }) { hit ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSurah(hit.surahNumber, hit.ayahNumber) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${hit.surahName} • آية ${QuranRepository.toArabicDigits(hit.ayahNumber)} • ص ${hit.page}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = hit.ayahText,
                                    fontFamily = AmiriFontFamily,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (searchSurahs.isEmpty() && searchAyahs.isEmpty()) {
                    item {
                        Text(
                            text = "لم يتم العثور على نتائج مطابقة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        } else {
            // Daily Wird Tracker Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("الورد اليومي", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "أنجزت $wirdDone من ${settings.dailyWirdTargetPages} صفحات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.adjustDailyWirdDone(-1) },
                                modifier = Modifier.testTag("wird_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص صفحة")
                            }
                            IconButton(
                                onClick = { viewModel.adjustDailyWirdDone(1) },
                                modifier = Modifier.testTag("wird_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "إضافة صفحة", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (wirdDone.toFloat() / settings.dailyWirdTargetPages.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (wirdDone >= settings.dailyWirdTargetPages) SuccessGreen else MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 10, 20).forEach { target ->
                            FilterChip(
                                selected = settings.dailyWirdTargetPages == target,
                                onClick = { viewModel.updateDailyWirdTarget(target) },
                                label = { Text("$target ص") }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("السور") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الأجزاء") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("العلامات") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("التنزيلات") })
            }

            if (loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(surahs, key = { it.number }) { s ->
                                val key = "${settings.selectedReciterId}_${s.number}"
                                val isDownloaded = downloadedKeys.contains(key)
                                val prog = downloadProgress[key]
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenSurah(s.number, 1) }
                                        .testTag("surah_row_${s.number}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = QuranRepository.toArabicDigits(s.number),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = s.name,
                                                fontFamily = AmiriFontFamily,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${s.revelationArabic} • ${s.ayahCount} آية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (prog != null) {
                                            CircularProgressIndicator(
                                                progress = { prog },
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 3.dp
                                            )
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    if (!isDownloaded) viewModel.downloadSurah(s.number)
                                                    else viewModel.playSurah(s.number)
                                                },
                                                modifier = Modifier.testTag("surah_download_${s.number}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                                    contentDescription = if (isDownloaded) "محمّلة للاستماع دون إنترنت" else "تنزيل السورة",
                                                    tint = if (isDownloaded) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(juzList, key = { it.number }) { juz ->
                                val startSurahName = surahs.firstOrNull { it.number == juz.startSurah }?.name ?: ""
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenSurah(juz.startSurah, juz.startAyah) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                QuranRepository.toArabicDigits(juz.number),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(juz.nameArabic, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "يبدأ من $startSurahName • الآية ${juz.startAyah}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (bookmarks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("لا توجد علامات مرجعية محفوظة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(bookmarks, key = { it.key }) { b ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenSurah(b.surahNum, b.ayahNum) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    "${b.surahName} • الآية ${QuranRepository.toArabicDigits(b.ayahNum)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    b.ayahPreview,
                                                    fontFamily = AmiriFontFamily,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { viewModel.removeBookmark(b.key) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف العلامة")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text("اختيار القارئ:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    QuranReciters.available.forEach { reciter ->
                                        FilterChip(
                                            selected = settings.selectedReciterId == reciter.id,
                                            onClick = { viewModel.setReciter(reciter.id) },
                                            label = { Text("${reciter.nameArabic} (${reciter.styleArabic})") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            if (downloaded.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "لم تقم بتنزيل سور صوتية بعد. اضغط على أيقونة التنزيل بجانب أي سورة للاستماع إليها دون إنترنت.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(downloaded, key = { it.compositeKey }) { dl ->
                                    val sName = surahs.firstOrNull { it.number == dl.surahNum }?.name ?: "سورة ${dl.surahNum}"
                                    val reciter = QuranReciters.byId(dl.reciterId)
                                    val sizeMb = String.format("%.1f MB", dl.sizeBytes / (1024f * 1024f))
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sName, fontFamily = AmiriFontFamily, style = MaterialTheme.typography.titleLarge)
                                                Text("${reciter.nameArabic} • $sizeMb", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { viewModel.audioManager.playSurah(dl.surahNum, dl.reciterId) }) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { viewModel.deleteDownload(dl) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
