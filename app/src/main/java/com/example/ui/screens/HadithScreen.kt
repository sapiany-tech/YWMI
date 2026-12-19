package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.content.AuthenticHadithData
import com.example.domain.HadithCardRenderer
import com.example.ui.YwmiViewModel
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.YwmiTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeepest
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryLight
import kotlinx.coroutines.launch

@Composable
fun HadithScreen(
    viewModel: YwmiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = viewModel.todayHadith

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "حديث اليوم",
            subtitle = "أحاديث صحيحة وحسنة موثقة التخريج والدرجة",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Luxury Hadith of the Day Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.5.dp, GoldAntique.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hadith_card_bg),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(EmeraldDeepest.copy(alpha = 0.36f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GoldBright.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "حديث اليوم",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = today.narrator,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryLight.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = today.text,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryLight,
                            textAlign = TextAlign.Center
                        )
                        GoldOrnamentDivider(color = GoldBright.copy(alpha = 0.65f))
                        Text(
                            text = "${today.source}\nالدرجة: ${today.grade}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch { HadithCardRenderer.shareHadithCard(context, today) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = EmeraldDeepest
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hadith_share_card_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة كبطاقة")
                            }
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${today.narrator}\n${today.text}\n\n${today.source} (${today.grade})\n— تطبيق يومي – YWMI"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "مشاركة نص الحديث"))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hadith_share_text_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة النص", tint = GoldBright)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "مختارات من الصحيحين والسنن",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(AuthenticHadithData.items, key = { it.id }) { h ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = h.narrator,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = h.text,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = h.source,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "الدرجة: ${h.grade}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch { HadithCardRenderer.shareHadithCard(context, h) }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "مشاركة كبطاقة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
