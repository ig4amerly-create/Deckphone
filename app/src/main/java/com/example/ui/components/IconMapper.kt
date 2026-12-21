package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ShortcutIcon

fun ShortcutIcon.toVector(): ImageVector = when (this) {
    ShortcutIcon.COPY -> Icons.Rounded.ContentCopy
    ShortcutIcon.PASTE -> Icons.Rounded.ContentPaste
    ShortcutIcon.UNDO -> Icons.AutoMirrored.Rounded.Undo
    ShortcutIcon.SWAP -> Icons.Rounded.SwapHoriz
    ShortcutIcon.DESKTOP -> Icons.Rounded.DesktopWindows
    ShortcutIcon.LOCK -> Icons.Rounded.Lock
    ShortcutIcon.SCREENSHOT -> Icons.Rounded.ScreenshotMonitor
    ShortcutIcon.TERMINAL -> Icons.Rounded.Terminal
    ShortcutIcon.MIC_OFF -> Icons.Rounded.MicOff
    ShortcutIcon.FULLSCREEN -> Icons.Rounded.Fullscreen
    ShortcutIcon.REFRESH -> Icons.Rounded.Refresh
    ShortcutIcon.CLOSE -> Icons.Rounded.Close
    ShortcutIcon.PLAY -> Icons.Rounded.PlayArrow
    ShortcutIcon.VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp
    ShortcutIcon.KEYBOARD -> Icons.Rounded.Keyboard
    ShortcutIcon.BOLT -> Icons.Rounded.Bolt
    ShortcutIcon.RECORD -> Icons.Rounded.FiberManualRecord
    ShortcutIcon.SEARCH -> Icons.Rounded.Search
    ShortcutIcon.FOLDER -> Icons.Rounded.FolderOpen
    ShortcutIcon.CODE -> Icons.Rounded.Code
    ShortcutIcon.GAMEPAD -> Icons.Rounded.SportsEsports
    ShortcutIcon.BOOKMARK -> Icons.Rounded.Bookmark
    ShortcutIcon.SEND -> Icons.AutoMirrored.Rounded.Send
    ShortcutIcon.STAR -> Icons.Rounded.Star
}
