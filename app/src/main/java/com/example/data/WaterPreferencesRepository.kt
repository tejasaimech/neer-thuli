package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.waterDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "water_reminder_prefs")

data class WaterPreferencesData(
  val lastDate: String = "",
  val glassesCount: Int = 0,
  val dailyGoal: Int = 8,
  val intervalMinutes: Int = 30,
  val isTimerRunning: Boolean = false,
  val isTimerPaused: Boolean = false,
  val timerEndTimeMs: Long = 0L,
  val remainingPausedMs: Long = 0L,
  val soundEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val autoRestartEnabled: Boolean = true,
  val todayLogTimestamps: List<Long> = emptyList(),
)

class WaterPreferencesRepository(private val context: Context) {

  private object Keys {
    val LAST_DATE = stringPreferencesKey("last_date")
    val GLASSES_COUNT = intPreferencesKey("glasses_count")
    val DAILY_GOAL = intPreferencesKey("daily_goal")
    val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
    val TIMER_RUNNING = booleanPreferencesKey("timer_running")
    val TIMER_PAUSED = booleanPreferencesKey("timer_paused")
    val TIMER_END_TIME_MS = longPreferencesKey("timer_end_time_ms")
    val REMAINING_PAUSED_MS = longPreferencesKey("remaining_paused_ms")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val AUTO_RESTART_ENABLED = booleanPreferencesKey("auto_restart_enabled")
    val TODAY_LOG_TIMESTAMPS = stringPreferencesKey("today_log_timestamps")
  }

  val preferencesFlow: Flow<WaterPreferencesData> =
    context.waterDataStore.data.map { prefs ->
      val today = currentDateKey()
      val storedDate = prefs[Keys.LAST_DATE] ?: today
      val isSameDay = storedDate == today

      val rawTimestamps = if (isSameDay) prefs[Keys.TODAY_LOG_TIMESTAMPS].orEmpty() else ""
      val parsedTimestamps =
        rawTimestamps
          .split(",")
          .mapNotNull { it.trim().toLongOrNull() }

      WaterPreferencesData(
        lastDate = today,
        glassesCount = if (isSameDay) (prefs[Keys.GLASSES_COUNT] ?: 0) else 0,
        dailyGoal = (prefs[Keys.DAILY_GOAL] ?: 8).coerceIn(4, 20),
        intervalMinutes = (prefs[Keys.INTERVAL_MINUTES] ?: 30).coerceIn(1, 180),
        isTimerRunning = prefs[Keys.TIMER_RUNNING] ?: false,
        isTimerPaused = prefs[Keys.TIMER_PAUSED] ?: false,
        timerEndTimeMs = prefs[Keys.TIMER_END_TIME_MS] ?: 0L,
        remainingPausedMs = prefs[Keys.REMAINING_PAUSED_MS] ?: 0L,
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
        autoRestartEnabled = prefs[Keys.AUTO_RESTART_ENABLED] ?: true,
        todayLogTimestamps = parsedTimestamps,
      )
    }

  suspend fun getCurrentPreferences(): WaterPreferencesData = preferencesFlow.first()

  suspend fun syncDateIfNeeded() {
    val today = currentDateKey()
    context.waterDataStore.edit { prefs ->
      val stored = prefs[Keys.LAST_DATE]
      if (stored != today) {
        prefs[Keys.LAST_DATE] = today
        prefs[Keys.GLASSES_COUNT] = 0
        prefs[Keys.TODAY_LOG_TIMESTAMPS] = ""
      }
    }
  }

  suspend fun addGlass(timestampMs: Long = System.currentTimeMillis()) {
    val today = currentDateKey()
    context.waterDataStore.edit { prefs ->
      val stored = prefs[Keys.LAST_DATE]
      val currentCount = if (stored == today) (prefs[Keys.GLASSES_COUNT] ?: 0) else 0
      val currentLogs =
        if (stored == today) {
          prefs[Keys.TODAY_LOG_TIMESTAMPS]
            .orEmpty()
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
        } else {
          emptyList()
        }
      val updatedLogs = (currentLogs + timestampMs).takeLast(30)
      prefs[Keys.LAST_DATE] = today
      prefs[Keys.GLASSES_COUNT] = (currentCount + 1).coerceAtMost(30)
      prefs[Keys.TODAY_LOG_TIMESTAMPS] = updatedLogs.joinToString(",")
    }
  }

  suspend fun removeGlass() {
    val today = currentDateKey()
    context.waterDataStore.edit { prefs ->
      val stored = prefs[Keys.LAST_DATE]
      if (stored != today) {
        prefs[Keys.LAST_DATE] = today
        prefs[Keys.GLASSES_COUNT] = 0
        prefs[Keys.TODAY_LOG_TIMESTAMPS] = ""
      } else {
        val currentCount = prefs[Keys.GLASSES_COUNT] ?: 0
        if (currentCount > 0) {
          prefs[Keys.GLASSES_COUNT] = currentCount - 1
          val currentLogs =
            prefs[Keys.TODAY_LOG_TIMESTAMPS]
              .orEmpty()
              .split(",")
              .mapNotNull { it.trim().toLongOrNull() }
          if (currentLogs.isNotEmpty()) {
            prefs[Keys.TODAY_LOG_TIMESTAMPS] = currentLogs.dropLast(1).joinToString(",")
          }
        }
      }
    }
  }

  suspend fun resetToday() {
    val today = currentDateKey()
    context.waterDataStore.edit { prefs ->
      prefs[Keys.LAST_DATE] = today
      prefs[Keys.GLASSES_COUNT] = 0
      prefs[Keys.TODAY_LOG_TIMESTAMPS] = ""
    }
  }

  suspend fun setDailyGoal(goal: Int) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.DAILY_GOAL] = goal.coerceIn(4, 20)
    }
  }

  suspend fun setIntervalMinutes(minutes: Int) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.INTERVAL_MINUTES] = minutes.coerceIn(1, 180)
    }
  }

  suspend fun saveTimerRunning(endTimeMs: Long) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.TIMER_RUNNING] = true
      prefs[Keys.TIMER_PAUSED] = false
      prefs[Keys.TIMER_END_TIME_MS] = endTimeMs
      prefs[Keys.REMAINING_PAUSED_MS] = 0L
    }
  }

  suspend fun saveTimerPaused(remainingMs: Long) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.TIMER_RUNNING] = true
      prefs[Keys.TIMER_PAUSED] = true
      prefs[Keys.TIMER_END_TIME_MS] = 0L
      prefs[Keys.REMAINING_PAUSED_MS] = remainingMs.coerceAtLeast(0L)
    }
  }

  suspend fun saveTimerStopped() {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.TIMER_RUNNING] = false
      prefs[Keys.TIMER_PAUSED] = false
      prefs[Keys.TIMER_END_TIME_MS] = 0L
      prefs[Keys.REMAINING_PAUSED_MS] = 0L
    }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = enabled
    }
  }

  suspend fun setVibrationEnabled(enabled: Boolean) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.VIBRATION_ENABLED] = enabled
    }
  }

  suspend fun setAutoRestartEnabled(enabled: Boolean) {
    context.waterDataStore.edit { prefs ->
      prefs[Keys.AUTO_RESTART_ENABLED] = enabled
    }
  }

  companion object {
    const val ML_PER_GLASS = 250

    fun currentDateKey(nowMs: Long = System.currentTimeMillis()): String {
      return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }
  }
}
