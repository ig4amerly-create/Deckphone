package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.DeckAccent

// Dark Studio Deck Palette (Primary Default)
val ObsidianBg = Color(0xFF0C0E12)
val DeckSurface = Color(0xFF131720)
val DeckSurfaceVariant = Color(0xFF1A202C)
val DeckSurfaceElevated = Color(0xFF212836)
val DeckBorderSubtle = Color(0xFF283142)
val DeckBorderHighlight = Color(0xFF39465E)

val CyanGlow = Color(0xFF22D3EE)
val CyanOnPrimary = Color(0xFF04222A)
val CyanContainer = Color(0xFF0C3642)
val CyanOnContainer = Color(0xFF9DF0FD)

val AmberSignal = Color(0xFFF59E0B)
val AmberOnSecondary = Color(0xFF2B1800)
val AmberContainer = Color(0xFF3B2809)
val AmberOnContainer = Color(0xFFFDE0A2)

val EmeraldLive = Color(0xFF34D399)
val CoralAlert = Color(0xFFFB7185)
val CoralContainer = Color(0xFF3E1620)
val TextPrimaryDark = Color(0xFFF1F5F9)
val TextSecondaryDark = Color(0xFF94A3B8)

// Light Anodized Aluminum Palette
val AluminumBg = Color(0xFFF1F4F8)
val AluminumSurface = Color(0xFFFFFFFF)
val AluminumSurfaceVariant = Color(0xFFE5EAF1)
val AluminumBorder = Color(0xFFCBD5E1)
val CyanDeep = Color(0xFF0891B2)
val CyanLightContainer = Color(0xFFCFFAFE)
val CyanLightOnContainer = Color(0xFF064E63)
val AmberDeep = Color(0xFFD97706)
val AmberLightContainer = Color(0xFFFEF3C7)
val AmberLightOnContainer = Color(0xFF78350F)
val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)

fun DeckAccent.toColor(): Color = Color(this.hex)
