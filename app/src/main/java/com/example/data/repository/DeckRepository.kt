package com.example.data.repository

import com.example.data.local.DeckDao
import com.example.data.local.DeckPreferences
import com.example.data.local.DeckPrefsData
import com.example.data.local.DeckProfileEntity
import com.example.data.local.PcHostEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.AppLanguage
import com.example.data.model.HotkeyFormatter
import com.example.data.model.MediaAction
import com.example.data.model.ThemeMode
import com.example.data.network.PcRemoteClient
import com.example.data.network.RemoteCommandResult
import com.example.data.network.StatusFetchResult
import kotlinx.coroutines.flow.Flow

class DeckRepository(
    private val dao: DeckDao,
    private val prefs: DeckPreferences,
    private val remoteClient: PcRemoteClient
) {
    val profiles: Flow<List<DeckProfileEntity>> = dao.observeProfiles()
    val shortcuts: Flow<List<ShortcutEntity>> = dao.observeAllShortcuts()
    val pcHosts: Flow<List<PcHostEntity>> = dao.observePcHosts()
    val preferences: Flow<DeckPrefsData> = prefs.prefsFlow

    fun isValidHost(host: String): Boolean = remoteClient.isValidHost(host)
    fun isValidPort(port: Int): Boolean = remoteClient.isValidPort(port)

    // Profiles
    suspend fun addProfile(name: String, nextOrder: Int): Long {
        val clean = name.trim()
        require(clean.isNotEmpty())
        val id = dao.insertProfile(DeckProfileEntity(name = clean, sortOrder = nextOrder))
        prefs.setActiveProfileId(id)
        return id
    }

    suspend fun deleteProfile(profileId: Long) = dao.deleteProfileById(profileId)

    suspend fun selectProfile(profileId: Long) = prefs.setActiveProfileId(profileId)

    // Shortcuts
    suspend fun saveShortcut(
        id: Long,
        profileId: Long,
        title: String,
        modifiersCsv: String,
        primaryKey: String,
        iconKey: String,
        accentKey: String,
        existingSortOrder: Int? = null,
        existingUsage: Int = 0
    ): Long {
        val sortOrder = existingSortOrder ?: dao.getNextSortOrder(profileId)
        val entity = ShortcutEntity(
            id = id,
            profileId = profileId,
            title = title.trim(),
            modifiersCsv = modifiersCsv,
            primaryKey = primaryKey.trim(),
            iconKey = iconKey,
            accentKey = accentKey,
            sortOrder = sortOrder,
            usageCount = existingUsage
        )
        return if (id == 0L) {
            dao.insertShortcut(entity)
        } else {
            dao.updateShortcut(entity)
            id
        }
    }

    suspend fun deleteShortcut(id: Long) = dao.deleteShortcutById(id)

    suspend fun incrementShortcutUsage(id: Long) = dao.incrementUsage(id)

    // PC Hosts
    suspend fun savePcHost(
        id: Long,
        alias: String,
        host: String,
        port: Int,
        token: String,
        lastConnectedMs: Long = 0L
    ): Long {
        val entity = PcHostEntity(
            id = id,
            alias = alias.trim().ifEmpty { host.trim() },
            host = host.trim(),
            port = port,
            token = token.trim(),
            lastConnectedMs = lastConnectedMs
        )
        val savedId = if (id == 0L) {
            dao.insertPcHost(entity)
        } else {
            dao.updatePcHost(entity)
            id
        }
        prefs.setActivePcId(savedId)
        return savedId
    }

    suspend fun deletePcHost(pc: PcHostEntity) = dao.deletePcHost(pc)

    suspend fun selectPcHost(pcId: Long) = prefs.setActivePcId(pcId)

    suspend fun markPcConnected(pcId: Long) {
        dao.markPcConnected(pcId, System.currentTimeMillis())
    }

    // Remote calls
    suspend fun pingPc(pc: PcHostEntity): StatusFetchResult = remoteClient.fetchStatus(pc)

    suspend fun sendMedia(pc: PcHostEntity, action: MediaAction): RemoteCommandResult =
        remoteClient.sendMediaAction(pc, action)

    suspend fun sendVolume(pc: PcHostEntity, level: Int): RemoteCommandResult =
        remoteClient.sendVolume(pc, level)

    suspend fun sendShortcut(pc: PcHostEntity, shortcut: ShortcutEntity): RemoteCommandResult {
        val (mods, key) = HotkeyFormatter.normalizeForWire(
            shortcut.modifiersCsv,
            shortcut.primaryKey
        )
        return remoteClient.sendShortcut(pc, mods, key)
    }

    // Preferences
    suspend fun setKeepScreenOn(enabled: Boolean) = prefs.setKeepScreenOn(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    suspend fun setGridColumns(columns: Int) = prefs.setGridColumns(columns)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setAppLanguage(language: AppLanguage) = prefs.setAppLanguage(language)
}
