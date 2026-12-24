package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val labelPs: String, val labelEn: String) {
    PREFERENCE("غوره توب", "Preference"),
    CONTACT("اړیکه", "Contact"),
    ROUTINE("ورځنی عادت", "Routine"),
    FAVORITE_MEDIA("خوښه رسنۍ", "Favorite Media"),
    TRAINER_RULE("ټرینر قاعده", "Trainer Rule"),
}

@Entity(tableName = "memory_entries")
data class MemoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val value: String,
    val triggerPhrase: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "command_logs")
data class CommandLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commandText: String,
    val replyText: String,
    val stepsSummary: String,
    val succeeded: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val text: String,
    val hasAttachment: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)
