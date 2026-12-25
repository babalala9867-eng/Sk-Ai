package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.SkAiViewModel
import com.example.ui.components.ApiKeySettingsDialog
import com.example.ui.components.RiskyActionConfirmationDialog
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SkAiTheme
import com.example.ui.theme.SkCyan
import com.example.ui.theme.SkCyanContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private enum class SkTab(
    val route: String,
    val labelPs: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HUB("hub", "مرکز", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    CHAT("chat", "خبرې", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    AUTO("automation", "اتومات", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    MEMORY("memory", "حافظه", Icons.Filled.Memory, Icons.Outlined.Memory),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            SkAiTheme {
                val vm: SkAiViewModel = viewModel()
                val brightness by vm.brightnessPercent.collectAsStateWithLifecycle()

                LaunchedEffect(brightness) {
                    val attrs = window.attributes
                    attrs.screenBrightness = brightness.coerceIn(0.1f, 1.0f)
                    window.attributes = attrs
                }

                SkAiApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun SkAiApp(viewModel: SkAiViewModel) {
    var currentTab by rememberSaveable { mutableStateOf(SkTab.HUB) }
    val pendingRiskAction by viewModel.pendingRiskAction.collectAsStateWithLifecycle()
    val banner by viewModel.feedbackBanner.collectAsStateWithLifecycle()
    val showApiKeyDialog by viewModel.showApiKeyDialog.collectAsStateWithLifecycle()
    val personalApiKey by viewModel.personalApiKey.collectAsStateWithLifecycle()
    val apiKeyIsTesting by viewModel.apiKeyIsTesting.collectAsStateWithLifecycle()
    val apiKeyStatusMessage by viewModel.apiKeyStatusMessage.collectAsStateWithLifecycle()
    val apiKeyTestSucceeded by viewModel.apiKeyTestSucceeded.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Return to Hub when pressing back from secondary tabs
    BackHandler(enabled = currentTab != SkTab.HUB) {
        currentTab = SkTab.HUB
    }

    LaunchedEffect(banner) {
        banner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianSurface,
                contentColor = TextPrimary,
                windowInsets = WindowInsets.navigationBars,
            ) {
                SkTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.labelPs,
                            )
                        },
                        label = {
                            Text(
                                text = tab.labelPs,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SkCyan,
                            selectedTextColor = SkCyan,
                            indicatorColor = SkCyanContainer,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SkTab.HUB -> HubScreen(viewModel = viewModel)
                SkTab.CHAT -> ChatScreen(viewModel = viewModel)
                SkTab.AUTO -> AutomationScreen(viewModel = viewModel)
                SkTab.MEMORY -> MemoryScreen(viewModel = viewModel)
            }
        }
    }

    pendingRiskAction?.let { riskyAction ->
        RiskyActionConfirmationDialog(
            action = riskyAction,
            onConfirm = viewModel::confirmRiskyAction,
            onDismiss = viewModel::dismissRiskyAction,
        )
    }

    if (showApiKeyDialog) {
        ApiKeySettingsDialog(
            currentKey = personalApiKey,
            isTesting = apiKeyIsTesting,
            statusMessage = apiKeyStatusMessage,
            testSucceeded = apiKeyTestSucceeded,
            onSaveAndTest = viewModel::saveAndTestApiKey,
            onClearKey = viewModel::clearPersonalApiKey,
            onDismiss = viewModel::dismissApiKeyDialog,
        )
    }
}
