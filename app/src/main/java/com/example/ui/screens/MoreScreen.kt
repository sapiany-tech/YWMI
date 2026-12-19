package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.YwmiTopBar

private data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String
)

private val moreItems = listOf(
    MoreMenuItem("ذكّر قلبك", "تذكير لطيف بالصلاة على النبي ﷺ وذكر الله", Icons.Rounded.AutoAwesome, "heart_dhikr"),
    MoreMenuItem("أصوات المؤذنين والأذان", "معاينة وتنزيل أشهر المؤذنين أوفلاين", Icons.Rounded.RecordVoiceOver, "muezzins"),
    MoreMenuItem("المسبحة الإلكترونية", "تسبيح مع عداد وحفظ وسجل", Icons.Rounded.RadioButtonChecked, "tasbih"),
    MoreMenuItem("الأدعية", "أدعية من القرآن والسنة الصحيحة", Icons.Rounded.VolunteerActivism, "duas"),
    MoreMenuItem("حديث اليوم", "أحاديث موثقة ومشاركة كبطاقة", Icons.Rounded.FormatQuote, "hadith"),
    MoreMenuItem("أعمال الخير", "توثيق شخصي للمواظبة على الخير", Icons.Rounded.Favorite, "good_deeds"),
    MoreMenuItem("التذكيرات", "أذكار الصباح والمساء والكهف والاستغفار", Icons.Rounded.NotificationsActive, "reminders"),
    MoreMenuItem("التقويم الهجري", "التاريخ والمناسبات الإسلامية", Icons.Rounded.CalendarMonth, "hijri"),
    MoreMenuItem("الإعدادات والنسخ الاحتياطي", "المظهر، الخطوط، المدينة، واستعادة البيانات", Icons.Rounded.Settings, "settings"),
    MoreMenuItem("من نحن", "قصة يومي والأخوين المطورين", Icons.Rounded.Info, "about"),
    MoreMenuItem("تواصل معنا", "اليمن – المعرص • صفحتنا على فيسبوك", Icons.Rounded.ContactPhone, "contact")
)

@Composable
fun MoreScreen(
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "المزيد",
            subtitle = "جميع أقسام يومي – YWMI"
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(moreItems, key = { it.route }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(item.route) }
                        .testTag("more_item_${item.route}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
