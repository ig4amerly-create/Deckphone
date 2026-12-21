package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionSnapshot
import com.example.data.model.ConnectionState
import com.example.ui.theme.LocalDeckColors

@Composable
fun ConnectionStatusPill(
    snapshot: ConnectionSnapshot,
    activePcAlias: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extColors = LocalDeckColors.current
    val dotColor by animateColorAsState(
        targetValue = when (snapshot.state) {
            ConnectionState.CONNECTED -> extColors.liveGreen
            ConnectionState.CONNECTING -> MaterialTheme.colorScheme.secondary
            ConnectionState.ERROR -> MaterialTheme.colorScheme.error
            ConnectionState.DISCONNECTED, ConnectionState.NO_PC -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "status_dot_color"
    )

    val pulse = if (snapshot.state == ConnectionState.CONNECTING || snapshot.state == ConnectionState.CONNECTED) {
        val infinite = rememberInfiniteTransition(label = "pulse")
        val alpha by infinite.animateFloat(
            initialValue = 1f,
            targetValue = if (snapshot.state == ConnectionState.CONNECTING) 0.3f else 0.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (snapshot.state == ConnectionState.CONNECTING) 550 else 1600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        alpha
    } else {
        1f
    }

    val labelText = when (snapshot.state) {
        ConnectionState.CONNECTED -> {
            val latency = snapshot.latencyMs?.let { " · ${it} ms" } ?: ""
            (activePcAlias ?: stringResource(R.string.status_connected)) + latency
        }
        ConnectionState.CONNECTING -> stringResource(R.string.status_connecting)
        ConnectionState.ERROR -> stringResource(R.string.status_error)
        ConnectionState.DISCONNECTED -> stringResource(R.string.status_disconnected)
        ConnectionState.NO_PC -> stringResource(R.string.status_no_pc_configured)
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.dp,
                color = if (snapshot.state == ConnectionState.CONNECTED) {
                    extColors.liveGreen.copy(alpha = 0.35f)
                } else {
                    extColors.borderSubtle
                },
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("connection_status_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(pulse)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
