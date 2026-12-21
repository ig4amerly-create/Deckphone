package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ShortcutEntity
import com.example.data.model.DeckAccent
import com.example.data.model.HotkeyFormatter
import com.example.data.model.ShortcutIcon
import com.example.ui.theme.LocalDeckColors
import com.example.ui.theme.toColor

@Composable
fun TactileDeckButton(
    shortcut: ShortcutEntity,
    isRecentlyTriggered: Boolean,
    isEditMode: Boolean,
    onPress: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extColors = LocalDeckColors.current
    val accent = DeckAccent.fromKey(shortcut.accentKey).toColor()
    val icon = ShortcutIcon.fromKey(shortcut.iconKey).toVector()
    val hotkeyBadge = remember(shortcut.modifiersCsv, shortcut.primaryKey) {
        HotkeyFormatter.formatBadge(shortcut.modifiersCsv, shortcut.primaryKey)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isRecentlyTriggered -> 0.97f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "keycap_scale"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isEditMode -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
            isPressed || isRecentlyTriggered -> accent
            else -> extColors.borderHighlight.copy(alpha = 0.72f)
        },
        label = "keycap_border"
    )

    val topTint = if (extColors.isDark) {
        if (isPressed || isRecentlyTriggered) accent.copy(alpha = 0.22f) else extColors.surfaceElevated
    } else {
        if (isPressed || isRecentlyTriggered) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
    }
    val bottomTint = if (extColors.isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    val shape = RoundedCornerShape(20.dp)
    val a11yDescription = if (isEditMode) {
        "Editar atajo ${shortcut.title}, tecla $hotkeyBadge"
    } else {
        "${shortcut.title}, atajo $hotkeyBadge"
    }

    Box(
        modifier = modifier
            .scale(scale)
            .aspectRatio(1.04f)
            .clip(shape)
            .background(
                Brush.verticalGradient(colors = listOf(topTint, bottomTint))
            )
            .border(
                width = if (isPressed || isRecentlyTriggered || isEditMode) 1.5.dp else 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor,
                        if (isPressed || isRecentlyTriggered) accent.copy(alpha = 0.65f) else extColors.borderSubtle
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accent),
                role = Role.Button,
                onClick = if (isEditMode) onEdit else onPress
            )
            .semantics { contentDescription = a11yDescription }
            .padding(12.dp)
            .testTag("deck_button_${shortcut.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (extColors.isDark) 0.16f else 0.14f))
                        .border(
                            width = 1.dp,
                            color = accent.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPressed || isRecentlyTriggered) accent else accent.copy(alpha = 0.45f)
                            )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (extColors.isDark) {
                                MaterialTheme.colorScheme.background.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .border(
                            width = 0.75.dp,
                            color = extColors.borderSubtle,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = hotkeyBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPressed || isRecentlyTriggered) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
