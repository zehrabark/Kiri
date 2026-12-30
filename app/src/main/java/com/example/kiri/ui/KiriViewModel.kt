package com.example.kiri.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kiri.data.local.BrainDumpEntity
import com.example.kiri.data.local.JarNoteEntity
import com.example.kiri.data.local.KiriDatabase
import com.example.kiri.data.local.MoodEntryEntity
import com.example.kiri.data.local.TaskEntity
import com.example.kiri.data.local.TaskStepEntity
import com.example.kiri.data.local.ThoughtParkEntity
import com.example.kiri.data.preferences.FeedCatOutcome
import com.example.kiri.data.preferences.UserPreferences
import com.example.kiri.data.preferences.UserPreferencesRepository
import com.example.kiri.notification.KiriReminderReceiver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StyleAdaptationOffer(
    val title: String,
    val description: String,
    val suggestedStyleCode: String
)

class KiriViewModel(application: Application) : AndroidViewModel(application) {

    private val database = KiriDatabase.getInstance(application)
    private val dao = database.kiriDao()
    private val preferencesRepository = UserPreferencesRepository(application)

    private val _sessionSkipped = MutableStateFlow(false)
    val sessionSkipped: StateFlow<Boolean> = _sessionSkipped.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.markActiveToday()
        }
    }

    // Diskten gerçek tercih okunana kadar null kalır; yanlışlıkla Onboarding açılmasını engeller
    val preferencesState: StateFlow<UserPreferences?> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    val preferences: StateFlow<UserPreferences> = preferencesState
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    val moodEntries: StateFlow<List<MoodEntryEntity>> = dao.getAllMoodEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val brainDumpItems: StateFlow<List<BrainDumpEntity>> = dao.getAllBrainDumpItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val tasks: StateFlow<List<TaskEntity>> = dao.getAllTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val thoughtParkItems: StateFlow<List<ThoughtParkEntity>> = dao.getAllThoughtParkItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val jarNotes: StateFlow<List<JarNoteEntity>> = dao.getAllJarNotes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val adaptationOffer: StateFlow<StyleAdaptationOffer?> = preferences
        .map { prefs -> computeAdaptationOffer(prefs) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun saveOnboardingAnswers(
        userName: String,
        challenges: Set<String>,
        peakTime: String,
        suggestionStyle: String,
        themeMode: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            preferencesRepository.saveOnboardingAnswers(
                userName = userName,
                challenges = challenges,
                peakTime = peakTime,
                suggestionStyle = suggestionStyle,
                themeMode = themeMode
            )
            onComplete()
        }
    }

    fun skipOnboarding(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            preferencesRepository.skipOnboarding()
            _sessionSkipped.value = true
            onComplete()
        }
    }

    fun updateUserName(newName: String) {
        viewModelScope.launch {
            preferencesRepository.updateUserName(newName)
        }
    }

    fun updatePeakTime(newPeakTime: String) {
        viewModelScope.launch {
            preferencesRepository.updatePeakTime(newPeakTime)
        }
    }

    fun updateSuggestionStyle(newStyle: String) {
        viewModelScope.launch {
            preferencesRepository.updateSuggestionStyle(newStyle)
        }
    }

    fun updateDailyCheckIn(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.updateDailyCheckIn(enabled, hour, minute)
            if (enabled) {
                KiriReminderReceiver.scheduleDailyCheckIn(getApplication(), hour, minute)
            } else {
                KiriReminderReceiver.cancelDailyCheckIn(getApplication())
            }
        }
    }

    fun updateThemeMode(themeMode: String) {
        viewModelScope.launch {
            preferencesRepository.updateThemeMode(themeMode)
        }
    }

    fun acceptStyleAdaptation(suggestedStyleCode: String) {
        viewModelScope.launch {
            preferencesRepository.updateSuggestionStyle(suggestedStyleCode)
        }
    }

    fun dismissStyleAdaptation(suggestedStyleCode: String) {
        viewModelScope.launch {
            preferencesRepository.dismissStyleAdaptation(suggestedStyleCode)
        }
    }

    fun recordToolUsage(toolStyleCode: String) {
        viewModelScope.launch {
            preferencesRepository.recordToolUsage(toolStyleCode)
        }
    }

    fun saveMood(dateKey: String, moodCode: String, onRewardResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            dao.upsertMoodEntry(MoodEntryEntity(dateKey = dateKey, mood = moodCode))
            val rewarded = preferencesRepository.rewardDailyMoodIfEligible(dateKey)
            onRewardResult(rewarded)
        }
    }

    fun addScheduledNote(
        storedText: String,
        plainNoteText: String,
        targetDateKey: String,
        reminderTriggerMillis: Long?,
        onComplete: (Int) -> Unit = {}
    ) {
        viewModelScope.launch {
            val formattedWithDate = "[$targetDateKey]$storedText"
            dao.insertBrainDumpItem(BrainDumpEntity(text = formattedWithDate))
            if (reminderTriggerMillis != null) {
                KiriReminderReceiver.scheduleReminder(
                    context = getApplication(),
                    triggerAtMillis = reminderTriggerMillis,
                    noteText = plainNoteText
                )
            }
            val added = preferencesRepository.addCatFood(1)
            onComplete(added)
        }
    }

    fun toggleBrainDumpDone(item: BrainDumpEntity) {
        viewModelScope.launch {
            val current = item.text
            val updated = if (current.contains("[DONE]")) {
                current.replace("[DONE]", "")
            } else if (current.length >= 12 && current.startsWith("[") && current[11] == ']') {
                current.substring(0, 12) + "[DONE]" + current.substring(12)
            } else {
                "[DONE]$current"
            }
            dao.insertBrainDumpItem(item.copy(text = updated))
        }
    }

    fun addBrainDump(text: String) {
        viewModelScope.launch {
            dao.insertBrainDumpItem(BrainDumpEntity(text = text))
        }
    }

    fun deleteBrainDump(item: BrainDumpEntity) {
        viewModelScope.launch {
            dao.deleteBrainDumpItem(item)
        }
    }

    fun addTaskWithSteps(title: String, stepTexts: List<String>) {
        viewModelScope.launch {
            val taskId = dao.insertTask(TaskEntity(title = title))
            val steps = stepTexts.mapIndexed { index, stepText ->
                TaskStepEntity(
                    taskId = taskId,
                    stepText = stepText,
                    stepOrder = index
                )
            }
            dao.insertTaskSteps(steps)
        }
    }

    fun addTask(title: String) {
        viewModelScope.launch {
            dao.insertTask(TaskEntity(title = title))
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            dao.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            dao.deleteTask(task)
        }
    }

    fun getStepsForTask(taskId: Long): Flow<List<TaskStepEntity>> {
        return dao.getStepsForTask(taskId)
    }

    fun toggleTaskStepDone(step: TaskStepEntity) {
        viewModelScope.launch {
            dao.updateTaskStep(step.copy(isDone = !step.isDone))
        }
    }

    fun addThoughtParkItem(text: String) {
        viewModelScope.launch {
            dao.insertThoughtParkItem(ThoughtParkEntity(text = text))
        }
    }

    fun deleteThoughtParkItem(item: ThoughtParkEntity) {
        viewModelScope.launch {
            dao.deleteThoughtParkItem(item)
        }
    }

    fun addJarNote(category: String, content: String) {
        viewModelScope.launch {
            dao.insertJarNote(JarNoteEntity(category = category, content = content))
        }
    }

    fun addJarNoteSynced(
        categoryCode: String,
        content: String,
        todayKey: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val clean = content.trim()
            if (clean.isEmpty()) return@launch

            val existingJar = jarNotes.value.any {
                it.category == categoryCode && it.content.trim() == clean
            }
            if (!existingJar) {
                dao.insertJarNote(
                    JarNoteEntity(
                        category = categoryCode,
                        content = clean
                    )
                )
            }

            if (categoryCode == "GOOD_MOMENTS" || categoryCode == "HARD_MOMENTS") {
                val prefix = if (categoryCode == "GOOD_MOMENTS") "[Güzel An] " else "[Zor An] "
                val formattedText = "[$todayKey]$prefix$clean"
                val alreadyInHome = brainDumpItems.value.any { item ->
                    item.text == formattedText ||
                            (item.text.contains("[$todayKey]") &&
                                    item.text.contains(prefix.trim()) &&
                                    item.text.endsWith(clean))
                }
                if (!alreadyInHome) {
                    dao.insertBrainDumpItem(
                        BrainDumpEntity(text = formattedText)
                    )
                }
            }

            preferencesRepository.addCatFood(1)
            onComplete()
        }
    }

    fun updateJarNote(note: JarNoteEntity) {
        viewModelScope.launch {
            dao.updateJarNote(note)
        }
    }

    fun deleteJarNote(note: JarNoteEntity) {
        viewModelScope.launch {
            dao.deleteJarNote(note)
        }
    }

    fun earnCatFood(amount: Int, onResult: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val added = preferencesRepository.addCatFood(amount)
            onResult(added)
        }
    }

    fun feedCatNow(amount: Int, onResult: (FeedCatOutcome) -> Unit) {
        viewModelScope.launch {
            val outcome = preferencesRepository.feedCatWithSatiety(amount)
            onResult(outcome)
        }
    }

    fun resetFullApp() {
        viewModelScope.launch {
            KiriReminderReceiver.cancelAllReminders(getApplication())
            preferencesRepository.resetAllPreferences()
            _sessionSkipped.value = false
            dao.clearAllMoodEntries()
            dao.clearAllBrainDumpItems()
            dao.clearAllTaskSteps()
            dao.clearAllTasks()
            dao.clearAllThoughtParkItems()
            dao.clearAllJarNotes()
        }
    }

    private fun computeAdaptationOffer(prefs: UserPreferences): StyleAdaptationOffer? {
        if (!prefs.isPreferencesSet) return null

        val counts = mapOf(
            "TINY_STEP" to prefs.tinyStepUses,
            "BRAIN_DUMP" to prefs.brainDumpUses,
            "DECIDE_FOR_ME" to prefs.decideUses,
            "SHORT_TIMER" to prefs.timerUses
        )

        val topEntry = counts.maxByOrNull { it.value } ?: return null
        if (topEntry.value < 3) return null
        if (topEntry.key == prefs.suggestionStyle) return null
        if (topEntry.key == prefs.dismissedStyleAdaptation) return null

        val styleName = when (topEntry.key) {
            "TINY_STEP" -> "Küçük Adım"
            "BRAIN_DUMP" -> "Zihin Boşalt"
            "DECIDE_FOR_ME" -> "Karar Çarkı"
            "SHORT_TIMER" -> "Kısa Sayaç"
            else -> return null
        }

        return StyleAdaptationOffer(
            title = "Ritmine göre öneri tarzını güncelleyelim mi?",
            description = "Son zamanlarda en sık '$styleName' aracını kullandığını fark ettim. Ana sayfa önerilerini buna göre ayarlayabilirim.",
            suggestedStyleCode = topEntry.key
        )
    }
}