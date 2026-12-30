package com.example.kiri.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KiriDao {

    // --- Duygu Durumu ve Takvim ---
    @Query("SELECT * FROM mood_entries ORDER BY dateKey DESC")
    fun getAllMoodEntries(): Flow<List<MoodEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMoodEntry(entry: MoodEntryEntity)

    @Query("DELETE FROM mood_entries")
    suspend fun clearAllMoodEntries()

    // --- Brain Dump (Aklımdakiler) ---
    @Query("SELECT * FROM brain_dump_items ORDER BY createdAt DESC")
    fun getAllBrainDumpItems(): Flow<List<BrainDumpEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrainDumpItem(item: BrainDumpEntity)

    @Delete
    suspend fun deleteBrainDumpItem(item: BrainDumpEntity)

    @Query("DELETE FROM brain_dump_items")
    suspend fun clearAllBrainDumpItems()

    // --- Görev Parçalama (Task Breakdown) ---
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun clearAllTasks()

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepOrder ASC")
    fun getStepsForTask(taskId: Long): Flow<List<TaskStepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskSteps(steps: List<TaskStepEntity>)

    @Update
    suspend fun updateTaskStep(step: TaskStepEntity)

    @Query("DELETE FROM task_steps")
    suspend fun clearAllTaskSteps()

    // --- Düşünce Parkı (Thought Park) ---
    @Query("SELECT * FROM thought_park_items ORDER BY createdAt DESC")
    fun getAllThoughtParkItems(): Flow<List<ThoughtParkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThoughtParkItem(item: ThoughtParkEntity)

    @Delete
    suspend fun deleteThoughtParkItem(item: ThoughtParkEntity)

    @Query("DELETE FROM thought_park_items")
    suspend fun clearAllThoughtParkItems()

    // --- Kavanozum (My Jar) ---
    @Query("SELECT * FROM jar_notes ORDER BY createdAt DESC")
    fun getAllJarNotes(): Flow<List<JarNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJarNote(note: JarNoteEntity)

    @Update
    suspend fun updateJarNote(note: JarNoteEntity)

    @Delete
    suspend fun deleteJarNote(note: JarNoteEntity)

    @Query("DELETE FROM jar_notes")
    suspend fun clearAllJarNotes()
}