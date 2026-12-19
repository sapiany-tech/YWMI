package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: YwmiViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.buildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.emitToast("تم تصدير النسخة الاحتياطية بنجاح")
                } catch (_: Exception) {
                    viewModel.emitToast("تعذر حفظ ملف النسخة الاحتياطية")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                    if (!json.isNullOrBlank()) {
                        viewModel.restoreFromBackupJson(json)
                    }
                } catch (_: Exception) {
                    viewModel.emitToast("تعذر قراءة الملف المختار")
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "الإعدادات",
            subtitle = "مجاني بالكامل • بدون إعلانات • دون تتبع",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Theme Mode
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("المظهر العام", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("dark" to "داكن", "light" to "فاتح", "system" to "حسب النظام").forEach { (mode, label) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("settings_theme_$mode")
                                )
                            }
                        }
                    }
                }
            }

            // Font Scale Control
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "حجم خط الواجهة (${(settings.uiFontScale * 100).toInt()}%)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = settings.uiFontScale,
                            onValueChange = { viewModel.setUiFontScale(it) },
                            valueRange = 0.85f..1.25f
                        )
                        Text(
                            "حجم خط المصحف (${settings.quranFontSizeSp.toInt()} sp)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = settings.quranFontSizeSp,
                            onValueChange = { viewModel.setQuranFontSize(it) },
                            valueRange = 20f..40f
                        )
                    }
                }
            }

            // Prayer & Notifications Shortcuts
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.LocationCity,
                    title = "المدينة وإعدادات الصلاة والأذان",
                    subtitle = settings.cityName,
                    onClick = { onNavigate("prayer") },
                    testTag = "settings_prayer_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "أصوات المؤذنين واختبار الأذان",
                    subtitle = "معاينة وتنزيل المؤذنين وفحص صوت الجهاز",
                    onClick = { onNavigate("muezzins") },
                    testTag = "settings_muezzins_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "ذكّر قلبك",
                    subtitle = if (settings.heartDhikrEnabled) "مفعّل • كل ${settings.heartDhikrIntervalMinutes} دقيقة" else "متوقف مؤقتاً",
                    onClick = { onNavigate("heart_dhikr") },
                    testTag = "settings_heart_dhikr_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "التذكيرات والتنبيهات اليومية",
                    subtitle = "الأذكار، الورد، سورة الكهف، الاستغفار",
                    onClick = { onNavigate("reminders") },
                    testTag = "settings_reminders_row"
                )
            }

            // Local Backup & Restore (SAF zero-permission)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("النسخ الاحتياطي والاستعادة (محلياً)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "احفظ علاماتك المرجعية ومفضلاتك وسجل المسبحة وأعمال الخير والتذكيرات وإعداداتك في ملف JSON على هاتفك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportLauncher.launch("ywmi_backup_${YwmiViewModel.todayDateKey()}.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_backup_export")
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير نسخة")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_backup_import")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استعادة")
                            }
                        }
                    }
                }
            }

            // Share, About, Contact
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Share,
                    title = "مشاركة تطبيق يومي – YWMI",
                    subtitle = "انشر الخير وشارك التطبيق مع أحبابك",
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "تطبيق يومي – YWMI: رفيقك إلى الطاعة كل يوم\nالقرآن الكريم، الأذكار، المسبحة، مواقيت الصلاة والأذان، الأدعية، حديث اليوم، والتقويم الهجري.\nمجاني بالكامل وبدون إعلانات.\nصفحتنا على فيسبوك: https://www.facebook.com/share/1FqGoWqQXH/"
                            )
                        }
                        context.startActivity(Intent.createChooser(share, "مشاركة التطبيق"))
                    },
                    testTag = "settings_share_app"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Info,
                    title = "من نحن",
                    subtitle = "يومي مشروع أخوي مشترك",
                    onClick = { onNavigate("about") },
                    testTag = "settings_about_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.ContactPhone,
                    title = "تواصل معنا",
                    subtitle = "اليمن – المعرص • صفحتنا على فيسبوك",
                    onClick = { onNavigate("contact") },
                    testTag = "settings_contact_row"
                )
            }

            // Content Sources Attribution
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("مصادر المحتوى الديني:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "• النص القرآني: طبعة تنزيل (Tanzil Uthmani) عبر AlQuran Cloud — محفوظ بالرسم العثماني دون أي تعديل.",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "• الأذكار والأدعية: حصن المسلم والقرآن الكريم والسنة النبوية الصحيحة.",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "• الأحاديث: صحيح البخاري وصحيح مسلم والسنن الصحيحة والحسنة.",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "• التلاوات الصوتية: شبكة القرآن الكريم (Islamic Network CDN) عند توفر الإنترنت أو بعد التنزيل.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
