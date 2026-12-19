package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.YwmiViewModel
import com.example.ui.components.HeartDhikrBanner
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.DuasScreen
import com.example.ui.screens.GoodDeedsScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HeartDhikrScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.MuezzinsScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.theme.YwmiTheme

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab("home", "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavTab("quran", "القرآن", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    BottomNavTab("adhkar", "الأذكار", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    BottomNavTab("prayer", "الصلاة", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    BottomNavTab("more", "المزيد", Icons.Rounded.GridView, Icons.Outlined.GridView)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YwmiApp()
        }
    }
}

@Composable
fun YwmiApp(viewModel: YwmiViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val heartDhikrBannerItem by viewModel.heartDhikrBannerItem.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    YwmiTheme(
        darkThemeMode = settings.themeMode,
        fontScale = settings.uiFontScale
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable("home") {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onOpenQuranSurah = { s, a -> navController.navigate("reader/$s/$a") }
                    )
                }
                composable("quran") {
                    QuranScreen(
                        viewModel = viewModel,
                        onOpenSurah = { s, a -> navController.navigate("reader/$s/$a") }
                    )
                }
                composable(
                    route = "reader/{surahNum}/{startAyah}",
                    arguments = listOf(
                        navArgument("surahNum") { type = NavType.IntType },
                        navArgument("startAyah") { type = NavType.IntType }
                    )
                ) { entry ->
                    val s = entry.arguments?.getInt("surahNum") ?: 1
                    val a = entry.arguments?.getInt("startAyah") ?: 1
                    QuranReaderScreen(
                        viewModel = viewModel,
                        surahNum = s,
                        startAyah = a,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("adhkar") {
                    AdhkarScreen(
                        viewModel = viewModel,
                        onOpenHeartDhikr = { navController.navigate("heart_dhikr") { launchSingleTop = true } }
                    )
                }
                composable("heart_dhikr") {
                    HeartDhikrScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("prayer") {
                    PrayerTimesScreen(
                        viewModel = viewModel,
                        onOpenMuezzins = { navController.navigate("muezzins") { launchSingleTop = true } }
                    )
                }
                composable("muezzins") {
                    MuezzinsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("more") {
                    MoreScreen(
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                    )
                }
                composable("tasbih") {
                    TasbihScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("duas") {
                    DuasScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("hadith") {
                    HadithScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("good_deeds") {
                    GoodDeedsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("reminders") {
                    RemindersScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("hijri") {
                    HijriCalendarScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("about") {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable("contact") {
                    ContactScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
        HeartDhikrBanner(
            item = heartDhikrBannerItem,
            side = settings.heartDhikrSide,
            durationSeconds = settings.heartDhikrDurationSeconds,
            onDismiss = { viewModel.dismissHeartDhikrBanner() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .zIndex(10f)
        )
        }
    }
}
