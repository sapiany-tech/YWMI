package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.content.HeartDhikrItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeepest
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryLight
import kotlinx.coroutines.delay

/**
 * Elegant non-blocking side-sliding Dhikr banner shown inside the app.
 * Slides smoothly from the physical right or left edge toward center, auto-dismisses,
 * and dismisses immediately on a single tap without opening any page.
 */
@Composable
fun HeartDhikrBanner(
    item: HeartDhikrItem?,
    side: String, // "right" or "left"
    durationSeconds: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shownItem by remember { mutableStateOf<HeartDhikrItem?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(item, durationSeconds) {
        if (item != null) {
            shownItem = item
            visible = true
            delay(durationSeconds.coerceIn(3, 15) * 1000L)
            visible = false
            delay(320L)
            onDismiss()
        } else {
            visible = false
        }
    }

    val fromLeft = side == "left"
    val offsetSign = if (fromLeft) -1 else 1

    val align = if (fromLeft) AbsoluteAlignment.TopLeft else AbsoluteAlignment.TopRight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = align
    ) {
        AnimatedVisibility(
            visible = visible && shownItem != null,
            enter = slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                initialOffsetX = { fullWidth -> offsetSign * (fullWidth + 120) }
            ) + fadeIn(animationSpec = tween(220)),
            exit = slideOutHorizontally(
                animationSpec = tween(260),
                targetOffsetX = { fullWidth -> offsetSign * (fullWidth + 120) }
            ) + fadeOut(animationSpec = tween(200))
        ) {
            val active = shownItem ?: return@AnimatedVisibility
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = EmeraldDeepest.copy(alpha = 0.96f),
                modifier = Modifier
                    .widthIn(min = 210.dp, max = 330.dp)
                    .shadow(14.dp, RoundedCornerShape(22.dp))
                    .border(1.3.dp, GoldAntique.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            visible = false
                            onDismiss()
                        }
                    )
                    .testTag("heart_dhikr_floating_banner")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    EmeraldDark.copy(alpha = 0.96f),
                                    EmeraldDeepest.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(GoldAntique.copy(alpha = 0.16f), CircleShape)
                            .border(1.dp, GoldAntique.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "تذكير بالذكر",
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = active.text,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryLight,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "اضغط للإخفاء",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}
