package com.example.kiri.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kiri_preferences")

data class UserPreferences(
    val isOnboardingCompleted: Boolean = false,
    val isPreferencesSet: Boolean = false,
    val userName: String = "",
    val challenges: Set<String> = setOf("START"),
    val peakTime: String = "VARIABLE",
    val suggestionStyle: String = "TINY_STEP",
    val themeMode: String = "system",
    val dailyCheckInEnabled: Boolean = false,
    val dailyCheckInHour: Int = 20,
    val dailyCheckInMinute: Int = 30,
    val lastActiveDateKey: String = "",
    val tinyStepUses: Int = 0,
    val brainDumpUses: Int = 0,
    val decideUses: Int = 0,
    val timerUses: Int = 0,
    val dismissedStyleAdaptation: String = "",
    val catFoodCount: Int = 0,
    val catFedCount: Int = 0,
    val lastMoodRewardDate: String = "",
    val catFullUntilMillis: Long = 0L,
    val catRecentBites: Int = 0
)

sealed class FeedCatOutcome {
    data class BiteEaten(val currentBites: Int, val remainingForFull: Int) : FeedCatOutcome()
    data class BecameFull(val amountFed: Int, val fullMinutes: Int) : FeedCatOutcome()
    data class AlreadyFull(val remainingMinutes: Int) : FeedCatOutcome()
    data class NotEnoughFood(val required: Int) : FeedCatOutcome()
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PREFERENCES_SET = booleanPreferencesKey("preferences_set")
        val USER_NAME = stringPreferencesKey("user_name")
        val CHALLENGES = stringSetPreferencesKey("challenges")
        val PEAK_TIME = stringPreferencesKey("peak_time")
        val SUGGESTION_STYLE = stringPreferencesKey("suggestion_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_CHECKIN_ENABLED = booleanPreferencesKey("daily_checkin_enabled")
        val DAILY_CHECKIN_HOUR = intPreferencesKey("daily_checkin_hour")
        val DAILY_CHECKIN_MINUTE = intPreferencesKey("daily_checkin_minute")
        val LAST_ACTIVE_DATE_KEY = stringPreferencesKey("last_active_date_key")

        val TINY_STEP_USES = intPreferencesKey("tiny_step_uses")
        val BRAIN_DUMP_USES = intPreferencesKey("brain_dump_uses")
        val DECIDE_USES = intPreferencesKey("decide_uses")
        val TIMER_USES = intPreferencesKey("timer_uses")
        val DISMISSED_ADAPTATION = stringPreferencesKey("dismissed_adaptation")

        val CAT_FOOD_COUNT = intPreferencesKey("cat_food_count")
        val CAT_FED_COUNT = intPreferencesKey("cat_fed_count")
        val LAST_MOOD_REWARD_DATE = stringPreferencesKey("last_mood_reward_date")
        val CAT_FULL_UNTIL_MILLIS = longPreferencesKey("cat_full_until_millis")
        val CAT_RECENT_BITES = intPreferencesKey("cat_recent_bites")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            isOnboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            isPreferencesSet = prefs[Keys.PREFERENCES_SET] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            challenges = prefs[Keys.CHALLENGES] ?: setOf("START"),
            peakTime = prefs[Keys.PEAK_TIME] ?: "VARIABLE",
            suggestionStyle = prefs[Keys.SUGGESTION_STYLE] ?: "TINY_STEP",
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            dailyCheckInEnabled = prefs[Keys.DAILY_CHECKIN_ENABLED] ?: false,
            dailyCheckInHour = prefs[Keys.DAILY_CHECKIN_HOUR] ?: 20,
            dailyCheckInMinute = prefs[Keys.DAILY_CHECKIN_MINUTE] ?: 30,
            lastActiveDateKey = prefs[Keys.LAST_ACTIVE_DATE_KEY] ?: "",
            tinyStepUses = prefs[Keys.TINY_STEP_USES] ?: 0,
            brainDumpUses = prefs[Keys.BRAIN_DUMP_USES] ?: 0,
            decideUses = prefs[Keys.DECIDE_USES] ?: 0,
            timerUses = prefs[Keys.TIMER_USES] ?: 0,
            dismissedStyleAdaptation = prefs[Keys.DISMISSED_ADAPTATION] ?: "",
            catFoodCount = prefs[Keys.CAT_FOOD_COUNT] ?: 0,
            catFedCount = prefs[Keys.CAT_FED_COUNT] ?: 0,
            lastMoodRewardDate = prefs[Keys.LAST_MOOD_REWARD_DATE] ?: "",
            catFullUntilMillis = prefs[Keys.CAT_FULL_UNTIL_MILLIS] ?: 0L,
            catRecentBites = prefs[Keys.CAT_RECENT_BITES] ?: 0
        )
    }

    suspend fun saveOnboardingAnswers(
        userName: String,
        challenges: Set<String>,
        peakTime: String,
        suggestionStyle: String,
        themeMode: String
    ) {
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            val wasAlreadySet = prefs[Keys.PREFERENCES_SET] ?: false
            prefs[Keys.USER_NAME] = userName.trim()
            prefs[Keys.CHALLENGES] = challenges.ifEmpty { setOf("START") }
            prefs[Keys.PEAK_TIME] = peakTime
            prefs[Keys.SUGGESTION_STYLE] = suggestionStyle
            prefs[Keys.THEME_MODE] = themeMode
            prefs[Keys.PREFERENCES_SET] = true
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
            if (!wasAlreadySet) {
                val current = prefs[Keys.CAT_FOOD_COUNT] ?: 0
                prefs[Keys.CAT_FOOD_COUNT] = (current + 5).coerceAtMost(100)
            }
        }
    }

    suspend fun skipOnboarding() {
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERENCES_SET] = false
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
        }
    }

    suspend fun markActiveToday() {
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
        }
    }

    suspend fun updateUserName(newName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = newName.trim()
        }
    }

    suspend fun updatePeakTime(newPeakTime: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PEAK_TIME] = newPeakTime
        }
    }

    suspend fun updateDailyCheckIn(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_CHECKIN_ENABLED] = enabled
            prefs[Keys.DAILY_CHECKIN_HOUR] = hour
            prefs[Keys.DAILY_CHECKIN_MINUTE] = minute
        }
    }

    suspend fun updateThemeMode(themeMode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode
        }
    }

    suspend fun updateSuggestionStyle(newStyle: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SUGGESTION_STYLE] = newStyle
            prefs[Keys.DISMISSED_ADAPTATION] = ""
        }
    }

    suspend fun dismissStyleAdaptation(styleCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISMISSED_ADAPTATION] = styleCode
        }
    }

    suspend fun recordToolUsage(toolStyleCode: String) {
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
            when (toolStyleCode) {
                "TINY_STEP" -> prefs[Keys.TINY_STEP_USES] = (prefs[Keys.TINY_STEP_USES] ?: 0) + 1
                "BRAIN_DUMP" -> prefs[Keys.BRAIN_DUMP_USES] = (prefs[Keys.BRAIN_DUMP_USES] ?: 0) + 1
                "DECIDE_FOR_ME" -> prefs[Keys.DECIDE_USES] = (prefs[Keys.DECIDE_USES] ?: 0) + 1
                "SHORT_TIMER" -> prefs[Keys.TIMER_USES] = (prefs[Keys.TIMER_USES] ?: 0) + 1
            }
        }
    }

    suspend fun addCatFood(amount: Int = 1): Int {
        var added = 0
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
            val current = prefs[Keys.CAT_FOOD_COUNT] ?: 0
            val next = (current + amount).coerceAtMost(100)
            added = next - current
            prefs[Keys.CAT_FOOD_COUNT] = next
        }
        return added
    }

    suspend fun rewardDailyMoodIfEligible(dateKey: String): Boolean {
        var rewarded = false
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = dateKey
            val lastDate = prefs[Keys.LAST_MOOD_REWARD_DATE] ?: ""
            val current = prefs[Keys.CAT_FOOD_COUNT] ?: 0
            if (lastDate != dateKey && current < 100) {
                prefs[Keys.LAST_MOOD_REWARD_DATE] = dateKey
                prefs[Keys.CAT_FOOD_COUNT] = (current + 1).coerceAtMost(100)
                rewarded = true
            } else if (lastDate != dateKey) {
                prefs[Keys.LAST_MOOD_REWARD_DATE] = dateKey
            }
        }
        return rewarded
    }

    suspend fun feedCatWithSatiety(amount: Int): FeedCatOutcome {
        var outcome: FeedCatOutcome = FeedCatOutcome.NotEnoughFood(amount)
        val now = System.currentTimeMillis()
        val today = getTodayKey()
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ACTIVE_DATE_KEY] = today
            val currentFood = prefs[Keys.CAT_FOOD_COUNT] ?: 0
            val fullUntil = prefs[Keys.CAT_FULL_UNTIL_MILLIS] ?: 0L

            if (fullUntil > now) {
                val remainingMins = (((fullUntil - now) / 60_000L).toInt()).coerceAtLeast(1)
                outcome = FeedCatOutcome.AlreadyFull(remainingMins)
            } else if (currentFood < amount) {
                outcome = FeedCatOutcome.NotEnoughFood(amount)
            } else {
                prefs[Keys.CAT_FOOD_COUNT] = currentFood - amount
                prefs[Keys.CAT_FED_COUNT] = (prefs[Keys.CAT_FED_COUNT] ?: 0) + amount

                if (amount >= 10) {
                    prefs[Keys.CAT_RECENT_BITES] = 0
                    prefs[Keys.CAT_FULL_UNTIL_MILLIS] = now + (240 * 60_000L)
                    outcome = FeedCatOutcome.BecameFull(10, 240)
                } else {
                    val newBites = (prefs[Keys.CAT_RECENT_BITES] ?: 0) + amount
                    if (newBites >= 5) {
                        prefs[Keys.CAT_RECENT_BITES] = 0
                        prefs[Keys.CAT_FULL_UNTIL_MILLIS] = now + (30 * 60_000L)
                        outcome = FeedCatOutcome.BecameFull(newBites, 30)
                    } else {
                        prefs[Keys.CAT_RECENT_BITES] = newBites
                        outcome = FeedCatOutcome.BiteEaten(newBites, 5 - newBites)
                    }
                }
            }
        }
        return outcome
    }

    suspend fun resetAllPreferences() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun getTodayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }
}