package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.HeartDhikrData
import com.example.notifications.HeartDhikrOverlayController
import com.example.notifications.NotificationHelper
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

private val intervalPresets = listOf(1, 2, 5, 10, 15, 30)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeartDhikrScreen(
    viewModel: YwmiViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var customIntervalText by remember { mutableStateOf(settings.heartDhikrIntervalMinutes.toString()) }
    var editingTimeSlot by remember { mutableStateOf<String?>(null) } // "start" or "end"
    var canDrawOverlay by remember { mutableStateOf(HeartDhikrOverlayController.canDrawOverlays(context)) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.canPostNotifications(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            canDrawOverlay = HeartDhikrOverlayController.canDrawOverlays(context)
            hasNotifPerm = NotificationHelper.canPostNotifications(context)
            delay(1500L)
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
        viewModel.emitToast(if (granted) "تم تفعيل صلاحية الإشعارات" else "يمكنك تفعيل الإشعارات لاحقاً من الإعدادات")
    }

    val enabledIds = remember(settings.heartDhikrEnabledIdsCsv) {
        settings.heartDhikrEnabledIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "ذكّر قلبك",
            subtitle = "تذكير لطيف بالصلاة على النبي ﷺ وذكر الله",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Master Toggle Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Column {
                                    Text(
                                        text = if (settings.heartDhikrEnabled) "التذكيرات مفعّلة الآن" else "التذكيرات متوقفة مؤقتاً",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "كل ${settings.heartDhikrIntervalMinutes} د • ${formatMinutes(settings.heartDhikrStartMinutes)} – ${formatMinutes(settings.heartDhikrEndMinutes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Switch(
                                checked = settings.heartDhikrEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.setHeartDhikrEnabled(enabled)
                                },
                                modifier = Modifier.testTag("heart_dhikr_master_switch")
                            )
                        }

                        Button(
                            onClick = { viewModel.previewHeartDhikrBanner() },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("heart_dhikr_preview_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("معاينة التذكير الجانبي الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Notification permission notice (only if missing on API 33+)
            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("فعّل إذن الإشعارات ليظهر التذكير عند إغلاق التطبيق.", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("تفعيل")
                            }
                        }
                    }
                }
            }

            // Interval & Order Settings Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("الفاصل الزمني بين التذكيرات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(intervalPresets) { min ->
                                FilterChip(
                                    selected = settings.heartDhikrIntervalMinutes == min,
                                    onClick = { viewModel.setHeartDhikrInterval(min) },
                                    label = { Text(if (min == 1) "دقيقة" else "$min د") },
                                    modifier = Modifier.testTag("hd_interval_$min")
                                )
                            }
                            item {
                                val isCustom = settings.heartDhikrIntervalMinutes !in intervalPresets
                                FilterChip(
                                    selected = isCustom,
                                    onClick = {
                                        customIntervalText = settings.heartDhikrIntervalMinutes.toString()
                                        showCustomIntervalDialog = true
                                    },
                                    label = { Text(if (isCustom) "مخصص (${settings.heartDhikrIntervalMinutes} د)" else "مخصص") },
                                    modifier = Modifier.testTag("hd_interval_custom")
                                )
                            }
                        }

                        Text("ترتيب ظهور الأذكار", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.heartDhikrOrderMode == "sequential",
                                onClick = { viewModel.setHeartDhikrOrderMode("sequential") },
                                label = { Text("بالتناوب بالترتيب") },
                                modifier = Modifier.testTag("hd_order_sequential")
                            )
                            FilterChip(
                                selected = settings.heartDhikrOrderMode == "random",
                                onClick = { viewModel.setHeartDhikrOrderMode("random") },
                                label = { Text("عشوائي تلقائي") },
                                modifier = Modifier.testTag("hd_order_random")
                            )
                        }

                        Text("أوقات العمل اليومية", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingTimeSlot = "start" },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hd_start_time_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("من: ${formatMinutes(settings.heartDhikrStartMinutes)}")
                            }
                            OutlinedButton(
                                onClick = { editingTimeSlot = "end" },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hd_end_time_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إلى: ${formatMinutes(settings.heartDhikrEndMinutes)}")
                            }
                        }
                    }
                }
            }

            // Visual Banner Style & Quiet Defaults Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("مظهر الإشعار الجانبي وهدوئه", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                        Text("جهة ظهور التذكير:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.heartDhikrSide == "right",
                                onClick = { viewModel.setHeartDhikrSide("right") },
                                label = { Text("من اليمين") },
                                modifier = Modifier.testTag("hd_side_right")
                            )
                            FilterChip(
                                selected = settings.heartDhikrSide == "left",
                                onClick = { viewModel.setHeartDhikrSide("left") },
                                label = { Text("من اليسار") },
                                modifier = Modifier.testTag("hd_side_left")
                            )
                        }

                        Text(
                            text = "مدة بقاء التذكير على الشاشة: ${settings.heartDhikrDurationSeconds} ثوانٍ",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = settings.heartDhikrDurationSeconds.toFloat(),
                            onValueChange = { viewModel.setHeartDhikrDuration(it.toInt()) },
                            valueRange = 3f..12f,
                            steps = 8,
                            modifier = Modifier.testTag("hd_duration_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إصدار نغمة خفيفة مع التذكير", style = MaterialTheme.typography.bodyMedium)
                                Text("صامت افتراضياً لعدم الإزعاج", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.heartDhikrSound,
                                onCheckedChange = { viewModel.setHeartDhikrSound(it) },
                                modifier = Modifier.testTag("hd_sound_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("اهتزاز خفيف مع التذكير", style = MaterialTheme.typography.bodyMedium)
                                Text("متوقف افتراضياً لعدم الإزعاج", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.heartDhikrVibrate,
                                onCheckedChange = { viewModel.setHeartDhikrVibrate(it) },
                                modifier = Modifier.testTag("hd_vibrate_switch")
                            )
                        }
                    }
                }
            }

            // Optional Floating Overlay Card (strictly optional with graceful fallback)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("الظهور العائم فوق التطبيقات الأخرى (اختياري)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = settings.heartDhikrUseOverlay,
                                onCheckedChange = { enabled ->
                                    if (enabled && !canDrawOverlay) {
                                        viewModel.emitToast("يمكنك منح الإذن أدناه أو الاعتماد على الإشعارات العلوية بدون إذن.")
                                    }
                                    viewModel.setHeartDhikrUseOverlay(enabled)
                                },
                                modifier = Modifier.testTag("hd_overlay_switch")
                            )
                        }
                        Text(
                            text = "بدون هذا الإذن سيعمل التذكير تلقائياً بإشعار علوي أنيق خارج التطبيق وبشريط جانبي متحرك داخل التطبيق دون طلب أي صلاحيات خاصة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (settings.heartDhikrUseOverlay && !canDrawOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("hd_overlay_permission_button")
                            ) {
                                Text("منح إذن العرض فوق التطبيقات")
                            }
                        }
                    }
                }
            }

            // Authentic Dhikr List Selection
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("قائمة الأذكار المفعّلة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${enabledIds.size} من ${HeartDhikrData.items.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            items(HeartDhikrData.items, key = { it.id }) { item ->
                val active = enabledIds.contains(item.id)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hd_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.text,
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = active,
                                onCheckedChange = { viewModel.toggleHeartDhikrItem(item.id) },
                                modifier = Modifier.testTag("hd_toggle_${item.id}")
                            )
                            TextButton(
                                onClick = { viewModel.previewHeartDhikrBanner(item) },
                                modifier = Modifier.testTag("hd_preview_${item.id}")
                            ) {
                                Text("معاينة", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showCustomIntervalDialog = false },
            title = { Text("تحديد فاصل زمني مخصص") },
            text = {
                OutlinedTextField(
                    value = customIntervalText,
                    onValueChange = { txt -> customIntervalText = txt.filter { it.isDigit() }.take(3) },
                    label = { Text("الفاصل بالدقائق (1 إلى 240)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = customIntervalText.toIntOrNull()
                        if (minutes != null && minutes in 1..240) {
                            viewModel.setHeartDhikrInterval(minutes)
                            showCustomIntervalDialog = false
                        } else {
                            viewModel.emitToast("أدخل رقماً صحيحاً بين 1 و240 دقيقة.")
                        }
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomIntervalDialog = false }) { Text("إلغاء") }
            }
        )
    }

    editingTimeSlot?.let { slot ->
        val initialMin = if (slot == "start") settings.heartDhikrStartMinutes else settings.heartDhikrEndMinutes
        val pickerState = rememberTimePickerState(
            initialHour = initialMin / 60,
            initialMinute = initialMin % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { editingTimeSlot = null },
            title = { Text(if (slot == "start") "وقت بدء التذكير" else "وقت انتهاء التذكير") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = pickerState.hour * 60 + pickerState.minute
                        if (slot == "start") {
                            viewModel.setHeartDhikrWindow(chosen, settings.heartDhikrEndMinutes)
                        } else {
                            viewModel.setHeartDhikrWindow(settings.heartDhikrStartMinutes, chosen)
                        }
                        editingTimeSlot = null
                    }
                ) {
                    Text("تأكيد")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeSlot = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun formatMinutes(totalMinutes: Int): String {
    val h24 = (totalMinutes / 60) % 24
    val m = totalMinutes % 60
    val period = if (h24 < 12) "ص" else "م"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, period)
}
