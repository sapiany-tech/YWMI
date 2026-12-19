package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val tasbihPresets = listOf(
    "سبحان الله",
    "الحمد لله",
    "الله أكبر",
    "أستغفر الله العظيم",
    "اللهم صلِّ على محمد",
    "لا إله إلا الله",
    "سبحان الله وبحمده"
)

@Composable
fun TasbihScreen(
    viewModel: YwmiViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val records by viewModel.tasbihRecords.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var customTargetText by remember { mutableStateOf(settings.tasbihTarget.toString()) }
    var pressScaleTarget by remember { mutableFloatStateOf(1f) }
    val pressScale by animateFloatAsState(
        targetValue = pressScaleTarget,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "tasbihScale"
    )
    val progress = (settings.tasbihCount.toFloat() / settings.tasbihTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(progress, animationSpec = spring(), label = "tasbihArc")

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US) }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "المسبحة الإلكترونية",
            subtitle = "يُحفظ العدد تلقائياً عند الخروج",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Phrase Presets
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tasbihPresets) { phrase ->
                        FilterChip(
                            selected = settings.tasbihPhrase == phrase,
                            onClick = {
                                viewModel.saveTasbihState(
                                    phrase = phrase,
                                    count = if (settings.tasbihPhrase == phrase) settings.tasbihCount else 0,
                                    target = settings.tasbihTarget,
                                    vibrate = settings.tasbihVibrate
                                )
                            },
                            label = { Text(phrase) },
                            modifier = Modifier.testTag("tasbih_preset_${tasbihPresets.indexOf(phrase)}")
                        )
                    }
                }
            }

            // Active Phrase & Targets
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = settings.tasbihPhrase,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(33, 100).forEach { target ->
                            FilterChip(
                                selected = settings.tasbihTarget == target,
                                onClick = {
                                    viewModel.saveTasbihState(
                                        settings.tasbihPhrase,
                                        settings.tasbihCount,
                                        target,
                                        settings.tasbihVibrate
                                    )
                                },
                                label = { Text("الهدف: $target") },
                                modifier = Modifier.testTag("tasbih_target_$target")
                            )
                        }
                        FilterChip(
                            selected = settings.tasbihTarget !in listOf(33, 100),
                            onClick = {
                                customTargetText = settings.tasbihTarget.toString()
                                showCustomTargetDialog = true
                            },
                            label = {
                                Text(
                                    if (settings.tasbihTarget !in listOf(33, 100)) "مخصص: ${settings.tasbihTarget}"
                                    else "هدف مخصص"
                                )
                            },
                            modifier = Modifier.testTag("tasbih_target_custom")
                        )
                    }
                }
            }

            // Main Circular Tasbih Button
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(250.dp)
                            .scale(pressScale)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val next = settings.tasbihCount + 1
                                viewModel.saveTasbihState(
                                    settings.tasbihPhrase,
                                    next,
                                    settings.tasbihTarget,
                                    settings.tasbihVibrate
                                )
                                if (settings.tasbihVibrate) {
                                    haptic.performHapticFeedback(
                                        if (next == settings.tasbihTarget) HapticFeedbackType.LongPress
                                        else HapticFeedbackType.TextHandleMove
                                    )
                                }
                                if (next == settings.tasbihTarget) {
                                    viewModel.recordTasbihSession(settings.tasbihPhrase, next, settings.tasbihTarget)
                                }
                                scope.launch {
                                    pressScaleTarget = 0.94f
                                    delay(90)
                                    pressScaleTarget = 1f
                                }
                            }
                            .testTag("tasbih_main_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 14.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(listOf(EmeraldPrimary, primaryColor.copy(alpha = 0.25f))),
                                radius = size.minDimension / 2f - strokeW
                            )
                            drawCircle(
                                color = trackColor,
                                radius = size.minDimension / 2f - strokeW / 2f,
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(GoldAntique, GoldBright, GoldAntique)),
                                startAngle = -90f,
                                sweepAngle = animatedProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = settings.tasbihCount.toString(),
                                fontSize = 58.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                            Text(
                                text = "من ${settings.tasbihTarget}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اضغط للتسبيح",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Action Buttons & Vibration Switch
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveTasbihState(
                                    settings.tasbihPhrase,
                                    0,
                                    settings.tasbihTarget,
                                    settings.tasbihVibrate
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tasbih_reset_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصفير")
                        }
                        Button(
                            onClick = {
                                if (settings.tasbihCount > 0) {
                                    viewModel.recordTasbihSession(
                                        settings.tasbihPhrase,
                                        settings.tasbihCount,
                                        settings.tasbihTarget
                                    )
                                    viewModel.saveTasbihState(
                                        settings.tasbihPhrase,
                                        0,
                                        settings.tasbihTarget,
                                        settings.tasbihVibrate
                                    )
                                }
                            },
                            enabled = settings.tasbihCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tasbih_save_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ في السجل")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Vibration,
                                    contentDescription = "الاهتزاز",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("اهتزاز خفيف عند العد", style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(
                                checked = settings.tasbihVibrate,
                                onCheckedChange = { enabled ->
                                    viewModel.saveTasbihState(
                                        settings.tasbihPhrase,
                                        settings.tasbihCount,
                                        settings.tasbihTarget,
                                        enabled
                                    )
                                },
                                modifier = Modifier.testTag("tasbih_vibrate_switch")
                            )
                        }
                    }
                }
            }

            // History Log
            item {
                Text(
                    text = "سجل الأعداد السابقة",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (records.isEmpty()) {
                item {
                    Text(
                        text = "لم يتم حفظ جلسات تسبيح بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(records, key = { it.id }) { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.phrase, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = dateFormatter.format(Date(rec.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${rec.count} تسبيحة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(onClick = { viewModel.deleteTasbihRecord(rec.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف السجل",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomTargetDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTargetDialog = false },
            title = { Text("تحديد هدف مخصص") },
            text = {
                OutlinedTextField(
                    value = customTargetText,
                    onValueChange = { customTargetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("العدد المطلوب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("tasbih_custom_target_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val value = customTargetText.toIntOrNull()?.coerceIn(1, 100000) ?: 33
                        viewModel.saveTasbihState(
                            settings.tasbihPhrase,
                            settings.tasbihCount,
                            value,
                            settings.tasbihVibrate
                        )
                        showCustomTargetDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTargetDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
