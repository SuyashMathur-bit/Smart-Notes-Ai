package com.smartnotes.ai

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartnotes.ai.ui.components.BixbyAssistantSheet
import com.smartnotes.ai.ui.navigation.Routes
import com.smartnotes.ai.ui.navigation.SmartNotesNavHost
import com.smartnotes.ai.ui.theme.SmartNotesTheme
import com.smartnotes.ai.viewmodel.SmartNotesViewModel
import com.smartnotes.ai.viewmodel.SmartNotesViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: SmartNotesViewModel by viewModels {
        SmartNotesViewModelFactory(application)
    }
    private val deepLinkState = mutableStateOf<String?>(null)

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* User permission choices respected dynamically */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentDeepLink(intent)
        requestRuntimePermissionsIfNeeded()

        setContent {
            val settings by viewModel.appSettings.collectAsStateWithLifecycle()
            var showBixbySheet by remember { mutableStateOf(false) }
            var searchQuery by remember { mutableStateOf("") }
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            val topLevelRoutes = setOf(
                Routes.NOTES,
                Routes.REMINDERS,
                Routes.FINANCE,
                Routes.DOCUMENTS,
                Routes.SETTINGS
            )

            SmartNotesTheme(darkTheme = settings.darkTheme) {
                Scaffold(
                    bottomBar = {
                        if (currentRoute in topLevelRoutes) {
                            NavigationBar {
                                val items = listOf(
                                    Triple(Routes.NOTES, "Notes", Icons.Outlined.Description),
                                    Triple(Routes.REMINDERS, "Reminders", Icons.Outlined.Notifications),
                                    Triple(Routes.FINANCE, "Finance", Icons.Outlined.AccountBalanceWallet),
                                    Triple(Routes.DOCUMENTS, "Docs", Icons.Outlined.Folder),
                                    Triple(Routes.SETTINGS, "Settings", Icons.Outlined.Settings)
                                )
                                items.forEach { (route, label, icon) ->
                                    NavigationBarItem(
                                        selected = currentRoute == route,
                                        onClick = {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentRoute in topLevelRoutes && currentRoute != Routes.NOTES) {
                            FloatingActionButton(onClick = { showBixbySheet = true }) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = "Open Bixby Intelligence")
                            }
                        }
                    }
                ) { innerPadding ->
                    SmartNotesNavHost(
                        navController = navController,
                        viewModel = viewModel,
                        initialSearchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        deepLinkUri = deepLinkState.value,
                        onConsumeDeepLink = { deepLinkState.value = null },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                if (showBixbySheet) {
                    BixbyAssistantSheet(
                        viewModel = viewModel,
                        onDismiss = { showBixbySheet = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentDeepLink(intent)
    }

    private fun handleIntentDeepLink(intent: Intent?) {
        val uri = intent?.data?.toString()
        if (!uri.isNullOrBlank()) {
            deepLinkState.value = uri
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionsLauncher.launch(needed.toTypedArray())
    }
}
