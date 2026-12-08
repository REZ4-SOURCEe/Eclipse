package com.example.eclipse.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val id: Int = 1,
    val hasStarted: Boolean = false,
    val currentArea: String = "FORGOTTEN_KINGDOM",
    val currentRoomId: String = "fk_courtyard",
    val checkpointRoomId: String = "fk_courtyard",
    val checkpointX: Float = 260f,
    val checkpointY: Float = 560f,
    val maxHealth: Int = 5,
    val health: Int = 5,
    val maxEnergy: Int = 100,
    val energy: Float = 40f,
    val unlockedAbilitiesCsv: String = "",
    val collectedRelicsCsv: String = "",
    val defeatedBossesCsv: String = "",
    val brokenWallsCsv: String = "",
    val discoveredRoomsCsv: String = "fk_courtyard",
    val playTimeSeconds: Long = 0L,
    val gameCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val musicVolume: Float = 0.68f,
    val sfxVolume: Float = 0.85f,
    val buttonScale: Float = 1.0f,
    val controlsOpacity: Float = 0.84f,
    val floatingJoystick: Boolean = true,
    val hapticsEnabled: Boolean = true
)

@Dao
interface EclipseDao {
    @Query("SELECT * FROM save_slots WHERE id = 1")
    fun observeSaveSlot(): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM save_slots WHERE id = 1")
    suspend fun getSaveSlot(): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots")
    suspend fun clearSaveSlots()

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettings(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)
}

@Database(
    entities = [SaveSlotEntity::class, GameSettingsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EclipseDatabase : RoomDatabase() {
    abstract fun eclipseDao(): EclipseDao

    companion object {
        @Volatile
        private var INSTANCE: EclipseDatabase? = null

        fun getInstance(context: Context): EclipseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EclipseDatabase::class.java,
                    "eclipse_save.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class SaveRepository(private val dao: EclipseDao) {
    val saveSlotFlow: Flow<SaveSlotEntity?> = dao.observeSaveSlot()
    val settingsFlow: Flow<GameSettingsEntity?> = dao.observeSettings()

    suspend fun loadSave(): SaveSlotEntity? = dao.getSaveSlot()

    suspend fun saveProgress(slot: SaveSlotEntity) {
        dao.upsertSaveSlot(slot.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun resetSave() {
        dao.clearSaveSlots()
    }

    suspend fun loadSettings(): GameSettingsEntity {
        return dao.getSettings() ?: GameSettingsEntity().also { dao.upsertSettings(it) }
    }

    suspend fun saveSettings(settings: GameSettingsEntity) {
        dao.upsertSettings(settings.copy(id = 1))
    }
}
