package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    // Profiles
    @Query("SELECT * FROM deck_profiles ORDER BY sortOrder ASC, id ASC")
    fun observeProfiles(): Flow<List<DeckProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: DeckProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: DeckProfileEntity)

    @Query("DELETE FROM deck_profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: Long)

    @Query("SELECT COUNT(*) FROM deck_profiles")
    suspend fun getProfileCount(): Int

    // Shortcuts
    @Query("SELECT * FROM shortcuts ORDER BY sortOrder ASC, id ASC")
    fun observeAllShortcuts(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
    fun observeShortcutsByProfile(profileId: Long): Flow<List<ShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: ShortcutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcuts(shortcuts: List<ShortcutEntity>)

    @Update
    suspend fun updateShortcut(shortcut: ShortcutEntity)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteShortcutById(id: Long)

    @Query("UPDATE shortcuts SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementUsage(id: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM shortcuts WHERE profileId = :profileId")
    suspend fun getNextSortOrder(profileId: Long): Int

    // PC Hosts
    @Query("SELECT * FROM pc_hosts ORDER BY lastConnectedMs DESC, id ASC")
    fun observePcHosts(): Flow<List<PcHostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPcHost(pcHost: PcHostEntity): Long

    @Update
    suspend fun updatePcHost(pcHost: PcHostEntity)

    @Delete
    suspend fun deletePcHost(pcHost: PcHostEntity)

    @Query("UPDATE pc_hosts SET lastConnectedMs = :timestamp WHERE id = :id")
    suspend fun markPcConnected(id: Long, timestamp: Long)
}
