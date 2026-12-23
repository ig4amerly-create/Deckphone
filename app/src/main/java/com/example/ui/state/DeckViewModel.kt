package com.example.ui.state

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DeckDatabase
import com.example.data.local.DeckPreferences
import com.example.data.local.DeckPrefsData
import com.example.data.local.DeckProfileEntity
import com.example.data.local.PcHostEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ConnectionSnapshot
import com.example.data.model.ConnectionState
import com.example.data.model.DeckTab
import com.example.data.model.DiscoveredPc
import com.example.data.model.HotkeyFormatter
import com.example.data.model.MediaAction
import com.example.data.model.MediaState
import com.example.data.model.ThemeMode
import com.example.data.network.PcDiscoveryManager
import com.example.data.network.PcRemoteClient
import com.example.data.repository.DeckRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class FeedbackMessage(
    val text: String,
    val isError: Boolean = false,
    val actionLabel: String? = null,
    val navigateToConnect: Boolean = false
)

@Immutable
data class DeckUiState(
    val currentTab: DeckTab = DeckTab.PANEL,
    val profiles: List<DeckProfileEntity> = emptyList(),
    val allShortcuts: List<ShortcutEntity> = emptyList(),
    val pcHosts: List<PcHostEntity> = emptyList(),
    val prefs: DeckPrefsData = DeckPrefsData(),
    val connection: ConnectionSnapshot = ConnectionSnapshot(),
    val media: MediaState = MediaState(),
    val isEditMode: Boolean = false,
    val lastTriggeredShortcutId: Long? = null,
    val isScanningWifi: Boolean = false,
    val discoveredPcs: List<DiscoveredPc> = emptyList(),
    val discoveryError: String? = null,
    val isTestingConnection: Boolean = false,
    val testResultMessage: String? = null
) {
    val activeProfile: DeckProfileEntity?
        get() = profiles.firstOrNull { it.id == prefs.activeProfileId } ?: profiles.firstOrNull()

    val activeShortcuts: List<ShortcutEntity>
        get() {
            val targetId = activeProfile?.id ?: return emptyList()
            return allShortcuts.filter { it.profileId == targetId }
        }

    val activePc: PcHostEntity?
        get() = pcHosts.firstOrNull { it.id == prefs.activePcId } ?: pcHosts.firstOrNull()
}

private data class TransientState(
    val currentTab: DeckTab = DeckTab.PANEL,
    val connection: ConnectionSnapshot = ConnectionSnapshot(),
    val media: MediaState = MediaState(),
    val isEditMode: Boolean = false,
    val lastTriggeredShortcutId: Long? = null,
    val isTestingConnection: Boolean = false,
    val testResultMessage: String? = null
)

private data class DiscoverySnapshot(
    val isScanning: Boolean = false,
    val items: List<DiscoveredPc> = emptyList(),
    val error: String? = null
)

class DeckViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: DeckRepository
    private val discoveryManager: PcDiscoveryManager

    private val transientState = MutableStateFlow(TransientState())
    private val _feedback = MutableSharedFlow<FeedbackMessage>(extraBufferCapacity = 8)
    val feedback: SharedFlow<FeedbackMessage> = _feedback.asSharedFlow()

    private val _hapticTick = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val hapticTick: SharedFlow<Unit> = _hapticTick.asSharedFlow()

    private var pollingJob: Job? = null
    private var volumeDebounceJob: Job? = null
    private var lastObservedPcKey: String? = null

    init {
        val db = DeckDatabase.getInstance(application)
        val prefs = DeckPreferences(application)
        val remoteClient = PcRemoteClient()
        repository = DeckRepository(db.deckDao(), prefs, remoteClient)
        discoveryManager = PcDiscoveryManager(application)

        // Ensure starter profiles exist even on restored/empty DB
        viewModelScope.launch {
            DeckDatabase.seedDefaultsIfNeeded(db.deckDao())
        }
    }

    private val discoveryFlow = combine(
        discoveryManager.isScanning,
        discoveryManager.discovered,
        discoveryManager.discoveryError
    ) { scanning, list, err ->
        DiscoverySnapshot(scanning, list, err)
    }

    private val dbFlow = combine(
        repository.profiles,
        repository.shortcuts,
        repository.pcHosts,
        repository.preferences
    ) { profiles, shortcuts, hosts, prefs ->
        Quadruple(profiles, shortcuts, hosts, prefs)
    }

    val uiState: StateFlow<DeckUiState> = combine(
        dbFlow,
        transientState,
        discoveryFlow
    ) { dbData, transient, discovery ->
        val (profiles, shortcuts, hosts, prefs) = dbData
        val activePc = hosts.firstOrNull { it.id == prefs.activePcId } ?: hosts.firstOrNull()
        val effectiveConnection = if (activePc == null) {
            ConnectionSnapshot(state = ConnectionState.NO_PC)
        } else {
            transient.connection
        }

        DeckUiState(
            currentTab = transient.currentTab,
            profiles = profiles,
            allShortcuts = shortcuts,
            pcHosts = hosts,
            prefs = prefs,
            connection = effectiveConnection,
            media = transient.media,
            isEditMode = transient.isEditMode,
            lastTriggeredShortcutId = transient.lastTriggeredShortcutId,
            isScanningWifi = discovery.isScanning,
            discoveredPcs = discovery.items,
            discoveryError = discovery.error,
            isTestingConnection = transient.isTestingConnection,
            testResultMessage = transient.testResultMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckUiState()
    )

    init {
        viewModelScope.launch {
            combine(repository.pcHosts, repository.preferences) { hosts, prefs ->
                hosts.firstOrNull { it.id == prefs.activePcId } ?: hosts.firstOrNull()
            }.collect { activePc ->
                val pcKey = activePc?.let { "${it.id}:${it.host}:${it.port}:${it.token}" }
                if (pcKey != lastObservedPcKey) {
                    lastObservedPcKey = pcKey
                    if (activePc != null) {
                        restartPolling(activePc)
                    } else {
                        stopPolling()
                        transientState.update {
                            it.copy(
                                connection = ConnectionSnapshot(state = ConnectionState.NO_PC),
                                media = MediaState()
                            )
                        }
                    }
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun restartPolling(pc: PcHostEntity) {
        stopPolling()
        pollingJob = viewModelScope.launch {
            transientState.update {
                it.copy(connection = it.connection.copy(state = ConnectionState.CONNECTING, errorMessage = null))
            }
            while (isActive) {
                val res = repository.pingPc(pc)
                if (res.ok) {
                    repository.markPcConnected(pc.id)
                    transientState.update { state ->
                        state.copy(
                            connection = ConnectionSnapshot(
                                state = ConnectionState.CONNECTED,
                                latencyMs = res.latencyMs,
                                serverOs = res.serverOs,
                                serverVersion = res.serverVersion,
                                errorMessage = null,
                                lastSyncedAtMs = System.currentTimeMillis()
                            ),
                            media = res.mediaState ?: state.media
                        )
                    }
                    delay(3500L)
                } else {
                    transientState.update { state ->
                        state.copy(
                            connection = ConnectionSnapshot(
                                state = ConnectionState.DISCONNECTED,
                                latencyMs = res.latencyMs,
                                errorMessage = res.errorMessage
                            )
                        )
                    }
                    delay(7000L)
                }
            }
        }
    }

    fun selectTab(tab: DeckTab) {
        transientState.update { it.copy(currentTab = tab, isEditMode = false) }
    }

    fun toggleEditMode() {
        transientState.update { it.copy(isEditMode = !it.isEditMode) }
    }

    fun selectProfile(profileId: Long) {
        emitHapticIfEnabled()
        viewModelScope.launch {
            repository.selectProfile(profileId)
        }
    }

    fun createProfile(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val nextOrder = uiState.value.profiles.size
            repository.addProfile(clean, nextOrder)
            _feedback.tryEmit(FeedbackMessage("Perfil «$clean» creado"))
        }
    }

    fun deleteProfile(profile: DeckProfileEntity) {
        if (uiState.value.profiles.size <= 1) {
            _feedback.tryEmit(FeedbackMessage("Debe quedar al menos un perfil activo.", isError = true))
            return
        }
        viewModelScope.launch {
            repository.deleteProfile(profile.id)
            _feedback.tryEmit(FeedbackMessage("Perfil eliminado"))
        }
    }

    fun saveShortcut(
        id: Long,
        profileId: Long,
        title: String,
        modifiersCsv: String,
        primaryKey: String,
        iconKey: String,
        accentKey: String
    ) {
        if (title.isBlank() || primaryKey.isBlank()) {
            _feedback.tryEmit(FeedbackMessage("Escribe un nombre y una tecla principal.", isError = true))
            return
        }
        val existing = uiState.value.allShortcuts.firstOrNull { it.id == id }
        viewModelScope.launch {
            repository.saveShortcut(
                id = id,
                profileId = profileId,
                title = title,
                modifiersCsv = modifiersCsv,
                primaryKey = primaryKey,
                iconKey = iconKey,
                accentKey = accentKey,
                existingSortOrder = existing?.sortOrder,
                existingUsage = existing?.usageCount ?: 0
            )
            val msg = if (id == 0L) "Atajo agregado al panel" else "Atajo actualizado"
            _feedback.tryEmit(FeedbackMessage(msg))
        }
    }

    fun deleteShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch {
            repository.deleteShortcut(shortcut.id)
            _feedback.tryEmit(FeedbackMessage("Atajo eliminado"))
        }
    }

    fun triggerShortcut(shortcut: ShortcutEntity) {
        emitHapticIfEnabled()
        val pc = uiState.value.activePc
        val badge = HotkeyFormatter.formatBadge(shortcut.modifiersCsv, shortcut.primaryKey)

        transientState.update { it.copy(lastTriggeredShortcutId = shortcut.id) }
        viewModelScope.launch {
            delay(180)
            transientState.update {
                if (it.lastTriggeredShortcutId == shortcut.id) it.copy(lastTriggeredShortcutId = null) else it
            }
        }

        if (pc == null) {
            _feedback.tryEmit(
                FeedbackMessage(
                    text = "Sin PC vinculado para enviar $badge",
                    isError = true,
                    actionLabel = "Conectar",
                    navigateToConnect = true
                )
            )
            return
        }

        viewModelScope.launch {
            val result = repository.sendShortcut(pc, shortcut)
            if (result.ok) {
                repository.incrementShortcutUsage(shortcut.id)
                transientState.update {
                    it.copy(
                        connection = it.connection.copy(
                            state = ConnectionState.CONNECTED,
                            latencyMs = result.latencyMs,
                            errorMessage = null
                        )
                    )
                }
                _feedback.tryEmit(FeedbackMessage("Enviado: $badge (${result.latencyMs ?: 1} ms)"))
            } else {
                transientState.update {
                    it.copy(
                        connection = it.connection.copy(
                            state = ConnectionState.DISCONNECTED,
                            errorMessage = result.errorMessage
                        )
                    )
                }
                _feedback.tryEmit(
                    FeedbackMessage(
                        text = result.errorMessage ?: "No se pudo enviar $badge",
                        isError = true,
                        actionLabel = "Revisar",
                        navigateToConnect = true
                    )
                )
            }
        }
    }

    fun sendMediaAction(action: MediaAction) {
        emitHapticIfEnabled()
        val pc = uiState.value.activePc
        if (pc == null) {
            _feedback.tryEmit(
                FeedbackMessage(
                    text = "Conecta tu PC para controlar la música",
                    isError = true,
                    actionLabel = "Conectar",
                    navigateToConnect = true
                )
            )
            return
        }

        // Toggle local shuffle/repeat flags only when PC doesn't return them explicitly
        viewModelScope.launch {
            val result = repository.sendMedia(pc, action)
            if (result.ok) {
                transientState.update { state ->
                    val updatedMedia = result.mediaState ?: when (action) {
                        MediaAction.SHUFFLE -> state.media.copy(shuffle = !state.media.shuffle)
                        MediaAction.REPEAT -> state.media.copy(repeat = !state.media.repeat)
                        else -> state.media
                    }
                    state.copy(
                        connection = state.connection.copy(
                            state = ConnectionState.CONNECTED,
                            latencyMs = result.latencyMs,
                            errorMessage = null
                        ),
                        media = updatedMedia
                    )
                }
            } else {
                transientState.update {
                    it.copy(
                        connection = it.connection.copy(
                            state = ConnectionState.DISCONNECTED,
                            errorMessage = result.errorMessage
                        )
                    )
                }
                _feedback.tryEmit(
                    FeedbackMessage(
                        text = result.errorMessage ?: "Error al enviar comando multimedia",
                        isError = true,
                        actionLabel = "Conectar",
                        navigateToConnect = true
                    )
                )
            }
        }
    }

    fun setVolumeSlider(level: Int) {
        val clamped = level.coerceIn(0, 100)
        transientState.update { state ->
            state.copy(media = state.media.copy(volume = clamped, isMuted = clamped == 0))
        }
        val pc = uiState.value.activePc ?: return
        volumeDebounceJob?.cancel()
        volumeDebounceJob = viewModelScope.launch {
            delay(140)
            val result = repository.sendVolume(pc, clamped)
            if (result.ok) {
                transientState.update { state ->
                    state.copy(
                        connection = state.connection.copy(
                            state = ConnectionState.CONNECTED,
                            latencyMs = result.latencyMs,
                            errorMessage = null
                        ),
                        media = result.mediaState ?: state.media
                    )
                }
            }
        }
    }

    fun nudgeVolume(delta: Int) {
        emitHapticIfEnabled()
        val pc = uiState.value.activePc
        if (pc == null) {
            _feedback.tryEmit(
                FeedbackMessage(
                    text = "Conecta tu PC para ajustar el volumen",
                    isError = true,
                    actionLabel = "Conectar",
                    navigateToConnect = true
                )
            )
            return
        }
        if (delta > 0) {
            sendMediaAction(MediaAction.VOLUME_UP)
        } else {
            sendMediaAction(MediaAction.VOLUME_DOWN)
        }
    }

    fun savePcHost(id: Long, alias: String, host: String, portText: String, token: String): String? {
        val cleanHost = host.trim()
        if (!repository.isValidHost(cleanHost)) {
            return "Introduce una IP o nombre de host válido (ej. 192.168.1.42)"
        }
        val port = portText.trim().toIntOrNull()
        if (port == null || !repository.isValidPort(port)) {
            return "El puerto debe estar entre 1 y 65535"
        }
        val existing = uiState.value.pcHosts.firstOrNull { it.id == id }
        viewModelScope.launch {
            repository.savePcHost(
                id = id,
                alias = alias,
                host = cleanHost,
                port = port,
                token = token,
                lastConnectedMs = existing?.lastConnectedMs ?: 0L
            )
            _feedback.tryEmit(FeedbackMessage("Equipo guardado. Probando conexión…"))
        }
        return null
    }

    fun saveDiscoveredPc(discovered: DiscoveredPc) {
        emitHapticIfEnabled()
        viewModelScope.launch {
            repository.savePcHost(
                id = 0L,
                alias = discovered.name,
                host = discovered.host,
                port = discovered.port,
                token = ""
            )
            _feedback.tryEmit(FeedbackMessage("Conectando con ${discovered.name}…"))
        }
    }

    fun selectPcHost(pc: PcHostEntity) {
        emitHapticIfEnabled()
        viewModelScope.launch {
            repository.selectPcHost(pc.id)
        }
    }

    fun deletePcHost(pc: PcHostEntity) {
        viewModelScope.launch {
            repository.deletePcHost(pc)
            _feedback.tryEmit(FeedbackMessage("Equipo eliminado"))
        }
    }

    fun reconnectNow() {
        val pc = uiState.value.activePc ?: run {
            _feedback.tryEmit(FeedbackMessage("Primero agrega un PC.", isError = true))
            return
        }
        emitHapticIfEnabled()
        restartPolling(pc)
    }

    fun testActiveConnection() {
        val pc = uiState.value.activePc ?: return
        viewModelScope.launch {
            transientState.update { it.copy(isTestingConnection = true, testResultMessage = null) }
            val result = repository.pingPc(pc)
            if (result.ok) {
                repository.markPcConnected(pc.id)
                val osNote = result.serverOs.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                transientState.update { state ->
                    state.copy(
                        isTestingConnection = false,
                        testResultMessage = "Respuesta correcta (${result.latencyMs} ms$osNote)",
                        connection = ConnectionSnapshot(
                            state = ConnectionState.CONNECTED,
                            latencyMs = result.latencyMs,
                            serverOs = result.serverOs,
                            serverVersion = result.serverVersion,
                            lastSyncedAtMs = System.currentTimeMillis()
                        ),
                        media = result.mediaState ?: state.media
                    )
                }
            } else {
                transientState.update {
                    it.copy(
                        isTestingConnection = false,
                        testResultMessage = result.errorMessage ?: "No se pudo conectar",
                        connection = it.connection.copy(
                            state = ConnectionState.ERROR,
                            errorMessage = result.errorMessage
                        )
                    )
                }
            }
        }
    }

    fun toggleWifiDiscovery() {
        if (uiState.value.isScanningWifi) {
            discoveryManager.stopDiscovery()
        } else {
            discoveryManager.startDiscovery()
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        emitHapticIfEnabled()
        viewModelScope.launch { repository.setKeepScreenOn(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setGridColumns(columns: Int) {
        emitHapticIfEnabled()
        viewModelScope.launch { repository.setGridColumns(columns) }
    }

    fun setThemeMode(mode: ThemeMode) {
        emitHapticIfEnabled()
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        emitHapticIfEnabled()
        viewModelScope.launch { repository.setAppLanguage(language) }
    }

    private fun emitHapticIfEnabled() {
        if (uiState.value.prefs.hapticsEnabled) {
            _hapticTick.tryEmit(Unit)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
        volumeDebounceJob?.cancel()
        discoveryManager.release()
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
