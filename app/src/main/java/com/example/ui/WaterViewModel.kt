package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WaterPreferencesData
import com.example.data.WaterPreferencesRepository
import com.example.reminder.ReminderNotificationHelper
import com.example.reminder.ReminderScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WaterUiState(
  val glassesCount: Int = 0,
  val dailyGoal: Int = 8,
  val intervalMinutes: Int = 30,
  val isTimerRunning: Boolean = false,
  val isTimerPaused: Boolean = false,
  val remainingMillis: Long = 30 * 60_000L,
  val totalTimerMillis: Long = 30 * 60_000L,
  val nextAlertTimeFormatted: String = "",
  val soundEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val autoRestartEnabled: Boolean = true,
  val todayLogTimestamps: List<Long> = emptyList(),
  val showTimerAlertDialog: Boolean = false,
) {
  val totalMl: Int
    get() = glassesCount * WaterPreferencesRepository.ML_PER_GLASS

  val goalMl: Int
    get() = dailyGoal * WaterPreferencesRepository.ML_PER_GLASS

  val progressFraction: Float
    get() = if (dailyGoal <= 0) 0f else (glassesCount.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

  val progressPercent: Int
    get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

class WaterViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = WaterPreferencesRepository(application.applicationContext)
  private val appContext = application.applicationContext

  private val _uiState = MutableStateFlow(WaterUiState())
  val uiState: StateFlow<WaterUiState> = _uiState.asStateFlow()

  private var latestPrefs = WaterPreferencesData()
  private var lastTriggeredEndTimeMs: Long = 0L

  init {
    ReminderNotificationHelper.ensureNotificationChannel(appContext)
    observePreferences()
    startCountdownTicker()
  }

  private fun observePreferences() {
    viewModelScope.launch {
      repository.syncDateIfNeeded()
      repository.preferencesFlow.collectLatest { prefs ->
        latestPrefs = prefs
        val totalMs = prefs.intervalMinutes * 60_000L
        val remaining =
          when {
            prefs.isTimerRunning && prefs.isTimerPaused -> prefs.remainingPausedMs.coerceAtLeast(0L)
            prefs.isTimerRunning -> (prefs.timerEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            else -> totalMs
          }

        val nextAlertTime =
          if (prefs.isTimerRunning && !prefs.isTimerPaused && prefs.timerEndTimeMs > 0L) {
            formatTime(prefs.timerEndTimeMs)
          } else {
            ""
          }

        _uiState.update { current ->
          current.copy(
            glassesCount = prefs.glassesCount,
            dailyGoal = prefs.dailyGoal,
            intervalMinutes = prefs.intervalMinutes,
            isTimerRunning = prefs.isTimerRunning,
            isTimerPaused = prefs.isTimerPaused,
            remainingMillis = remaining,
            totalTimerMillis = totalMs,
            nextAlertTimeFormatted = nextAlertTime,
            soundEnabled = prefs.soundEnabled,
            vibrationEnabled = prefs.vibrationEnabled,
            autoRestartEnabled = prefs.autoRestartEnabled,
            todayLogTimestamps = prefs.todayLogTimestamps,
          )
        }
      }
    }
  }

  private fun startCountdownTicker() {
    viewModelScope.launch {
      while (true) {
        delay(500L)
        val prefs = latestPrefs
        if (prefs.isTimerRunning && !prefs.isTimerPaused && prefs.timerEndTimeMs > 0L) {
          val remaining = (prefs.timerEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
          _uiState.update { it.copy(remainingMillis = remaining) }

          if (remaining == 0L && lastTriggeredEndTimeMs != prefs.timerEndTimeMs) {
            lastTriggeredEndTimeMs = prefs.timerEndTimeMs
            onForegroundTimerExpired(prefs)
          }
        }
      }
    }
  }

  private suspend fun onForegroundTimerExpired(prefs: WaterPreferencesData) {
    ReminderScheduler.cancelReminder(appContext)
    repository.saveTimerStopped()
    ReminderNotificationHelper.playInAppAlertFeedback(
      context = appContext,
      soundEnabled = prefs.soundEnabled,
      vibrationEnabled = prefs.vibrationEnabled,
    )
    ReminderNotificationHelper.showReminderNotification(
      context = appContext,
      soundEnabled = false,
      vibrationEnabled = false,
    )
    _uiState.update { it.copy(showTimerAlertDialog = true, remainingMillis = 0L) }
  }

  fun addWaterGlass() {
    viewModelScope.launch { repository.addGlass() }
  }

  fun removeWaterGlass() {
    viewModelScope.launch { repository.removeGlass() }
  }

  fun resetTodayCount() {
    viewModelScope.launch { repository.resetToday() }
  }

  fun updateDailyGoal(goal: Int) {
    viewModelScope.launch { repository.setDailyGoal(goal) }
  }

  fun selectIntervalMinutes(minutes: Int) {
    val sanitized = minutes.coerceIn(1, 180)
    viewModelScope.launch {
      repository.setIntervalMinutes(sanitized)
      if (latestPrefs.isTimerRunning) {
        val endTimeMs = System.currentTimeMillis() + sanitized * 60_000L
        repository.saveTimerRunning(endTimeMs)
        ReminderScheduler.scheduleReminder(appContext, endTimeMs)
      }
    }
  }

  fun startTimer() {
    viewModelScope.launch {
      val durationMs = latestPrefs.intervalMinutes * 60_000L
      val endTimeMs = System.currentTimeMillis() + durationMs
      lastTriggeredEndTimeMs = 0L
      repository.saveTimerRunning(endTimeMs)
      ReminderScheduler.scheduleReminder(appContext, endTimeMs)
    }
  }

  fun pauseTimer() {
    viewModelScope.launch {
      if (latestPrefs.isTimerRunning && !latestPrefs.isTimerPaused) {
        val remaining =
          (latestPrefs.timerEndTimeMs - System.currentTimeMillis()).coerceAtLeast(1000L)
        ReminderScheduler.cancelReminder(appContext)
        repository.saveTimerPaused(remaining)
      }
    }
  }

  fun resumeTimer() {
    viewModelScope.launch {
      if (latestPrefs.isTimerRunning && latestPrefs.isTimerPaused) {
        val remaining = latestPrefs.remainingPausedMs.coerceAtLeast(1000L)
        val endTimeMs = System.currentTimeMillis() + remaining
        lastTriggeredEndTimeMs = 0L
        repository.saveTimerRunning(endTimeMs)
        ReminderScheduler.scheduleReminder(appContext, endTimeMs)
      }
    }
  }

  fun stopTimer() {
    viewModelScope.launch {
      ReminderScheduler.cancelReminder(appContext)
      repository.saveTimerStopped()
    }
  }

  fun setSoundEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setSoundEnabled(enabled) }
  }

  fun setVibrationEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setVibrationEnabled(enabled) }
  }

  fun setAutoRestartEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoRestartEnabled(enabled) }
  }

  fun onAlertAcknowledgeDrink() {
    viewModelScope.launch {
      repository.addGlass()
      ReminderNotificationHelper.cancelReminderNotification(appContext)
      _uiState.update { it.copy(showTimerAlertDialog = false) }
      if (latestPrefs.autoRestartEnabled) {
        val endTimeMs = System.currentTimeMillis() + latestPrefs.intervalMinutes * 60_000L
        lastTriggeredEndTimeMs = 0L
        repository.saveTimerRunning(endTimeMs)
        ReminderScheduler.scheduleReminder(appContext, endTimeMs)
      }
    }
  }

  fun onAlertDismiss() {
    viewModelScope.launch {
      ReminderNotificationHelper.cancelReminderNotification(appContext)
      _uiState.update { it.copy(showTimerAlertDialog = false) }
      if (latestPrefs.autoRestartEnabled) {
        val endTimeMs = System.currentTimeMillis() + latestPrefs.intervalMinutes * 60_000L
        lastTriggeredEndTimeMs = 0L
        repository.saveTimerRunning(endTimeMs)
        ReminderScheduler.scheduleReminder(appContext, endTimeMs)
      }
    }
  }

  companion object {
    fun formatCountdown(millis: Long): String {
      val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
      val hours = totalSeconds / 3600L
      val minutes = (totalSeconds % 3600L) / 60L
      val seconds = totalSeconds % 60L
      return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
      } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
      }
    }

    fun formatTime(epochMs: Long): String {
      return SimpleDateFormat("hh:mm a", Locale.US).format(Date(epochMs))
    }
  }
}
