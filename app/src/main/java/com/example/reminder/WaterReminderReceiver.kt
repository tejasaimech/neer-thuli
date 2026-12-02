package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WaterPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WaterReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = WaterPreferencesRepository(appContext)
        val prefs = repository.getCurrentPreferences()

        ReminderNotificationHelper.showReminderNotification(
          context = appContext,
          soundEnabled = prefs.soundEnabled,
          vibrationEnabled = prefs.vibrationEnabled,
        )

        if (prefs.autoRestartEnabled) {
          val nextEndTime = System.currentTimeMillis() + prefs.intervalMinutes * 60_000L
          repository.saveTimerRunning(nextEndTime)
          ReminderScheduler.scheduleReminder(appContext, nextEndTime)
        } else {
          repository.saveTimerStopped()
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class WaterActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ACTION_ADD_WATER) return
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = WaterPreferencesRepository(appContext)
        repository.addGlass()
        ReminderNotificationHelper.cancelReminderNotification(appContext)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_ADD_WATER = "com.example.ACTION_ADD_WATER"
  }
}
