package com.lfa.bbz30.remember

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.lfa.bbz30.designsystem.PlayBookColors
import org.json.JSONArray
import org.json.JSONObject

enum class NoteCategory(val label: String, val accent: Color) {
    GENERAL("General", PlayBookColors.GroovyTabOrange),
    PERSONAL("Personal", PlayBookColors.GroovyTabLavender),
    NOTES("Notes", PlayBookColors.GroovyTabPink),
    TASKS("Tasks", PlayBookColors.GroovyTabPurple),
    TRAVEL("Travel", PlayBookColors.GroovyTabGreen)
}

enum class NoteFilter(val label: String, val category: NoteCategory?, val tabColor: Color) {
    ALL("All", null, PlayBookColors.GroovyTabOrange),
    PERSONAL("Personal", NoteCategory.PERSONAL, PlayBookColors.GroovyTabLavender),
    NOTES("Notes", NoteCategory.NOTES, PlayBookColors.GroovyTabPink),
    TASKS("Tasks", NoteCategory.TASKS, PlayBookColors.GroovyTabPurple),
    TRAVEL("Travel", NoteCategory.TRAVEL, PlayBookColors.GroovyTabGreen)
}

enum class NoteMode(val label: String) {
    TEXT_MEMO("Text Memo"),
    CHECKLIST("Checklist")
}

data class ChecklistItem(
    val id: Int,
    val text: String,
    val checked: Boolean
)

data class PlayBookNote(
    val id: Int,
    val title: String,
    val category: NoteCategory,
    val mode: NoteMode,
    val body: String,
    val checklistItems: List<ChecklistItem>,
    val monthGroup: String,
    val dayOfWeekShort: String,
    val dayOfMonth: String,
    val fullDateLabel: String,
    val tags: String = "",
    val hasVoiceMemo: Boolean = false,
    val voiceDurationSec: Int = 0
)

object NotesSeedData {
    val initialNotes: List<PlayBookNote> = listOf(
        PlayBookNote(
            id = 1,
            title = "Notas Z30",
            category = NoteCategory.GENERAL,
            mode = NoteMode.TEXT_MEMO,
            body = "Cuaderno clásico de espiral sincronizado con la experiencia BlackBerry Z30 y Tablet OS.",
            checklistItems = emptyList(),
            monthGroup = "DECEMBER 2026",
            dayOfWeekShort = "THU",
            dayOfMonth = "18",
            fullDateLabel = "Thu Dec. 18, 2026",
            tags = "bb10, inicio"
        ),
        PlayBookNote(
            id = 2,
            title = "Untitled",
            category = NoteCategory.NOTES,
            mode = NoteMode.TEXT_MEMO,
            body = "Apuntes rápidos y recordatorios pendientes.",
            checklistItems = emptyList(),
            monthGroup = "JUNE 2013",
            dayOfWeekShort = "FRI",
            dayOfMonth = "28",
            fullDateLabel = "Fri Jun. 28, 2013",
            tags = "borrador"
        ),
        PlayBookNote(
            id = 3,
            title = "Atajos BB10",
            category = NoteCategory.NOTES,
            mode = NoteMode.TEXT_MEMO,
            body = "• Deslizar desde abajo: Minimizar en ventana\n• Gesto en L a la derecha: BlackBerry Hub Peek\n• Deslizar desde arriba: Ajustes Rápidos",
            checklistItems = emptyList(),
            monthGroup = "OCTOBER 2013",
            dayOfWeekShort = "TUE",
            dayOfMonth = "15",
            fullDateLabel = "Tue Oct. 15, 2013",
            tags = "gestos, bb10"
        ),
        PlayBookNote(
            id = 4,
            title = "Welcome to GroovyNotes!",
            category = NoteCategory.PERSONAL,
            mode = NoteMode.TEXT_MEMO,
            body = "Bienvenido a tu cuaderno de espiral GroovyNotes.\n\nUsa las pestañas de colores de la izquierda para filtrar por categoría, edita tus notas directamente sobre las líneas azules y graba notas de voz con el botón rojo superior.",
            checklistItems = emptyList(),
            monthGroup = "SEPTEMBER 2012",
            dayOfWeekShort = "SUN",
            dayOfMonth = "02",
            fullDateLabel = "Sun Sep. 02, 2012",
            tags = "guia"
        ),
        PlayBookNote(
            id = 5,
            title = "GroovyNotes - Tips & Tricks!",
            category = NoteCategory.TASKS,
            mode = NoteMode.CHECKLIST,
            body = "",
            checklistItems = listOf(
                ChecklistItem(101, "Toca una pestaña de color para filtrar categorías", true),
                ChecklistItem(102, "Usa el icono + inferior para crear una nueva nota", true),
                ChecklistItem(103, "Pulsa el botón rojo superior para adjuntar nota de voz", false),
                ChecklistItem(104, "Pulsa el engranaje inferior para alternar Texto / Tareas", false)
            ),
            monthGroup = "AUGUST 2012",
            dayOfWeekShort = "MON",
            dayOfMonth = "20",
            fullDateLabel = "Mon Aug. 20, 2012",
            tags = "tips, checklist"
        ),
        PlayBookNote(
            id = 6,
            title = "Checklist de Viaje",
            category = NoteCategory.TRAVEL,
            mode = NoteMode.CHECKLIST,
            body = "",
            checklistItems = listOf(
                ChecklistItem(201, "BlackBerry PlayBook + funda", true),
                ChecklistItem(202, "Cargador y cable USB", false),
                ChecklistItem(203, "Adaptador HDMI", false)
            ),
            monthGroup = "JULY 2012",
            dayOfWeekShort = "WED",
            dayOfMonth = "11",
            fullDateLabel = "Wed Jul. 11, 2012",
            tags = "viaje"
        )
    )
}

