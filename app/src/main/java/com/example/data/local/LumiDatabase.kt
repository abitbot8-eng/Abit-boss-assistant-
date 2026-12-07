package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_memories")
data class LocalMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cloudId: String = "",
    val title: String,
    val content: String,
    val category: String,
    val pinned: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_chats")
data class LocalChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val text: String,
    val language: String,
    val emotion: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_emergency_contacts")
data class LocalEmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val relationship: String
)

@Dao
interface LumiDao {
    @Query("SELECT * FROM local_memories ORDER BY pinned DESC, updatedAtMs DESC")
    fun observeMemories(): Flow<List<LocalMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: LocalMemoryEntity): Long

    @Query("DELETE FROM local_memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM local_memories")
    suspend fun clearAllMemories()

    @Query("SELECT * FROM local_chats ORDER BY createdAtMs ASC LIMIT 120")
    fun observeChats(): Flow<List<LocalChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: LocalChatEntity): Long

    @Query("DELETE FROM local_chats")
    suspend fun clearChats()

    @Query("SELECT * FROM local_emergency_contacts ORDER BY id ASC")
    fun observeEmergencyContacts(): Flow<List<LocalEmergencyContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyContact(contact: LocalEmergencyContactEntity): Long

    @Query("DELETE FROM local_emergency_contacts WHERE id = :id")
    suspend fun deleteEmergencyContact(id: Long)
}

@Database(
    entities = [
        LocalMemoryEntity::class,
        LocalChatEntity::class,
        LocalEmergencyContactEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun lumiDao(): LumiDao

    companion object {
        @Volatile
        private var INSTANCE: LumiDatabase? = null

        fun getInstance(context: Context): LumiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumiDatabase::class.java,
                    "lumi_ai_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
