package com.ringdo.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ringdo.app.presentation.analytics.AnalyticsScreen
import com.ringdo.app.presentation.create.CreateReminderScreen
import com.ringdo.app.presentation.fakecall.FakeCallScreen
import com.ringdo.app.presentation.home.HomeScreen
import com.ringdo.app.presentation.settings.SettingsScreen
import com.ringdo.app.presentation.theme.RingDoTheme
import com.ringdo.app.presentation.theme.ThemePreferences
import dagger.hilt.android.AndroidEntryPoint

sealed class NavRoute(val route: String, val label: String) {
    object Home : NavRoute("home", "Home")
    object FakeCall : NavRoute("fake_call", "Fake Call")
    object Analytics : NavRoute("analytics", "Analytics")
    object CreateReminder : NavRoute("create_reminder?reminderId={reminderId}", "New Reminder") {
        fun createRoute(reminderId: Int? = null): String =
            if (reminderId != null) "create_reminder?reminderId=$reminderId" else "create_reminder"
    }
    object Settings : NavRoute("settings", "Settings")
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled */ }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        ThemePreferences.init(this)

        setContent {
            val darkModeOverride by ThemePreferences.darkModeOverride.collectAsState()
            val isDark = darkModeOverride ?: isSystemInDarkTheme()
            RingDoTheme(darkTheme = isDark) {
                RingDoApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingDoApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomNavItems = listOf(NavRoute.Home, NavRoute.FakeCall, NavRoute.Analytics)
    val showBottomBar = bottomNavItems.any { it.route == currentDestination?.route }
    val showTopBar = currentDestination?.route != NavRoute.CreateReminder.route &&
            currentDestination?.route != NavRoute.Settings.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = when (currentDestination?.route) {
                                NavRoute.Home.route -> "Koe"
                                NavRoute.FakeCall.route -> "Fake Call"
                                NavRoute.Analytics.route -> "Analytics"
                                else -> "Koe"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(NavRoute.Settings.route) }) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { screen ->
                            val isSelected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            NavigationBarItem(
                                icon = {
                                    when (screen) {
                                        NavRoute.Home -> Icon(Icons.Default.Home, contentDescription = screen.label)
                                        NavRoute.FakeCall -> Icon(Icons.Default.Call, contentDescription = screen.label)
                                        NavRoute.Analytics -> Icon(Icons.Default.Analytics, contentDescription = screen.label)
                                        else -> {}
                                    }
                                },
                                label = { Text(screen.label, style = MaterialTheme.typography.labelMedium) },
                                selected = isSelected,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoute.Home.route) {
                HomeScreen(
                    onCreateReminder = { navController.navigate(NavRoute.CreateReminder.createRoute()) },
                    onEditReminder = { reminder ->
                        navController.navigate(NavRoute.CreateReminder.createRoute(reminder.id))
                    }
                )
            }
            composable(NavRoute.FakeCall.route) {
                FakeCallScreen()
            }
            composable(NavRoute.Analytics.route) {
                AnalyticsScreen()
            }
            composable(
                route = NavRoute.CreateReminder.route,
                arguments = listOf(
                    navArgument("reminderId") {
                        type = NavType.IntType
                        defaultValue = -1
                    }
                )
            ) {
                CreateReminderScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable(NavRoute.Settings.route) {
                SettingsScreen(onNavigateBack = { navController.popBackStack() })
            }
        }
    }
}
