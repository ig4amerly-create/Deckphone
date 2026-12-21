package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeckProfileEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.DeckAccent
import com.example.data.model.HotkeyFormatter
import com.example.data.model.ShortcutIcon
import com.example.ui.theme.LocalDeckColors
import com.example.ui.theme.toColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShortcutEditorSheet(
    existing: ShortcutEntity?,
    profiles: List<DeckProfileEntity>,
    defaultProfileId: Long,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        profileId: Long,
        title: String,
        modifiersCsv: String,
        primaryKey: String,
        iconKey: String,
        accentKey: String
    ) -> Unit,
    onDelete: ((ShortcutEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extColors = LocalDeckColors.current

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var selectedMods by remember(existing) {
        mutableStateOf(
            existing?.let { HotkeyFormatter.parseModifiers(it.modifiersCsv).toSet() } ?: emptySet()
        )
    }
    var primaryKey by remember(existing) { mutableStateOf(existing?.primaryKey ?: "") }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: ShortcutIcon.BOLT.key) }
    var accentKey by remember(existing) { mutableStateOf(existing?.accentKey ?: DeckAccent.CYAN.key) }
    var profileId by remember(existing, defaultProfileId) {
        mutableLongStateOf(
            existing?.profileId ?: defaultProfileId.takeIf { it != 0L } ?: (profiles.firstOrNull()?.id ?: 0L)
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val orderedMods = HotkeyFormatter.availableModifiers.filter { selectedMods.contains(it) }
    val modsCsv = orderedMods.joinToString(",")
    val previewBadge = HotkeyFormatter.formatBadge(modsCsv, primaryKey.ifBlank { "?" })
    val accentColor = DeckAccent.fromKey(accentKey).toColor()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existing == null) {
                        stringResource(R.string.shortcuts_create_title)
                    } else {
                        stringResource(R.string.shortcuts_edit_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = { onDelete(existing) },
                        modifier = Modifier.testTag("editor_delete_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.shortcuts_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Live hardware preview bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ShortcutIcon.fromKey(iconKey).toVector(),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Nombre del botón" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.shortcuts_preview_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = previewBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(24)
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.shortcuts_name_label)) },
                placeholder = { Text(stringResource(R.string.shortcuts_name_placeholder)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcut_name_input")
            )

            // Modifiers
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.shortcuts_modifiers_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HotkeyFormatter.availableModifiers.forEach { mod ->
                        val selected = selectedMods.contains(mod)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMods = if (selected) selectedMods - mod else selectedMods + mod
                            },
                            label = {
                                Text(
                                    text = if (mod == "WIN") "Win/Cmd" else mod,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor
                            ),
                            modifier = Modifier.testTag("modifier_chip_$mod")
                        )
                    }
                }
            }

            // Primary key input + quick picks
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = primaryKey,
                    onValueChange = {
                        primaryKey = it.take(14)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.shortcuts_key_label)) },
                    placeholder = { Text(stringResource(R.string.shortcuts_key_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_key_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HotkeyFormatter.quickKeys.forEach { key ->
                        val selected = primaryKey.equals(key, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                primaryKey = key
                                errorMessage = null
                            },
                            label = { Text(key, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            // Profile picker
            if (profiles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.shortcuts_profile_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profiles.forEach { profile ->
                            FilterChip(
                                selected = profile.id == profileId,
                                onClick = { profileId = profile.id },
                                label = { Text(profile.name) }
                            )
                        }
                    }
                }
            }

            // Color swatch picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.shortcuts_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DeckAccent.entries.forEach { option ->
                        val selected = option.key == accentKey
                        val swatchColor = option.toColor()
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else extColors.borderSubtle,
                                    shape = CircleShape
                                )
                                .clickable(role = Role.RadioButton) { accentKey = option.key }
                                .semantics { contentDescription = option.labelEs },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Icon picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.shortcuts_icon_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShortcutIcon.entries.forEach { item ->
                        val selected = item.key == iconKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accentColor.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accentColor else extColors.borderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.RadioButton) { iconKey = item.key }
                                .semantics { contentDescription = item.labelEs },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.toVector(),
                                contentDescription = null,
                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.shortcuts_cancel))
                }
                Button(
                    onClick = {
                        when {
                            title.isBlank() -> errorMessage = "Escribe un nombre para el botón."
                            primaryKey.isBlank() -> errorMessage = "Selecciona o escribe la tecla principal."
                            else -> {
                                onSave(
                                    existing?.id ?: 0L,
                                    profileId,
                                    title,
                                    modsCsv,
                                    primaryKey,
                                    iconKey,
                                    accentKey
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("save_shortcut_button")
                ) {
                    Text(stringResource(R.string.shortcuts_save))
                }
            }
            Spacer(modifier = Modifier.width(1.dp))
        }
    }
}
