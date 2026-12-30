package com.example.kiri.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MoodEntryEntity::class,
        BrainDumpEntity::class,
        TaskEntity::class,
        TaskStepEntity::class,
        ThoughtParkEntity::class,
        JarNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KiriDatabase : RoomDatabase() {

    abstract fun kiriDao(): KiriDao

    companion object {
        @Volatile
        private var INSTANCE: KiriDatabase? = null

        fun getInstance(context: Context): KiriDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KiriDatabase::class.java,
                    "kiri_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}