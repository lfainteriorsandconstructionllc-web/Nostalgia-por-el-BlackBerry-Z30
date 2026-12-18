package com.lfa.bbz30.clock

import java.util.Locale

enum class ClockTab(val label: String) {
    ALARM("Alarm"),
    STOPWATCH("Stopwatch"),
    TIMER("Timer"),
    BEDSIDE("Bedside")
}

data class AlarmEntry(
    val id: String,
    val label: String,
    val hour24: Int,
    val minute: Int,
    val enabled: Boolean,
    val repeatDays: Set<Int> // 0 = Mon .. 6 = Sun
) {
    val isPm: Boolean get() = hour24 >= 12
    val hour12: Int
        get() {
            val h = hour24 % 12
            return if (h == 0) 12 else h
        }

    fun formattedTime(use24Hour: Boolean): String {
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, minute)
        } else {
            String.format(Locale.US, "%d:%02d", hour12, minute)
        }
    }

    fun periodLabel(): String = if (isPm) "PM" else "AM"

    fun repeatSummary(): String {
        return when {
            repeatDays.isEmpty() -> "Once"
            repeatDays.size == 7 -> "Every day"
            repeatDays == setOf(0, 1, 2, 3, 4) -> "Mon-Fri"
            repeatDays == setOf(5, 6) -> "Sat-Sun"
            else -> {
                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                repeatDays.sorted().joinToString(", ") { names[it] }
            }
        }
    }
}

data class StopwatchLap(
    val index: Int,
    val splitMillis: Long,
    val totalMillis: Long
)

data class TimerPreset(
    val label: String,
    val totalSeconds: Int
)

val DefaultTimerPresets = listOf(
    TimerPreset("1m", 60),
    TimerPreset("5m", 300),
    TimerPreset("10m", 600),
    TimerPreset("15m", 900),
    TimerPreset("30m", 1800)
)

val DefaultAlarms = listOf(
    AlarmEntry(
        id = "alarm-work",
        label = "Morning Briefing",
        hour24 = 6,
        minute = 30,
        enabled = true,
        repeatDays = setOf(0, 1, 2, 3, 4)
    ),
    AlarmEntry(
        id = "alarm-standup",
        label = "Site Departure",
        hour24 = 7,
        minute = 45,
        enabled = false,
        repeatDays = setOf(0, 1, 2, 3, 4)
    ),
    AlarmEntry(
        id = "alarm-weekend",
        label = "Weekend Wake",
        hour24 = 8,
        minute = 30,
        enabled = false,
        repeatDays = setOf(5, 6)
    )
)

fun formatStopwatchTime(millis: Long): String {
    val safe = millis.coerceAtLeast(0L)
    val totalCentis = safe / 10L
    val centis = (totalCentis % 100L).toInt()
    val totalSecs = totalCentis / 100L
    val secs = (totalSecs % 60L).toInt()
    val mins = (totalSecs / 60L).toInt()
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}

fun formatTimerCountdown(millis: Long): String {
    val safe = millis.coerceAtLeast(0L)
    val totalSecs = ((safe + 999L) / 1000L).toInt()
    val hours = totalSecs / 3600
    val mins = (totalSecs % 3600) / 60
    val secs = totalSecs % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
