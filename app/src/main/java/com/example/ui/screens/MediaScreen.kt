package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionState
import com.example.data.model.MediaAction
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.MiniEqualizer
import com.example.ui.state.DeckUiState
import com.example.ui.theme.LocalDeckColors

@Composable
fun MediaScreen(
    state: DeckUiState,
    onOpenConnect: () -> Unit,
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
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaArtworkCard(
                    state = state,
                    isConnected = isConnected,
                    modifier = Modifier.weight(1f)
                )
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ConnectionStatusPill(
                        snapshot = state.connection,
                        activePcAlias = state.activePc?.alias,
                        onClick = onOpenConnect
                    )
                    MediaTrackHeader(state = state, isConnected = isConnected)
                    MediaTransportControls(state = state, onMediaAction = onMediaAction)
                    MediaVolumeConsole(
                        state = state,
                        onMediaAction = onMediaAction,
                        onVolumeChange = onVolumeChange,
                        onNudgeVolume = onNudgeVolume
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.media_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ConnectionStatusPill(
                        snapshot = state.connection,
                        activePcAlias = state.activePc?.alias,
                        onClick = onOpenConnect
                    )
                }

                MediaArtworkCard(
                    state = state,
                    isConnected = isConnected,
                    modifier = Modifier.fillMaxWidth()
                )

                MediaTrackHeader(state = state, isConnected = isConnected)

                MediaTransportControls(state = state, onMediaAction = onMediaAction)

                MediaVolumeConsole(
                    state = state,
                    onMediaAction = onMediaAction,
                    onVolumeChange = onVolumeChange,
                    onNudgeVolume = onNudgeVolume
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MediaArtworkCard(
    state: DeckUiState,
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val extColors = LocalDeckColors.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .aspectRatio(16f / 10f)
            .clip(shape)
            .border(1.dp, extColors.borderHighlight.copy(alpha = 0.7f), shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_media_studio_1797819125404),
            contentDescription = stringResource(R.string.media_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC0C0E12))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    isConnected && state.media.isPlaying -> stringResource(R.string.media_state_playing)
                    isConnected -> stringResource(R.string.media_state_paused)
                    else -> stringResource(R.string.media_state_disconnected)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isConnected && state.media.isPlaying) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = 0.85f)
                }
            )
            MiniEqualizer(isPlaying = isConnected && state.media.isPlaying)
        }
    }
}

@Composable
private fun MediaTrackHeader(
    state: DeckUiState,
    isConnected: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = when {
                state.media.title.isNotBlank() -> state.media.title
                isConnected -> stringResource(R.string.media_system_audio)
                else -> stringResource(R.string.media_no_track)
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = when {
                state.media.artist.isNotBlank() -> state.media.artist
                isConnected -> state.activePc?.alias ?: stringResource(R.string.media_pc_connected)
                else -> stringResource(R.string.media_connect_prompt)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MediaTransportControls(
    state: DeckUiState,
    onMediaAction: (MediaAction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = { onMediaAction(MediaAction.PREVIOUS) },
                modifier = Modifier
                    .size(64.dp)
                    .testTag("full_media_prev")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.media_previous),
                    modifier = Modifier.size(34.dp)
                )
            }

            FilledIconButton(
                onClick = { onMediaAction(MediaAction.PLAY_PAUSE) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(86.dp)
                    .testTag("full_media_play_pause")
            ) {
                Icon(
                    imageVector = if (state.media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.media_play_pause),
                    modifier = Modifier.size(44.dp)
                )
            }

            FilledTonalIconButton(
                onClick = { onMediaAction(MediaAction.NEXT) },
                modifier = Modifier
                    .size(64.dp)
                    .testTag("full_media_next")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.media_next),
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onMediaAction(MediaAction.SHUFFLE) },
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.media.shuffle) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                    .testTag("full_media_shuffle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.media_shuffle),
                    tint = if (state.media.shuffle) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { onMediaAction(MediaAction.STOP) },
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .testTag("full_media_stop")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = stringResource(R.string.media_stop),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { onMediaAction(MediaAction.REPEAT) },
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.media.repeat) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                    .testTag("full_media_repeat")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = stringResource(R.string.media_repeat),
                    tint = if (state.media.repeat) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MediaVolumeConsole(
    state: DeckUiState,
    onMediaAction: (MediaAction) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onNudgeVolume: (Int) -> Unit
) {
    val extColors = LocalDeckColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extColors.borderSubtle, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.media_volume),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (state.media.isMuted) stringResource(R.string.media_muted_badge) else "${state.media.volume}%",
                style = MaterialTheme.typography.labelMedium,
                color = if (state.media.isMuted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = state.media.volume.toFloat(),
            onValueChange = { onVolumeChange(it.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = if (state.media.isMuted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                activeTrackColor = if (state.media.isMuted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                inactiveTrackColor = extColors.borderSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("full_media_volume_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onMediaAction(MediaAction.MUTE) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("full_media_mute")
            ) {
                Icon(
                    imageVector = when {
                        state.media.isMuted || state.media.volume == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                        state.media.volume < 45 -> Icons.AutoMirrored.Rounded.VolumeDown
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = stringResource(R.string.media_mute),
                    tint = if (state.media.isMuted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                )
            }
            FilledTonalIconButton(
                onClick = { onNudgeVolume(-5) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("full_media_vol_down")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("5%", style = MaterialTheme.typography.labelMedium)
                }
            }
            FilledTonalIconButton(
                onClick = { onNudgeVolume(5) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("full_media_vol_up")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("5%", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
