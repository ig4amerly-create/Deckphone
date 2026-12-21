package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [DeckProfileEntity::class, ShortcutEntity::class, PcHostEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DeckDatabase : RoomDatabase() {
    abstract fun deckDao(): DeckDao

    companion object {
        @Volatile
        private var instance: DeckDatabase? = null

        fun getInstance(context: Context): DeckDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): DeckDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                appContext,
                DeckDatabase::class.java,
                "deckpc_local.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch {
                            seedDefaultsIfNeeded(getInstance(appContext).deckDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaultsIfNeeded(dao: DeckDao) {
            if (dao.getProfileCount() > 0) return

            val generalId = dao.insertProfile(DeckProfileEntity(name = "General", sortOrder = 0))
            val workId = dao.insertProfile(DeckProfileEntity(name = "Reuniones", sortOrder = 1))
            val mediaId = dao.insertProfile(DeckProfileEntity(name = "Navegación", sortOrder = 2))

            dao.insertShortcuts(
                listOf(
                    // General
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Copiar",
                        modifiersCsv = "CTRL",
                        primaryKey = "C",
                        iconKey = "copy",
                        accentKey = "cyan",
                        sortOrder = 0
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Pegar",
                        modifiersCsv = "CTRL",
                        primaryKey = "V",
                        iconKey = "paste",
                        accentKey = "cyan",
                        sortOrder = 1
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Deshacer",
                        modifiersCsv = "CTRL",
                        primaryKey = "Z",
                        iconKey = "undo",
                        accentKey = "slate",
                        sortOrder = 2
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Cambiar app",
                        modifiersCsv = "ALT",
                        primaryKey = "Tab",
                        iconKey = "swap",
                        accentKey = "blue",
                        sortOrder = 3
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Escritorio",
                        modifiersCsv = "WIN",
                        primaryKey = "D",
                        iconKey = "desktop",
                        accentKey = "violet",
                        sortOrder = 4
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Captura",
                        modifiersCsv = "WIN,SHIFT",
                        primaryKey = "S",
                        iconKey = "screenshot",
                        accentKey = "amber",
                        sortOrder = 5
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Tareas",
                        modifiersCsv = "CTRL,SHIFT",
                        primaryKey = "Esc",
                        iconKey = "terminal",
                        accentKey = "slate",
                        sortOrder = 6
                    ),
                    ShortcutEntity(
                        profileId = generalId,
                        title = "Bloquear PC",
                        modifiersCsv = "WIN",
                        primaryKey = "L",
                        iconKey = "lock",
                        accentKey = "coral",
                        sortOrder = 7
                    ),
                    // Reuniones / Stream
                    ShortcutEntity(
                        profileId = workId,
                        title = "Silenciar mic.",
                        modifiersCsv = "CTRL,SHIFT",
                        primaryKey = "M",
                        iconKey = "mic_off",
                        accentKey = "coral",
                        sortOrder = 0
                    ),
                    ShortcutEntity(
                        profileId = workId,
                        title = "Cámara",
                        modifiersCsv = "CTRL,SHIFT",
                        primaryKey = "O",
                        iconKey = "record",
                        accentKey = "amber",
                        sortOrder = 1
                    ),
                    ShortcutEntity(
                        profileId = workId,
                        title = "Compartir",
                        modifiersCsv = "CTRL,SHIFT",
                        primaryKey = "E",
                        iconKey = "send",
                        accentKey = "emerald",
                        sortOrder = 2
                    ),
                    ShortcutEntity(
                        profileId = workId,
                        title = "Buscar",
                        modifiersCsv = "CTRL",
                        primaryKey = "F",
                        iconKey = "search",
                        accentKey = "blue",
                        sortOrder = 3
                    ),
                    // Navegación
                    ShortcutEntity(
                        profileId = mediaId,
                        title = "Pantalla comp.",
                        modifiersCsv = "",
                        primaryKey = "F11",
                        iconKey = "fullscreen",
                        accentKey = "violet",
                        sortOrder = 0
                    ),
                    ShortcutEntity(
                        profileId = mediaId,
                        title = "Recargar",
                        modifiersCsv = "CTRL",
                        primaryKey = "R",
                        iconKey = "refresh",
                        accentKey = "emerald",
                        sortOrder = 1
                    ),
                    ShortcutEntity(
                        profileId = mediaId,
                        title = "Nueva pestaña",
                        modifiersCsv = "CTRL",
                        primaryKey = "T",
                        iconKey = "bolt",
                        accentKey = "cyan",
                        sortOrder = 2
                    ),
                    ShortcutEntity(
                        profileId = mediaId,
                        title = "Cerrar pestaña",
                        modifiersCsv = "CTRL",
                        primaryKey = "W",
                        iconKey = "close",
                        accentKey = "coral",
                        sortOrder = 3
                    )
                )
            )
        }
    }
}
