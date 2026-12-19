package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.MuezzinCatalog
import com.example.data.content.YemenCitiesData
import com.example.domain.PrayerTimeCalculator
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.YwmiViewModel
import com.example.ui.components.YwmiTopBar
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun PrayerTimesScreen(
    viewModel: YwmiViewModel,
    onBack: (() -> Unit)? = null,
    onOpenMuezzins: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val schedule by viewModel.todaySchedule.collectAsStateWithLifecycle()
    val azanPlayback by viewModel.azanPlaybackState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var citySearch by remember { mutableStateOf("") }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.canPostNotifications(context)) }
    var hasExactPerm by remember { mutableStateOf(AlarmScheduler.canScheduleExact(context)) }
    var volumeStatus by remember { mutableStateOf(viewModel.getDeviceVolumeStatus()) }

    val activeMuezzin = remember(settings.defaultMuezzinId) {
        MuezzinCatalog.byId(settings.defaultMuezzinId)
    }
    val isTestingAudio = azanPlayback.isPlaying || azanPlayback.isLoading

    var nowMin by remember { mutableIntStateOf(currentMinuteOfDay()) }
    var nowSec by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.SECOND)) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMin = currentMinuteOfDay()
            nowSec = Calendar.getInstance().get(Calendar.SECOND)
            hasNotifPerm = NotificationHelper.canPostNotifications(context)
            hasExactPerm = AlarmScheduler.canScheduleExact(context)
            volumeStatus = viewModel.getDeviceVolumeStatus()
            delay(1000L)
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
        viewModel.emitToast(if (granted) "تم تفعيل صلاحية الإشعارات" else "يمكنك تفعيل الإشعارات لاحقاً من إعدادات الهاتف")
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            fetchLastLocation(context) { name, lat, lng, tz ->
                viewModel.setCustomCoordinates(name, lat, lng, tz)
            }
        } else {
            viewModel.emitToast("يمكنك اختيار مدينتك يدوياً من القائمة.")
        }
    }

    val nextPrayer = schedule.nextPrayer(nowMin)
    val remHours = (nextPrayer.remainingMinutes - (if (nowSec > 0) 1 else 0)).coerceAtLeast(0) / 60
    val remMins = (nextPrayer.remainingMinutes - (if (nowSec > 0) 1 else 0)).coerceAtLeast(0) % 60
    val remSecs = if (nowSec > 0) 60 - nowSec else 0

    val rows = listOf(
        Triple("fajr", "الفجر", schedule.fajrMinutes to settings.fajrSoundEnabled),
        Triple("sunrise", "الشروق", schedule.sunriseMinutes to false),
        Triple("dhuhr", "الظهر", schedule.dhuhrMinutes to settings.dhuhrSoundEnabled),
        Triple("asr", "العصر", schedule.asrMinutes to settings.asrSoundEnabled),
        Triple("maghrib", "المغرب", schedule.maghribMinutes to settings.maghribSoundEnabled),
        Triple("isha", "العشاء", schedule.ishaMinutes to settings.ishaSoundEnabled)
    )

    Column(modifier = modifier.fillMaxSize()) {
        YwmiTopBar(
            title = "مواقيت الصلاة والأذان",
            subtitle = "${settings.cityName} • تعمل دون إنترنت",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permission Helper Banners if needed
            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("فعّل إذن الإشعارات لتصلك تنبيهات الأذان.", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("تفعيل")
                            }
                        }
                    }
                }
            }

            if (!hasExactPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("لتنبيهات أذان دقيقة تماماً في وقتها، اسمح بإذن التنبيهات الدقيقة.", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                try { context.startActivity(intent) } catch (_: Exception) {}
                            }) {
                                Text("فتح الإعداد")
                            }
                        }
                    }
                }
            }

            // Countdown Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "الصلاة القادمة: ${nextPrayer.nameArabic}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                        Text(
                            String.format(Locale.US, "%02d:%02d:%02d", remHours, remMins, remSecs),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            "موعد الأذان: ${schedule.formatTime12h(nextPrayer.targetMinutes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // City selection row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCityDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("prayer_choose_city_button")
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(settings.cityName, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasLoc) {
                                fetchLastLocation(context) { name, lat, lng, tz ->
                                    viewModel.setCustomCoordinates(name, lat, lng, tz)
                                }
                            } else {
                                locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("prayer_gps_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "تحديد الموقع تلقائياً")
                    }
                }
            }

            // Five Prayers Table with Individual Sound Toggles
            items(rows, key = { it.first }) { (key, title, pair) ->
                val (minutes, soundOn) = pair
                val isNext = key == nextPrayer.key
                val isSunrise = key == "sunrise"
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isNext) 1.5.dp else 0.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = schedule.formatTime12h(minutes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (!isSunrise) {
                                IconButton(
                                    onClick = { viewModel.setPrayerSoundEnabled(key, !soundOn) },
                                    modifier = Modifier.testTag("prayer_sound_toggle_$key")
                                ) {
                                    Icon(
                                        imageVector = if (soundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = if (soundOn) "إيقاف صوت $title" else "تفعيل صوت $title",
                                        tint = if (soundOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(48.dp))
                            }
                        }
                    }
                }
            }

            // Azan Sound & Alert Settings Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("إعدادات صوت الأذان والتنبيه", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("azan" to "أذان كامل", "chime" to "تنبيه قصير", "silent" to "صامت").forEach { (id, label) ->
                                FilterChip(
                                    selected = settings.prayerSoundMode == id,
                                    onClick = { viewModel.setPrayerSoundMode(id) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("prayer_mode_$id")
                                )
                            }
                        }
                        Text("المؤذن الحالي: ${activeMuezzin.nameArabic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (volumeStatus.isAlarmMuted) {
                            Text(
                                text = "تنبيه: صوت المنبه مكتوم في جهازك (${volumeStatus.alarmPercent}%). ارفع مستوى صوت المنبه أو افتح إعدادات الأصوات.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { viewModel.toggleTestAzan() },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("prayer_test_audio_button")
                            ) {
                                if (azanPlayback.isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(if (isTestingAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isTestingAudio) "إيقاف التجربة" else "اختبار صوت الأذان")
                            }
                            if (onOpenMuezzins != null) {
                                Button(
                                    onClick = onOpenMuezzins,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("prayer_open_muezzins_button")
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("المؤذنون")
                                }
                            }
                        }

                        Text("تنبيه مسبق قبل الصلاة:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0, 5, 10, 15, 20, 30)) { min ->
                                FilterChip(
                                    selected = settings.prePrayerMinutes == min,
                                    onClick = { viewModel.setPrePrayerMinutes(min) },
                                    label = { Text(if (min == 0) "إيقاف" else "$min د") }
                                )
                            }
                        }
                    }
                }
            }

            // Calculation Method & Independent Asr Method
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("طريقة الحساب والمذهب", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        OutlinedButton(
                            onClick = { showMethodDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(PrayerTimeCalculator.methodById(settings.calcMethodId).nameArabic)
                        }
                        Text("طريقة حساب صلاة العصر (مستقلة):", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.asrJuristic == "shafi",
                                onClick = { viewModel.setAsrJuristic("shafi") },
                                label = { Text("الشافعي / الجمهور") },
                                modifier = Modifier.testTag("asr_shafi_chip")
                            )
                            FilterChip(
                                selected = settings.asrJuristic == "hanafi",
                                onClick = { viewModel.setAsrJuristic("hanafi") },
                                label = { Text("الحنفي") },
                                modifier = Modifier.testTag("asr_hanafi_chip")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        val filteredCities = remember(citySearch) {
            if (citySearch.isBlank()) YemenCitiesData.cities
            else YemenCitiesData.cities.filter {
                it.nameArabic.contains(citySearch) || it.countryArabic.contains(citySearch)
            }
        }
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("اختيار المدينة") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp)) {
                    OutlinedTextField(
                        value = citySearch,
                        onValueChange = { citySearch = it },
                        placeholder = { Text("ابحث عن مدينة...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn {
                        items(filteredCities) { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectCity(city)
                                        showCityDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city.nameArabic, style = MaterialTheme.typography.bodyLarge)
                                Text(city.countryArabic, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text("اختر طريقة الحساب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrayerTimeCalculator.methods.forEach { m ->
                        FilterChip(
                            selected = settings.calcMethodId == m.id,
                            onClick = {
                                viewModel.setCalcMethod(m.id)
                                showMethodDialog = false
                            },
                            label = { Text(m.nameArabic) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMethodDialog = false }) { Text("إغلاق") } }
        )
    }
}

private fun currentMinuteOfDay(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

@SuppressLint("MissingPermission")
private fun fetchLastLocation(
    context: Context,
    onResult: (name: String, lat: Double, lng: Double, tzHours: Double) -> Unit
) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
    val loc = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { provider ->
            try { lm.getLastKnownLocation(provider) } catch (_: Exception) { null }
        }
        .maxByOrNull { it.time }

    if (loc != null) {
        val tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
        var cityName = "موقعي الحالي"
        try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)
            val addr = addresses?.firstOrNull()
            cityName = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: cityName
        } catch (_: Exception) {
        }
        onResult(cityName, loc.latitude, loc.longitude, tzHours)
    }
}
