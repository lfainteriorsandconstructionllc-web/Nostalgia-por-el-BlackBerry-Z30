package com.lfa.bbz30.clock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Z30ClockStorage {
    private const val PREFS_NAME = "z30_clock_prefs"
    private const val KEY_ALARMS_JSON = "alarms_json"
    private const val KEY_USE_24_HOUR = "use_24_hour"
    private const val KEY_SELECTED_ALARM_ID = "selected_alarm_id"

    fun loadAlarms(context: Context): List<AlarmEntry> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_ALARMS_JSON)) return@runCatching DefaultAlarms
        val raw = prefs.getString(KEY_ALARMS_JSON, null) ?: return@runCatching DefaultAlarms
        val array = JSONArray(raw)
        val parsed = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifEmpty { "alarm-$i" }
                val label = obj.optString("label", "Alarm")
                val hour24 = obj.optInt("hour24", 7).coerceIn(0, 23)
                val minute = obj.optInt("minute", 0).coerceIn(0, 59)
                val enabled = obj.optBoolean("enabled", false)
                val daysArray = obj.optJSONArray("repeatDays")
                val days = buildSet {
                    if (daysArray != null) {
                        for (d in 0 until daysArray.length()) {
                            val dayVal = daysArray.optInt(d, -1)
                            if (dayVal in 0..6) add(dayVal)
                        }
                    }
                }
                add(
                    AlarmEntry(
                        id = id,
                        label = label,
                        hour24 = hour24,
                        minute = minute,
                        enabled = enabled,
                        repeatDays = days
                    )
                )
            }
        }
        parsed.ifEmpty { DefaultAlarms }
    }.getOrDefault(DefaultAlarms)

    fun saveAlarms(context: Context, alarms: List<AlarmEntry>) {
        runCatching {
            val array = JSONArray()
            alarms.forEach { alarm ->
                val daysArray = JSONArray()
                alarm.repeatDays.sorted().forEach { daysArray.put(it) }
                val obj = JSONObject().apply {
                    put("id", alarm.id)
                    put("label", alarm.label)
                    put("hour24", alarm.hour24)
                    put("minute", alarm.minute)
                    put("enabled", alarm.enabled)
                    put("repeatDays", daysArray)
                }
                array.put(obj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALARMS_JSON, array.toString())
                .apply()
        }
    }

    fun loadUse24Hour(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_USE_24_HOUR, false)
    }.getOrDefault(false)

    fun saveUse24Hour(context: Context, use24Hour: Boolean) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_USE_24_HOUR, use24Hour)
                .apply()
        }
    }

    fun loadSelectedAlarmId(context: Context, fallback: String): String = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_ALARM_ID, fallback)
            ?: fallback
    }.getOrDefault(fallback)

    fun saveSelectedAlarmId(context: Context, id: String) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SELECTED_ALARM_ID, id)
                .apply()
        }
    }
}
