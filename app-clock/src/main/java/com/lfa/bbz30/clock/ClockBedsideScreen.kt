package com.lfa.bbz30.clock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private tailrec fun Context.findBedsideActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBedsideActivity()
    else -> null
}

/**
 * BlackBerry 10 Bedside Mode (Night Mode) — pure #000000 AMOLED screen with
 * dimmed minimal digital clock, date, next alarm badge, and tap-anywhere exit.
 */
@Composable
fun ClockBedsideScreen(
    currentTime: LocalTime,
    currentDate: LocalDate,
    nextAlarm: AlarmEntry?,
    use24Hour: Boolean,
    onExitBedside: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = runCatching { context.findBedsideActivity() }.getOrNull()
        val previousBrightness = runCatching {
            activity?.window?.attributes?.screenBrightness
        }.getOrNull() ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

        runCatching {
            activity?.window?.let { window ->
                val params = window.attributes
                params.screenBrightness = 0.04f
                window.attributes = params
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        onDispose {
            runCatching {
                activity?.window?.let { window ->
                    val params = window.attributes
                    params.screenBrightness = previousBrightness
                    window.attributes = params
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
    }

    val dimmedClockColor = Color(0xFF7D93A3)
    val dimmedAccent = BB10Colors.ElectricBlue.copy(alpha = 0.52f)
    val dimmedMuted = Color(0xFF3E4852)

    val timeMain = if (use24Hour) {
        String.format(Locale.US, "%02d:%02d", currentTime.hour, currentTime.minute)
    } else {
        val h = currentTime.hour % 12
        val h12 = if (h == 0) 12 else h
        String.format(Locale.US, "%d:%02d", h12, currentTime.minute)
    }
    val period = if (currentTime.hour >= 12) "PM" else "AM"
    val dateFormatted = currentDate
        .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        .uppercase(Locale.US)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExitBedside
            )
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        // Subtle top Bedside indicator
        Row(
            modifier = Modifier.align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.NightsStay,
                contentDescription = null,
                tint = dimmedAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "BEDSIDE MODE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.0.sp,
                color = dimmedMuted
            )
        }

        // Center dimmed AMOLED clock & next alarm badge
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeMain,
                    fontSize = 76.sp,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = (-2.0).sp,
                    color = dimmedClockColor,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                if (!use24Hour) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = period,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = dimmedAccent,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = dateFormatted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp,
                color = dimmedMuted
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Next alarm badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF090C10))
                    .border(1.dp, Color(0xFF1A222B), RoundedCornerShape(3.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = if (nextAlarm != null) dimmedAccent else dimmedMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (nextAlarm != null) {
                        val t = if (use24Hour) nextAlarm.formattedTime(true)
                        else "${nextAlarm.formattedTime(false)} ${nextAlarm.periodLabel()}"
                        "NEXT ALARM  $t · ${nextAlarm.label.uppercase(Locale.US)}"
                    } else {
                        "NO ACTIVE ALARMS"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    color = if (nextAlarm != null) dimmedClockColor else dimmedMuted,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Bottom exit prompt
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(2.dp)
                    .background(Color(0xFF1B232B))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap anywhere to exit Bedside Mode",
                fontSize = 12.sp,
                color = dimmedMuted,
                letterSpacing = 0.4.sp
            )
        }
    }
}
