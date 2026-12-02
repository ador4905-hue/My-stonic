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
import com.example.model.ChatMessage
import com.example.model.DailyNoteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long,
    val isSampleResponse: Boolean
)

@Entity(tableName = "daily_notes")
data class DailyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val scheduledHour: Int?,
    val scheduledMinute: Int?,
    val isRoutine: Boolean,
    val isReminderEnabled: Boolean,
    val isCompleted: Boolean,
    val createdAtMillis: Long
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface DailyNoteDao {
    @Query("SELECT * FROM daily_notes ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeNotes(): Flow<List<DailyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(entity: DailyNoteEntity): Long

    @Query("UPDATE daily_notes SET isCompleted = :completed WHERE id = :noteId")
    suspend fun setCompleted(noteId: Long, completed: Boolean)

    @Query("UPDATE daily_notes SET isReminderEnabled = :enabled WHERE id = :noteId")
    suspend fun setReminderEnabled(noteId: Long, enabled: Boolean)

    @Query("SELECT * FROM daily_notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: Long): DailyNoteEntity?

    @Query("SELECT * FROM daily_notes WHERE isCompleted = 0 AND isReminderEnabled = 1 AND scheduledHour IS NOT NULL AND scheduledMinute IS NOT NULL")
    suspend fun getActiveScheduledNotes(): List<DailyNoteEntity>

    @Query("DELETE FROM daily_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    @Query("DELETE FROM daily_notes")
    suspend fun clearAllNotes()
}

@Database(
    entities = [ChatMessageEntity::class, DailyNoteEntity::class],
    version = 3,
    exportSchema = false
)
abstract class StonicDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun dailyNoteDao(): DailyNoteDao

    companion object {
        @Volatile
        private var instance: StonicDatabase? = null

        fun getInstance(context: Context): StonicDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StonicDatabase::class.java,
                    "my_stonic_db"
                )
                    .build()
                    .also { instance = it }
            }
        }
    }
}

class ChatHistoryRepository(private val chatDao: ChatDao) {
    val messages: Flow<List<ChatMessage>> = chatDao.observeMessages().map { list ->
        list.map { entity ->
            ChatMessage(
                id = entity.id,
                isUser = entity.isUser,
                text = entity.text,
                timestampMillis = entity.timestampMillis,
                isSampleResponse = entity.isSampleResponse
            )
        }
    }

    suspend fun saveMessage(message: ChatMessage) {
        chatDao.insertMessage(
            ChatMessageEntity(
                isUser = message.isUser,
                text = message.text,
                timestampMillis = message.timestampMillis,
                isSampleResponse = message.isSampleResponse
            )
        )
    }

    suspend fun clearHistory() {
        chatDao.clearAll()
    }
}

class DailyNoteRepository(private val dao: DailyNoteDao) {
    val notes: Flow<List<DailyNoteItem>> = dao.observeNotes().map { entities ->
        entities.map { entity ->
            DailyNoteItem(
                id = entity.id,
                title = entity.title,
                content = entity.content,
                scheduledHour = entity.scheduledHour,
                scheduledMinute = entity.scheduledMinute,
                isRoutine = entity.isRoutine,
                isReminderEnabled = entity.isReminderEnabled,
                isCompleted = entity.isCompleted,
                createdAtMillis = entity.createdAtMillis
            )
        }
    }

    suspend fun addNote(item: DailyNoteItem): Long {
        return dao.insertNote(
            DailyNoteEntity(
                title = item.title,
                content = item.content,
                scheduledHour = item.scheduledHour,
                scheduledMinute = item.scheduledMinute,
                isRoutine = item.isRoutine,
                isReminderEnabled = item.isReminderEnabled,
                isCompleted = item.isCompleted,
                createdAtMillis = item.createdAtMillis
            )
        )
    }

    suspend fun setCompleted(noteId: Long, completed: Boolean) {
        dao.setCompleted(noteId, completed)
    }

    suspend fun setReminderEnabled(noteId: Long, enabled: Boolean) {
        dao.setReminderEnabled(noteId, enabled)
    }

    suspend fun deleteNote(noteId: Long) {
        dao.deleteNote(noteId)
    }
}
