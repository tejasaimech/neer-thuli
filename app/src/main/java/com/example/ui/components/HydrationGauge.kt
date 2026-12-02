package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WaveDeep
import com.example.ui.theme.WaveLight
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HydrationGauge(
  glassesCount: Int,
  dailyGoal: Int,
  totalMl: Int,
  goalMl: Int,
  progressFraction: Float,
  progressPercent: Int,
  modifier: Modifier = Modifier,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progressFraction.coerceIn(0f, 1f),
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
      label = "waterLevelProgress",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
  val wavePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2800, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "wavePhase",
    )

  val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
  val primaryColor = if (progressFraction >= 1f) SuccessMint else MaterialTheme.colorScheme.primary
  val waveTopColor = if (progressFraction >= 1f) Color(0xFF34D399) else WaveLight
  val waveBottomColor = if (progressFraction >= 1f) SuccessMint else WaveDeep
  val innerCircleColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)

  Box(
    modifier = modifier.size(216.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val strokeWidth = 14.dp.toPx()
      val outerPadding = strokeWidth / 2f + 4.dp.toPx()
      val arcSize = Size(size.width - outerPadding * 2f, size.height - outerPadding * 2f)
      val arcTopLeft = Offset(outerPadding, outerPadding)

      // Outer background ring
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Inner water wave circle
      val innerRadius = (arcSize.width / 2f) - strokeWidth * 0.75f
      val center = Offset(size.width / 2f, size.height / 2f)
      val circlePath =
        Path().apply {
          addOval(
            androidx.compose.ui.geometry.Rect(
              left = center.x - innerRadius,
              top = center.y - innerRadius,
              right = center.x + innerRadius,
              bottom = center.y + innerRadius,
            )
          )
        }

      drawCircle(color = innerCircleColor, radius = innerRadius, center = center)

      if (animatedProgress > 0.005f) {
        clipPath(circlePath) {
          val diameter = innerRadius * 2f
          val baseWaterY = (center.y + innerRadius) - (diameter * animatedProgress)
          val amplitude = (6.dp.toPx() * (1f - animatedProgress * 0.4f)).coerceAtLeast(2.dp.toPx())

          // Back gentle wave
          val backWavePath =
            Path().apply {
              moveTo(center.x - innerRadius, center.y + innerRadius)
              var x = center.x - innerRadius
              val step = 6f
              while (x <= center.x + innerRadius + step) {
                val relX = (x - (center.x - innerRadius)) / diameter
                val y =
                  baseWaterY +
                    sin((relX * 2.4f * PI + wavePhase + 1.4f).toDouble()).toFloat() * amplitude
                lineTo(x, y)
                x += step
              }
              lineTo(center.x + innerRadius, center.y + innerRadius)
              close()
            }
          drawPath(path = backWavePath, color = waveTopColor.copy(alpha = 0.45f))

          // Front primary wave
          val frontWavePath =
            Path().apply {
              moveTo(center.x - innerRadius, center.y + innerRadius)
              var x = center.x - innerRadius
              val step = 6f
              while (x <= center.x + innerRadius + step) {
                val relX = (x - (center.x - innerRadius)) / diameter
                val y =
                  baseWaterY +
                    sin((relX * 2.1f * PI - wavePhase).toDouble()).toFloat() * amplitude
                lineTo(x, y)
                x += step
              }
              lineTo(center.x + innerRadius, center.y + innerRadius)
              close()
            }
          drawPath(
            path = frontWavePath,
            brush =
              Brush.verticalGradient(
                colors = listOf(waveTopColor.copy(alpha = 0.8f), waveBottomColor.copy(alpha = 0.9f)),
                startY = baseWaterY,
                endY = center.y + innerRadius,
              ),
          )
        }
      }

      // Active progress arc
      drawArc(
        color = primaryColor,
        startAngle = -90f,
        sweepAngle = 360f * animatedProgress,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }

    // Center readout pill for crystal-clear legibility at any wave level
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier =
        Modifier.clip(RoundedCornerShape(20.dp))
          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
          .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      Text(
        text = "$glassesCount / $dailyGoal",
        style = MaterialTheme.typography.displaySmall.copy(fontFamily = PlusJakartaSansFamily),
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = stringResource(R.string.glasses_format, glassesCount, dailyGoal).substringAfter("$dailyGoal "),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = stringResource(R.string.ml_format, totalMl, goalMl),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = stringResource(R.string.percent_format, progressPercent),
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = PlusJakartaSansFamily),
        fontWeight = FontWeight.Bold,
        color = primaryColor,
      )
    }
  }
}
