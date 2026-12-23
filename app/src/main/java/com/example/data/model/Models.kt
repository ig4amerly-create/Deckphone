package com.example.data.model

import androidx.compose.runtime.Immutable

enum class DeckTab(val route: String) {
    PANEL("panel"),
    MEDIA("media"),
    SHORTCUTS("shortcuts"),
    CONNECT("connect")
}

enum class ThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class AppLanguage(val key: String, val nativeLabel: String) {
    SPANISH("es", "Español"),
    ENGLISH("en", "English"),
    PORTUGUESE("pt", "Português"),
    SYSTEM("system", "Sistema");

    companion object {
        fun fromKey(key: String?): AppLanguage =
            entries.firstOrNull { it.key == key } ?: SPANISH
    }
}

enum class ConnectionState {
    NO_PC,
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

enum class DeckAccent(val key: String, val labelEs: String, val hex: Long) {
    CYAN("cyan", "Cian", 0xFF22D3EE),
    AMBER("amber", "Ámbar", 0xFFF59E0B),
    EMERALD("emerald", "Esmeralda", 0xFF34D399),
    CORAL("coral", "Coral", 0xFFFB7185),
    VIOLET("violet", "Violeta", 0xFFA78BFA),
    BLUE("blue", "Azul", 0xFF60A5FA),
    SLATE("slate", "Acero", 0xFF94A3B8);

    companion object {
        fun fromKey(key: String?): DeckAccent =
            entries.firstOrNull { it.key == key } ?: CYAN
    }
}

enum class ShortcutIcon(val key: String, val labelEs: String) {
    COPY("copy", "Copiar"),
    PASTE("paste", "Pegar"),
    UNDO("undo", "Deshacer"),
    SWAP("swap", "Cambiar app"),
    DESKTOP("desktop", "Escritorio"),
    LOCK("lock", "Bloquear"),
    SCREENSHOT("screenshot", "Captura"),
    TERMINAL("terminal", "Sistema"),
    MIC_OFF("mic_off", "Micrófono"),
    FULLSCREEN("fullscreen", "Pantalla"),
    REFRESH("refresh", "Recargar"),
    CLOSE("close", "Cerrar"),
    PLAY("play", "Multimedia"),
    VOLUME("volume", "Audio"),
    KEYBOARD("keyboard", "Tecla"),
    BOLT("bolt", "Acción"),
    RECORD("record", "Grabar"),
    SEARCH("search", "Buscar"),
    FOLDER("folder", "Carpeta"),
    CODE("code", "Código"),
    GAMEPAD("gamepad", "Juego"),
    BOOKMARK("bookmark", "Favorito"),
    SEND("send", "Enviar"),
    STAR("star", "Destacado");

    companion object {
        fun fromKey(key: String?): ShortcutIcon =
            entries.firstOrNull { it.key == key } ?: KEYBOARD
    }
}

enum class MediaAction(val wireName: String) {
    PLAY_PAUSE("play_pause"),
    NEXT("next"),
    PREVIOUS("prev"),
    STOP("stop"),
    MUTE("mute"),
    VOLUME_UP("vol_up"),
    VOLUME_DOWN("vol_down"),
    SHUFFLE("shuffle"),
    REPEAT("repeat")
}

@Immutable
data class MediaState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val volume: Int = 50,
    val isMuted: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Boolean = false
)

@Immutable
data class ConnectionSnapshot(
    val state: ConnectionState = ConnectionState.NO_PC,
    val latencyMs: Int? = null,
    val serverOs: String = "",
    val serverVersion: String = "",
    val errorMessage: String? = null,
    val lastSyncedAtMs: Long = 0L
)

@Immutable
data class DiscoveredPc(
    val name: String,
    val host: String,
    val port: Int
)

sealed interface CommandOutcome {
    data class Success(val message: String, val latencyMs: Int) : CommandOutcome
    data class Failure(val reason: String, val needsSetup: Boolean = false) : CommandOutcome
}

object HotkeyFormatter {
    val availableModifiers = listOf("CTRL", "ALT", "SHIFT", "WIN")
    val quickKeys = listOf(
        "Space", "Enter", "Tab", "Esc", "Backspace", "Delete",
        "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
        "Left", "Right", "Up", "Down", "Home", "End", "PrtSc",
        "A", "C", "D", "F", "L", "M", "R", "S", "T", "V", "W", "X", "Z"
    )

    fun formatBadge(modifiersCsv: String, primaryKey: String): String {
        val mods = parseModifiers(modifiersCsv)
        val cleanKey = primaryKey.trim().uppercase()
        return if (mods.isEmpty()) {
            cleanKey
        } else {
            (mods + cleanKey).filter { it.isNotBlank() }.joinToString("+")
        }
    }

    fun parseModifiers(modifiersCsv: String): List<String> =
        modifiersCsv.split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()

    fun normalizeForWire(modifiersCsv: String, primaryKey: String): Pair<List<String>, String> {
        val wireMods = parseModifiers(modifiersCsv).map { mod ->
            when (mod) {
                "CTRL", "CONTROL" -> "ctrl"
                "ALT", "OPTION" -> "alt"
                "SHIFT" -> "shift"
                "WIN", "CMD", "META", "SUPER" -> "win"
                else -> mod.lowercase()
            }
        }
        val wireKey = primaryKey.trim().lowercase().let { key ->
            when (key) {
                "esp", "espacio", "space" -> "space"
                "supr", "delete", "del" -> "delete"
                "imp", "imppant", "prtsc", "printscreen" -> "printscreen"
                "izq", "left" -> "left"
                "der", "right" -> "right"
                "arr", "up" -> "up"
                "abj", "down" -> "down"
                else -> key
            }
        }
        return wireMods to wireKey
    }
}
