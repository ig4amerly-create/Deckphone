package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BedtimeOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ShortcutEntity
import com.example.data.model.ConnectionState
import com.example.data.model.MediaAction
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.MediaConsoleCard
import com.example.ui.components.TactileDeckButton
import com.example.ui.state.DeckUiState
import com.example.ui.theme.LocalDeckColors

@Composable
fun PanelScreen(
    state: DeckUiState,
    onOpenConnect: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleEditMode: () -> Unit,
    onSelectProfile: (Long) -> Unit,
    onTriggerShortcut: (ShortcutEntity) -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    onAddShortcut: () -> Unit,
    onMediaAction: (MediaAction) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onNudgeVolume: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = state.connection.state == ConnectionState.CONNECTED

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 680.dp
        val effectiveColumns = if (state.prefs.gridColumns > 0) {
            state.prefs.gridColumns
        } else {
            when {
                isWide && maxWidth >= 960.dp -> 4
                isWide -> 3
                maxWidth >= 460.dp -> 3
                else -> 2
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PanelHeaderBar(
                        state = state,
                        onOpenConnect = onOpenConnect,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        onToggleEditMode = onToggleEditMode
                    )
                    MediaConsoleCard(
                        media = state.media,
                        isConnected = isConnected,
                        onMediaAction = onMediaAction,
                        onVolumeChange = onVolumeChange,
                        onNudgeVolume = onNudgeVolume
                    )
                    if (!isConnected) {
                        ConnectBannerChip(onClick = onOpenConnect)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileChipsRow(
                        state = state,
                        onSelectProfile = onSelectProfile
                    )
                    ShortcutDeckGrid(
                        shortcuts = state.activeShortcuts,
                        columns = effectiveColumns,
                        isEditMode = state.isEditMode,
                        lastTriggeredId = state.lastTriggeredShortcutId,
                        onTriggerShortcut = onTriggerShortcut,
                        onEditShortcut = onEditShortcut,
                        onAddShortcut = onAddShortcut,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(effectiveColumns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    PanelHeaderBar(
                        state = state,
                        onOpenConnect = onOpenConnect,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        onToggleEditMode = onToggleEditMode
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    MediaConsoleCard(
                        media = state.media,
                        isConnected = isConnected,
                        onMediaAction = onMediaAction,
                        onVolumeChange = onVolumeChange,
                        onNudgeVolume = onNudgeVolume
                    )
                }

                if (state.profiles.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ProfileChipsRow(
                            state = state,
                            onSelectProfile = onSelectProfile
                        )
                    }
                }

                if (state.activeShortcuts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyDeckState(onAddShortcut = onAddShortcut)
                    }
                } else {
                    items(state.activeShortcuts, key = { it.id }) { shortcut ->
                        TactileDeckButton(
                            shortcut = shortcut,
                            isRecentlyTriggered = state.lastTriggeredShortcutId == shortcut.id,
                            isEditMode = state.isEditMode,
                            onPress = { onTriggerShortcut(shortcut) },
                            onEdit = { onEditShortcut(shortcut) }
                        )
                    }
                    item {
                        AddShortcutKeycap(onClick = onAddShortcut)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHeaderBar(
    state: DeckUiState,
    onOpenConnect: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleEditMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.weight(1f))

        ConnectionStatusPill(
            snapshot = state.connection,
            activePcAlias = state.activePc?.alias,
            onClick = onOpenConnect,
            modifier = Modifier.weight(1.4f, fill = false)
        )

        IconButton(
            onClick = onToggleKeepScreenOn,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = if (state.prefs.keepScreenOn) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            modifier = Modifier.testTag("toggle_keep_screen_on")
        ) {
            Icon(
                imageVector = if (state.prefs.keepScreenOn) Icons.Rounded.LightMode else Icons.Rounded.BedtimeOff,
                contentDescription = stringResource(R.string.panel_keep_screen_on)
            )
        }

        IconButton(
            onClick = onToggleEditMode,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (state.isEditMode) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                },
                contentColor = if (state.isEditMode) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            modifier = Modifier.testTag("toggle_edit_mode")
        ) {
            Icon(
                imageVector = if (state.isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.panel_edit_mode)
            )
        }
    }
}

@Composable
private fun ProfileChipsRow(
    state: DeckUiState,
    onSelectProfile: (Long) -> Unit
) {
    val activeId = state.activeProfile?.id
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        state.profiles.forEach { profile ->
            val selected = profile.id == activeId
            FilterChip(
                selected = selected,
                onClick = { onSelectProfile(profile.id) },
                label = {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("profile_chip_${profile.id}")
            )
        }
    }
}

@Composable
private fun ShortcutDeckGrid(
    shortcuts: List<ShortcutEntity>,
    columns: Int,
    isEditMode: Boolean,
    lastTriggeredId: Long?,
    onTriggerShortcut: (ShortcutEntity) -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    onAddShortcut: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (shortcuts.isEmpty()) {
        EmptyDeckState(onAddShortcut = onAddShortcut, modifier = modifier)
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(shortcuts, key = { it.id }) { shortcut ->
            TactileDeckButton(
                shortcut = shortcut,
                isRecentlyTriggered = lastTriggeredId == shortcut.id,
                isEditMode = isEditMode,
                onPress = { onTriggerShortcut(shortcut) },
                onEdit = { onEditShortcut(shortcut) }
            )
        }
        item {
            AddShortcutKeycap(onClick = onAddShortcut)
        }
    }
}

@Composable
private fun AddShortcutKeycap(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extColors = LocalDeckColors.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .aspectRatio(1.04f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
            .border(1.dp, extColors.borderSubtle, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("add_shortcut_keycap"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.panel_add_shortcut),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(R.string.panel_add_shortcut),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyDeckState(
    onAddShortcut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Keyboard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(
            text = stringResource(R.string.panel_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.panel_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onAddShortcut, modifier = Modifier.testTag("empty_add_shortcut_btn")) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.panel_add_shortcut))
        }
    }
}

@Composable
private fun ConnectBannerChip(onClick: () -> Unit) {
    val extColors = LocalDeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, extColors.borderSubtle, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.panel_connect_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
