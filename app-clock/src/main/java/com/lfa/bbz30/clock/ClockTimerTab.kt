package com.lfa.bbz30.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Button
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10Typography
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockTimerTab(
    totalDurationSeconds: Int,
    remainingMillis: Long,
    isRunning: Boolean,
    isFinished: Boolean,
    onSelectPreset: (Int) -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    isAlertPlaying: Boolean = false,
    onStopAlert: () -> Unit = {}
) {
    val totalMillis = (totalDurationSeconds * 1000L).coerceAtLeast(1000L)
    val progress = (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
    val ringAccent = when {
        isFinished -> BB10Colors.AlertRed
        remainingMillis in 1L..10_000L && isRunning -> BB10Colors.AmberAccent
        else -> BB10Colors.ElectricBlue
    }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isAlertPlaying) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF8E1C20), Color(0xFF5D1114))
                        )
                    )
                    .border(1.dp, BB10Colors.AlertRed, RoundedCornerShape(4.dp))
                    .clickable(onClick = onStopAlert)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TIMER COMPLETE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Audible alarm tone active",
                        fontSize = 11.sp,
                        color = Color(0xFFFFD0D2)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.AlertRed)
                        .border(1.dp, Color(0xFFFF8C8F), RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsOff,
                        contentDescription = "Stop Alert",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "STOP ALERT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Circular Countdown Ring
        Box(
            modifier = Modifier
                .size(236.dp)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minDim = minOf(size.width, size.height)
                val center = Offset(size.width / 2f, size.height / 2f)
                val ringRadius = minDim * 0.43f
                val strokeWidth = 10.dp.toPx()

                // Outer metallic bezel hairline
                drawCircle(
                    color = BB10Colors.MetallicBevel.copy(alpha = 0.45f),
                    radius = ringRadius + strokeWidth * 0.7f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // #22252C base track ring
                drawCircle(
                    color = Color(0xFF22252C),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = strokeWidth)
                )

                // AMOLED face
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A0C10), BB10Colors.CanvasBlack),
                        center = center,
                        radius = ringRadius - strokeWidth * 0.6f
                    ),
                    radius = ringRadius - strokeWidth * 0.6f,
                    center = center
                )

                // Subtle radial ticks inside timer ring
                val innerTickOuter = ringRadius - strokeWidth * 0.9f
                for (i in 0 until 24) {
                    val rad = (i * 15.0 - 90.0) * PI / 180.0
                    val len = if (i % 6 == 0) 8.dp.toPx() else 4.dp.toPx()
                    drawLine(
                        color = if (i % 6 == 0) BB10Colors.TextMuted else Color(0xFF2A2E37),
                        start = Offset(
                            center.x + (innerTickOuter * cos(rad)).toFloat(),
                            center.y + (innerTickOuter * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + ((innerTickOuter - len) * cos(rad)).toFloat(),
                            center.y + ((innerTickOuter - len) * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (i % 6 == 0) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Glowing countdown progress arc
                if (progress > 0f) {
                    val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                    val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
                    val sweep = 360f * progress

                    drawArc(
                        color = ringAccent.copy(alpha = 0.24f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringAccent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth * 0.62f, cap = StrokeCap.Round)
                    )

                    // Leading bright dot on arc tip
                    val tipRad = (-90.0 + sweep) * PI / 180.0
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(
                            center.x + (ringRadius * cos(tipRad)).toFloat(),
                            center.y + (ringRadius * sin(tipRad)).toFloat()
                        )
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        isFinished -> "TIME UP"
                        isRunning -> "COUNTING"
                        remainingMillis < totalMillis -> "PAUSED"
                        else -> "TIMER"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = ringAccent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatTimerCountdown(remainingMillis),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.0).sp,
                    color = if (isFinished) BB10Colors.AlertRed else BB10Colors.TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "SET ${formatTimerCountdown(totalMillis)}",
                    fontSize = 11.sp,
                    color = BB10Colors.TextSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Presets Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.SurfaceDark)
                .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "QUICK PRESETS",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DefaultTimerPresets.forEach { preset ->
                    val selected = totalDurationSeconds == preset.totalSeconds
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (selected) BB10Colors.ElectricBlueGlow else BB10Colors.CardSurface
                            )
                            .border(
                                1.dp,
                                if (selected) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { onSelectPreset(preset.totalSeconds) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = preset.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BB10Colors.ElectricBlue else BB10Colors.TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (selected) BB10Colors.ElectricBlue else Color.Transparent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            BB10Divider()
            Spacer(modifier = Modifier.height(10.dp))

            // Custom +/- Minute and Second steppers
            Text(
                text = "FINE ADJUSTMENT",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp,
                color = BB10Colors.TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TimerStepperButton(
                    label = "-1 MIN",
                    enabled = !isRunning,
                    onClick = { onAdjustSeconds(-60) },
                    modifier = Modifier.weight(1f)
                )
                TimerStepperButton(
                    label = "+1 MIN",
                    enabled = !isRunning,
                    onClick = { onAdjustSeconds(60) },
                    modifier = Modifier.weight(1f)
                )
                TimerStepperButton(
                    label = "-10 SEC",
                    enabled = !isRunning,
                    onClick = { onAdjustSeconds(-10) },
                    modifier = Modifier.weight(1f)
                )
                TimerStepperButton(
                    label = "+10 SEC",
                    enabled = !isRunning,
                    onClick = { onAdjustSeconds(10) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Start/Pause & Reset buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BB10Button(
                text = when {
                    isFinished -> "Restart"
                    isRunning -> "Pause"
                    remainingMillis < totalMillis -> "Resume"
                    else -> "Start Timer"
                },
                onClick = onStartPause,
                primary = !isRunning,
                modifier = Modifier.weight(1.4f)
            )
            BB10Button(
                text = "Reset",
                onClick = onReset,
                destructive = isFinished,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TimerStepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (enabled) BB10Colors.CardSurfaceHigh else BB10Colors.CardSurface.copy(alpha = 0.5f))
            .border(
                1.dp,
                if (enabled) BB10Colors.MetallicBevel else BB10Colors.HairlineDivider,
                RoundedCornerShape(3.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) BB10Colors.TextPrimary else BB10Colors.TextMuted
        )
    }
}
