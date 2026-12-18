package com.lfa.bbz30.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Button
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10Typography

@Composable
fun ClockStopwatchTab(
    elapsedMillis: Long,
    isRunning: Boolean,
    laps: List<StopwatchLap>,
    onStartPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lastLapTotal = laps.firstOrNull()?.totalMillis ?: 0L
    val currentLapSplit = (elapsedMillis - lastLapTotal).coerceAtLeast(0L)
    val fastestSplit = if (laps.size >= 2) laps.minOfOrNull { it.splitMillis } else null
    val slowestSplit = if (laps.size >= 2) laps.maxOfOrNull { it.splitMillis } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        // Hero AMOLED digital readout panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF07080A))
                .padding(horizontal = 16.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    isRunning -> "STOPWATCH RUNNING"
                    elapsedMillis > 0L -> "PAUSED"
                    else -> "READY"
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = when {
                    isRunning -> BB10Colors.ElectricBlue
                    elapsedMillis > 0L -> BB10Colors.AmberAccent
                    else -> BB10Colors.TextMuted
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatStopwatchTime(elapsedMillis),
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1.5).sp,
                color = BB10Colors.TextPrimary,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "CURRENT LAP  ${formatStopwatchTime(currentLapSplit)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (elapsedMillis > 0L) BB10Colors.ElectricBlue else BB10Colors.TextMuted,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Subtle live second sweep bar
            val secFraction = ((elapsedMillis % 60_000L) / 60_000f).coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            ) {
                drawLine(
                    color = BB10Colors.CardSurfaceHigh,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = size.height
                )
                if (secFraction > 0f) {
                    drawLine(
                        color = BB10Colors.ElectricBlue,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width * secFraction, size.height / 2f),
                        strokeWidth = size.height
                    )
                }
            }
        }

        BB10Divider()

        // Industrial rectangular BB10 controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BB10Button(
                text = if (isRunning) "Pause" else if (elapsedMillis > 0L) "Resume" else "Start",
                onClick = onStartPause,
                primary = !isRunning,
                modifier = Modifier.weight(1.3f)
            )
            BB10Button(
                text = "Lap",
                onClick = { if (isRunning) onLap() },
                modifier = Modifier.weight(1f)
            )
            BB10Button(
                text = "Reset",
                onClick = onReset,
                destructive = !isRunning && elapsedMillis > 0L,
                modifier = Modifier.weight(1f)
            )
        }

        BB10Divider()

        // Lap list header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceDark)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LAP",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp,
                modifier = Modifier.width(52.dp)
            )
            Text(
                text = "SPLIT TIME",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "TOTAL",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp
            )
        }
        BB10Divider()

        if (laps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(BB10Colors.SurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NO LAPS RECORDED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = BB10Colors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap Start, then Lap to record split intervals",
                        style = BB10Typography.BodySecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(BB10Colors.SurfaceDark)
            ) {
                items(laps, key = { it.index }) { lap ->
                    val tagColor = when (lap.splitMillis) {
                        fastestSplit -> BB10Colors.StatusGreen
                        slowestSplit -> BB10Colors.AlertRed
                        else -> BB10Colors.TextPrimary
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BB10Colors.CardSurface)
                                    .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(2.dp))
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${lap.index}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BB10Colors.ElectricBlue,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = formatStopwatchTime(lap.splitMillis),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tagColor,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatStopwatchTime(lap.totalMillis),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = BB10Colors.TextSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        BB10Divider()
                    }
                }
            }
        }
    }
}
