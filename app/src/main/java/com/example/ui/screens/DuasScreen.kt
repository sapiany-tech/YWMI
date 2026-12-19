package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.AuthenticDuasData
import com.example.data.content.QuranRepository
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily

@Composable
fun DuasScreen(
    viewModel: YwmiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favoriteDuas.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.itemId }.toSet() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedCat by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(selectedCat, search, favIds) {
        val base = when (selectedCat) {
            "all" -> AuthenticDuasData.items
            "favorites" -> AuthenticDuasData.items.filter { favIds.contains(it.id) }
            else -> AuthenticDuasData.items.filter { it.categoryId == selectedCat }
        }
        if (search.isBlank()) base
        else {
            val q = QuranRepository.normalizeArabic(search)
            base.filter {
                QuranRepository.normalizeArabic(it.title).contains(q) ||
                    QuranRepository.normalizeArabic(it.text).contains(q)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "الأدعية",
            subtitle = "أدعية مختارة من القرآن الكريم والسنة الصحيحة",
            onBack = onBack
        )

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث في الأدعية...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("duas_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCat == "all",
                    onClick = { selectedCat = "all" },
                    label = { Text("الكل") }
                )
            }
            item {
                FilterChip(
                    selected = selectedCat == "favorites",
                    onClick = { selectedCat = "favorites" },
                    label = { Text("المفضلة (${favIds.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null) }
                )
            }
            items(AuthenticDuasData.categories) { cat ->
                FilterChip(
                    selected = selectedCat == cat.id,
                    onClick = { selectedCat = cat.id },
                    label = { Text(cat.title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { dua ->
                val isFav = favIds.contains(dua.id)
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dua.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.toggleFavorite("dua", dua.id, dua.title) },
                                modifier = Modifier.testTag("dua_fav_${dua.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFav) "إزالة من المفضلة" else "إضافة للمفضلة",
                                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString("${dua.text}\n(${dua.source})"))
                                viewModel.emitToast("تم نسخ الدعاء")
                            }) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "نسخ الدعاء",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${dua.title}\n\n${dua.text}\n\nالمصدر: ${dua.source}\n— تطبيق يومي – YWMI"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة الدعاء"))
                            }) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "مشاركة الدعاء",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = dua.text,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "المصدر: ${dua.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
