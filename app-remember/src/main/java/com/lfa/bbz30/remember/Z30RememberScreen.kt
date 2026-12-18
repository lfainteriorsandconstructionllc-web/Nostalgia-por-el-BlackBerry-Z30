package com.lfa.bbz30.remember

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val OchreIconColor = Color(0xFFB57C40)
private val WarmTanIconColor = Color(0xFFD6B484)
private val EspressoInk = Color(0xFF1D1610)
private val CreamDivider = Color(0xFFE0C798)

@Composable
fun Z30RememberScreen(
    onBack: () -> Unit,
    initialVoiceMode: Boolean = false
) {
    PlayBookNotesMemosScreen(
        onMinimize = onBack,
        initialVoiceMode = initialVoiceMode
    )
}

@Composable
fun PlayBookNotesMemosScreen(
    onMinimize: () -> Unit,
    initialVoiceMode: Boolean = false
) {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(PlayBookNotesStore.loadNotes(context)) }
    var nextNoteId by remember { mutableIntStateOf((notes.maxOfOrNull { it.id } ?: 100) + 1) }
    var nextChecklistId by remember {
        mutableIntStateOf((notes.flatMap { it.checklistItems }.maxOfOrNull { it.id } ?: 500) + 1)
    }

    var activeFilter by remember { mutableStateOf(NoteFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOldestFirst by remember { mutableStateOf(false) }
    var onlyTagged by remember { mutableStateOf(false) }
    var selectedNoteId by remember { mutableStateOf<Int?>(notes.firstOrNull()?.id) }
    var lastDeletedNote by remember { mutableStateOf<PlayBookNote?>(null) }

    // Voice memo recording / playback state (top red record & play buttons)
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var isPlayingVoice by remember { mutableStateOf(false) }
    // On compact portrait phones, let the user view either the Cream Index Page or the White Ruled Page at full crisp width!
    var portraitShowingEditor by remember { mutableStateOf(initialVoiceMode) }

    LaunchedEffect(notes) {
        PlayBookNotesStore.saveNotes(context, notes)
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    LaunchedEffect(isPlayingVoice) {
        if (isPlayingVoice) {
            delay(2400L)
            isPlayingVoice = false
        }
    }

    fun playFeedbackTone(tone: Int) {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            tg.startTone(tone, 110)
        }
    }

    val filteredNotes = remember(notes, activeFilter, searchQuery, sortOldestFirst, onlyTagged) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val filtered = notes.filter { note ->
            val matchesTab = activeFilter.category == null || note.category == activeFilter.category
            val matchesTag = !onlyTagged || note.tags.isNotBlank()
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase(Locale.US).contains(q) ||
                note.body.lowercase(Locale.US).contains(q) ||
                note.tags.lowercase(Locale.US).contains(q) ||
                note.monthGroup.lowercase(Locale.US).contains(q)
            matchesTab && matchesTag && matchesQuery
        }
        if (sortOldestFirst) filtered.reversed() else filtered
    }

    val selectedNote = remember(notes, selectedNoteId, filteredNotes) {
        notes.firstOrNull { it.id == selectedNoteId } ?: filteredNotes.firstOrNull()
    }

    fun updateSelected(transform: (PlayBookNote) -> PlayBookNote) {
        val target = selectedNote ?: return
        notes = notes.map { if (it.id == target.id) transform(it) else it }
    }

    fun createNewNote() {
        val today = LocalDate.now()
        val monthGroup = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)).uppercase(Locale.US)
        val dow = today.format(DateTimeFormatter.ofPattern("EEE", Locale.US)).uppercase(Locale.US)
        val dom = today.format(DateTimeFormatter.ofPattern("dd", Locale.US))
        val full = today.format(DateTimeFormatter.ofPattern("EEE MMM. dd, yyyy", Locale.US))
        val cat = activeFilter.category ?: NoteCategory.NOTES
        val mode = if (cat == NoteCategory.TASKS) NoteMode.CHECKLIST else NoteMode.TEXT_MEMO

        val created = PlayBookNote(
            id = nextNoteId++,
            title = "Untitled",
            category = cat,
            mode = mode,
            body = "",
            checklistItems = if (mode == NoteMode.CHECKLIST) {
                listOf(ChecklistItem(nextChecklistId++, "Nueva tarea", false))
            } else {
                emptyList()
            },
            monthGroup = monthGroup,
            dayOfWeekShort = dow,
            dayOfMonth = dom,
            fullDateLabel = full,
            tags = ""
        )
        notes = listOf(created) + notes
        selectedNoteId = created.id
        lastDeletedNote = null
        portraitShowingEditor = true
    }

    fun deleteSelected() {
        val target = selectedNote ?: return
        lastDeletedNote = target
        val remaining = notes.filterNot { it.id == target.id }
        notes = remaining
        selectedNoteId = remaining.firstOrNull()?.id
    }

    fun shareCurrentNote() {
        val note = selectedNote ?: return
        val content = if (note.mode == NoteMode.TEXT_MEMO) {
            note.body
        } else {
            note.checklistItems.joinToString("\n") { "${if (it.checked) "[x]" else "[ ]"} ${it.text}" }
        }
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "GroovyNotes" })
                putExtra(Intent.EXTRA_TEXT, "${note.title}\n${note.fullDateLabel}\n\n$content")
            }
            context.startActivity(Intent.createChooser(intent, "Compartir nota").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "Nota lista para compartir", Toast.LENGTH_SHORT).show()
        }
    }

    // Outer dark leather/desk frame matching 03_groovynotes_cuaderno.jpg (responsive for Portrait & Landscape!)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E12))
    ) {
        val compactPortrait = maxWidth < 580.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 5.dp, bottom = 5.dp, end = 6.dp)
        ) {
            // 1. Far-Left Protruding Colored Index Tabs + Bottom-Left [>] Button
            Column(
                modifier = Modifier
                    .width(if (compactPortrait) 36.dp else 42.dp)
                    .fillMaxHeight()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    NoteFilter.entries.forEach { filter ->
                        val selected = filter == activeFilter
                        val icon = when (filter) {
                            NoteFilter.ALL -> Icons.Filled.CalendarToday
                            NoteFilter.PERSONAL -> Icons.AutoMirrored.Filled.Chat
                            NoteFilter.NOTES -> Icons.Filled.Description
                            NoteFilter.TASKS -> Icons.Filled.CheckBox
                            NoteFilter.TRAVEL -> Icons.Filled.Flight
                        }
                        ProtrudingNotebookTab(
                            color = filter.tabColor,
                            icon = icon,
                            label = filter.label,
                            selected = selected,
                            onClick = {
                                activeFilter = filter
                                if (compactPortrait) portraitShowingEditor = false
                            }
                        )
                    }
                }

                // Tiny bottom-left metallic [>] button seen in 03_groovynotes_cuaderno.jpg
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp, bottom = 2.dp)
                        .size(24.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF9EA5B0), Color(0xFF6B727D)))
                        )
                        .border(0.8.dp, Color(0xFFD0D6DE), RoundedCornerShape(3.dp))
                        .clickable(onClick = onMinimize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Minimizar",
                        tint = Color(0xFF181C22),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 2. Spiral Notebook Body (Folded-Back Single-Page Pad in Portrait | Open Double-Page Spread in Landscape)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (compactPortrait) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top GroovyNotes Page-Flip Ribbon: [Índice Crema (N) | Hoja Rayada & Voz]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(Color(0xFF161A22))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (!portraitShowingEditor) PlayBookColors.GroovyMonthOchre else Color(0xFF262D38))
                                    .clickable { portraitShowingEditor = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Índice (${filteredNotes.size} notas)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (portraitShowingEditor) PlayBookColors.GroovyTabOrange else Color(0xFF262D38))
                                    .clickable { portraitShowingEditor = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Hoja Rayada & Voz",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (!portraitShowingEditor) {
                                GroovyLeftCreamPage(
                                    notes = filteredNotes,
                                    selectedNoteId = selectedNote?.id,
                                    searchQuery = searchQuery,
                                    sortOldestFirst = sortOldestFirst,
                                    onlyTagged = onlyTagged,
                                    lastDeletedNote = lastDeletedNote,
                                    isFoldedPortrait = true,
                                    onSearchChange = { searchQuery = it },
                                    onSelectNote = { id ->
                                        selectedNoteId = id
                                        isRecording = false
                                        portraitShowingEditor = true
                                    },
                                    onToggleSort = { sortOldestFirst = !sortOldestFirst },
                                    onToggleTagged = { onlyTagged = !onlyTagged },
                                    onToggleMode = {
                                        updateSelected { cur ->
                                            if (cur.mode == NoteMode.TEXT_MEMO) {
                                                val items = if (cur.checklistItems.isNotEmpty()) cur.checklistItems else {
                                                    cur.body.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                                        .map { ChecklistItem(nextChecklistId++, it, false) }
                                                        .ifEmpty { listOf(ChecklistItem(nextChecklistId++, "Nueva tarea", false)) }
                                                }
                                                cur.copy(mode = NoteMode.CHECKLIST, checklistItems = items)
                                            } else {
                                                val text = cur.body.ifBlank {
                                                    cur.checklistItems.joinToString("\n") { it.text }
                                                }
                                                cur.copy(mode = NoteMode.TEXT_MEMO, body = text)
                                            }
                                        }
                                    },
                                    onDeleteNote = ::deleteSelected,
                                    onUndoDelete = { deleted ->
                                        notes = listOf(deleted) + notes
                                        selectedNoteId = deleted.id
                                        lastDeletedNote = null
                                    },
                                    onCreateNew = ::createNewNote,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                GroovyRightWhiteRuledPage(
                                    note = selectedNote,
                                    isRecording = isRecording,
                                    recordingSeconds = recordingSeconds,
                                    isPlayingVoice = isPlayingVoice,
                                    onBack = { portraitShowingEditor = false },
                                    onHelpClick = {
                                        Toast.makeText(
                                            context,
                                            "GroovyNotes • ${notes.size} notas guardadas",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onToggleRecord = {
                                        if (!isRecording) {
                                            isRecording = true
                                            playFeedbackTone(ToneGenerator.TONE_PROP_BEEP)
                                        } else {
                                            isRecording = false
                                            val dur = recordingSeconds.coerceAtLeast(1)
                                            playFeedbackTone(ToneGenerator.TONE_PROP_ACK)
                                            updateSelected { it.copy(hasVoiceMemo = true, voiceDurationSec = dur) }
                                            Toast.makeText(context, "Nota de voz guardada (${dur}s)", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onPlayVoice = {
                                        val current = selectedNote
                                        if (current?.hasVoiceMemo == true) {
                                            isPlayingVoice = true
                                            playFeedbackTone(ToneGenerator.TONE_PROP_BEEP2)
                                            Toast.makeText(context, "Reproduciendo nota de voz (${current.voiceDurationSec}s)", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Pulsa el botón rojo para grabar una nota de voz", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onTitleChange = { title -> updateSelected { it.copy(title = title) } },
                                    onCycleCategory = {
                                        val vals = NoteCategory.entries
                                        updateSelected { cur ->
                                            val next = vals[(vals.indexOf(cur.category) + 1) % vals.size]
                                            cur.copy(category = next)
                                        }
                                    },
                                    onTagsChange = { tags -> updateSelected { it.copy(tags = tags) } },
                                    onBodyChange = { body -> updateSelected { it.copy(body = body) } },
                                    onToggleChecklistItem = { itemId ->
                                        updateSelected { cur ->
                                            cur.copy(
                                                checklistItems = cur.checklistItems.map { item ->
                                                    if (item.id == itemId) item.copy(checked = !item.checked) else item
                                                }
                                            )
                                        }
                                    },
                                    onAddChecklistItem = {
                                        updateSelected { cur ->
                                            cur.copy(
                                                checklistItems = cur.checklistItems + ChecklistItem(nextChecklistId++, "Nuevo elemento", false)
                                            )
                                        }
                                    },
                                    onPencilQuickEdit = {
                                        updateSelected { cur ->
                                            if (cur.mode == NoteMode.TEXT_MEMO) {
                                                val sep = if (cur.body.isEmpty() || cur.body.endsWith("\n")) "" else "\n"
                                                cur.copy(body = "${cur.body}$sep• ")
                                            } else {
                                                cur.copy(
                                                    checklistItems = cur.checklistItems + ChecklistItem(nextChecklistId++, "Nueva tarea", false)
                                                )
                                            }
                                        }
                                    },
                                    onAttachShare = ::shareCurrentNote,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // 9 Realistic 3D Silver Spiral Rings along the left spine edge of the folded notebook!
                            SpiralBinderNineRingsOverlay(
                                leftPageFraction = 0.0f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        GroovyLeftCreamPage(
                            notes = filteredNotes,
                            selectedNoteId = selectedNote?.id,
                            searchQuery = searchQuery,
                            sortOldestFirst = sortOldestFirst,
                            onlyTagged = onlyTagged,
                            lastDeletedNote = lastDeletedNote,
                            onSearchChange = { searchQuery = it },
                            onSelectNote = { id ->
                                selectedNoteId = id
                                isRecording = false
                            },
                            onToggleSort = { sortOldestFirst = !sortOldestFirst },
                            onToggleTagged = { onlyTagged = !onlyTagged },
                            onToggleMode = {
                                updateSelected { cur ->
                                    if (cur.mode == NoteMode.TEXT_MEMO) {
                                        val items = if (cur.checklistItems.isNotEmpty()) cur.checklistItems else {
                                            cur.body.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                                .map { ChecklistItem(nextChecklistId++, it, false) }
                                                .ifEmpty { listOf(ChecklistItem(nextChecklistId++, "Nueva tarea", false)) }
                                        }
                                        cur.copy(mode = NoteMode.CHECKLIST, checklistItems = items)
                                    } else {
                                        val text = cur.body.ifBlank {
                                            cur.checklistItems.joinToString("\n") { it.text }
                                        }
                                        cur.copy(mode = NoteMode.TEXT_MEMO, body = text)
                                    }
                                }
                            },
                            onDeleteNote = ::deleteSelected,
                            onUndoDelete = { deleted ->
                                notes = listOf(deleted) + notes
                                selectedNoteId = deleted.id
                                lastDeletedNote = null
                            },
                            onCreateNew = ::createNewNote,
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                        )

                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF080A0D))
                        )

                        GroovyRightWhiteRuledPage(
                            note = selectedNote,
                            isRecording = isRecording,
                            recordingSeconds = recordingSeconds,
                            isPlayingVoice = isPlayingVoice,
                            onBack = onMinimize,
                            onHelpClick = {
                                Toast.makeText(
                                    context,
                                    "GroovyNotes · ${notes.size} notas guardadas",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onToggleRecord = {
                                if (!isRecording) {
                                    isRecording = true
                                    playFeedbackTone(ToneGenerator.TONE_PROP_BEEP)
                                } else {
                                    isRecording = false
                                    val dur = recordingSeconds.coerceAtLeast(1)
                                    playFeedbackTone(ToneGenerator.TONE_PROP_ACK)
                                    updateSelected { it.copy(hasVoiceMemo = true, voiceDurationSec = dur) }
                                    Toast.makeText(context, "Nota de voz guardada (${dur}s)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onPlayVoice = {
                                val current = selectedNote
                                if (current?.hasVoiceMemo == true) {
                                    isPlayingVoice = true
                                    playFeedbackTone(ToneGenerator.TONE_PROP_BEEP2)
                                    Toast.makeText(context, "Reproduciendo nota de voz (${current.voiceDurationSec}s)", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Pulsa el botón rojo para grabar una nota de voz", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onTitleChange = { title -> updateSelected { it.copy(title = title) } },
                            onCycleCategory = {
                                val vals = NoteCategory.entries
                                updateSelected { cur ->
                                    val next = vals[(vals.indexOf(cur.category) + 1) % vals.size]
                                    cur.copy(category = next)
                                }
                            },
                            onTagsChange = { tags -> updateSelected { it.copy(tags = tags) } },
                            onBodyChange = { body -> updateSelected { it.copy(body = body) } },
                            onToggleChecklistItem = { itemId ->
                                updateSelected { cur ->
                                    cur.copy(
                                        checklistItems = cur.checklistItems.map { item ->
                                            if (item.id == itemId) item.copy(checked = !item.checked) else item
                                        }
                                    )
                                }
                            },
                            onAddChecklistItem = {
                                updateSelected { cur ->
                                    cur.copy(
                                        checklistItems = cur.checklistItems + ChecklistItem(nextChecklistId++, "Nuevo elemento", false)
                                    )
                                }
                            },
                            onPencilQuickEdit = {
                                updateSelected { cur ->
                                    if (cur.mode == NoteMode.TEXT_MEMO) {
                                        val sep = if (cur.body.isEmpty() || cur.body.endsWith("\n")) "" else "\n"
                                        cur.copy(body = "${cur.body}$sep• ")
                                    } else {
                                        cur.copy(
                                            checklistItems = cur.checklistItems + ChecklistItem(nextChecklistId++, "Nueva tarea", false)
                                        )
                                    }
                                }
                            },
                            onAttachShare = ::shareCurrentNote,
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight()
                        )
                    }

                    SpiralBinderNineRingsOverlay(
                        leftPageFraction = 0.38f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtrudingNotebookTab(
    color: Color,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tabShape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
    val tabWidth = if (selected) 41.dp else 35.dp

    Box(
        modifier = Modifier
            .width(tabWidth)
            .height(58.dp)
            .shadow(elevation = if (selected) 6.dp else 3.dp, shape = tabShape)
            .clip(tabShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        color.copy(alpha = 0.92f),
                        color,
                        color.copy(
                            red = (color.red * 0.84f).coerceIn(0f, 1f),
                            green = (color.green * 0.84f).coerceIn(0f, 1f),
                            blue = (color.blue * 0.84f).coerceIn(0f, 1f)
                        )
                    )
                )
            )
            .border(
                width = if (selected) 1.2.dp else 0.7.dp,
                color = if (selected) Color.White.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.25f),
                shape = tabShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Subtle upper gloss reflection on colored plastic tab
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(14.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun GroovyLeftCreamPage(
    notes: List<PlayBookNote>,
    selectedNoteId: Int?,
    searchQuery: String,
    sortOldestFirst: Boolean,
    onlyTagged: Boolean,
    lastDeletedNote: PlayBookNote?,
    isFoldedPortrait: Boolean = false,
    onSearchChange: (String) -> Unit,
    onSelectNote: (Int) -> Unit,
    onToggleSort: () -> Unit,
    onToggleTagged: () -> Unit,
    onToggleMode: () -> Unit,
    onDeleteNote: () -> Unit,
    onUndoDelete: (PlayBookNote) -> Unit,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groupedNotes = remember(notes) {
        notes.groupBy { it.monthGroup }.entries.toList()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFF6E8C7),
                        PlayBookColors.GroovyCreamPage,
                        PlayBookColors.GroovyCreamPage,
                        Color(0xFFEBD4A4)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isFoldedPortrait) 26.dp else 10.dp,
                    end = if (isFoldedPortrait) 12.dp else 22.dp,
                    top = 8.dp,
                    bottom = 6.dp
                )
        ) {
            // Top Recessed Cream Search Input Bar matching 03_groovynotes_cuaderno.jpg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFFAF0D6))
                    .border(1.dp, Color(0xFFE0C896), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Buscar notas...",
                            fontSize = 11.5.sp,
                            color = Color(0xFFB59B72)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 12.sp,
                            color = EspressoInk,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(PlayBookColors.GroovyTabOrange),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Buscar",
                    tint = Color(0xFFC5A26B),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Optional Undo Delete Strip
            if (lastDeletedNote != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFD9A86C))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Nota borrada",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "DESHACER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF2B1C0E),
                        modifier = Modifier.clickable { onUndoDelete(lastDeletedNote) }
                    )
                }
            }

            // Grouped Note List with Golden-Ochre Month Header Bars (#D9A86C)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                groupedNotes.forEach { (monthTitle, monthNotes) ->
                    item(key = "month_$monthTitle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            PlayBookColors.GroovyMonthOchre,
                                            PlayBookColors.GroovyMonthOchreDark
                                        )
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = monthTitle,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.3.sp
                            )
                            Text(
                                text = if (monthNotes.size == 1) "1 Note" else "${monthNotes.size} Notes",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    items(monthNotes, key = { it.id }) { note ->
                        GroovyNoteListRow(
                            note = note,
                            selected = note.id == selectedNoteId,
                            onClick = { onSelectNote(note.id) }
                        )
                    }
                }
            }

            // Bottom 5-Icon Classic Ochre Toolbar matching 03_groovynotes_cuaderno.jpg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = "Ordenar por fecha",
                        tint = if (sortOldestFirst) PlayBookColors.GroovyTabOrange else OchreIconColor,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onToggleSort)
                    )
                    Icon(
                        imageVector = Icons.Filled.LocalOffer,
                        contentDescription = "Filtrar etiquetas",
                        tint = if (onlyTagged) PlayBookColors.GroovyTabOrange else OchreIconColor,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onToggleTagged)
                    )
                }

                // Raised 3D White-Silver Square Settings / Mode Keycap centered (visible in 03 photo)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(5.dp))
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE0E5EE)))
                        )
                        .border(1.dp, Color(0xFFBDC5D0), RoundedCornerShape(5.dp))
                        .clickable(onClick = onToggleMode),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Alternar Texto / Tareas",
                        tint = Color(0xFF3E495C),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Borrar nota",
                        tint = OchreIconColor,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable(onClick = onDeleteNote)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = "Nueva nota",
                        tint = OchreIconColor,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable(onClick = onCreateNew)
                    )
                }
            }
        }

        // Subtle inner-spine shading along right edge of left page
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(14.dp)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0x2A59421E))
                    )
                )
        )
    }
}

