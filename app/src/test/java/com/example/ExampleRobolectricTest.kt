package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.WaterPreferencesRepository
import com.example.ui.WaterReminderScreen
import com.example.ui.WaterViewModel
import com.example.ui.theme.WaterReminderTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Before
  fun resetPreferences() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    runBlocking {
      val repo = WaterPreferencesRepository(app)
      repo.resetToday()
      repo.saveTimerStopped()
    }
  }

  @Test
  fun `read tamil app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("நீர் துளி", appName)
  }

  @Test
  fun `formatCountdown formats minutes and hours accurately`() {
    assertEquals("30:00", WaterViewModel.formatCountdown(30 * 60_000L))
    assertEquals("00:05", WaterViewModel.formatCountdown(5_000L))
    assertEquals("01:00:00", WaterViewModel.formatCountdown(3600_000L))
  }

  @Test
  fun `viewModel updates water count and timer state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = WaterViewModel(app)
    val mainLooper = Shadows.shadowOf(Looper.getMainLooper())

    viewModel.addWaterGlass()
    val deadline = System.currentTimeMillis() + 3_000L
    while (viewModel.uiState.value.glassesCount < 1 && System.currentTimeMillis() < deadline) {
      mainLooper.idle()
      Thread.sleep(20)
    }
    assertEquals(1, viewModel.uiState.value.glassesCount)

    viewModel.startTimer()
    val timerDeadline = System.currentTimeMillis() + 3_000L
    while (!viewModel.uiState.value.isTimerRunning && System.currentTimeMillis() < timerDeadline) {
      mainLooper.idle()
      Thread.sleep(20)
    }
    assertTrue(viewModel.uiState.value.isTimerRunning)
    assertFalse(viewModel.uiState.value.isTimerPaused)

    viewModel.stopTimer()
    val stopDeadline = System.currentTimeMillis() + 3_000L
    while (viewModel.uiState.value.isTimerRunning && System.currentTimeMillis() < stopDeadline) {
      mainLooper.idle()
      Thread.sleep(20)
    }
    assertFalse(viewModel.uiState.value.isTimerRunning)
  }

  @Test
  fun `daily water tracker button and timer controls render and respond`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val mainLooper = Shadows.shadowOf(Looper.getMainLooper())

    composeTestRule.setContent {
      WaterReminderTheme {
        WaterReminderScreen()
      }
    }

    composeTestRule.onNodeWithTag("add_water_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_water_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      mainLooper.idle()
      runCatching {
        composeTestRule.onNodeWithText("1 / 8").assertExists()
        true
      }.getOrDefault(false)
    }

    composeTestRule.onNodeWithTag("sound_alert_switch").performScrollTo()
    composeTestRule.onNodeWithTag("timer_start_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("timer_start_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      mainLooper.idle()
      runCatching {
        composeTestRule.onNodeWithTag("timer_pause_button").assertExists()
        true
      }.getOrDefault(false)
    }
  }
}
