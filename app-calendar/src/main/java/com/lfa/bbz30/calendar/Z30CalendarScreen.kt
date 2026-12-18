package com.lfa.bbz30.calendar

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10LightTextField
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val TimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val MonthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val FullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
private val ShortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val WeekDayShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

private fun launchConferenceDialIn(context: Context, dialInNumber: String) {
    val cleaned = dialInNumber.trim()
    if (cleaned.isEmpty()) return
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun shareCalendarEvent(context: Context, event: CalendarEvent) {
    val summary = buildString {
        appendLine(event.title)
        appendLine("Date: ${event.date.format(FullDateFormatter)}")
        appendLine("Time: ${event.startTime.format(TimeFormatter)} – ${event.endTime.format(TimeFormatter)}")
        if (event.location.isNotBlank()) {
            appendLine("Location: ${event.location}")
        }
        if (event.dialInNumber.isNotBlank()) {
            appendLine("Conference Dial-In: ${event.dialInNumber}")
        }
        if (event.notes.isNotBlank()) {
            appendLine()
            appendLine(event.notes)
        }
    }.trim()
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Calendar Event: ${event.title}")
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Event").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

@Composable
fun Z30CalendarScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val events = remember {
        mutableStateListOf<CalendarEvent>().apply {
            addAll(CalendarStorage.loadEvents(context, today))
        }
    }

    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var selectedDate by remember { mutableStateOf(today) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var agendaFilter by remember { mutableStateOf<EventCategory?>(null) }
    var showNewEventSheet by remember { mutableStateOf(false) }
    var selectedEventDetail by remember { mutableStateOf<CalendarEvent?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var meetingModeEnabled by remember { mutableStateOf(CalendarStorage.loadMeetingMode(context)) }

    fun toggleMeetingMode() {
        val next = !meetingModeEnabled
        meetingModeEnabled = next
        CalendarStorage.saveMeetingMode(context, next)
    }

    val headerSubtitle = remember(viewMode, selectedDate, displayedMonth) {
        when (viewMode) {
            CalendarViewMode.MONTH -> displayedMonth.format(MonthYearFormatter).uppercase(Locale.US)
            CalendarViewMode.WEEK -> {
                val startOfWeek = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                val endOfWeek = startOfWeek.plusDays(6)
                "${startOfWeek.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} – ${endOfWeek.format(ShortDateFormatter)}"
            }
            CalendarViewMode.AGENDA -> "UPCOMING SCHEDULE · ${events.size} EVENTS"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BB10TopHeader(
                title = "Calendar",
                subtitle = headerSubtitle,
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Iconic BB10.3 Meeting Mode toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (meetingModeEnabled) BB10Colors.ElectricBlue else BB10Colors.CardSurfaceHigh
                                )
                                .border(
                                    1.dp,
                                    if (meetingModeEnabled) Color(0xFF66DBFF) else BB10Colors.HairlineDivider,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { toggleMeetingMode() }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = "Meeting Mode",
                                tint = if (meetingModeEnabled) Color.White else BB10Colors.TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (meetingModeEnabled) "MEETING" else "SILENT",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = if (meetingModeEnabled) Color.White else BB10Colors.TextSecondary
                            )
                        }
                        if (selectedDate != today || displayedMonth != YearMonth.from(today)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(BB10Colors.CardSurfaceHigh)
                                    .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                    .clickable {
                                        selectedDate = today
                                        displayedMonth = YearMonth.from(today)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "TODAY",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = BB10Colors.ElectricBlue
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(BB10Colors.CardSurface)
                                .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = today.dayOfMonth.toString().padStart(2, '0'),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BB10Colors.TextPrimary
                            )
                        }
                    }
                }
            )

            // Active BB10.3 Meeting Mode Status Banner
            if (meetingModeEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BB10Colors.ElectricBlue)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MEETING MODE · SILENT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x33000000))
                            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(2.dp))
                            .clickable { toggleMeetingMode() }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "OFF",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = Color.White
                        )
                    }
                }
                BB10Divider(color = BB10Colors.ElectricBluePressed)
            }

            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
            ) {
                val isWideHorizontal = maxWidth >= 580.dp
                when (viewMode) {
                    CalendarViewMode.MONTH -> {
                        if (isWideHorizontal) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                                    MonthCalendarContent(
                                        today = today,
                                        displayedMonth = displayedMonth,
                                        selectedDate = selectedDate,
                                        events = events,
                                        onSelectDate = { date ->
                                            selectedDate = date
                                            displayedMonth = YearMonth.from(date)
                                        },
                                        onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                                        onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                                        onEventClick = { selectedEventDetail = it },
                                        onJoinNow = { launchConferenceDialIn(context, it.dialInNumber) },
                                        onAddEvent = { showNewEventSheet = true }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(BB10Colors.LightDivider)
                                )
                                Box(modifier = Modifier.weight(0.46f).fillMaxHeight()) {
                                    AgendaCalendarContent(
                                        today = today,
                                        events = events,
                                        selectedFilter = agendaFilter,
                                        onFilterChange = { agendaFilter = it },
                                        onEventClick = { selectedEventDetail = it },
                                        onJoinNow = { launchConferenceDialIn(context, it.dialInNumber) },
                                        onAddEvent = { showNewEventSheet = true }
                                    )
                                }
                            }
                        } else {
                            MonthCalendarContent(
                                today = today,
                                displayedMonth = displayedMonth,
                                selectedDate = selectedDate,
                                events = events,
                                onSelectDate = { date ->
                                    selectedDate = date
                                    displayedMonth = YearMonth.from(date)
                                },
                                onPrevMonth = {
                                    displayedMonth = displayedMonth.minusMonths(1)
                                },
                                onNextMonth = {
                                    displayedMonth = displayedMonth.plusMonths(1)
                                },
                                onEventClick = { selectedEventDetail = it },
                                onJoinNow = { launchConferenceDialIn(context, it.dialInNumber) },
                                onAddEvent = { showNewEventSheet = true }
                            )
                        }
                    }

                    CalendarViewMode.WEEK -> {
                        WeekCalendarContent(
                            today = today,
                            selectedDate = selectedDate,
                            events = events,
                            onSelectDate = { date ->
                                selectedDate = date
                                displayedMonth = YearMonth.from(date)
                            },
                            onPrevWeek = {
                                val next = selectedDate.minusWeeks(1)
                                selectedDate = next
                                displayedMonth = YearMonth.from(next)
                            },
                            onNextWeek = {
                                val next = selectedDate.plusWeeks(1)
                                selectedDate = next
                                displayedMonth = YearMonth.from(next)
                            },
                            onEventClick = { selectedEventDetail = it }
                        )
                    }

                    CalendarViewMode.AGENDA -> {
                        AgendaCalendarContent(
                            today = today,
                            events = events,
                            selectedFilter = agendaFilter,
                            onFilterChange = { agendaFilter = it },
                            onEventClick = { selectedEventDetail = it },
                            onJoinNow = { launchConferenceDialIn(context, it.dialInNumber) },
                            onAddEvent = { showNewEventSheet = true }
                        )
                    }
                }
            }

            BB10ActionBar(
                onBack = {
                    when {
                        showNewEventSheet -> showNewEventSheet = false
                        selectedEventDetail != null -> selectedEventDetail = null
                        showOverflowMenu -> showOverflowMenu = false
                        else -> onBack()
                    }
                },
                actions = listOf(
                    BB10ActionItem(
                        label = "Month",
                        icon = Icons.Filled.CalendarMonth,
                        selected = viewMode == CalendarViewMode.MONTH,
                        onClick = { viewMode = CalendarViewMode.MONTH }
                    ),
                    BB10ActionItem(
                        label = "Week",
                        icon = Icons.Filled.ViewWeek,
                        selected = viewMode == CalendarViewMode.WEEK,
                        onClick = { viewMode = CalendarViewMode.WEEK }
                    ),
                    BB10ActionItem(
                        label = "Agenda",
                        icon = Icons.Filled.ViewAgenda,
                        selected = viewMode == CalendarViewMode.AGENDA,
                        onClick = { viewMode = CalendarViewMode.AGENDA }
                    ),
                    BB10ActionItem(
                        label = "+ New",
                        icon = Icons.Filled.Add,
                        isSignature = true,
                        onClick = { showNewEventSheet = true }
                    )
                ),
                onOverflowClick = { showOverflowMenu = !showOverflowMenu }
            )
        }

        if (showOverflowMenu) {
            CalendarOverflowMenu(
                onDismiss = { showOverflowMenu = false },
                onJumpToday = {
                    selectedDate = today
                    displayedMonth = YearMonth.from(today)
                    showOverflowMenu = false
                },
                onNewEvent = {
                    showOverflowMenu = false
                    showNewEventSheet = true
                },
                onSwitchMode = { mode ->
                    viewMode = mode
                    showOverflowMenu = false
                }
            )
        }

        if (selectedEventDetail != null) {
            EventDetailOverlay(
                event = selectedEventDetail!!,
                onJoinNow = { evt -> launchConferenceDialIn(context, evt.dialInNumber) },
                onShare = { evt -> shareCalendarEvent(context, evt) },
                onDelete = { toDelete ->
                    events.removeAll { it.id == toDelete.id }
                    CalendarStorage.saveEvents(context, events)
                    selectedEventDetail = null
                },
                onClose = { selectedEventDetail = null }
            )
        }

        if (showNewEventSheet) {
            NewEventOverlay(
                initialDate = selectedDate,
                onDismiss = { showNewEventSheet = false },
                onSave = { newEvent ->
                    events.add(newEvent)
                    CalendarStorage.saveEvents(context, events)
                    selectedDate = newEvent.date
                    displayedMonth = YearMonth.from(newEvent.date)
                    showNewEventSheet = false
                }
            )
        }
    }
}

