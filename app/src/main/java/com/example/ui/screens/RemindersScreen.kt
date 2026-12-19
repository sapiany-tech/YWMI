package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ReminderEntity
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import java.util.Locale

private val weekDays = listOf(
    1 to "أحد",
    2 to "إثن",
    3 to "ثلا",
    4 to "أرب",
    5 to "خمي",
    6 to "جمع",
    7 to "سبت"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: YwmiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingReminder = ReminderEntity(
                        id = 0,
                        title = "تذكير بالذكر",
                        body = "سبحان الله وبحمده، سبحان الله العظيم.",
                        type = "custom",
                        hour = 15,
                        minute = 0,
                        daysCsv = "1,2,3,4,5,6,7",
                        enabled = true
                    )
                },
                modifier = Modifier.testTag("reminders_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "إضافة تذكير")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            YwmiTopBar(
                title = "التذكيرات",
                subtitle = "تعمل تلقائياً حتى بعد إغلاق التطبيق أو إعادة التشغيل",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reminders, key = { it.id }) { r ->
                    val timeLabel = format12h(r.hour, r.minute)
                    val daysText = formatDaysCsv(r.daysCsv)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (r.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(r.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "$timeLabel • $daysText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Switch(
                                    checked = r.enabled,
                                    onCheckedChange = { viewModel.toggleReminder(r, it) },
                                    modifier = Modifier.testTag("reminder_switch_${r.id}")
                                )
                            }
                            Text(r.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { editingReminder = r }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل التذكير")
                                }
                                IconButton(onClick = { viewModel.deleteReminder(r) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف التذكير")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingReminder?.let { target ->
        var title by remember(target) { mutableStateOf(target.title) }
        var body by remember(target) { mutableStateOf(target.body) }
        var selectedDays by remember(target) {
            mutableStateOf(target.daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet())
        }
        val timeState = rememberTimePickerState(initialHour = target.hour, initialMinute = target.minute)

        AlertDialog(
            onDismissRequest = { editingReminder = null },
            title = { Text(if (target.id == 0) "إضافة تذكير جديد" else "تعديل التذكير") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("العنوان") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("نص التذكير") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختر الوقت:", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        TimePicker(state = timeState)
                    }
                    item {
                        Text("أيام التكرار:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(weekDays) { (dayNum, dayLabel) ->
                                FilterChip(
                                    selected = selectedDays.contains(dayNum),
                                    onClick = {
                                        selectedDays = if (selectedDays.contains(dayNum)) selectedDays - dayNum else selectedDays + dayNum
                                    },
                                    label = { Text(dayLabel) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank() && selectedDays.isNotEmpty()) {
                            viewModel.saveReminder(
                                target.copy(
                                    title = title.trim(),
                                    body = body.trim().ifEmpty { title.trim() },
                                    hour = timeState.hour,
                                    minute = timeState.minute,
                                    daysCsv = selectedDays.sorted().joinToString(","),
                                    enabled = true
                                )
                            )
                            editingReminder = null
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingReminder = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun format12h(hour: Int, minute: Int): String {
    val period = if (hour < 12) "ص" else "م"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%d:%02d %s", h12, minute, period)
}

private fun formatDaysCsv(csv: String): String {
    val set = csv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    if (set.size == 7) return "يومياً"
    if (set == setOf(6)) return "كل جمعة"
    return weekDays.filter { set.contains(it.first) }.joinToString("، ") { it.second }
}
