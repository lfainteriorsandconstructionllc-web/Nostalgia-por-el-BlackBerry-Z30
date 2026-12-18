package com.lfa.bbz30.clock

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Calendar

@Composable
fun ClockAlarmTab(
    currentTime: LocalTime,
    alarms: List<AlarmEntry>,
    selectedAlarmId: String,
    use24Hour: Boolean,
    onSelectAlarm: (String) -> Unit,
    onUpdateAlarmTime: (id: String, hour24: Int, minute: Int) -> Unit,
    onToggleAlarmEnabled: (String) -> Unit,
    onToggleRepeatDay: (id: String, dayIndex: Int) -> Unit,
    onToggleUse24Hour: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeAlarm = alarms.firstOrNull { it.id == selectedAlarmId } ?: alarms.first()
    val scrollState = rememberScrollState()
    var systemAlarmStatus by remember { mutableStateOf<String?>(null) }
    var statusTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusTick) {
        if (statusTick > 0) {
            delay(2200L)
            systemAlarmStatus = null
        }
    }

    fun launchSystemAlarm(alarm: AlarmEntry) {
        val result = runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, alarm.hour24)
                putExtra(AlarmClock.EXTRA_MINUTES, alarm.minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, alarm.label)
                if (alarm.repeatDays.isNotEmpty()) {
                    val calDays = ArrayList<Int>(
                        alarm.repeatDays.sorted().map { dayIdx ->
                            when (dayIdx) {
                                0 -> Calendar.MONDAY
                                1 -> Calendar.TUESDAY
                                2 -> Calendar.WEDNESDAY
                                3 -> Calendar.THURSDAY
                                4 -> Calendar.FRIDAY
                                5 -> Calendar.SATURDAY
                                else -> Calendar.SUNDAY
                            }
                        }
                    )
                    putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, calDays)
                }
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        systemAlarmStatus = if (result.isSuccess) {
            "SENT TO SYSTEM CLOCK"
        } else {
            "NO SYSTEM ALARM HANDLER"
        }
        statusTick++
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Dial prompt + format toggle row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "DRAG RING TO SET ALARM",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BB10SmallToggleChip(
                    text = if (use24Hour) "24H" else "12H",
                    active = true,
                    onClick = onToggleUse24Hour
                )
                if (!use24Hour) {
                    BB10SmallToggleChip(
                        text = activeAlarm.periodLabel(),
                        active = activeAlarm.isPm,
                        onClick = {
                            val toggledHour = (activeAlarm.hour24 + 12) % 24
                            onUpdateAlarmTime(activeAlarm.id, toggledHour, activeAlarm.minute)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Iconic BB10 Draggable Circular Alarm Dial
        BB10CircularAlarmDial(
            currentTime = currentTime,
            alarm = activeAlarm,
            use24Hour = use24Hour,
            onAlarmTimeChange = { h, m -> onUpdateAlarmTime(activeAlarm.id, h, m) },
            onToggleAmPm = {
                val toggledHour = (activeAlarm.hour24 + 12) % 24
                onUpdateAlarmTime(activeAlarm.id, toggledHour, activeAlarm.minute)
            },
            modifier = Modifier.size(248.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Active Alarm Control Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.CardSurface)
                .border(
                    width = 1.dp,
                    color = if (activeAlarm.enabled) BB10Colors.ElectricBlue.copy(alpha = 0.55f)
                    else BB10Colors.HairlineDivider,
                    shape = RoundedCornerShape(4.dp)
                )
        ) {
            // Top blue accent bar when active
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        if (activeAlarm.enabled) BB10Colors.ElectricBlue
                        else BB10Colors.HairlineDivider
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (activeAlarm.enabled) Icons.Filled.Alarm else Icons.Filled.AlarmOff,
                            contentDescription = null,
                            tint = if (activeAlarm.enabled) BB10Colors.ElectricBlue else BB10Colors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activeAlarm.label,
                            style = BB10Typography.BodyPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (use24Hour) activeAlarm.formattedTime(true)
                            else "${activeAlarm.formattedTime(false)} ${activeAlarm.periodLabel()}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (activeAlarm.enabled) BB10Colors.TextPrimary else BB10Colors.TextSecondary,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = activeAlarm.repeatSummary(),
                            style = BB10Typography.BodySecondary,
                            color = if (activeAlarm.enabled) BB10Colors.ElectricBlue else BB10Colors.TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                BB10IndustrialSwitch(
                    checked = activeAlarm.enabled,
                    onCheckedChange = { onToggleAlarmEnabled(activeAlarm.id) }
                )
            }

            BB10Divider()

            // Fine minute nudge & repeat day toggles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "REPEAT SCHEDULE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = BB10Colors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BB10SmallToggleChip(
                            text = "-1m",
                            active = false,
                            onClick = {
                                val total = (activeAlarm.hour24 * 60 + activeAlarm.minute + 1439) % 1440
                                onUpdateAlarmTime(activeAlarm.id, total / 60, total % 60)
                            }
                        )
                        BB10SmallToggleChip(
                            text = "+1m",
                            active = false,
                            onClick = {
                                val total = (activeAlarm.hour24 * 60 + activeAlarm.minute + 1) % 1440
                                onUpdateAlarmTime(activeAlarm.id, total / 60, total % 60)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLetters.forEachIndexed { idx, letter ->
                        val selected = idx in activeAlarm.repeatDays
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (selected) BB10Colors.ElectricBlueGlow else BB10Colors.CardSurface
                                )
                                .border(
                                    1.dp,
                                    if (selected) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { onToggleRepeatDay(activeAlarm.id, idx) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = letter,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) BB10Colors.ElectricBlue else BB10Colors.TextSecondary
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

                Spacer(modifier = Modifier.height(10.dp))
                BB10Divider()
                Spacer(modifier = Modifier.height(10.dp))

                // Real Android System Alarm Integration (AlarmClock.ACTION_SET_ALARM)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E2938), Color(0xFF071923))
                            )
                        )
                        .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
                        .clickable { launchSystemAlarm(activeAlarm) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AlarmAdd,
                        contentDescription = "Set System Alarm",
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = systemAlarmStatus ?: "SET SYSTEM ALARM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = if (systemAlarmStatus != null) BB10Colors.StatusGreen else BB10Colors.ElectricBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Saved Alarms quick selector list
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.SurfaceDark)
                .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.SurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ALL ALARMS",
                    style = BB10Typography.SectionHeader,
                    fontSize = 10.sp
                )
            }
            BB10Divider()
            alarms.forEachIndexed { index, entry ->
                val isSelected = entry.id == activeAlarm.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) Color(0xFF151920) else BB10Colors.SurfaceDark)
                        .clickable { onSelectAlarm(entry.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .background(
                                if (isSelected) BB10Colors.ElectricBlue
                                else if (entry.enabled) BB10Colors.ElectricBlue.copy(alpha = 0.4f)
                                else BB10Colors.HairlineDivider
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (use24Hour) entry.formattedTime(true)
                            else "${entry.formattedTime(false)} ${entry.periodLabel()}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.enabled) BB10Colors.TextPrimary else BB10Colors.TextMuted,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "${entry.label} · ${entry.repeatSummary()}",
                            style = BB10Typography.BodySecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BB10IndustrialSwitch(
                        checked = entry.enabled,
                        onCheckedChange = { onToggleAlarmEnabled(entry.id) }
                    )
                }
                if (index < alarms.lastIndex) {
                    BB10Divider()
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun BB10IndustrialSwitch(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackShape = RoundedCornerShape(3.dp)
    Row(
        modifier = modifier
            .width(56.dp)
            .height(28.dp)
            .clip(trackShape)
            .background(if (checked) Color(0xFF0A2430) else Color(0xFF131418))
            .border(
                width = 1.dp,
                color = if (checked) BB10Colors.ElectricBlue else BB10Colors.MetallicBevel,
                shape = trackShape
            )
            .clickable(onClick = onCheckedChange)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!checked) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF3A3E48), Color(0xFF23262E)))
                    )
                    .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(10.dp)
                        .background(BB10Colors.TextMuted)
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OFF",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = BB10Colors.TextMuted
                )
            }
        } else {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ON",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = BB10Colors.ElectricBlue
                )
            }
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
                    )
                    .border(1.dp, Color(0xFF66DBFF), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(10.dp)
                        .background(Color.Black.copy(alpha = 0.7f))
                )
            }
        }
    }
}

@Composable
private fun BB10SmallToggleChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) BB10Colors.ElectricBlueGlow else BB10Colors.CardSurfaceHigh)
            .border(
                1.dp,
                if (active) BB10Colors.ElectricBlue else BB10Colors.MetallicBevel,
                RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) BB10Colors.ElectricBlue else BB10Colors.TextPrimary
        )
    }
}