@Composable
private fun MonthCalendarContent(
    today: LocalDate,
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    events: List<CalendarEvent>,
    onSelectDate: (LocalDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onJoinNow: (CalendarEvent) -> Unit,
    onAddEvent: () -> Unit
) {
    val eventsByDate = remember(events.toList()) {
        events.groupBy { it.date }
    }
    val selectedDayEvents = remember(eventsByDate, selectedDate) {
        eventsByDate[selectedDate].orEmpty().sortedBy { it.startTime }
    }
    val calendarCells = remember(displayedMonth) {
        buildMonthCells(displayedMonth)
    }
    val weekdayLabels = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

    Column(modifier = Modifier.fillMaxSize()) {
        // Month Navigation Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(BB10Colors.LightSurface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                    .clickable(onClick = onPrevMonth),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "Previous Month",
                    tint = BB10Colors.LightInkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = displayedMonth.format(MonthYearFormatter).uppercase(Locale.US),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = BB10Colors.LightInkPrimary
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                    .clickable(onClick = onNextMonth),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Next Month",
                    tint = BB10Colors.LightInkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Weekday Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(vertical = 6.dp)
        ) {
            weekdayLabels.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (idx == 0 || idx == 6) BB10Colors.LightInkMuted else BB10Colors.LightInkSecondary
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // 6x7 Interactive Month Grid (Crisp #FFFFFF surface with #D4DCE4 gridlines)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSurface)
        ) {
            for (rowIndex in 0 until 6) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    for (colIndex in 0 until 7) {
                        val cellDate = calendarCells[rowIndex * 7 + colIndex]
                        val inCurrentMonth = YearMonth.from(cellDate) == displayedMonth
                        val isSelected = cellDate == selectedDate
                        val isToday = cellDate == today
                        val isWeekend = colIndex == 0 || colIndex == 6
                        val dayEvents = eventsByDate[cellDate].orEmpty()
                        val distinctDotColors = dayEvents
                            .map { it.category.color }
                            .distinct()
                            .take(3)

                        val cellBg = when {
                            isSelected -> Color(0xFFE0F4FC)
                            isWeekend -> CalendarWeekendBg
                            else -> BB10Colors.LightSurface
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(cellBg)
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) BB10Colors.ElectricBlue else CalendarGridBorder
                                )
                                .clickable { onSelectDate(cellDate) }
                                .padding(top = 3.dp, bottom = 4.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (isToday && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .width(18.dp)
                                        .height(2.5.dp)
                                        .background(BB10Colors.ElectricBlue)
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (isSelected) BB10Colors.ElectricBlue else Color.Transparent)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cellDate.dayOfMonth.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = when {
                                            isSelected || isToday -> FontWeight.Bold
                                            inCurrentMonth -> FontWeight.Medium
                                            else -> FontWeight.Normal
                                        },
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> BB10Colors.ElectricBluePressed
                                            inCurrentMonth -> BB10Colors.LightInkPrimary
                                            else -> BB10Colors.LightInkMuted.copy(alpha = 0.6f)
                                        }
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(6.dp)
                                ) {
                                    distinctDotColors.forEach { dotColor ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(
                                                    if (inCurrentMonth) dotColor else dotColor.copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Agenda Subheader
        BB10Divider(color = BB10Colors.LightDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = selectedDate.format(FullDateFormatter).uppercase(Locale.US),
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.LightInkPrimary),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (selectedDayEvents.size == 1) "1 EVENT" else "${selectedDayEvents.size} EVENTS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = BB10Colors.ElectricBluePressed
            )
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Selected Day Event List (#F3F5F8 canvas with #FFFFFF cards)
        if (selectedDayEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Event,
                        contentDescription = null,
                        tint = BB10Colors.LightInkMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No events scheduled for ${selectedDate.format(WeekDayShortFormatter)}",
                        style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CalendarLightButton(
                        text = "+ Schedule Event",
                        onClick = onAddEvent,
                        primary = true
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(selectedDayEvents, key = { it.id }) { event ->
                    CalendarEventRow(
                        event = event,
                        onClick = { onEventClick(event) },
                        onJoinNow = { onJoinNow(event) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekCalendarContent(
    today: LocalDate,
    selectedDate: LocalDate,
    events: List<CalendarEvent>,
    onSelectDate: (LocalDate) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onEventClick: (CalendarEvent) -> Unit
) {
    val startOfWeek = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    }
    val weekDays = remember(startOfWeek) {
        (0..6).map { startOfWeek.plusDays(it.toLong()) }
    }
    val eventsByDate = remember(events.toList()) {
        events.groupBy { it.date }
    }
    val selectedDayEvents = remember(eventsByDate, selectedDate) {
        eventsByDate[selectedDate].orEmpty().sortedBy { it.startTime }
    }

    val startHour = 8
    val endHour = 19
    val totalHours = endHour - startHour + 1
    val hourHeightDp = 64.dp
    val scrollState = rememberScrollState()
    val nowTime = remember { LocalTime.now() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Week Nav Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(BB10Colors.LightSurface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                    .clickable(onClick = onPrevWeek),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "Previous Week",
                    tint = BB10Colors.LightInkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = selectedDate.format(FullDateFormatter).uppercase(Locale.US),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = BB10Colors.ElectricBluePressed
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                    .clickable(onClick = onNextWeek),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Next Week",
                    tint = BB10Colors.LightInkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // 7-Day Horizontal Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(BB10Colors.LightSurface)
        ) {
            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = day == today
                val dayEvents = eventsByDate[day].orEmpty()
                val dotColors = dayEvents.map { it.category.color }.distinct().take(3)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) Color(0xFFE0F4FC) else BB10Colors.LightSurface)
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) BB10Colors.ElectricBlue else CalendarGridBorder
                        )
                        .clickable { onSelectDate(day) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(Locale.US),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected || isToday) BB10Colors.ElectricBluePressed else BB10Colors.LightInkSecondary
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        fontSize = 16.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected || isToday) BB10Colors.LightInkPrimary else BB10Colors.LightInkSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.height(6.dp)
                    ) {
                        dotColors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(color)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(if (isSelected) BB10Colors.ElectricBlue else Color.Transparent)
                    )
                }
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Vertical Hourly Schedule Timeline (08:00 - 19:00) on Crisp White Surface
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .background(BB10Colors.LightSurface)
                .padding(top = 8.dp, bottom = 16.dp)
        ) {
            val timelineHeight = hourHeightDp * totalHours

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(timelineHeight)
            ) {
                // Hour Labels Column
                Column(
                    modifier = Modifier
                        .width(54.dp)
                        .fillMaxHeight()
                ) {
                    for (hour in startHour..endHour) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(hourHeightDp)
                                .padding(end = 8.dp, top = 2.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Text(
                                text = "${hour.toString().padStart(2, '0')}:00",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = BB10Colors.LightInkSecondary
                            )
                        }
                    }
                }

                // Grid & Event Blocks Lane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = 10.dp)
                ) {
                    // Horizontal Hour & Half-Hour Grid Lines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val hourPx = hourHeightDp.toPx()
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (i in 0 until totalHours) {
                            val y = i * hourPx
                            drawLine(
                                color = BB10Colors.LightDivider,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            val halfY = y + hourPx / 2f
                            drawLine(
                                color = BB10Colors.LightDivider.copy(alpha = 0.55f),
                                start = Offset(0f, halfY),
                                end = Offset(size.width, halfY),
                                strokeWidth = 0.75.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }
                        // Vertical rail divider
                        drawLine(
                            color = BB10Colors.LightDivider,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Color-coded Event Blocks
                    selectedDayEvents.forEach { event ->
                        val startMinutes = ((event.startTime.hour - startHour) * 60 + event.startTime.minute)
                            .coerceIn(0, (totalHours - 1) * 60 + 45)
                        val rawDuration = Duration.between(event.startTime, event.endTime).toMinutes()
                            .coerceAtLeast(30)
                        val maxEndMinutes = totalHours * 60
                        val clampedDuration = rawDuration.coerceAtMost((maxEndMinutes - startMinutes).toLong().coerceAtLeast(30L))

                        val topOffsetDp = hourHeightDp * (startMinutes / 60f)
                        val blockHeightDp = (hourHeightDp * (clampedDuration / 60f)).coerceAtLeast(44.dp)

                        Box(
                            modifier = Modifier
                                .offset(x = 6.dp, y = topOffsetDp)
                                .fillMaxWidth()
                                .padding(end = 6.dp)
                                .height(blockHeightDp - 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(BB10Colors.LightSurface)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            event.category.color.copy(alpha = 0.16f),
                                            event.category.color.copy(alpha = 0.06f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = event.category.color.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { onEventClick(event) }
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(event.category.color)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = event.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BB10Colors.LightInkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${event.startTime.format(TimeFormatter)}–${event.endTime.format(TimeFormatter)}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = event.category.color
                                        )
                                    }
                                    if (event.location.isNotBlank() && blockHeightDp >= 50.dp) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = BB10Colors.LightInkSecondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = event.location,
                                                fontSize = 11.sp,
                                                color = BB10Colors.LightInkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Current Time Indicator Line (if viewing Today within 08:00..19:59)
                    if (selectedDate == today && nowTime.hour in startHour..endHour) {
                        val nowMinutes = (nowTime.hour - startHour) * 60 + nowTime.minute
                        val nowOffsetDp = hourHeightDp * (nowMinutes / 60f)
                        Row(
                            modifier = Modifier
                                .offset(y = nowOffsetDp - 4.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BB10Colors.ElectricBlue)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.5.dp)
                                    .background(BB10Colors.ElectricBlue)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaCalendarContent(
    today: LocalDate,
    events: List<CalendarEvent>,
    selectedFilter: EventCategory?,
    onFilterChange: (EventCategory?) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onJoinNow: (CalendarEvent) -> Unit,
    onAddEvent: () -> Unit
) {
    val filteredEvents = remember(events.toList(), selectedFilter) {
        events
            .filter { selectedFilter == null || it.category == selectedFilter }
            .sortedWith(compareBy<CalendarEvent> { it.date }.thenBy { it.startTime })
    }
    val groupedByDate = remember(filteredEvents) {
        filteredEvents.groupBy { it.date }.toSortedMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        // Industrial Rectangular Filter Bar (Crisp light surface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AgendaFilterTab(
                label = "ALL",
                accent = BB10Colors.ElectricBlue,
                active = selectedFilter == null,
                onClick = { onFilterChange(null) },
                modifier = Modifier.weight(1f)
            )
            EventCategory.entries.forEach { category ->
                AgendaFilterTab(
                    label = category.label.uppercase(Locale.US),
                    accent = category.color,
                    active = selectedFilter == category,
                    onClick = { onFilterChange(category) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        if (groupedByDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No matching events in agenda",
                        style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CalendarLightButton(text = "+ Create Event", onClick = onAddEvent, primary = true)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                groupedByDate.forEach { (date, dayEvents) ->
                    item(key = "header-$date") {
                        val relativeTag = when (date) {
                            today -> "TODAY · "
                            today.plusDays(1) -> "TOMORROW · "
                            today.minusDays(1) -> "YESTERDAY · "
                            else -> ""
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BB10Colors.LightSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$relativeTag${date.format(FullDateFormatter).uppercase(Locale.US)}",
                                    style = BB10Typography.SectionHeader,
                                    color = if (date == today) BB10Colors.ElectricBluePressed else BB10Colors.LightInkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${dayEvents.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BB10Colors.LightInkSecondary
                                )
                            }
                            BB10Divider(color = BB10Colors.LightDivider)
                        }
                    }

                    items(dayEvents, key = { it.id }) { event ->
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                            CalendarEventRow(
                                event = event,
                                showNotesSnippet = true,
                                onClick = { onEventClick(event) },
                                onJoinNow = { onJoinNow(event) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaFilterTab(
    label: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) accent.copy(alpha = 0.14f) else BB10Colors.LightCanvas)
            .border(
                width = 1.dp,
                color = if (active) accent else BB10Colors.LightDivider,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = if (active) BB10Colors.LightInkPrimary else BB10Colors.LightInkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (active) accent else Color.Transparent)
        )
    }
}

@Composable
private fun CalendarEventRow(
    event: CalendarEvent,
    showNotesSnippet: Boolean = false,
    onClick: () -> Unit,
    onJoinNow: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(BB10Colors.LightSurface)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Category Accent Bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (showNotesSnippet && event.notes.isNotBlank()) 54.dp else 40.dp)
                    .background(event.category.color)
            )
            Spacer(modifier = Modifier.width(12.dp))

            // Time Column
            Column(
                modifier = Modifier.width(56.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = event.startTime.format(TimeFormatter),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BB10Colors.LightInkPrimary
                )
                Text(
                    text = event.endTime.format(TimeFormatter),
                    fontSize = 11.sp,
                    color = BB10Colors.LightInkSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Event Title & Location
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.location.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = BB10Colors.LightInkMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = event.location,
                            style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (showNotesSnippet && event.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = event.notes,
                        fontSize = 11.sp,
                        color = BB10Colors.LightInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(event.category.color.copy(alpha = 0.14f))
                        .border(1.dp, event.category.color.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = event.category.label.uppercase(Locale.US),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = event.category.color
                    )
                }
                if (event.dialInNumber.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(BB10Colors.ElectricBlue)
                            .clickable(onClick = onJoinNow)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Join Now",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "JOIN NOW",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewEventOverlay(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var dialInNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(initialDate) }
    var startHour by remember { mutableStateOf(10) }
    var startMinute by remember { mutableStateOf(0) }
    var durationMinutes by remember { mutableStateOf(60) }
    var category by remember { mutableStateOf(EventCategory.WORK) }
    var titleError by remember { mutableStateOf(false) }

    val startTime = LocalTime.of(startHour, startMinute)
    val endTime = startTime.plusMinutes(durationMinutes.toLong())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightCanvas)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            // Signature BB10 Top Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightSurface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEW EVENT",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = BB10Colors.LightInkSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            BB10Divider(color = BB10Colors.LightDivider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "EVENT TITLE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (titleError) BB10Colors.AlertRed else BB10Colors.LightInkSecondary
                    )
                    BB10LightTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError && it.isNotBlank()) titleError = false
                        },
                        placeholder = "e.g. Client Design Review"
                    )
                    if (titleError) {
                        Text(
                            text = "Please enter an event title",
                            fontSize = 11.sp,
                            color = BB10Colors.AlertRed
                        )
                    }
                }

                // Date Stepper
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "DATE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BB10Colors.LightSurface)
                            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .fillMaxHeight()
                                .clickable { eventDate = eventDate.minusDays(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Previous Day",
                                tint = BB10Colors.LightInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = eventDate.format(FullDateFormatter),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BB10Colors.LightInkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .fillMaxHeight()
                                .clickable { eventDate = eventDate.plusDays(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Next Day",
                                tint = BB10Colors.LightInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Time & Duration Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TIME SLOT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = BB10Colors.LightInkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${startTime.format(TimeFormatter)} – ${endTime.format(TimeFormatter)} (${durationMinutes}m)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BB10Colors.ElectricBluePressed
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TimeStepperBox(
                            label = "-30m",
                            onClick = {
                                val totalMin = (startHour * 60 + startMinute - 30).coerceAtLeast(8 * 60)
                                startHour = totalMin / 60
                                startMinute = totalMin % 60
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperBox(
                            label = "+30m",
                            onClick = {
                                val totalMin = (startHour * 60 + startMinute + 30).coerceAtMost(18 * 60 + 30)
                                startHour = totalMin / 60
                                startMinute = totalMin % 60
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperBox(
                            label = "30m",
                            selected = durationMinutes == 30,
                            onClick = { durationMinutes = 30 },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperBox(
                            label = "1h",
                            selected = durationMinutes == 60,
                            onClick = { durationMinutes = 60 },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperBox(
                            label = "90m",
                            selected = durationMinutes == 90,
                            onClick = { durationMinutes = 90 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Location
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "LOCATION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                    BB10LightTextField(
                        value = location,
                        onValueChange = { location = it },
                        placeholder = "Conference Room, Office, or Address"
                    )
                }

                // Conference Dial-In (One-Tap Join Now)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CONFERENCE DIAL-IN (OPTIONAL)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                    BB10LightTextField(
                        value = dialInNumber,
                        onValueChange = { dialInNumber = it },
                        placeholder = "e.g. +1-800-555-0199,,4829#"
                    )
                }

                // Category Swatches
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "CATEGORY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EventCategory.entries.forEach { cat ->
                            val selected = category == cat
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) cat.color.copy(alpha = 0.16f) else BB10Colors.LightSurface)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) cat.color else BB10Colors.LightDivider,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable { category = cat }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(cat.color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = BB10Colors.LightInkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selected) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = cat.color,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Notes
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NOTES (OPTIONAL)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                    BB10LightTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "Agenda points or dial-in info",
                        singleLine = false,
                        modifier = Modifier.height(64.dp)
                    )
                }
            }

            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightSurface)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalendarLightButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                CalendarLightButton(
                    text = "Save Event",
                    primary = true,
                    onClick = {
                        if (title.isBlank()) {
                            titleError = true
                        } else {
                            onSave(
                                CalendarEvent(
                                    title = title.trim(),
                                    date = eventDate,
                                    startTime = startTime,
                                    endTime = endTime,
                                    location = location.trim().ifEmpty { "No location specified" },
                                    notes = notes.trim(),
                                    category = category,
                                    dialInNumber = dialInNumber.trim()
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimeStepperBox(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) Color(0xFFE0F4FC) else BB10Colors.LightSurface)
            .border(
                width = 1.dp,
                color = if (selected) BB10Colors.ElectricBlue else BB10Colors.LightDivider,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) BB10Colors.ElectricBluePressed else BB10Colors.LightInkPrimary
        )
    }
}

@Composable
private fun EventDetailOverlay(
    event: CalendarEvent,
    onJoinNow: (CalendarEvent) -> Unit,
    onShare: (CalendarEvent) -> Unit,
    onDelete: (CalendarEvent) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(event.category.color)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(event.category.color.copy(alpha = 0.14f))
                            .border(1.dp, event.category.color, RoundedCornerShape(3.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = event.category.label.uppercase(Locale.US),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = event.category.color
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = BB10Colors.LightInkSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onClose)
                    )
                }

                Text(
                    text = event.title,
                    style = BB10Typography.ScreenTitle.copy(color = BB10Colors.LightInkPrimary),
                    fontSize = 18.sp
                )

                BB10Divider(color = BB10Colors.LightDivider)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = event.date.format(FullDateFormatter),
                            style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${event.startTime.format(TimeFormatter)} – ${event.endTime.format(TimeFormatter)}",
                            style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = event.location.ifBlank { "No location" },
                        style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                        fontSize = 14.sp
                    )
                }

                if (event.dialInNumber.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE6F6FC))
                            .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .clickable { onJoinNow(event) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Join Now",
                            tint = BB10Colors.ElectricBluePressed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONFERENCE DIAL-IN",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = BB10Colors.ElectricBluePressed
                            )
                            Text(
                                text = event.dialInNumber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BB10Colors.LightInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(BB10Colors.ElectricBlue)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "JOIN NOW",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                if (event.notes.isNotBlank()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Notes,
                            contentDescription = null,
                            tint = BB10Colors.LightInkSecondary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = event.notes,
                            style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                        )
                    }
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalendarLightButton(
                    text = "Delete",
                    destructive = true,
                    onClick = { onDelete(event) },
                    modifier = Modifier.weight(1f)
                )
                CalendarLightButton(
                    text = "Share",
                    onClick = { onShare(event) },
                    modifier = Modifier.weight(1f)
                )
                CalendarLightButton(
                    text = "Close",
                    primary = true,
                    onClick = onClose,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CalendarLightButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false
) {
    val bgBrush = when {
        primary -> Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
        destructive -> Brush.verticalGradient(listOf(BB10Colors.AlertRed, Color(0xFFB82B2E)))
        else -> Brush.verticalGradient(listOf(BB10Colors.LightSurface, BB10Colors.LightSubtle))
    }
    val borderColor = when {
        primary -> Color(0xFF0088B8)
        destructive -> Color(0xFF9F2225)
        else -> BB10Colors.LightDivider
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary || destructive) Color.White else BB10Colors.LightInkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CalendarOverflowMenu(
    onDismiss: () -> Unit,
    onJumpToday: () -> Unit,
    onNewEvent: () -> Unit,
    onSwitchMode: (CalendarViewMode) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            modifier = Modifier
                .padding(end = 8.dp, bottom = 62.dp)
                .width(210.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.SurfaceElevated)
                .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(4.dp))
                .clickable(enabled = false) {}
        ) {
            OverflowRow(icon = Icons.Filled.Today, label = "Jump to Today", onClick = onJumpToday)
            BB10Divider()
            OverflowRow(icon = Icons.Filled.Add, label = "New Calendar Event", onClick = onNewEvent)
            BB10Divider()
            OverflowRow(icon = Icons.Filled.CalendarMonth, label = "Month View", onClick = { onSwitchMode(CalendarViewMode.MONTH) })
            BB10Divider()
            OverflowRow(icon = Icons.Filled.ViewWeek, label = "Week Schedule", onClick = { onSwitchMode(CalendarViewMode.WEEK) })
            BB10Divider()
            OverflowRow(icon = Icons.Filled.ViewAgenda, label = "Agenda List", onClick = { onSwitchMode(CalendarViewMode.AGENDA) })
        }
    }
}

@Composable
private fun OverflowRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BB10Colors.ElectricBlue,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = BB10Typography.BodyPrimary,
            fontSize = 13.sp
        )
    }
}

private fun buildMonthCells(month: YearMonth): List<LocalDate> {
    val firstOfMonth = month.atDay(1)
    val startCell = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    return List(42) { index -> startCell.plusDays(index.toLong()) }
}
