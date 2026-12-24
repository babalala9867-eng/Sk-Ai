package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SkAiDao {
    // Smart Memory & Trainer Rules
    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entry: MemoryEntry): Long

    @Query("DELETE FROM memory_entries WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    // Command Execution Log
    @Query("SELECT * FROM command_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeCommandLogs(): Flow<List<CommandLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommandLog(entry: CommandLogEntry): Long

    @Query("DELETE FROM command_logs")
    suspend fun clearCommandLogs()

    // Multi-turn Chat History
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()
}