@Composable
private fun GroovyNoteListRow(
    note: PlayBookNote,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFEAC58B), PlayBookColors.GroovySelectedRow)
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Date Column ("THU" / "17")
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = note.dayOfWeekShort,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF4C3C2A),
                    lineHeight = 10.sp
                )
                Text(
                    text = note.dayOfMonth,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = EspressoInk,
                    lineHeight = 18.sp
                )
            }

            // Thin vertical date divider rule
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(CreamDivider)
            )

            // Right Title Cell with Diagonal Colored Category Corner Triangle at Top-Left
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (note.category != NoteCategory.GENERAL) {
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(16.dp)
                    ) {
                        val tri = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(path = tri, color = note.category.accent)
                    }
                }

                Text(
                    text = note.title.ifBlank { "Untitled" },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = EspressoInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp, end = 8.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CreamDivider)
        )
    }
}

@Composable
private fun GroovyRightWhiteRuledPage(
    note: PlayBookNote?,
    isRecording: Boolean,
    recordingSeconds: Int,
    isPlayingVoice: Boolean,
    onBack: () -> Unit,
    onHelpClick: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayVoice: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCycleCategory: () -> Unit,
    onTagsChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onToggleChecklistItem: (Int) -> Unit,
    onAddChecklistItem: () -> Unit,
    onPencilQuickEdit: () -> Unit,
    onAttachShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
            .background(Color.White)
    ) {
        // Subtle inner-spine left paper curvature shadow
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(16.dp)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0x1E000000), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 26.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
        ) {
            // Top Action Row: Back (<-), Help (?), Red Circular Voice Record + Play, and Date on right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = WarmTanIconColor,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onBack)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Ayuda",
                        tint = WarmTanIconColor,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onHelpClick)
                    )
                }

                // Centered 3D White Circular Record Button with Vivid Red Dot + Play Triangle
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color.White, Color(0xFFEBEFF4)))
                            )
                            .border(
                                width = if (isRecording) 1.6.dp else 1.dp,
                                color = if (isRecording) Color(0xFFE53935) else Color(0xFFD5DCE4),
                                shape = CircleShape
                            )
                            .clickable(onClick = onToggleRecord),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isRecording) 12.dp else 11.dp)
                                .clip(if (isRecording) RoundedCornerShape(2.dp) else CircleShape)
                                .background(Color(0xFFE53935))
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Reproducir nota de voz",
                        tint = when {
                            isPlayingVoice -> Color(0xFF00B85C)
                            note?.hasVoiceMemo == true -> Color(0xFF7CB342)
                            else -> Color(0xFFDCE5C8)
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .clickable(onClick = onPlayVoice)
                    )

                    if (isRecording) {
                        Text(
                            text = String.format(Locale.US, "REC 00:%02d", recordingSeconds),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD32F2F)
                        )
                    } else if (note?.hasVoiceMemo == true) {
                        Text(
                            text = String.format(Locale.US, "00:%02d", note.voiceDurationSec),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6B8E23)
                        )
                    }
                }

                // Right-aligned formatted date ("Thu Dec. 17, 2026")
                Text(
                    text = note?.fullDateLabel ?: "Thu Dec. 17, 2026",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8C7A63),
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            if (note == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Selecciona o crea una nota",
                        fontSize = 15.sp,
                        color = Color(0xFF8C96A2)
                    )
                }
            } else {
                // Ruled White Paper Body with Pale Sky-Blue Horizontal Notebook Lines (#D5E6F5)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineStep = 30.dp.toPx()
                        var y = 34.dp.toPx()
                        while (y < size.height) {
                            drawLine(
                                color = PlayBookColors.GroovyRuledLine,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += lineStep
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Line 1: Bold Note Title ("DR.")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            if (note.title.isEmpty()) {
                                Text(
                                    text = "Título de la nota...",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB5BEC8),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            BasicTextField(
                                value = note.title,
                                onValueChange = onTitleChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF14181E)
                                ),
                                cursorBrush = SolidColor(PlayBookColors.GroovyTabOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 5.dp)
                            )
                        }

                        // Line 2: "Category:" & "Tags:" metadata line matching 03_groovynotes_cuaderno.jpg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .clickable(onClick = onCycleCategory),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Category:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF232830)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(note.category.accent)
                                )
                                Text(
                                    text = "${note.category.label} ▾",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF4A5462),
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier.weight(0.52f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Tags:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF232830)
                                )
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (note.tags.isEmpty()) {
                                        Text(
                                            text = "etiquetas...",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFFB4BDC7)
                                        )
                                    }
                                    BasicTextField(
                                        value = note.tags,
                                        onValueChange = onTagsChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF2F3845)
                                        ),
                                        cursorBrush = SolidColor(PlayBookColors.GroovyTabOrange),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Line 3+: Ruled Text Editor OR Interactive Checklist
                        if (note.mode == NoteMode.TEXT_MEMO) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                if (note.body.isEmpty()) {
                                    Text(
                                        text = "Escribe tu nota aquí...",
                                        fontSize = 15.sp,
                                        lineHeight = 30.sp,
                                        color = Color(0xFFB4BDC7)
                                    )
                                }
                                BasicTextField(
                                    value = note.body,
                                    onValueChange = onBodyChange,
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontSize = 15.sp,
                                        lineHeight = 30.sp,
                                        color = Color(0xFF181C22)
                                    ),
                                    cursorBrush = SolidColor(PlayBookColors.GroovyTabOrange),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(340.dp)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                            ) {
                                note.checklistItems.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(30.dp)
                                            .clickable { onToggleChecklistItem(item.id) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (item.checked) PlayBookColors.GroovyTabPurple else Color.White)
                                                .border(1.2.dp, PlayBookColors.GroovyTabPurple, RoundedCornerShape(3.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.checked) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.text,
                                            fontSize = 14.sp,
                                            color = if (item.checked) Color(0xFF8C95A2) else Color(0xFF181C22),
                                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "+ Añadir tarea",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlayBookColors.GroovyTabPurple,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .clickable(onClick = onAddChecklistItem)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Floating Action Icons: Pencil (Edit) & Paperclip (Attach / Share) matching 03 photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar / Insertar viñeta",
                        tint = Color(0xFF8E96A0),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onPencilQuickEdit)
                    )
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = "Adjuntar / Compartir",
                        tint = Color(0xFF8E96A0),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onAttachShare)
                    )
                }
            }
        }
    }
}

