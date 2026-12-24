package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MemoryEntry::class, CommandLogEntry::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SkAiDatabase : RoomDatabase() {
    abstract fun skAiDao(): SkAiDao

    companion object {
        @Volatile
        private var instance: SkAiDatabase? = null

        fun getInstance(context: Context): SkAiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkAiDatabase::class.java,
                    "sk_ai_jarvis.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