/**
 * SharedPreferences + org.json persistence for GroovyNotes spiral notebook.
 */
internal object PlayBookNotesStore {
    private const val PREFS_NAME = "pb_notes_prefs"
    private const val KEY_NOTES_JSON = "notes_groovynotes_v3_json"

    fun loadNotes(context: Context): List<PlayBookNote> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_NOTES_JSON)) {
            return@runCatching NotesSeedData.initialNotes
        }
        val raw = prefs.getString(KEY_NOTES_JSON, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = ArrayList<PlayBookNote>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val category = runCatching {
                NoteCategory.valueOf(obj.optString("category", NoteCategory.GENERAL.name))
            }.getOrDefault(NoteCategory.GENERAL)
            val mode = runCatching {
                NoteMode.valueOf(obj.optString("mode", NoteMode.TEXT_MEMO.name))
            }.getOrDefault(NoteMode.TEXT_MEMO)
            val itemsArr = obj.optJSONArray("checklistItems")
            val checklist = mutableListOf<ChecklistItem>()
            if (itemsArr != null) {
                for (j in 0 until itemsArr.length()) {
                    val itemObj = itemsArr.optJSONObject(j) ?: continue
                    checklist.add(
                        ChecklistItem(
                            id = itemObj.optInt("id", j + 1),
                            text = itemObj.optString("text", ""),
                            checked = itemObj.optBoolean("checked", false)
                        )
                    )
                }
            }
            result.add(
                PlayBookNote(
                    id = obj.optInt("id", i + 1),
                    title = obj.optString("title", ""),
                    category = category,
                    mode = mode,
                    body = obj.optString("body", ""),
                    checklistItems = checklist,
                    monthGroup = obj.optString("monthGroup", "DECEMBER 2026"),
                    dayOfWeekShort = obj.optString("dayOfWeekShort", "THU"),
                    dayOfMonth = obj.optString("dayOfMonth", "17"),
                    fullDateLabel = obj.optString("fullDateLabel", "Thu Dec. 17, 2026"),
                    tags = obj.optString("tags", ""),
                    hasVoiceMemo = obj.optBoolean("hasVoiceMemo", false),
                    voiceDurationSec = obj.optInt("voiceDurationSec", 0)
                )
            )
        }
        result
    }.getOrDefault(NotesSeedData.initialNotes)

    fun saveNotes(context: Context, notes: List<PlayBookNote>) {
        runCatching {
            val arr = JSONArray()
            notes.forEach { note ->
                val itemsArr = JSONArray()
                note.checklistItems.forEach { item ->
                    itemsArr.put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("checked", item.checked)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("title", note.title)
                        put("category", note.category.name)
                        put("mode", note.mode.name)
                        put("body", note.body)
                        put("checklistItems", itemsArr)
                        put("monthGroup", note.monthGroup)
                        put("dayOfWeekShort", note.dayOfWeekShort)
                        put("dayOfMonth", note.dayOfMonth)
                        put("fullDateLabel", note.fullDateLabel)
                        put("tags", note.tags)
                        put("hasVoiceMemo", note.hasVoiceMemo)
                        put("voiceDurationSec", note.voiceDurationSec)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NOTES_JSON, arr.toString())
                .apply()
        }
    }
}
