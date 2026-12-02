package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.WaterUiState
import com.example.ui.WaterViewModel
import com.example.ui.theme.PlusJakartaSansFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerAlertCard(
  uiState: WaterUiState,
  onSelectInterval: (Int) -> Unit,
  onOpenCustomInterval: () -> Unit,
  onStartTimer: () -> Unit,
  onPauseTimer: () -> Unit,
  onResumeTimer: () -> Unit,
  onStopTimer: () -> Unit,
  onSoundToggle: (Boolean) -> Unit,
  onVibrationToggle: (Boolean) -> Unit,
  onAutoRestartToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val presetMinutes = listOf(15, 30, 45, 60)
  val isCustomInterval = uiState.intervalMinutes !in presetMinutes

  val timerProgress =
    if (uiState.totalTimerMillis > 0L && uiState.isTimerRunning) {
      (uiState.remainingMillis.toFloat() / uiState.totalTimerMillis.toFloat()).coerceIn(0f, 1f)
    } else {
      1f
    }
  val animatedTimerProgress by
    animateFloatAsState(
      targetValue = timerProgress,
      animationSpec = tween(durationMillis = 300),
      label = "timerProgress",
    )

  val statusText =
    when {
      uiState.isTimerRunning && !uiState.isTimerPaused ->
        stringResource(R.string.timer_running_badge)
      uiState.isTimerRunning && uiState.isTimerPaused ->
        stringResource(R.string.timer_paused_badge)
      else -> stringResource(R.string.timer_idle_badge)
    }

  val statusContainerColor =
    when {
      uiState.isTimerRunning && !uiState.isTimerPaused ->
        MaterialTheme.colorScheme.primaryContainer
      uiState.isTimerRunning && uiState.isTimerPaused ->
        MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surfaceVariant
    }

  val statusContentColor =
    when {
      uiState.isTimerRunning && !uiState.isTimerPaused ->
        MaterialTheme.colorScheme.onPrimaryContainer
      uiState.isTimerRunning && uiState.isTimerPaused ->
        MaterialTheme.colorScheme.onSecondaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  ElevatedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(42.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(9.dp),
            )
          }
          Text(
            text = stringResource(R.string.timer_section_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Surface(
          color = statusContainerColor,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = statusContentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // Countdown Clock Container
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = WaterViewModel.formatCountdown(uiState.remainingMillis),
            style =
              MaterialTheme.typography.displaySmall.copy(
                fontFamily = PlusJakartaSansFamily,
                fontSize = 44.sp,
                lineHeight = 50.sp,
                fontFeatureSettings = "tnum",
              ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("timer_countdown_text"),
          )

          LinearProgressIndicator(
            progress = { animatedTimerProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
            strokeCap = StrokeCap.Round,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text =
                if (uiState.isTimerRunning && !uiState.isTimerPaused && uiState.nextAlertTimeFormatted.isNotEmpty()) {
                  stringResource(R.string.next_alert_time, uiState.nextAlertTimeFormatted)
                } else {
                  stringResource(R.string.timer_ready_hint)
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Interval Selector Chips
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.interval_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          presetMinutes.forEach { minutes ->
            val selected = uiState.intervalMinutes == minutes
            FilterChip(
              selected = selected,
              onClick = { onSelectInterval(minutes) },
              label = { Text(stringResource(R.string.interval_minutes_short, minutes)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("interval_chip_$minutes"),
            )
          }

          FilterChip(
            selected = isCustomInterval,
            onClick = onOpenCustomInterval,
            label = {
              Text(
                if (isCustomInterval) {
                  stringResource(R.string.interval_minutes_short, uiState.intervalMinutes)
                } else {
                  stringResource(R.string.interval_custom)
                }
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("interval_chip_custom"),
          )
        }
      }

      // Timer Control Buttons
      if (!uiState.isTimerRunning) {
        Button(
          onClick = onStartTimer,
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("timer_start_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.timer_start_button),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (uiState.isTimerPaused) {
            Button(
              onClick = onResumeTimer,
              modifier =
                Modifier.weight(1f).heightIn(min = 52.dp).testTag("timer_resume_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.timer_resume_button))
            }
          } else {
            Button(
              onClick = onPauseTimer,
              modifier =
                Modifier.weight(1f).heightIn(min = 52.dp).testTag("timer_pause_button"),
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
              Icon(imageVector = Icons.Filled.Pause, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.timer_pause_button))
            }
          }

          OutlinedButton(
            onClick = onStopTimer,
            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("timer_stop_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Filled.Stop, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.timer_stop_button))
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

      // Alert Preference Toggles
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AlertToggleRow(
          icon = Icons.Outlined.VolumeUp,
          label = stringResource(R.string.sound_alert_toggle),
          checked = uiState.soundEnabled,
          onCheckedChange = onSoundToggle,
          testTag = "sound_alert_switch",
        )
        AlertToggleRow(
          icon = Icons.Outlined.Vibration,
          label = stringResource(R.string.vibration_alert_toggle),
          checked = uiState.vibrationEnabled,
          onCheckedChange = onVibrationToggle,
          testTag = "vibration_alert_switch",
        )
        AlertToggleRow(
          icon = Icons.Outlined.Autorenew,
          label = stringResource(R.string.auto_restart_toggle),
          checked = uiState.autoRestartEnabled,
          onCheckedChange = onAutoRestartToggle,
          testTag = "auto_restart_switch",
        )
      }
    }
  }
}

@Composable
private fun AlertToggleRow(
  icon: ImageVector,
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
