package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.WaterPreferencesRepository
import com.example.ui.components.HydrationGauge
import com.example.ui.components.TimerAlertCard
import com.example.ui.components.WaterLogSection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WaterReminderScreen(viewModel: WaterViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showGoalDialog by remember { mutableStateOf(false) }
  var showCustomIntervalDialog by remember { mutableStateOf(false) }
  var bounceButton by remember { mutableStateOf(false) }

  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  LaunchedEffect(bounceButton) {
    if (bounceButton) {
      delay(140L)
      bounceButton = false
    }
  }

  val addAddedMsg = stringResource(R.string.water_added_snackbar)
  val removedMsg = stringResource(R.string.water_removed_snackbar)
  val resetMsg = stringResource(R.string.water_reset_snackbar)

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWideLayout = maxWidth >= 700.dp
      val scrollState = rememberScrollState()

      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Notification Permission Banner (Android 13+)
        AnimatedVisibility(visible = !hasNotificationPermission) {
          NotificationPermissionBanner(
            onGrantClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            modifier = Modifier.widthIn(max = 960.dp),
          )
        }

        if (isWideLayout) {
          Row(
            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              HydrationTrackerHeroCard(
                uiState = uiState,
                bounceButton = bounceButton,
                onAddGlass = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  bounceButton = true
                  viewModel.addWaterGlass()
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(addAddedMsg)
                  }
                },
                onRemoveGlass = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  viewModel.removeWaterGlass()
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(removedMsg)
                  }
                },
                onOpenGoalDialog = { showGoalDialog = true },
                onResetToday = {
                  viewModel.resetTodayCount()
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(resetMsg)
                  }
                },
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              TimerAlertCard(
                uiState = uiState,
                onSelectInterval = { viewModel.selectIntervalMinutes(it) },
                onOpenCustomInterval = { showCustomIntervalDialog = true },
                onStartTimer = {
                  if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                  viewModel.startTimer()
                },
                onPauseTimer = { viewModel.pauseTimer() },
                onResumeTimer = { viewModel.resumeTimer() },
                onStopTimer = { viewModel.stopTimer() },
                onSoundToggle = { viewModel.setSoundEnabled(it) },
                onVibrationToggle = { viewModel.setVibrationEnabled(it) },
                onAutoRestartToggle = { viewModel.setAutoRestartEnabled(it) },
              )

              WaterLogSection(
                glassesCount = uiState.glassesCount,
                dailyGoal = uiState.dailyGoal,
                todayLogTimestamps = uiState.todayLogTimestamps,
              )
            }
          }
        } else {
          Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            HydrationTrackerHeroCard(
              uiState = uiState,
              bounceButton = bounceButton,
              onAddGlass = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                bounceButton = true
                viewModel.addWaterGlass()
                scope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(addAddedMsg)
                }
              },
              onRemoveGlass = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.removeWaterGlass()
                scope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(removedMsg)
                }
              },
              onOpenGoalDialog = { showGoalDialog = true },
              onResetToday = {
                viewModel.resetTodayCount()
                scope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(resetMsg)
                }
              },
            )

            TimerAlertCard(
              uiState = uiState,
              onSelectInterval = { viewModel.selectIntervalMinutes(it) },
              onOpenCustomInterval = { showCustomIntervalDialog = true },
              onStartTimer = {
                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.startTimer()
              },
              onPauseTimer = { viewModel.pauseTimer() },
              onResumeTimer = { viewModel.resumeTimer() },
              onStopTimer = { viewModel.stopTimer() },
              onSoundToggle = { viewModel.setSoundEnabled(it) },
              onVibrationToggle = { viewModel.setVibrationEnabled(it) },
              onAutoRestartToggle = { viewModel.setAutoRestartEnabled(it) },
            )

            WaterLogSection(
              glassesCount = uiState.glassesCount,
              dailyGoal = uiState.dailyGoal,
              todayLogTimestamps = uiState.todayLogTimestamps,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showGoalDialog) {
    GoalPickerDialog(
      currentGoal = uiState.dailyGoal,
      onDismiss = { showGoalDialog = false },
      onSelectGoal = { goal ->
        viewModel.updateDailyGoal(goal)
        showGoalDialog = false
      },
    )
  }

  if (showCustomIntervalDialog) {
    CustomIntervalDialog(
      currentMinutes = uiState.intervalMinutes,
      onDismiss = { showCustomIntervalDialog = false },
      onSave = { minutes ->
        viewModel.selectIntervalMinutes(minutes)
        showCustomIntervalDialog = false
      },
    )
  }

  if (uiState.showTimerAlertDialog) {
    TimerReminderAlertDialog(
      onAcknowledgeDrink = { viewModel.onAlertAcknowledgeDrink() },
      onDismiss = { viewModel.onAlertDismiss() },
    )
  }
}

