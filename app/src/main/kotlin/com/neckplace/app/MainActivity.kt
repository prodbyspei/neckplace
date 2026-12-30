package com.neckplace.app

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Build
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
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
import com.neckplace.core.database.LocalSessionPreferences
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.network.FirebaseRuntime
import com.neckplace.core.nfc.NdefMessageParser
import com.neckplace.core.nfc.NfcReadEvent
import com.neckplace.core.ui.theme.NeckplaceTheme
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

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
    @Inject
    lateinit var sessionPreferences: LocalSessionPreferences

    @Inject
    lateinit var firebaseRuntime: FirebaseRuntime

    private val incomingNfcEvent = MutableStateFlow<NfcReadEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        restorePendingNfcPayloadIfNeeded()
        val backendStatusText = firebaseRuntime.environment.statusSummary()
        val isBackendConnected = firebaseRuntime.isConnected
        setContent {
            var activeTheme by rememberSaveable { mutableStateOf(SharedTheme.OBSIDIAN_GOLD) }
            val pendingEvent by incomingNfcEvent.collectAsState()
            NeckplaceTheme(sharedTheme = activeTheme) {
                NeckplaceAppShell(
                    activeTheme = activeTheme,
                    onSelectTheme = { activeTheme = it },
                    pendingNfcEvent = pendingEvent,
                    onConsumePendingNfc = {
                        incomingNfcEvent.value = null
                        lifecycleScope.launch {
                            sessionPreferences.setPendingNfcPayload(null)
                        }
                    },
                    backendStatusText = backendStatusText,
                    isBackendConnected = isBackendConnected,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val event = NdefMessageParser.parseLaunchUri(intent.dataString)
            ?: parseNdefExtra(intent)
            ?: return

        incomingNfcEvent.value = event
        if (event is NfcReadEvent.Success) {
            lifecycleScope.launch {
                sessionPreferences.setPendingNfcPayload(event.payload.rawUrl)
            }
        }
    }

    private fun restorePendingNfcPayloadIfNeeded() {
        if (incomingNfcEvent.value != null) return
        lifecycleScope.launch {
            val saved = sessionPreferences.getPendingNfcPayload() ?: return@launch
            val restored = NdefMessageParser.parseLaunchUri(saved)
            if (restored != null) {
                incomingNfcEvent.value = restored
            } else {
                sessionPreferences.setPendingNfcPayload(null)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun parseNdefExtra(intent: Intent): NfcReadEvent? {
        if (intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return null
        val messages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(
                NfcAdapter.EXTRA_NDEF_MESSAGES,
                NdefMessage::class.java,
            )
        } else {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.filterIsInstance<NdefMessage>()
                ?.toTypedArray()
        }
        val firstMessage = messages?.firstOrNull() ?: return null
        return NdefMessageParser.parseMessage(firstMessage).event
    }
}

@Composable
private fun NeckplaceAppShell(
    activeTheme: SharedTheme,
    onSelectTheme: (SharedTheme) -> Unit,
    pendingNfcEvent: NfcReadEvent?,
    onConsumePendingNfc: () -> Unit,
    backendStatusText: String,
    isBackendConnected: Boolean,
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

    LaunchedEffect(pendingNfcEvent) {
        if (pendingNfcEvent != null && currentRoute != NeckplaceRoutes.SCAN) {
            openScan()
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
                    backendStatusText = backendStatusText,
                    isBackendConnected = isBackendConnected,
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
                ScanScreen(
                    onClose = { navController.popBackStack() },
                    initialEvent = pendingNfcEvent,
                    onConsumeInitialEvent = onConsumePendingNfc,
                )
            }
        }
    }
}
