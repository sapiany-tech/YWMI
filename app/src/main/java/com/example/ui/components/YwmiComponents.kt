package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldBright

@Composable
fun YwmiTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

/**
 * Refined geometric brand emblem combining a golden crescent moon cradling an open Quran.
 */
@Composable
fun YwmiBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    goldColor: Color = GoldBright,
    bgColor: Color = Color(0xFF073020)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Crescent outer circle
        val outerR = w * 0.42f
        drawCircle(
            brush = Brush.linearGradient(listOf(goldColor, GoldAntique)),
            radius = outerR,
            center = Offset(cx, cy)
        )
        // Cut inner circle slightly offset upward-left to form delicate crescent
        drawCircle(
            color = bgColor,
            radius = outerR * 0.80f,
            center = Offset(cx - w * 0.08f, cy - h * 0.06f)
        )

        // Open Quran silhouette inside crescent
        val bookW = w * 0.42f
        val bookH = h * 0.24f
        val bx = cx - w * 0.04f
        val by = cy - h * 0.01f
        val stroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val leftPage = Path().apply {
            moveTo(bx, by + bookH * 0.48f)
            cubicTo(bx - bookW * 0.22f, by + bookH * 0.22f, bx - bookW * 0.45f, by + bookH * 0.30f, bx - bookW * 0.50f, by + bookH * 0.34f)
            lineTo(bx - bookW * 0.50f, by - bookH * 0.36f)
            cubicTo(bx - bookW * 0.32f, by - bookH * 0.46f, bx - bookW * 0.12f, by - bookH * 0.38f, bx, by - bookH * 0.12f)
        }
        val rightPage = Path().apply {
            moveTo(bx, by + bookH * 0.48f)
            cubicTo(bx + bookW * 0.22f, by + bookH * 0.22f, bx + bookW * 0.45f, by + bookH * 0.30f, bx + bookW * 0.50f, by + bookH * 0.34f)
            lineTo(bx + bookW * 0.50f, by - bookH * 0.36f)
            cubicTo(bx + bookW * 0.32f, by - bookH * 0.46f, bx + bookW * 0.12f, by - bookH * 0.38f, bx, by - bookH * 0.12f)
        }
        drawPath(leftPage, color = goldColor, style = stroke)
        drawPath(rightPage, color = goldColor, style = stroke)
        drawLine(
            color = goldColor,
            start = Offset(bx, by - bookH * 0.12f),
            end = Offset(bx, by + bookH * 0.48f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GoldOrnamentDivider(
    modifier: Modifier = Modifier,
    color: Color = GoldAntique.copy(alpha = 0.55f)
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color.Transparent, color))
                )
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(7.dp)
                .background(color, CircleShape)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(color, Color.Transparent))
                )
        )
    }
}

@Composable
fun FacebookLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .background(Color(0xFF1877F2), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "f",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
