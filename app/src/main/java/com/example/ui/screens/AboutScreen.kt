package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.YwmiBrandMark
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeepest
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryLight

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Luxury dark emerald Islamic geometric frame background
        Image(
            painter = painterResource(id = R.drawable.img_about_bg),
            contentDescription = "خلفية زخرفية إسلامية",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            EmeraldDeepest.copy(alpha = 0.55f),
                            EmeraldDeepest.copy(alpha = 0.42f),
                            EmeraldDeepest.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Back Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = GoldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Glowing Logo Halo
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(GoldBright.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        CircleShape
                    )
                    .border(1.5.dp, GoldAntique.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                YwmiBrandMark(size = 82.dp, bgColor = EmeraldDeepest)
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Exact Required Content Order:
            // 1. يومي – YWMI
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = AmiriFontFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 2. رفيقك إلى الطاعة كل يوم
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = IvoryLight.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))
            GoldOrnamentDivider(color = GoldBright.copy(alpha = 0.72f))
            Spacer(modifier = Modifier.height(22.dp))

            // 3. تطوير
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldAntique.copy(alpha = 0.16f),
                modifier = Modifier.border(1.dp, GoldAntique.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = stringResource(R.string.developers_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldBright,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Equal Twin Cards for both Developers — Brotherhood & Equality
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeveloperBadgeCard(
                    name = stringResource(R.string.developer_one),
                    modifier = Modifier.weight(1f)
                )
                DeveloperBadgeCard(
                    name = stringResource(R.string.developer_two),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.developers_english),
                style = MaterialTheme.typography.labelSmall,
                color = IvoryLight.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Golden Brotherhood Quote directly beneath the names
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                GoldAntique.copy(alpha = 0.12f),
                                GoldBright.copy(alpha = 0.22f),
                                GoldAntique.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "«${stringResource(R.string.brotherhood_quote)}»",
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 6. Brotherhood Mission Description
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(EmeraldDeepest.copy(alpha = 0.62f))
                    .border(1.dp, GoldAntique.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "«${stringResource(R.string.about_description)}»",
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    color = IvoryLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            GoldOrnamentDivider(color = GoldAntique.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))

            // Free & Ad-free Promise Pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldDeepest.copy(alpha = 0.7f),
                modifier = Modifier.border(1.dp, GoldAntique.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = "مجاني بالكامل • بدون إعلانات • دون أدوات تتبع",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "الإصدار 1.0 • جميع البيانات تُحفظ محلياً على جهازك",
                style = MaterialTheme.typography.labelSmall,
                color = IvoryLight.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun DeveloperBadgeCard(
    name: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(EmeraldDeepest.copy(alpha = 0.72f))
            .border(1.2.dp, GoldAntique.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(vertical = 18.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(GoldBright, CircleShape)
        )
        Text(
            text = name,
            fontFamily = AmiriFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = IvoryLight,
            textAlign = TextAlign.Center
        )
    }
}