/**
 * Draws the iconic 9 realistic 3D silver metallic spiral binder rings grouped in 3 sets of 3
 * bridging across the black spine slit between the left cream page and right white ruled page.
 */
@Composable
private fun SpiralBinderNineRingsOverlay(
    leftPageFraction: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val spineCenterX = size.width * leftPageFraction + 3.dp.toPx()
        val ringSpanHalf = 19.dp.toPx()
        val holeR = 4.6.dp.toPx()
        val barH = 5.6.dp.toPx()

        // 3 groups of 3 rings = 9 metallic silver rings matching 03_groovynotes_cuaderno.jpg
        val ringFractions = listOf(
            0.075f, 0.160f, 0.245f,
            0.415f, 0.500f, 0.585f,
            0.755f, 0.840f, 0.925f
        )

        ringFractions.forEach { fy ->
            val cy = size.height * fy
            val leftHoleX = spineCenterX - ringSpanHalf
            val rightHoleX = spineCenterX + ringSpanHalf

            // Punched dark binder holes on left cream page and right white page
            drawCircle(
                color = Color(0xFF202226),
                radius = holeR,
                center = Offset(leftHoleX, cy)
            )
            drawCircle(
                color = Color(0xFF0A0C0F),
                radius = holeR * 0.72f,
                center = Offset(leftHoleX, cy)
            )
            drawCircle(
                color = Color(0xFF202226),
                radius = holeR,
                center = Offset(rightHoleX, cy)
            )
            drawCircle(
                color = Color(0xFF0A0C0F),
                radius = holeR * 0.72f,
                center = Offset(rightHoleX, cy)
            )

            // Soft cast drop shadow beneath each 3D spiral wire ring
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.36f),
                topLeft = Offset(leftHoleX - 1.dp.toPx(), cy - barH / 2f + 2.5.dp.toPx()),
                size = Size(ringSpanHalf * 2f + 2.dp.toPx(), barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )

            // 3D cylindrical brushed silver-chrome metallic ring body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF6B737D),
                        Color(0xFFF6F9FC),
                        Color(0xFFD5DCE4),
                        Color(0xFF6D7580),
                        Color(0xFF343940)
                    ),
                    startY = cy - barH / 2f,
                    endY = cy + barH / 2f
                ),
                topLeft = Offset(leftHoleX - 1.dp.toPx(), cy - barH / 2f),
                size = Size(ringSpanHalf * 2f + 2.dp.toPx(), barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )

            // Crisp metallic specular highlight along the top ridge of the spiral ring
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(leftHoleX + 2.dp.toPx(), cy - barH * 0.22f),
                end = Offset(rightHoleX - 2.dp.toPx(), cy - barH * 0.22f),
                strokeWidth = 1.1.dp.toPx()
            )
        }
    }
}
