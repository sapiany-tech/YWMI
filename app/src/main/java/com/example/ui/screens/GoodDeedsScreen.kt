package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class GoodDeedTemplate(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val deedTemplates = listOf(
    GoodDeedTemplate("parents", "بر الوالدين", "اتصال، خدمة، أو دعاء صادق لهما", Icons.Rounded.Favorite),
    GoodDeedTemplate("kinship", "صلة الرحم", "تفقد الأهل والأقارب بالزيارة أو السؤال", Icons.Rounded.Diversity3),
    GoodDeedTemplate("charity", "الصدقة", "إنفاق ولو بقليل في وجه من وجوه الخير", Icons.Rounded.VolunteerActivism),
    GoodDeedTemplate("help", "مساعدة المحتاج", "إعانة إنسان أو تفريج كربة أو كلمة طيبة", Icons.Rounded.Handshake),
    GoodDeedTemplate("quran", "قراءة القرآن", "تلاوة آيات أو تدبر ومراجعة للحفظ", Icons.Rounded.AutoStories),
    GoodDeedTemplate("istighfar", "الاستغفار", "الإكثار من الاستغفار وذكر الله", Icons.Rounded.Spa)
)

@Composable
fun GoodDeedsScreen(
    viewModel: YwmiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deeds by viewModel.goodDeeds.collectAsStateWithLifecycle()
    val todayKey = remember { YwmiViewModel.todayDateKey() }
    val todayCount = remember(deeds, todayKey) { deeds.count { it.dateKey == todayKey } }
    var activeTemplate by remember { mutableStateOf<GoodDeedTemplate?>(null) }
    var noteText by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US) }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "أعمال الخير",
            subtitle = "توثيق شخصي اختياري للمتابعة والتحفيز",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Respectful Disclaimer Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "تنبيه: هذا القسم للتوثيق الشخصي والمواظبة فقط، ولا يدّعي التطبيق احتساب الأجر أو تقييمه، فالله وحده هو العليم بالنيات والمجازي على الأعمال.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ما سجلته اليوم", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                        Text(
                            "$todayCount أعمال",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            items(deedTemplates, key = { it.key }) { tpl ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            activeTemplate = tpl
                            noteText = ""
                        }
                        .testTag("deed_card_${tpl.key}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(tpl.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleMedium)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            activeTemplate = tpl
                            noteText = ""
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "تسجيل ${tpl.title}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("سجل الأعمال المسجّلة", style = MaterialTheme.typography.titleLarge)
            }

            if (deeds.isEmpty()) {
                item {
                    Text(
                        "لم يتم تسجيل أعمال بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(deeds, key = { it.id }) { log ->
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
                                Text(log.categoryTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                if (log.note.isNotBlank()) {
                                    Text(log.note, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    dateFmt.format(Date(log.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteGoodDeed(log.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }

    activeTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { activeTemplate = null },
            title = { Text("تسجيل: ${tpl.title}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("ملاحظة شخصية (اختيارية)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addGoodDeed(tpl.key, tpl.title, noteText)
                        activeTemplate = null
                    }
                ) { Text("تسجيل") }
            },
            dismissButton = {
                TextButton(onClick = { activeTemplate = null }) { Text("إلغاء") }
            }
        )
    }
}
