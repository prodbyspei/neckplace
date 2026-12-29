package com.neckplace.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neckplace.app.ui.HomeScreen
import com.neckplace.app.ui.MemoriesScreen
import com.neckplace.app.ui.NecklaceScreen
import com.neckplace.app.ui.ScanScreen
import com.neckplace.app.ui.SettingsScreen
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.ui.theme.NeckplaceTheme
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import dagger.hilt.android.AndroidEntryPoint

private object NeckplaceRoutes {
    const val HOME = "biz"
    const val NECKLACE = "kolyem"
    const val MEMORIES = "anilar"
    const val SETTINGS = "ayarlar"
    const val SCAN = "scan"
}

private data class NeckplaceTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var activeTheme by rememberSaveable { mutableStateOf(SharedTheme.OBSIDIAN_GOLD) }
            NeckplaceTheme(sharedTheme = activeTheme) {
                NeckplaceAppShell(
                    activeTheme = activeTheme,
                    onSelectTheme = { activeTheme = it },
                )
            }
        }
    }
}

@Composable
private fun NeckplaceAppShell(
    activeTheme: SharedTheme,
    onSelectTheme: (SharedTheme) -> Unit,
) {
    val navController = rememberNavController()
    val tabs = listOf(
        NeckplaceTab(NeckplaceRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
        NeckplaceTab(NeckplaceRoutes.NECKLACE, R.string.nav_necklace, Icons.Outlined.AutoAwesome),
        NeckplaceTab(NeckplaceRoutes.MEMORIES, R.string.nav_memories, Icons.Outlined.FavoriteBorder),
        NeckplaceTab(NeckplaceRoutes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings),
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute != NeckplaceRoutes.SCAN
    val extended = NeckplaceThemeTokens.extendedColors

    val openScan = {
        navController.navigate(NeckplaceRoutes.SCAN) {
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = extended.hairline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NeckplaceRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
        ) {
            composable(NeckplaceRoutes.HOME) {
                HomeScreen(onOpenScan = openScan)
            }
            composable(NeckplaceRoutes.NECKLACE) {
                NecklaceScreen(onOpenScan = openScan)
            }
            composable(NeckplaceRoutes.MEMORIES) {
                MemoriesScreen(onOpenScan = openScan)
            }
            composable(NeckplaceRoutes.SETTINGS) {
                SettingsScreen(
                    selectedTheme = activeTheme,
                    onSelectTheme = onSelectTheme,
                )
            }
            composable(
                route = NeckplaceRoutes.SCAN,
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(300),
                    ) + fadeIn(tween(260))
                },
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Down,
                        animationSpec = tween(260),
                    ) + fadeOut(tween(200))
                },
            ) {
                ScanScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}