@Composable
private fun HydrationTrackerHeroCard(
  uiState: WaterUiState,
  bounceButton: Boolean,
  onAddGlass: () -> Unit,
  onRemoveGlass: () -> Unit,
  onOpenGoalDialog: () -> Unit,
  onResetToday: () -> Unit,
) {
  val buttonScale by
    animateFloatAsState(
      targetValue = if (bounceButton) 0.95f else 1f,
      animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
      label = "addButtonBounce",
    )

  val motivationMessage =
    when {
      uiState.glassesCount == 0 -> stringResource(R.string.status_empty)
      uiState.progressPercent >= 100 -> stringResource(R.string.status_complete)
      uiState.progressPercent >= 50 -> stringResource(R.string.status_halfway)
      else -> stringResource(R.string.status_started)
    }

  ElevatedCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(30.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Hero Banner Artwork Header
      Box(
        modifier = Modifier.fillMaxWidth().height(112.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_water_banner),
          contentDescription = stringResource(R.string.hero_banner_desc),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().alpha(0.88f),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                      MaterialTheme.colorScheme.surface,
                    )
                )
              )
        )
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.app_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WaterDrop,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(11.dp),
            )
          }
        }
      }

      // Main Gauge + Daily Water Tracker Action
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = stringResource(R.string.today_progress_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        HydrationGauge(
          glassesCount = uiState.glassesCount,
          dailyGoal = uiState.dailyGoal,
          totalMl = uiState.totalMl,
          goalMl = uiState.goalMl,
          progressFraction = uiState.progressFraction,
          progressPercent = uiState.progressPercent,
        )

        Text(
          text = motivationMessage,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        // Primary Daily Water Tracker Button
        Button(
          onClick = onAddGlass,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 58.dp)
              .scale(buttonScale)
              .testTag("add_water_button"),
          shape = RoundedCornerShape(20.dp),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.add_water_button),
            style = MaterialTheme.typography.titleMedium,
          )
        }

        // Secondary Controls Row: Undo / Goal / Reset
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = onRemoveGlass,
            enabled = uiState.glassesCount > 0,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subtract_water_button"),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Remove,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.subtract_water_button),
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
            )
          }

          FilledTonalButton(
            onClick = onOpenGoalDialog,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("goal_button"),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Flag,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.goal_button_label, uiState.dailyGoal),
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
            )
          }

          OutlinedButton(
            onClick = onResetToday,
            enabled = uiState.glassesCount > 0,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_today_button"),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.reset_today_button),
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
      }
    }
  }
}

@Composable
private fun NotificationPermissionBanner(
  onGrantClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)),
    color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Notifications,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Text(
        text = stringResource(R.string.notification_permission_banner),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f),
      )
      Button(
        onClick = onGrantClick,
        modifier = Modifier.heightIn(min = 48.dp).testTag("grant_permission_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(text = stringResource(R.string.notification_permission_grant))
      }
    }
  }
}

@Composable
private fun GoalPickerDialog(
  currentGoal: Int,
  onDismiss: () -> Unit,
  onSelectGoal: (Int) -> Unit,
) {
  val goalOptions = listOf(6, 8, 10, 12)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.goal_dialog_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.goal_dialog_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        goalOptions.forEach { goal ->
          val isSelected = goal == currentGoal
          FilledTonalButton(
            onClick = { onSelectGoal(goal) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("goal_option_$goal"),
            shape = RoundedCornerShape(14.dp),
            colors =
              if (isSelected) {
                ButtonDefaults.filledTonalButtonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                ButtonDefaults.filledTonalButtonColors()
              },
          ) {
            Text(
              text =
                stringResource(
                  R.string.goal_option_format,
                  goal,
                  goal * WaterPreferencesRepository.ML_PER_GLASS,
                )
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.dialog_close))
      }
    },
  )
}

@Composable
private fun CustomIntervalDialog(
  currentMinutes: Int,
  onDismiss: () -> Unit,
  onSave: (Int) -> Unit,
) {
  var textValue by remember { mutableStateOf(currentMinutes.toString()) }
  val parsed = textValue.trim().toIntOrNull()
  val isValid = parsed != null && parsed in 1..180

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.custom_interval_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = textValue,
          onValueChange = { input ->
            if (input.length <= 3 && input.all { it.isDigit() }) {
              textValue = input
            }
          },
          label = { Text(stringResource(R.string.custom_interval_hint)) },
          isError = !isValid,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("custom_interval_input"),
        )
        if (!isValid) {
          Text(
            text = stringResource(R.string.custom_interval_error),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { parsed?.let(onSave) },
        enabled = isValid,
        modifier = Modifier.testTag("custom_interval_save_button"),
      ) {
        Text(text = stringResource(R.string.dialog_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.dialog_close))
      }
    },
  )
}

@Composable
private fun TimerReminderAlertDialog(
  onAcknowledgeDrink: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.size(56.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(14.dp),
        )
      }
    },
    title = {
      Text(
        text = stringResource(R.string.alert_dialog_title),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.alert_dialog_body),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
      )
    },
    confirmButton = {
      Button(
        onClick = onAcknowledgeDrink,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("alert_drink_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Filled.WaterDrop, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.alert_action_drink))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp).testTag("alert_dismiss_button"),
      ) {
        Text(text = stringResource(R.string.alert_action_dismiss))
      }
    },
  )
}
