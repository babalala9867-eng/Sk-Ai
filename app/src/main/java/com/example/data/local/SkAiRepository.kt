package com.example.data.local

import kotlinx.coroutines.flow.Flow

class SkAiRepository(private val dao: SkAiDao) {
    val memories: Flow<List<MemoryEntry>> = dao.observeMemories()
    val commandLogs: Flow<List<CommandLogEntry>> = dao.observeCommandLogs()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()

    suspend fun addMemory(
        category: MemoryCategory,
        title: String,
        value: String,
        triggerPhrase: String = ""
    ) {
        dao.insertMemory(
            MemoryEntry(
                category = category.name,
                title = title.trim(),
                value = value.trim(),
                triggerPhrase = triggerPhrase.trim()
            )
        )
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemoryById(id)

    suspend fun logCommand(
        commandText: String,
        replyText: String,
        stepsSummary: String,
        succeeded: Boolean
    ) {
        dao.insertCommandLog(
            CommandLogEntry(
                commandText = commandText,
                replyText = replyText,
                stepsSummary = stepsSummary,
                succeeded = succeeded
            )
        )
    }

    suspend fun clearLogs() = dao.clearCommandLogs()

    suspend fun addChatMessage(role: String, text: String, hasAttachment: Boolean = false) {
        dao.insertChatMessage(
            ChatMessageEntity(
                role = role,
                text = text,
                hasAttachment = hasAttachment
            )
        )
    }

    suspend fun clearChat() = dao.clearChatMessages()
}
