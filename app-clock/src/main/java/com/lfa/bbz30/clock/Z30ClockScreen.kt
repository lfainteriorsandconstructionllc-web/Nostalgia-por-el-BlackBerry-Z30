package com.lfa.bbz30.clock

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10TopHeader
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun Z30ClockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(ClockTab.ALARM) }
    var previousNonBedsideTab by remember { mutableStateOf(ClockTab.ALARM) }

    // Live wall clock state
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var use24Hour by remember { mutableStateOf(Z30ClockStorage.loadUse24Hour(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            currentDate = LocalDate.now()
            delay(100L)
        }
    }

    // Persistent alarm state (z30_clock_prefs)
    var alarms by remember { mutableStateOf(Z30ClockStorage.loadAlarms(context)) }
    var selectedAlarmId by remember {
        mutableStateOf(
            Z30ClockStorage.loadSelectedAlarmId(
                context,
                alarms.firstOrNull()?.id ?: DefaultAlarms.first().id
            )
        )
    }

    fun updateAlarms(transform: (List<AlarmEntry>) -> List<AlarmEntry>) {
        val next = transform(alarms)
        alarms = next
        Z30ClockStorage.saveAlarms(context, next)
    }

    // Stopwatch state (drift-free monotonic clock)
    var swRunning by remember { mutableStateOf(false) }
    var swAccumulatedMs by remember { mutableLongStateOf(0L) }
    var swStartRealtimeMs by remember { mutableLongStateOf(0L) }
    var swDisplayMs by remember { mutableLongStateOf(0L) }
    var swLaps by remember { mutableStateOf<List<StopwatchLap>>(emptyList()) }

    LaunchedEffect(swRunning) {
        if (swRunning) {
            swStartRealtimeMs = SystemClock.elapsedRealtime()
            while (swRunning) {
                swDisplayMs = swAccumulatedMs + (SystemClock.elapsedRealtime() - swStartRealtimeMs)
                delay(25L)
            }
        }
    }

    // Timer state (drift-free monotonic countdown)
    var timerTotalSeconds by remember { mutableIntStateOf(300) } // Default 5m
    var timerRemainingMs by remember { mutableLongStateOf(300_000L) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerFinished by remember { mutableStateOf(false) }
    var timerAlertPlaying by remember { mutableStateOf(false) }
    var timerEndRealtimeMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(timerRunning) {
        if (timerRunning) {
            timerEndRealtimeMs = SystemClock.elapsedRealtime() + timerRemainingMs
            while (timerRunning) {
                val left = (timerEndRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                timerRemainingMs = left
                if (left == 0L) {
                    timerRunning = false
                    timerFinished = true
                    timerAlertPlaying = true
                    break
                }
                delay(50L)
            }
        }
    }

    // Real audible ToneGenerator alert on STREAM_ALARM when countdown hits 00:00
    LaunchedEffect(timerAlertPlaying) {
        if (!timerAlertPlaying) return@LaunchedEffect
        val toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_ALARM, 90)
        }.getOrNull() ?: return@LaunchedEffect
        try {
            while (timerAlertPlaying) {
                runCatching {
                    toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 550)
                }
                delay(1050L)
            }
        } finally {
            runCatching { toneGenerator.stopTone() }
            runCatching { toneGenerator.release() }
        }
    }

    // Bedside Mode takes over full AMOLED screen
    if (activeTab == ClockTab.BEDSIDE) {
        val nextEnabledAlarm = alarms.firstOrNull { it.enabled }
        ClockBedsideScreen(
            currentTime = currentTime,
            currentDate = currentDate,
            nextAlarm = nextEnabledAlarm,
            use24Hour = use24Hour,
            onExitBedside = { activeTab = previousNonBedsideTab }
        )
        return
    }

    val headerSubtitle = when (activeTab) {
        ClockTab.ALARM -> {
            val enabledCount = alarms.count { it.enabled }
            if (enabledCount == 0) "No active alarms"
            else "$enabledCount active alarm${if (enabledCount > 1) "s" else ""}"
        }
        ClockTab.STOPWATCH -> if (swRunning) "Running · ${swLaps.size} laps" else "${swLaps.size} recorded laps"
        ClockTab.TIMER -> if (timerRunning) "Countdown active" else "Preset & custom countdown"
        ClockTab.BEDSIDE -> "Night mode"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        BB10TopHeader(
            title = "Clock · ${activeTab.label}",
            subtitle = headerSubtitle,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.CardSurfaceHigh)
                        .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(3.dp))
                        .clickable {
                            previousNonBedsideTab = activeTab
                            activeTab = ClockTab.BEDSIDE
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "NIGHT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.ElectricBlue
                    )
                }
            }
        )

        if (timerAlertPlaying && activeTab != ClockTab.TIMER) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF7A171B))
                    .clickable { timerAlertPlaying = false }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "TIMER COMPLETE · ALERT ACTIVE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.AlertRed)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsOff,
                        contentDescription = "Stop Alert",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "STOP ALERT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            BB10Divider(color = BB10Colors.AlertRed)
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                ClockTab.ALARM -> {
                    ClockAlarmTab(
                        currentTime = currentTime,
                        alarms = alarms,
                        selectedAlarmId = selectedAlarmId,
                        use24Hour = use24Hour,
                        onSelectAlarm = { id ->
                            selectedAlarmId = id
                            Z30ClockStorage.saveSelectedAlarmId(context, id)
                        },
                        onUpdateAlarmTime = { id, h24, min ->
                            updateAlarms { list ->
                                list.map { entry ->
                                    if (entry.id == id) entry.copy(hour24 = h24, minute = min, enabled = true)
                                    else entry
                                }
                            }
                        },
                        onToggleAlarmEnabled = { id ->
                            updateAlarms { list ->
                                list.map { entry ->
                                    if (entry.id == id) entry.copy(enabled = !entry.enabled)
                                    else entry
                                }
                            }
                        },
                        onToggleRepeatDay = { id, day ->
                            updateAlarms { list ->
                                list.map { entry ->
                                    if (entry.id == id) {
                                        val nextDays = if (day in entry.repeatDays) {
                                            entry.repeatDays - day
                                        } else {
                                            entry.repeatDays + day
                                        }
                                        entry.copy(repeatDays = nextDays)
                                    } else entry
                                }
                            }
                        },
                        onToggleUse24Hour = {
                            val next = !use24Hour
                            use24Hour = next
                            Z30ClockStorage.saveUse24Hour(context, next)
                        }
                    )
                }

                ClockTab.STOPWATCH -> {
                    ClockStopwatchTab(
                        elapsedMillis = swDisplayMs,
                        isRunning = swRunning,
                        laps = swLaps,
                        onStartPause = {
                            if (swRunning) {
                                swAccumulatedMs += (SystemClock.elapsedRealtime() - swStartRealtimeMs)
                                swDisplayMs = swAccumulatedMs
                                swRunning = false
                            } else {
                                swRunning = true
                            }
                        },
                        onLap = {
                            val nowTotal = swDisplayMs
                            val prevTotal = swLaps.firstOrNull()?.totalMillis ?: 0L
                            val nextLap = StopwatchLap(
                                index = swLaps.size + 1,
                                splitMillis = (nowTotal - prevTotal).coerceAtLeast(0L),
                                totalMillis = nowTotal
                            )
                            swLaps = listOf(nextLap) + swLaps
                        },
                        onReset = {
                            swRunning = false
                            swAccumulatedMs = 0L
                            swDisplayMs = 0L
                            swLaps = emptyList()
                        }
                    )
                }

                ClockTab.TIMER -> {
                    ClockTimerTab(
                        totalDurationSeconds = timerTotalSeconds,
                        remainingMillis = timerRemainingMs,
                        isRunning = timerRunning,
                        isFinished = timerFinished,
                        isAlertPlaying = timerAlertPlaying,
                        onStopAlert = { timerAlertPlaying = false },
                        onSelectPreset = { secs ->
                            timerRunning = false
                            timerFinished = false
                            timerAlertPlaying = false
                            timerTotalSeconds = secs
                            timerRemainingMs = secs * 1000L
                        },
                        onAdjustSeconds = { deltaSecs ->
                            if (!timerRunning) {
                                val nextSecs = (timerTotalSeconds + deltaSecs).coerceIn(10, 5999)
                                timerTotalSeconds = nextSecs
                                timerRemainingMs = nextSecs * 1000L
                                timerFinished = false
                                timerAlertPlaying = false
                            }
                        },
                        onStartPause = {
                            when {
                                timerFinished -> {
                                    timerFinished = false
                                    timerAlertPlaying = false
                                    timerRemainingMs = timerTotalSeconds * 1000L
                                    timerRunning = true
                                }
                                timerRunning -> {
                                    timerRunning = false
                                }
                                else -> {
                                    timerAlertPlaying = false
                                    if (timerRemainingMs <= 0L) {
                                        timerRemainingMs = timerTotalSeconds * 1000L
                                    }
                                    timerRunning = true
                                }
                            }
                        },
                        onReset = {
                            timerRunning = false
                            timerFinished = false
                            timerAlertPlaying = false
                            timerRemainingMs = timerTotalSeconds * 1000L
                        }
                    )
                }

                ClockTab.BEDSIDE -> Unit
            }
        }

        BB10ActionBar(
            onBack = onBack,
            actions = listOf(
                BB10ActionItem(
                    label = ClockTab.ALARM.label,
                    icon = Icons.Filled.Alarm,
                    selected = activeTab == ClockTab.ALARM,
                    onClick = {
                        activeTab = ClockTab.ALARM
                        previousNonBedsideTab = ClockTab.ALARM
                    }
                ),
                BB10ActionItem(
                    label = ClockTab.STOPWATCH.label,
                    icon = Icons.Filled.Timer,
                    selected = activeTab == ClockTab.STOPWATCH,
                    onClick = {
                        activeTab = ClockTab.STOPWATCH
                        previousNonBedsideTab = ClockTab.STOPWATCH
                    }
                ),
                BB10ActionItem(
                    label = ClockTab.TIMER.label,
                    icon = Icons.Filled.HourglassBottom,
                    selected = activeTab == ClockTab.TIMER,
                    onClick = {
                        activeTab = ClockTab.TIMER
                        previousNonBedsideTab = ClockTab.TIMER
                    }
                ),
                BB10ActionItem(
                    label = ClockTab.BEDSIDE.label,
                    icon = Icons.Filled.NightsStay,
                    selected = false,
                    onClick = {
                        previousNonBedsideTab = activeTab
                        activeTab = ClockTab.BEDSIDE
                    }
                )
            )
        )
    }
}
