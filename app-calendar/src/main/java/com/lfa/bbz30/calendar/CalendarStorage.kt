package com.lfa.bbz30.calendar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

object CalendarStorage {
    private const val PREFS_NAME = "z30_calendar_prefs"
    private const val KEY_EVENTS_JSON = "events_json"
    private const val KEY_MEETING_MODE = "meeting_mode_enabled"

    fun loadEvents(context: Context, today: LocalDate = LocalDate.now()): List<CalendarEvent> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_EVENTS_JSON)) return@runCatching sampleCalendarEvents(today)
        val raw = prefs.getString(KEY_EVENTS_JSON, null) ?: return@runCatching sampleCalendarEvents(today)
        val array = JSONArray(raw)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifEmpty { "evt-$i" }
                val title = obj.optString("title", "Event")
                val date = runCatching { LocalDate.parse(obj.optString("date", "")) }.getOrNull() ?: today
                val startTime = runCatching { LocalTime.parse(obj.optString("startTime", "")) }.getOrNull()
                    ?: LocalTime.of(9, 0)
                val endTime = runCatching { LocalTime.parse(obj.optString("endTime", "")) }.getOrNull()
                    ?: startTime.plusHours(1)
                val location = obj.optString("location", "")
                val notes = obj.optString("notes", "")
                val category = runCatching {
                    EventCategory.valueOf(obj.optString("category", EventCategory.WORK.name))
                }.getOrDefault(EventCategory.WORK)
                val dialInNumber = obj.optString("dialInNumber", "")
                add(
                    CalendarEvent(
                        id = id,
                        title = title,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        location = location,
                        notes = notes,
                        category = category,
                        dialInNumber = dialInNumber
                    )
                )
            }
        }
    }.getOrDefault(sampleCalendarEvents(today))

    fun saveEvents(context: Context, events: List<CalendarEvent>) {
        runCatching {
            val array = JSONArray()
            events.forEach { evt ->
                val obj = JSONObject().apply {
                    put("id", evt.id)
                    put("title", evt.title)
                    put("date", evt.date.toString())
                    put("startTime", evt.startTime.toString())
                    put("endTime", evt.endTime.toString())
                    put("location", evt.location)
                    put("notes", evt.notes)
                    put("category", evt.category.name)
                    put("dialInNumber", evt.dialInNumber)
                }
                array.put(obj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EVENTS_JSON, array.toString())
                .apply()
        }
    }

    fun loadMeetingMode(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_MEETING_MODE, false)
    }.getOrDefault(false)

    fun saveMeetingMode(context: Context, enabled: Boolean) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MEETING_MODE, enabled)
                .apply()
        }
    }
}
