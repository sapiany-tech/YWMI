package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.HadithCardRenderer
import com.example.domain.HijriCalendarHelper
import com.example.ui.YwmiViewModel
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.YwmiBrandMark
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeepest
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private data class QuickShortcut(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val testTag: String
)

@Composable
fun HomeScreen(
    viewModel: YwmiViewModel,
    onNavigate: (String) -> Unit,
    onOpenQuranSurah: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val schedule by viewModel.todaySchedule.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentMinuteOfDay by remember { mutableIntStateOf(currentMinute()) }
    var currentSecond by remember { mutableIntStateOf(currentSecond()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentMinuteOfDay = currentMinute()
            currentSecond = currentSecond()
            delay(1000L)
        }
    }

    val calendar = remember(currentMinuteOfDay / 60) { Calendar.getInstance() }
    val hijriDate = remember(calendar, settings.hijriDayOffset) {
        HijriCalendarHelper.gregorianToHijri(calendar, settings.hijriDayOffset)
    }
    val gregorianText = remember(calendar) { HijriCalendarHelper.formatGregorianArabic(calendar) }
    val nextPrayer = schedule.nextPrayer(currentMinuteOfDay)
    val remHours = (nextPrayer.remainingMinutes - (if (currentSecond > 0) 1 else 0)).coerceAtLeast(0) / 60
    val remMins = (nextPrayer.remainingMinutes - (if (currentSecond > 0) 1 else 0)).coerceAtLeast(0) % 60
    val remSecs = if (currentSecond > 0) 60 - currentSecond else 0

    val greeting = remember(currentMinuteOfDay) {
        val h = currentMinuteOfDay / 60
        when {
            h in 4..11 -> "صباح الخير والبركة"
            h in 12..16 -> "طاب يومك بذكر الله"
            h in 17..20 -> "مساء السكينة والطمأنينة"
            else -> "ليلة هادئة ومباركة"
        }
    }

    val lastSurahName = remember(surahs, settings.lastReadSurah) {
        surahs.firstOrNull { it.number == settings.lastReadSurah }?.name ?: "سورة الفاتحة"
    }

    val shortcuts = remember {
        listOf(
            QuickShortcut("القرآن", Icons.Rounded.MenuBook, "quran", "shortcut_quran"),
            QuickShortcut("الأذكار", Icons.Rounded.AutoAwesome, "adhkar", "shortcut_adhkar"),
            QuickShortcut("المسبحة", Icons.Rounded.RadioButtonChecked, "tasbih", "shortcut_tasbih"),
            QuickShortcut("الأدعية", Icons.Rounded.VolunteerActivism, "duas", "shortcut_duas"),
            QuickShortcut("حديث اليوم", Icons.Rounded.FormatQuote, "hadith", "shortcut_hadith"),
            QuickShortcut("أعمال الخير", Icons.Rounded.Favorite, "good_deeds", "shortcut_good_deeds"),
            QuickShortcut("التذكيرات", Icons.Rounded.NotificationsActive, "reminders", "shortcut_reminders"),
            QuickShortcut("التقويم", Icons.Rounded.CalendarMonth, "hijri", "shortcut_hijri")
        )
    }

    val prayerPills = remember(schedule) {
        listOf(
            Triple("fajr", "الفجر", schedule.formatTime12h(schedule.fajrMinutes)),
            Triple("dhuhr", "الظهر", schedule.formatTime12h(schedule.dhuhrMinutes)),
            Triple("asr", "العصر", schedule.formatTime12h(schedule.asrMinutes)),
            Triple("maghrib", "المغرب", schedule.formatTime12h(schedule.maghribMinutes)),
            Triple("isha", "العشاء", schedule.formatTime12h(schedule.ishaMinutes))
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Luxury Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, GoldAntique.copy(alpha = 0.42f), RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_home_hero),
                    contentDescription = "خلفية ترحيبية إسلامية",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(226.dp),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(226.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    EmeraldDeepest.copy(alpha = 0.90f),
                                    EmeraldDeepest.copy(alpha = 0.62f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(226.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YwmiBrandMark(size = 42.dp, bgColor = EmeraldDeepest)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "يومي – YWMI",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = GoldBright
                                )
                                Text(
                                    text = "رفيقك إلى الطاعة كل يوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryLight.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "الإعدادات",
                                tint = GoldBright
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryLight
                        )
                        Text(
                            text = hijriDate.formattedArabic(),
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                        Text(
                            text = "$gregorianText • ${settings.cityName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryLight.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Next Prayer Live Countdown Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onNavigate("prayer") }
                    .testTag("home_next_prayer_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "الصلاة القادمة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "الصلاة القادمة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${nextPrayer.nameArabic} • ${schedule.formatTime12h(nextPrayer.targetMinutes)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d:%02d", remHours, remMins, remSecs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(prayerPills) { (key, name, time) ->
                            val isNext = key == nextPrayer.key
                            val alpha by animateFloatAsState(
                                targetValue = if (isNext) 1f else 0.72f,
                                animationSpec = spring(),
                                label = "pill"
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isNext) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
                                modifier = Modifier.border(
                                    width = if (isNext) 0.dp else 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isNext) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = time,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Continue Reading Quran Shortcut
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onOpenQuranSurah(settings.lastReadSurah, settings.lastReadAyah) }
                    .testTag("home_continue_quran_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "متابعة القراءة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "متابعة تلاوة القرآن",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$lastSurahName • الآية ${settings.lastReadAyah}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "اقرأ الآن",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // «ذكّر قلبك» Quick Access Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onNavigate("heart_dhikr") }
                    .testTag("home_heart_dhikr_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "ذكّر قلبك",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ذكّر قلبك",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (settings.heartDhikrEnabled) {
                                    "مفعّل • كل ${settings.heartDhikrIntervalMinutes} دقيقة"
                                } else {
                                    "تذكير لطيف بالصلاة على النبي ﷺ وذكر الله"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (settings.heartDhikrEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (settings.heartDhikrEnabled) "نشط" else "إعداد",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.heartDhikrEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Quick Shortcuts 4x2 Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "أقسام يومي",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                for (rowItems in shortcuts.chunked(4)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onNavigate(item.route) }
                                    .testTag(item.testTag),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Hadith of the Day Card
        item {
            val hadith = viewModel.todayHadith
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, GoldAntique.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .clickable { onNavigate("hadith") }
                    .testTag("home_hadith_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hadith_card_bg),
                    contentDescription = "بطاقة حديث اليوم",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(EmeraldDeepest.copy(alpha = 0.45f))
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حديث اليوم",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                        IconButton(
                            onClick = {
                                scope.launch { HadithCardRenderer.shareHadithCard(context, hadith) }
                            },
                            modifier = Modifier.testTag("home_share_hadith_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "مشاركة بطاقة الحديث",
                                tint = GoldBright
                            )
                        }
                    }
                    Text(
                        text = hadith.text,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryLight,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    GoldOrnamentDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = hadith.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hadith.grade,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryLight.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

private fun currentMinute(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

private fun currentSecond(): Int = Calendar.getInstance().get(Calendar.SECOND)
