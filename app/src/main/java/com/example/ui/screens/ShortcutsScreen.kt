package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeckProfileEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.DeckAccent
import com.example.data.model.HotkeyFormatter
import com.example.data.model.ShortcutIcon
import com.example.ui.components.toVector
import com.example.ui.state.DeckUiState
import com.example.ui.theme.LocalDeckColors
import com.example.ui.theme.toColor

@Composable
fun ShortcutsScreen(
    state: DeckUiState,
    onCreateShortcut: () -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    onDeleteShortcut: (ShortcutEntity) -> Unit,
    onTriggerShortcut: (ShortcutEntity) -> Unit,
    onCreateProfile: (String) -> Unit,
    onDeleteProfile: (DeckProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedProfileFilter by remember { mutableLongStateOf(0L) } // 0 = All
    var showNewProfileDialog by remember { mutableStateOf(false) }
    var profileToDelete by remember { mutableStateOf<DeckProfileEntity?>(null) }
    var shortcutToDelete by remember { mutableStateOf<ShortcutEntity?>(null) }

    val profileNames = remember(state.profiles) {
        state.profiles.associate { it.id to it.name }
    }

    val filtered = remember(state.allShortcuts, searchQuery, selectedProfileFilter) {
        val q = searchQuery.trim().lowercase()
        state.allShortcuts.filter { shortcut ->
            val matchesProfile = selectedProfileFilter == 0L || shortcut.profileId == selectedProfileFilter
            if (!matchesProfile) return@filter false
            if (q.isEmpty()) return@filter true
            val badge = HotkeyFormatter.formatBadge(shortcut.modifiersCsv, shortcut.primaryKey).lowercase()
            shortcut.title.lowercase().contains(q) || badge.contains(q)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.shortcuts_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.shortcuts_search_hint)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcuts_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedProfileFilter == 0L,
                            onClick = { selectedProfileFilter = 0L },
                            label = { Text(stringResource(R.string.shortcuts_all)) }
                        )
                        state.profiles.forEach { profile ->
                            FilterChip(
                                selected = selectedProfileFilter == profile.id,
                                onClick = { selectedProfileFilter = profile.id },
                                label = { Text(profile.name) }
                            )
                        }
                        val selectedProfile = state.profiles.firstOrNull { it.id == selectedProfileFilter }
                        if (selectedProfile != null && state.profiles.size > 1) {
                            IconButton(
                                onClick = { profileToDelete = selectedProfile },
                                modifier = Modifier.testTag("delete_selected_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar perfil ${selectedProfile.name}",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        AssistChip(
                            onClick = { showNewProfileDialog = true },
                            label = { Text(stringResource(R.string.shortcuts_new_profile)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("new_profile_chip")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.shortcuts_empty_search),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { shortcut ->
                    ShortcutListRow(
                        shortcut = shortcut,
                        profileName = profileNames[shortcut.profileId].orEmpty(),
                        onTrigger = { onTriggerShortcut(shortcut) },
                        onEdit = { onEditShortcut(shortcut) },
                        onDelete = { shortcutToDelete = shortcut }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateShortcut,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_create_shortcut")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.panel_add_shortcut)
            )
        }
    }

    if (showNewProfileDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewProfileDialog = false },
            title = { Text(stringResource(R.string.profile_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(20) },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
            },
            dismissButton = {
                TextButton(onClick = { showNewProfileDialog = false }) {
                    Text(stringResource(R.string.shortcuts_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateProfile(newName)
                            showNewProfileDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text(stringResource(R.string.action_create))
                }
            }
        )
    }

    profileToDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text(stringResource(R.string.action_delete_named, profile.name)) },
            text = { Text(stringResource(R.string.profile_delete_confirm)) },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text(stringResource(R.string.shortcuts_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(profile)
                        if (selectedProfileFilter == profile.id) selectedProfileFilter = 0L
                        profileToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.shortcuts_delete))
                }
            }
        )
    }

    shortcutToDelete?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { shortcutToDelete = null },
            title = { Text(stringResource(R.string.shortcuts_delete_confirm_title)) },
            text = { Text(stringResource(R.string.shortcuts_delete_confirm_desc)) },
            dismissButton = {
                TextButton(onClick = { shortcutToDelete = null }) {
                    Text(stringResource(R.string.shortcuts_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteShortcut(shortcut)
                        shortcutToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.shortcuts_delete))
                }
            }
        )
    }
}

@Composable
private fun ShortcutListRow(
    shortcut: ShortcutEntity,
    profileName: String,
    onTrigger: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extColors = LocalDeckColors.current
    val accent = DeckAccent.fromKey(shortcut.accentKey).toColor()
    val badge = remember(shortcut.modifiersCsv, shortcut.primaryKey) {
        HotkeyFormatter.formatBadge(shortcut.modifiersCsv, shortcut.primaryKey)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extColors.borderSubtle, RoundedCornerShape(18.dp))
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ShortcutIcon.fromKey(shortcut.iconKey).toVector(),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = shortcut.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                        .border(0.75.dp, extColors.borderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                if (profileName.isNotBlank()) {
                    Text(
                        text = profileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        IconButton(onClick = onTrigger) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Probar ${shortcut.title}",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.shortcuts_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.shortcuts_delete),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
