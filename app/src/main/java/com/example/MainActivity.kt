package com.example

import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PcHostEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DeckTab
import com.example.ui.components.PcHostDialog
import com.example.ui.components.ShortcutEditorSheet
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.MediaScreen
import com.example.ui.screens.PanelScreen
import com.example.ui.screens.ShortcutsScreen
import com.example.ui.state.DeckViewModel
import com.example.ui.theme.DeckPCTheme
import com.example.ui.theme.LocalDeckColors
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DeckViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            // Keep screen awake on old phones mounted on a desk stand when enabled
            DisposableEffect(state.prefs.keepScreenOn) {
                if (state.prefs.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose { }
            }

            ProvideAppLanguage(language = state.prefs.appLanguage) {
                DeckPCTheme(themeMode = state.prefs.themeMode) {
                    DeckAppRoot(
                        viewModel = viewModel,
                        state = state
                    )
                }
            }
        }
    }
}

@Composable
private fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current

    val targetLocale = remember(language) {
        when (language) {
            AppLanguage.SYSTEM -> {
                val sysConfig = Resources.getSystem().configuration
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    sysConfig.locales[0]
                } else {
                    @Suppress("DEPRECATION")
                    sysConfig.locale
                } ?: Locale.getDefault()
            }
            AppLanguage.SPANISH -> Locale("es")
            AppLanguage.ENGLISH -> Locale("en")
            AppLanguage.PORTUGUESE -> Locale("pt")
        }
    }

    val localizedConfig = remember(baseConfig, targetLocale) {
        Configuration(baseConfig).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
    }

    val localizedContext = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedContext.resources,
        content = content
    )
}

