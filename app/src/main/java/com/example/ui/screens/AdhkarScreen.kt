package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.AuthenticAdhkarData
import com.example.data.content.QuranRepository
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.SuccessGreen

@Composable
fun AdhkarScreen(
    viewModel: YwmiViewModel,
    onBack: (() -> Unit)? = null,
    onOpenHeartDhikr: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favoriteAdhkar.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.itemId }.toSet() }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var selectedCategory by remember { mutableStateOf("morning") }
    var searchQuery by remember { mutableStateOf("") }
    val counters = remember { mutableStateMapOf<String, Int>() }

    val filtered = remember(selectedCategory, searchQuery, favIds) {
        val base = when (selectedCategory) {
            "favorites" -> AuthenticAdhkarData.items.filter { favIds.contains(it.id) }
            else -> AuthenticAdhkarData.items.filter { it.categoryId == selectedCategory }
        }
        if (searchQuery.isBlank()) base
        else {
            val q = QuranRepository.normalizeArabic(searchQuery)
            AuthenticAdhkarData.items.filter {
                QuranRepository.normalizeArabic(it.title).contains(q) ||
                    QuranRepository.normalizeArabic(it.text).contains(q)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "الأذكار",
            subtitle = "حصن المسلم اليومي مع المصادر الموثقة",
            onBack = onBack
        )

        if (onOpenHeartDhikr != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = true,
                    onClick = {},
                    label = { Text("الأذكار اليومية") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adhkar_tab_daily")
                )
                FilterChip(
                    selected = false,
                    onClick = onOpenHeartDhikr,
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    label = { Text("ذكّر قلبك") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adhkar_tab_heart_dhikr")
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث في الأذكار...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("adhkar_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == "favorites",
                    onClick = { selectedCategory = "favorites" },
                    label = { Text("المفضلة (${favIds.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                    modifier = Modifier.testTag("adhkar_chip_favorites")
                )
            }
            items(AuthenticAdhkarData.categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat.id,
                    onClick = { selectedCategory = cat.id },
                    label = { Text(cat.title) },
                    modifier = Modifier.testTag("adhkar_chip_${cat.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (selectedCategory == "favorites") "لا توجد أذكار في المفضلة بعد."
                    else "لا توجد نتائج مطابقة للبحث.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val currentCount = counters[item.id] ?: 0
                    val done = currentCount >= item.count
                    val isFav = favIds.contains(item.id)
                    val buttonBg by animateColorAsState(
                        if (done) SuccessGreen else MaterialTheme.colorScheme.primary,
                        label = "dhikrBtn"
                    )

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.toggleFavorite("dhikr", item.id, item.title) },
                                    modifier = Modifier.testTag("dhikr_fav_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = if (isFav) "إزالة من المفضلة" else "إضافة للمفضلة",
                                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "${item.title}\n\n${item.text}\n\nالتكرار: ${item.count}\nالمصدر: ${item.source}\n— تطبيق يومي – YWMI"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(share, "مشاركة الذكر"))
                                    },
                                    modifier = Modifier.testTag("dhikr_share_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "مشاركة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = item.text,
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "المصدر: ${item.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.virtue.isNotBlank()) {
                                        Text(
                                            text = "الفضل: ${item.virtue}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (currentCount.toFloat() / item.count.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (done) SuccessGreen else MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (currentCount < item.count) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            counters[item.id] = currentCount + 1
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = buttonBg),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dhikr_count_${item.id}")
                                ) {
                                    if (done) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تم الذكر (${item.count}/${item.count})", fontWeight = FontWeight.Bold)
                                    } else {
                                        Text(
                                            text = "اضغط للعد  $currentCount / ${item.count}",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (currentCount > 0) {
                                    IconButton(
                                        onClick = { counters[item.id] = 0 },
                                        modifier = Modifier.testTag("dhikr_reset_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "إعادة العد",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
