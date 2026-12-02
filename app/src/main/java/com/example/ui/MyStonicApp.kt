package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.LanguageMode
import com.example.ui.components.BilingualText
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotesRoutinesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyStonicTheme

const val ROUTE_COMPANION = "companion"
const val ROUTE_NOTES = "notes"
const val ROUTE_SETTINGS = "settings"

private data class StonicNavItem(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector,
    val testTag: String
)

private val StonicNavItems = listOf(
    StonicNavItem(ROUTE_COMPANION, "স্টোনিকএআই", "StonicAI", Icons.Rounded.Call, "nav_companion"),
    StonicNavItem(ROUTE_NOTES, "নোট ও রুটিন", "Notes", Icons.Rounded.EventNote, "nav_notes"),
    StonicNavItem(ROUTE_SETTINGS, "সেটিংস", "Settings", Icons.Rounded.Settings, "nav_settings")
)

@Composable
fun MyStonicApp(
    viewModel: StonicViewModel = viewModel()
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val isBn = prefs.languageMode != LanguageMode.ENGLISH

    MyStonicTheme(darkTheme = prefs.isDarkMode) {
        if (!prefs.isLoggedIn) {
            LoginScreen(
                isDarkMode = prefs.isDarkMode,
                initialLanguage = prefs.languageMode,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onLoginSubmit = { name, phone, lang ->
                    viewModel.completeLogin(name, phone, lang)
                }
            )
            return@MyStonicTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_COMPANION

        val navigateToRoute: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            StonicNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                val label = if (isBn) item.labelBn else item.labelEn
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        BilingualText(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            StonicNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                val label = if (isBn) item.labelBn else item.labelEn
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_COMPANION,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        composable(ROUTE_COMPANION) {
                            CompanionScreen(
                                viewModel = viewModel,
                                onOpenNotes = { navigateToRoute(ROUTE_NOTES) },
                                onOpenSettings = { navigateToRoute(ROUTE_SETTINGS) }
                            )
                        }
                        composable(ROUTE_NOTES) {
                            NotesRoutinesScreen(viewModel = viewModel)
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