private data class NavItemSpec(
    val tab: DeckTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(DeckTab.PANEL, R.string.nav_panel, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_panel"),
    NavItemSpec(DeckTab.MEDIA, R.string.nav_media, Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "nav_media"),
    NavItemSpec(DeckTab.SHORTCUTS, R.string.nav_shortcuts, Icons.Rounded.Keyboard, Icons.Outlined.Keyboard, "nav_shortcuts"),
    NavItemSpec(DeckTab.CONNECT, R.string.nav_connect, Icons.Rounded.Wifi, Icons.Outlined.Wifi, "nav_connect")
)

@Composable
private fun DeckAppRoot(
    viewModel: DeckViewModel,
    state: com.example.ui.state.DeckUiState
) {
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val extColors = LocalDeckColors.current

    var editingShortcut by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showShortcutEditor by remember { mutableStateOf(false) }

    var editingPc by remember { mutableStateOf<PcHostEntity?>(null) }
    var showPcDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.hapticTick.collect {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                duration = if (message.isError) SnackbarDuration.Short else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && message.navigateToConnect) {
                viewModel.selectTab(DeckTab.CONNECT)
            }
        }
    }

    // Back gesture from secondary tabs returns to Panel
    BackHandler(enabled = state.currentTab != DeckTab.PANEL) {
        viewModel.selectTab(DeckTab.PANEL)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = extColors.surfaceElevated,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            if (useRail) {
                Row(modifier = contentModifier) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.statusBars.union(WindowInsets.navigationBars)
                            .union(WindowInsets.displayCutout),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0.dp))
                    ) {
                        TabContent(
                            state = state,
                            viewModel = viewModel,
                            onAddShortcut = {
                                editingShortcut = null
                                showShortcutEditor = true
                            },
                            onEditShortcut = { shortcut ->
                                editingShortcut = shortcut
                                showShortcutEditor = true
                            },
                            onAddPc = {
                                editingPc = null
                                showPcDialog = true
                            },
                            onEditPc = { pc ->
                                editingPc = pc
                                showPcDialog = true
                            },
                            onNotify = { text ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(text)
                                }
                            }
                        )
                    }
                }
            } else {
                Box(modifier = contentModifier) {
                    TabContent(
                        state = state,
                        viewModel = viewModel,
                        onAddShortcut = {
                            editingShortcut = null
                            showShortcutEditor = true
                        },
                        onEditShortcut = { shortcut ->
                            editingShortcut = shortcut
                            showShortcutEditor = true
                        },
                        onAddPc = {
                            editingPc = null
                            showPcDialog = true
                        },
                        onEditPc = { pc ->
                            editingPc = pc
                            showPcDialog = true
                        },
                        onNotify = { text ->
                            scope.launch {
                                snackbarHostState.showSnackbar(text)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showShortcutEditor) {
        ShortcutEditorSheet(
            existing = editingShortcut,
            profiles = state.profiles,
            defaultProfileId = state.activeProfile?.id ?: 0L,
            onDismiss = { showShortcutEditor = false },
            onSave = { id, profileId, title, modsCsv, key, iconKey, accentKey ->
                viewModel.saveShortcut(id, profileId, title, modsCsv, key, iconKey, accentKey)
            },
            onDelete = if (editingShortcut != null) {
                { shortcut ->
                    viewModel.deleteShortcut(shortcut)
                    showShortcutEditor = false
                }
            } else {
                null
            }
        )
    }

    if (showPcDialog) {
        PcHostDialog(
            existing = editingPc,
            onDismiss = { showPcDialog = false },
            onSave = { id, alias, host, portText, token ->
                viewModel.savePcHost(id, alias, host, portText, token)
            }
        )
    }
}

@Composable
private fun TabContent(
    state: com.example.ui.state.DeckUiState,
    viewModel: DeckViewModel,
    onAddShortcut: () -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    onAddPc: () -> Unit,
    onEditPc: (PcHostEntity) -> Unit,
    onNotify: (String) -> Unit
) {
    Crossfade(
        targetState = state.currentTab,
        animationSpec = tween(durationMillis = 180),
        label = "tab_crossfade"
    ) { tab ->
        when (tab) {
            DeckTab.PANEL -> PanelScreen(
                state = state,
                onOpenConnect = { viewModel.selectTab(DeckTab.CONNECT) },
                onToggleKeepScreenOn = { viewModel.setKeepScreenOn(!state.prefs.keepScreenOn) },
                onToggleEditMode = { viewModel.toggleEditMode() },
                onSelectProfile = { viewModel.selectProfile(it) },
                onTriggerShortcut = { viewModel.triggerShortcut(it) },
                onEditShortcut = onEditShortcut,
                onAddShortcut = onAddShortcut,
                onMediaAction = { viewModel.sendMediaAction(it) },
                onVolumeChange = { viewModel.setVolumeSlider(it) },
                onNudgeVolume = { viewModel.nudgeVolume(it) }
            )

            DeckTab.MEDIA -> MediaScreen(
                state = state,
                onOpenConnect = { viewModel.selectTab(DeckTab.CONNECT) },
                onMediaAction = { viewModel.sendMediaAction(it) },
                onVolumeChange = { viewModel.setVolumeSlider(it) },
                onNudgeVolume = { viewModel.nudgeVolume(it) }
            )

            DeckTab.SHORTCUTS -> ShortcutsScreen(
                state = state,
                onCreateShortcut = onAddShortcut,
                onEditShortcut = onEditShortcut,
                onDeleteShortcut = { viewModel.deleteShortcut(it) },
                onTriggerShortcut = { viewModel.triggerShortcut(it) },
                onCreateProfile = { viewModel.createProfile(it) },
                onDeleteProfile = { viewModel.deleteProfile(it) }
            )

            DeckTab.CONNECT -> ConnectScreen(
                state = state,
                onAddPc = onAddPc,
                onEditPc = onEditPc,
                onSelectPc = { viewModel.selectPcHost(it) },
                onDeletePc = { viewModel.deletePcHost(it) },
                onSaveDiscoveredPc = { viewModel.saveDiscoveredPc(it) },
                onTestConnection = { viewModel.testActiveConnection() },
                onReconnect = { viewModel.reconnectNow() },
                onToggleDiscovery = { viewModel.toggleWifiDiscovery() },
                onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                onSetHaptics = { viewModel.setHapticsEnabled(it) },
                onSetColumns = { viewModel.setGridColumns(it) },
                onSetTheme = { viewModel.setThemeMode(it) },
                onSetLanguage = { viewModel.setAppLanguage(it) },
                onNotify = onNotify
            )
        }
    }
}
