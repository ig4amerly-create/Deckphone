package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "deck_profiles")
data class DeckProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0
)

@Immutable
@Entity(
    tableName = "shortcuts",
    foreignKeys = [
        ForeignKey(
            entity = DeckProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val modifiersCsv: String,
    val primaryKey: String,
    val iconKey: String,
    val accentKey: String,
    val sortOrder: Int = 0,
    val usageCount: Int = 0
)

@Immutable
@Entity(tableName = "pc_hosts")
data class PcHostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alias: String,
    val host: String,
    val port: Int = 8765,
    val token: String = "",
    val lastConnectedMs: Long = 0L
)
