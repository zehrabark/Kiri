package com.example.kiri.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mood_entries")
data class MoodEntryEntity(
    @PrimaryKey
    val dateKey: String, // "YYYY-MM-DD" formatında günlük anahtar
    val mood: String,    // "GOOD", "OVERWHELMED", "BORED", "CONFUSED"
    val note: String = ""
)

@Entity(tableName = "brain_dump_items")
data class BrainDumpEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "task_steps")
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskId: Long,
    val stepText: String,
    val stepOrder: Int,
    val isDone: Boolean = false
)

@Entity(tableName = "thought_park_items")
data class ThoughtParkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "jar_notes")
data class JarNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // "GOOD_MOMENTS", "NOTES_TO_SELF", "THINGS_THAT_HELP"
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)