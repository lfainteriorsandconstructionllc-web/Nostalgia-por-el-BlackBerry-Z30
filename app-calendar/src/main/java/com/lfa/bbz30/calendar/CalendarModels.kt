package com.lfa.bbz30.calendar

import androidx.compose.ui.graphics.Color
import com.lfa.bbz30.designsystem.BB10Colors
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

enum class CalendarViewMode {
    MONTH,
    WEEK,
    AGENDA
}

enum class EventCategory(
    val label: String,
    val color: Color
) {
    WORK("Work", Color(0xFF00A8DF)),
    URGENT("Important", Color(0xFFE05A47)),
    PERSONAL("Personal", Color(0xFF2ECC71))
}

data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val location: String,
    val notes: String = "",
    val category: EventCategory,
    val dialInNumber: String = ""
)

fun sampleCalendarEvents(today: LocalDate = LocalDate.now()): List<CalendarEvent> = listOf(
    CalendarEvent(
        id = "evt-m3",
        title = "Enterprise Security Audit",
        date = today.minusDays(3),
        startTime = LocalTime.of(10, 0),
        endTime = LocalTime.of(11, 30),
        location = "Tower B · Boardroom 4",
        notes = "Review BES10 compliance certificates and device wipe policies.",
        category = EventCategory.WORK
    ),
    CalendarEvent(
        id = "evt-m1",
        title = "Dentist Checkup",
        date = today.minusDays(1),
        startTime = LocalTime.of(16, 0),
        endTime = LocalTime.of(17, 0),
        location = "Midtown Dental Clinic",
        notes = "Routine cleaning and annual x-ray.",
        category = EventCategory.PERSONAL
    ),
    CalendarEvent(
        id = "evt-t1",
        title = "Executive Standup & Hub Sync",
        date = today,
        startTime = LocalTime.of(9, 0),
        endTime = LocalTime.of(10, 0),
        location = "Waterloo Conf Room A",
        notes = "Daily engineering milestone check and Z30 build sign-off.",
        category = EventCategory.WORK,
        dialInNumber = "+1-800-555-0199,,4829#"
    ),
    CalendarEvent(
        id = "evt-t2",
        title = "Q4 Budget Deadline Review",
        date = today,
        startTime = LocalTime.of(12, 30),
        endTime = LocalTime.of(13, 30),
        location = "Finance Suite 12F",
        notes = "Finalize vendor purchase orders and hardware allocation.",
        category = EventCategory.URGENT,
        dialInNumber = "+1-888-555-0142,,7710#"
    ),
    CalendarEvent(
        id = "evt-t3",
        title = "Evening Run & Recovery",
        date = today,
        startTime = LocalTime.of(17, 30),
        endTime = LocalTime.of(18, 30),
        location = "Riverside Trail",
        notes = "5K tempo session.",
        category = EventCategory.PERSONAL
    ),
    CalendarEvent(
        id = "evt-p1a",
        title = "Client Architecture Briefing",
        date = today.plusDays(1),
        startTime = LocalTime.of(10, 30),
        endTime = LocalTime.of(12, 0),
        location = "Downtown Client HQ",
        notes = "Present offline-first sync specification and latency metrics.",
        category = EventCategory.WORK,
        dialInNumber = "+1-800-555-0177,,3045#"
    ),
    CalendarEvent(
        id = "evt-p1b",
        title = "Contract Renewal Sign-off",
        date = today.plusDays(1),
        startTime = LocalTime.of(15, 0),
        endTime = LocalTime.of(16, 0),
        location = "Legal Dept · Room 208",
        notes = "Bring printed appendix B and updated SLA terms.",
        category = EventCategory.URGENT
    ),
    CalendarEvent(
        id = "evt-p2",
        title = "Dinner with Elena & Marco",
        date = today.plusDays(2),
        startTime = LocalTime.of(18, 0),
        endTime = LocalTime.of(19, 30),
        location = "Osteria Brava",
        notes = "Main dining room reservation confirmed.",
        category = EventCategory.PERSONAL
    ),
    CalendarEvent(
        id = "evt-p3",
        title = "Hardware QA Bench Calibration",
        date = today.plusDays(3),
        startTime = LocalTime.of(11, 0),
        endTime = LocalTime.of(12, 30),
        location = "Lab 3 · Super AMOLED Test Rig",
        notes = "Verify color luminance and touch responsiveness across devices.",
        category = EventCategory.WORK
    ),
    CalendarEvent(
        id = "evt-p5",
        title = "Quarterly Release Freeze",
        date = today.plusDays(5),
        startTime = LocalTime.of(14, 0),
        endTime = LocalTime.of(15, 30),
        location = "Release Ops Bridge",
        notes = "Tag release candidates and lock production branch.",
        category = EventCategory.URGENT,
        dialInNumber = "+1-877-555-0188,,9921#"
    ),
    CalendarEvent(
        id = "evt-p7",
        title = "Weekend Mountain Hike",
        date = today.plusDays(7),
        startTime = LocalTime.of(8, 30),
        endTime = LocalTime.of(12, 0),
        location = "North Ridge Trailhead",
        notes = "Pack hydration pack and offline map cache.",
        category = EventCategory.PERSONAL
    ),
    CalendarEvent(
        id = "evt-p10",
        title = "Product Roadmap Sync",
        date = today.plusDays(10),
        startTime = LocalTime.of(13, 0),
        endTime = LocalTime.of(14, 30),
        location = "Main Auditorium",
        notes = "Align Q1 priorities across mobile and tablet teams.",
        category = EventCategory.WORK
    )
)

val CalendarGridBorder = BB10Colors.LightDivider
val CalendarWeekendBg = Color(0xFFF6F8FB)
val CalendarHeaderChipBg = BB10Colors.LightSurface
