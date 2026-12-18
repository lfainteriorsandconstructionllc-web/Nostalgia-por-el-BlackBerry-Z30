package com.lfa.bbz30.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10ThemeModeChip
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.BB10ThemedTextField
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledAppsStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class HubDateSection(
    val key: String,
    val title: String,
    val latestMillis: Long,
    val messages: List<HubMessage>
)

@Composable
fun Z30HubScreen(
    onBack: (() -> Unit)? = null,
    isPeekOverlay: Boolean = false
) {
    val context = LocalContext.current
    remember(context) {
        BB10HubRepository.initialize(context)
        true
    }

    val allMessages by BB10HubRepository.messages.collectAsState()
    val accounts by BB10HubRepository.accounts.collectAsState()
    val agendaItems by BB10HubRepository.agendaItems.collectAsState()
    val listenerConnected by BB10HubRepository.listenerConnected.collectAsState()

    if (isPeekOverlay) {
        Z30HubPeekOverlay(
            messages = allMessages.filterNot { it.isArchived || it.isDraft },
            listenerConnected = listenerConnected
        )
        return
    }

    val palette = BB10ThemeState.palette
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val deviceApps by InstalledAppsStore.apps.collectAsState()

    LaunchedEffect(Unit) {
        InstalledAppsStore.loadIfNeeded(context)
    }

    var hasNotificationPermission by remember {
        mutableStateOf(BB10NotificationListenerService.isNotificationAccessEnabled(context))
    }
    var isDefaultHome by remember {
        mutableStateOf(DefaultLauncherHelper.isDefaultHomeLauncher(context))
    }
    var currentHomeLabel by remember {
        mutableStateOf(DefaultLauncherHelper.currentHomeLauncherLabel(context))
    }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = DefaultLauncherHelper.isDefaultHomeLauncher(context)
        currentHomeLabel = DefaultLauncherHelper.currentHomeLauncherLabel(context)
    }

    val requestDefaultHome: () -> Unit = {
        val roleIntent = DefaultLauncherHelper.createRoleHomeRequestIntent(context)
        if (roleIntent != null) {
            val launched = runCatching {
                roleHomeLauncher.launch(roleIntent)
                true
            }.getOrDefault(false)
            if (!launched) {
                runCatching { DefaultLauncherHelper.openHomeSettings(context) }
            }
        } else {
            runCatching { DefaultLauncherHelper.openHomeSettings(context) }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission =
                    BB10NotificationListenerService.isNotificationAccessEnabled(context)
                isDefaultHome = DefaultLauncherHelper.isDefaultHomeLauncher(context)
                currentHomeLabel = DefaultLauncherHelper.currentHomeLauncherLabel(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedEcosystem by remember { mutableStateOf(HubEcosystem.BLACKBERRY) }
    var selectedCategory by remember { mutableStateOf(HubCategory.ALL) }
    var selectedFolder by remember { mutableStateOf(HubDrawerFolder.ALL_HUB) }
    var pinchFilter by remember { mutableStateOf(HubPinchFilter.ALL) }

    var showDrawer by remember { mutableStateOf(false) }
    var agendaPeekExpanded by remember { mutableStateOf(false) }
    var showAddAgendaRow by remember { mutableStateOf(false) }
    var newAgendaTime by remember { mutableStateOf("16:30") }
    var newAgendaTitle by remember { mutableStateOf("") }

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMessageId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf<HubMessage?>(null) }
    var showCompose by remember { mutableStateOf(false) }
    var showAccounts by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }
    var expandedRowActionsId by remember { mutableStateOf<String?>(null) }

    // Bulk multi-select state & collapsed date sections
    val selectedBulkIds = remember { mutableStateListOf<String>() }
    val collapsedDateKeys = remember { mutableStateListOf<String>() }
    val isMultiSelectMode = selectedBulkIds.isNotEmpty()

    // Compute filtered stream according to Drawer Folder, Category Tab, Pinch Filter & Search Query
    val filteredMessages = remember(
        allMessages,
        selectedFolder,
        selectedCategory,
        pinchFilter,
        searchQuery
    ) {
        val q = searchQuery.trim().lowercase()
        allMessages.filter { msg ->
            val folderMatch = when (selectedFolder) {
                HubDrawerFolder.ALL_HUB -> !msg.isArchived && !msg.isDraft
                HubDrawerFolder.PRIORITY_HUB -> !msg.isArchived && !msg.isDraft && (msg.isHighPriority || msg.isStarred)
                HubDrawerFolder.UNREAD -> !msg.isArchived && !msg.isDraft && msg.isUnread
                HubDrawerFolder.ATTACHMENTS -> !msg.isArchived && !msg.isDraft && msg.hasAttachments
                HubDrawerFolder.BBM -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.BBM
                HubDrawerFolder.WHATSAPP -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.WHATSAPP
                HubDrawerFolder.CORPORATE_MAIL -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.CORPORATE_EMAIL
                HubDrawerFolder.PERSONAL_MAIL -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.PERSONAL_EMAIL
                HubDrawerFolder.SMS -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.SMS
                HubDrawerFolder.CALLS -> !msg.isArchived && !msg.isDraft && msg.sourceType == HubSourceType.MISSED_CALL
                HubDrawerFolder.SOCIAL_LIVE -> !msg.isArchived && !msg.isDraft &&
                    (msg.sourceType == HubSourceType.SOCIAL || msg.sourceType == HubSourceType.LIVE_NOTIFICATION || msg.sourceType == HubSourceType.SYSTEM_ALERT)
                HubDrawerFolder.SNOOZED -> !msg.isArchived && msg.isSnoozed
                HubDrawerFolder.SENT -> msg.isSent && !msg.isDraft
                HubDrawerFolder.DRAFTS -> msg.isDraft
                HubDrawerFolder.ARCHIVED -> msg.isArchived
            }

            val categoryMatch = selectedCategory == HubCategory.ALL ||
                msg.sourceType.category == selectedCategory

            val pinchMatch = when (pinchFilter) {
                HubPinchFilter.ALL -> true
                HubPinchFilter.UNREAD -> msg.isUnread
                HubPinchFilter.PRIORITY -> msg.isHighPriority || msg.isStarred
                HubPinchFilter.ATTACHMENTS -> msg.hasAttachments
                HubPinchFilter.SNOOZED -> msg.isSnoozed
            }

            val queryMatch = q.isEmpty() ||
                msg.sender.lowercase().contains(q) ||
                msg.subject.lowercase().contains(q) ||
                msg.preview.lowercase().contains(q) ||
                msg.accountLabel.lowercase().contains(q) ||
                msg.attachments.any { it.lowercase().contains(q) }

            folderMatch && categoryMatch && pinchMatch && queryMatch
        }
    }

    val activeMessageIndex = remember(filteredMessages, selectedMessageId) {
        selectedMessageId?.let { id -> filteredMessages.indexOfFirst { it.id == id } } ?: -1
    }
    val activeMessage = remember(allMessages, selectedMessageId) {
        selectedMessageId?.let { id -> allMessages.firstOrNull { it.id == id } }
    }

    if (showCompose || editingDraft != null) {
        HubComposeSheet(
            accounts = accounts,
            initialDraft = editingDraft,
            onCancel = {
                showCompose = false
                editingDraft = null
            },
            onSaveDraft = { draftId, recipient, subject, body, sourceType, accountLabel, highPrio, attachments ->
                BB10HubRepository.saveDraftMessage(
                    existingDraftId = draftId,
                    recipient = recipient,
                    subject = subject,
                    body = body,
                    sourceType = sourceType,
                    accountLabel = accountLabel,
                    isHighPriority = highPrio,
                    attachments = attachments
                )
                showCompose = false
                editingDraft = null
            },
            onSend = { recipient, subject, body, sourceType, accountLabel, highPrio, attachments, draftId ->
                BB10HubRepository.composeNewMessage(
                    recipient = recipient,
                    subject = subject,
                    body = body,
                    sourceType = sourceType,
                    accountLabel = accountLabel,
                    isHighPriority = highPrio,
                    attachments = attachments,
                    existingDraftId = draftId
                )
                showCompose = false
                editingDraft = null
            }
        )
        return
    }

    if (showAccounts) {
        HubAccountsConfigSheet(
            accounts = accounts,
            onBack = { showAccounts = false },
            onSaveAccount = { BB10HubRepository.saveAccount(it) },
            onDeleteAccount = { BB10HubRepository.deleteAccount(it) }
        )
        return
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideHorizontal = maxWidth >= 580.dp && !isPeekOverlay

    if (!isWideHorizontal && activeMessage != null) {
        HubMessageDetailView(
            message = activeMessage,
            hasPrevious = activeMessageIndex > 0,
            hasNext = activeMessageIndex in 0 until filteredMessages.lastIndex,
            onPreviousMessage = {
                if (activeMessageIndex > 0) {
                    val prev = filteredMessages[activeMessageIndex - 1]
                    BB10HubRepository.markRead(prev.id, read = true)
                    selectedMessageId = prev.id
                }
            },
            onNextMessage = {
                if (activeMessageIndex in 0 until filteredMessages.lastIndex) {
                    val next = filteredMessages[activeMessageIndex + 1]
                    BB10HubRepository.markRead(next.id, read = true)
                    selectedMessageId = next.id
                }
            },
            onBack = { selectedMessageId = null },
            onToggleUnread = { BB10HubRepository.toggleRead(activeMessage.id) },
            onToggleStar = { BB10HubRepository.toggleStar(activeMessage.id) },
            onSnooze = { option -> BB10HubRepository.snoozeMessage(activeMessage.id, option) },
            onClearSnooze = { BB10HubRepository.clearSnooze(activeMessage.id) },
            onShare = { shareHubMessageToRemember(context, activeMessage) },
            onArchive = {
                BB10HubRepository.archiveMessage(activeMessage.id, !activeMessage.isArchived)
                selectedMessageId = null
            },
            onDelete = {
                BB10HubRepository.deleteMessage(activeMessage.id)
                selectedMessageId = null
            },
            onSendReply = { reply ->
                BB10HubRepository.addQuickReply(activeMessage.id, reply)
            }
        )
        return@BoxWithConstraints
    }

    val unreadCount = remember(allMessages) {
        allMessages.count { !it.isArchived && !it.isDraft && it.isUnread }
    }
    val dateSections = remember(filteredMessages) {
        groupMessagesByBB10Date(filteredMessages)
    }

    val isLiveActive = hasNotificationPermission || listenerConnected
    val listState = rememberLazyListState()

    // Signature BB10 Hub Top Pull-Down Overscroll Detector to reveal Today's Upcoming Agenda!
    val agendaPullConnection = remember(listState) {
        object : NestedScrollConnection {
            private var pullAccum = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -18f && agendaPeekExpanded && listState.firstVisibleItemIndex > 0) {
                    agendaPeekExpanded = false
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    available.y > 0f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    pullAccum += available.y
                    if (pullAccum > 58f) {
                        agendaPeekExpanded = true
                        pullAccum = 0f
                    }
                } else {
                    pullAccum = 0f
                }
                return Offset.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top 3-Tab Ecosystem Bar (BlackBerry | Google | Samsung)
            HubEcosystemTopBar(
                selected = selectedEcosystem,
                unreadCount = unreadCount,
                onSelect = { ecosystem ->
                    selectedEcosystem = ecosystem
                    showOverflow = false
                    showDrawer = false
                }
            )

            when (selectedEcosystem) {
                HubEcosystem.BLACKBERRY -> {
                    if (isMultiSelectMode) {
                        // BB10 Multi-Select Bulk Header Bar
                        HubBulkSelectionHeader(
                            selectedCount = selectedBulkIds.size,
                            onClear = { selectedBulkIds.clear() },
                            onSelectAll = {
                                selectedBulkIds.clear()
                                selectedBulkIds.addAll(filteredMessages.map { it.id })
                            },
                            onAction = { action ->
                                BB10HubRepository.performBulkAction(selectedBulkIds.toSet(), action)
                                selectedBulkIds.clear()
                            }
                        )
                    } else {
                        BB10TopHeader(
                            title = if (selectedFolder == HubDrawerFolder.ALL_HUB) "BlackBerry Hub" else selectedFolder.label,
                            subtitle = "$unreadCount sin leer • ${filteredMessages.size} mensajes",
                            followTheme = true,
                            leading = {
                                // BB10 Hub Left Accounts & Folders Drawer Button (`☰`)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (showDrawer) BB10Colors.ElectricBlue.copy(alpha = 0.20f)
                                            else palette.surfaceSubtle
                                        )
                                        .border(
                                            1.dp,
                                            if (showDrawer) BB10Colors.ElectricBlue else palette.bevel,
                                            RoundedCornerShape(3.dp)
                                        )
                                        .clickable { showDrawer = !showDrawer },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Cuentas y Carpetas del Hub",
                                        tint = if (showDrawer) BB10Colors.ElectricBlue else palette.inkPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    // Direct 1-tap Dark Mode / Light Mode Switch!
                                    BB10ThemeModeChip()

                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(palette.surfaceSubtle)
                                            .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                                            .clickable { BB10HubRepository.markAllRead() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = "Marcar todo leído",
                                            tint = BB10Colors.ElectricBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }

                    // Notification Access Status Banner
                    if (!isLiveActive && !bannerDismissed) {
                        NotificationAccessBanner(
                            onEnable = {
                                BB10NotificationListenerService.openNotificationAccessSettings(context)
                            },
                            onDismiss = { bannerDismissed = true }
                        )
                    }

                    // Category Tab Strip (Todo | Correo | Mensajes | Llamadas/Alertas)
                    val categories = HubCategory.entries
                    HubThemedTabStrip(
                        tabs = categories.map { it.label },
                        selectedIndex = categories.indexOf(selectedCategory),
                        onSelect = { idx -> selectedCategory = categories[idx] }
                    )

                    // Signature BB10 Pinch-to-Filter Quick Strip + Agenda Peek Handle
                    HubPinchAndAgendaControlBar(
                        activePinchFilter = pinchFilter,
                        onSelectPinchFilter = { pinchFilter = it },
                        agendaExpanded = agendaPeekExpanded,
                        agendaCount = agendaItems.count { !it.isCompleted },
                        onToggleAgenda = { agendaPeekExpanded = !agendaPeekExpanded }
                    )

                    // Signature BB10 Pull-Down Upcoming Calendar / Agenda Peek Panel
                    AnimatedVisibility(
                        visible = agendaPeekExpanded,
                        enter = expandVertically(spring(stiffness = 500f)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        HubUpcomingAgendaPeekSection(
                            items = agendaItems,
                            showAddRow = showAddAgendaRow,
                            newTime = newAgendaTime,
                            newTitle = newAgendaTitle,
                            onNewTimeChange = { newAgendaTime = it },
                            onNewTitleChange = { newAgendaTitle = it },
                            onToggleAddRow = { showAddAgendaRow = !showAddAgendaRow },
                            onSaveNewItem = {
                                if (newAgendaTitle.isNotBlank()) {
                                    BB10HubRepository.addAgendaItem(
                                        timeLabel = newAgendaTime,
                                        title = newAgendaTitle,
                                        location = "Agenda BB10 Hub"
                                    )
                                    newAgendaTitle = ""
                                    showAddAgendaRow = false
                                }
                            },
                            onToggleCompleted = { BB10HubRepository.toggleAgendaCompleted(it) },
                            onCollapse = { agendaPeekExpanded = false }
                        )
                    }

                    // Collapsible Instant Search Bar
                    if (searchExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surfaceSubtle)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BB10ThemedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = "Buscar remitente, asunto, cuenta o adjunto...",
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(palette.surface)
                                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                                    .clickable {
                                        if (searchQuery.isNotEmpty()) {
                                            searchQuery = ""
                                        } else {
                                            searchExpanded = false
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cerrar búsqueda",
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        BB10Divider(color = palette.divider)
                    }

                    // Chronological Unified Hub Stream (horizontal split-pane on unfolded Z Fold / landscape!)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                    Box(
                        modifier = Modifier
                            .weight(if (isWideHorizontal) 0.44f else 1f)
                            .fillMaxHeight()
                            .background(palette.canvas)
                            .nestedScroll(agendaPullConnection)
                            .pointerInput(Unit) {
                                // Signature BB10 Two-Finger Pinch-to-Filter Detector
                                awaitEachGesture {
                                    var cumulativeZoom = 1f
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.size >= 2) {
                                            val zoom = event.calculateZoom()
                                            cumulativeZoom *= zoom
                                            if (cumulativeZoom < 0.80f) {
                                                pinchFilter = if (pinchFilter == HubPinchFilter.ALL) {
                                                    HubPinchFilter.UNREAD
                                                } else {
                                                    HubPinchFilter.PRIORITY
                                                }
                                                cumulativeZoom = 1f
                                            } else if (cumulativeZoom > 1.24f) {
                                                pinchFilter = HubPinchFilter.ALL
                                                cumulativeZoom = 1f
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    ) {
                        if (filteredMessages.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Sin mensajes en esta vista",
                                    style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Carpeta: ${selectedFolder.label} • Filtro: ${pinchFilter.label}",
                                    style = BB10Typography.BodySecondary.copy(color = palette.inkSecondary)
                                )
                                if (pinchFilter != HubPinchFilter.ALL || selectedFolder != HubDrawerFolder.ALL_HUB) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(BB10Colors.ElectricBlue)
                                            .clickable {
                                                pinchFilter = HubPinchFilter.ALL
                                                selectedFolder = HubDrawerFolder.ALL_HUB
                                                selectedCategory = HubCategory.ALL
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "Mostrar Todo el Hub",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                dateSections.forEach { section ->
                                    val isCollapsed = section.key in collapsedDateKeys
                                    item(key = "date_hdr_${section.key}") {
                                        HubDateSectionHeader(
                                            title = section.title,
                                            count = section.messages.size,
                                            unreadInSection = section.messages.count { it.isUnread },
                                            isCollapsed = isCollapsed,
                                            onToggleCollapse = {
                                                if (isCollapsed) collapsedDateKeys.remove(section.key)
                                                else collapsedDateKeys.add(section.key)
                                            },
                                            onMarkPriorRead = {
                                                BB10HubRepository.markReadAtOrBefore(section.latestMillis)
                                            }
                                        )
                                    }

                                    if (!isCollapsed) {
                                        items(
                                            items = section.messages,
                                            key = { it.id }
                                        ) { msg ->
                                            val isSelectedBulk = msg.id in selectedBulkIds
                                            HubStreamRow(
                                                message = msg,
                                                isMultiSelectMode = isMultiSelectMode,
                                                isSelectedBulk = isSelectedBulk,
                                                actionsExpanded = expandedRowActionsId == msg.id,
                                                onClick = {
                                                    if (isMultiSelectMode) {
                                                        if (isSelectedBulk) selectedBulkIds.remove(msg.id)
                                                        else selectedBulkIds.add(msg.id)
                                                    } else if (msg.isDraft) {
                                                        editingDraft = msg
                                                    } else {
                                                        BB10HubRepository.markRead(msg.id, read = true)
                                                        selectedMessageId = msg.id
                                                    }
                                                },
                                                onLongClick = {
                                                    if (isSelectedBulk) selectedBulkIds.remove(msg.id)
                                                    else selectedBulkIds.add(msg.id)
                                                },
                                                onToggleActions = {
                                                    expandedRowActionsId =
                                                        if (expandedRowActionsId == msg.id) null else msg.id
                                                },
                                                onToggleRead = {
                                                    BB10HubRepository.toggleRead(msg.id)
                                                    expandedRowActionsId = null
                                                },
                                                onToggleFlag = {
                                                    BB10HubRepository.toggleStar(msg.id)
                                                },
                                                onSnooze = { option ->
                                                    BB10HubRepository.snoozeMessage(msg.id, option)
                                                    expandedRowActionsId = null
                                                },
                                                onClearSnooze = {
                                                    BB10HubRepository.clearSnooze(msg.id)
                                                    expandedRowActionsId = null
                                                },
                                                onCallNumber = {
                                                    launchHubDialerIntent(context, msg.senderAddress)
                                                },
                                                onShareToRemember = {
                                                    shareHubMessageToRemember(context, msg)
                                                    expandedRowActionsId = null
                                                },
                                                onArchive = {
                                                    BB10HubRepository.archiveMessage(msg.id, !msg.isArchived)
                                                    expandedRowActionsId = null
                                                },
                                                onDelete = {
                                                    BB10HubRepository.deleteMessage(msg.id)
                                                    expandedRowActionsId = null
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isWideHorizontal) {
                        val paneMsg = activeMessage ?: filteredMessages.firstOrNull()
                        val paneIdx = paneMsg?.let { m -> filteredMessages.indexOfFirst { it.id == m.id } } ?: -1
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.divider)
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight()
                                .background(palette.surface)
                        ) {
                            if (paneMsg != null) {
                                HubMessageDetailView(
                                    message = paneMsg,
                                    hasPrevious = paneIdx > 0,
                                    hasNext = paneIdx in 0 until filteredMessages.lastIndex,
                                    onPreviousMessage = {
                                        if (paneIdx > 0) {
                                            val prev = filteredMessages[paneIdx - 1]
                                            BB10HubRepository.markRead(prev.id, read = true)
                                            selectedMessageId = prev.id
                                        }
                                    },
                                    onNextMessage = {
                                        if (paneIdx in 0 until filteredMessages.lastIndex) {
                                            val next = filteredMessages[paneIdx + 1]
                                            BB10HubRepository.markRead(next.id, read = true)
                                            selectedMessageId = next.id
                                        }
                                    },
                                    onBack = { selectedMessageId = null },
                                    onToggleUnread = { BB10HubRepository.toggleRead(paneMsg.id) },
                                    onToggleStar = { BB10HubRepository.toggleStar(paneMsg.id) },
                                    onSnooze = { option -> BB10HubRepository.snoozeMessage(paneMsg.id, option) },
                                    onClearSnooze = { BB10HubRepository.clearSnooze(paneMsg.id) },
                                    onShare = { shareHubMessageToRemember(context, paneMsg) },
                                    onArchive = {
                                        BB10HubRepository.archiveMessage(paneMsg.id, !paneMsg.isArchived)
                                    },
                                    onDelete = {
                                        BB10HubRepository.deleteMessage(paneMsg.id)
                                    },
                                    onSendReply = { reply ->
                                        BB10HubRepository.addQuickReply(paneMsg.id, reply)
                                    }
                                )
                            }
                        }
                    }
                    }

                    BB10ActionBar(
                        onBack = onBack,
                        followTheme = true,
                        actions = listOf(
                            BB10ActionItem(
                                label = "Redactar",
                                icon = Icons.Filled.Edit,
                                isSignature = true,
                                onClick = { showCompose = true }
                            ),
                            BB10ActionItem(
                                label = "Buscar",
                                icon = Icons.Filled.Search,
                                selected = searchExpanded,
                                onClick = { searchExpanded = !searchExpanded }
                            ),
                            BB10ActionItem(
                                label = "Agenda",
                                icon = Icons.Filled.CalendarMonth,
                                selected = agendaPeekExpanded,
                                onClick = { agendaPeekExpanded = !agendaPeekExpanded }
                            ),
                            BB10ActionItem(
                                label = "Cuentas",
                                icon = Icons.Filled.AccountBox,
                                selected = showDrawer,
                                onClick = { showDrawer = !showDrawer }
                            )
                        ),
                        onOverflowClick = { showOverflow = !showOverflow }
                    )
                }

                HubEcosystem.GOOGLE -> {
                    GoogleHubPanel(
                        deviceApps = deviceApps,
                        allMessages = allMessages,
                        isLiveActive = isLiveActive,
                        onSelectMessage = { msg ->
                            BB10HubRepository.markRead(msg.id, read = true)
                            selectedMessageId = msg.id
                        },
                        onRefreshApps = {
                            coroutineScope.launch {
                                InstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                            }
                        },
                        onEnableNotifications = {
                            BB10NotificationListenerService.openNotificationAccessSettings(context)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BB10ActionBar(
                        onBack = onBack,
                        followTheme = true,
                        actions = listOf(
                            BB10ActionItem(
                                label = "Discover",
                                icon = Icons.Filled.Explore,
                                isSignature = true,
                                onClick = { launchGoogleDiscover(context) }
                            ),
                            BB10ActionItem(
                                label = "Recargar",
                                icon = Icons.Filled.Refresh,
                                onClick = {
                                    coroutineScope.launch {
                                        InstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                                    }
                                }
                            ),
                            BB10ActionItem(
                                label = "Inicio",
                                icon = Icons.Filled.SwapHoriz,
                                onClick = requestDefaultHome
                            )
                        )
                    )
                }

                HubEcosystem.SAMSUNG -> {
                    SamsungHubPanel(
                        deviceApps = deviceApps,
                        allMessages = allMessages,
                        isLiveActive = isLiveActive,
                        isDefaultHome = isDefaultHome,
                        currentHomeLabel = currentHomeLabel,
                        onSelectMessage = { msg ->
                            BB10HubRepository.markRead(msg.id, read = true)
                            selectedMessageId = msg.id
                        },
                        onRefreshApps = {
                            coroutineScope.launch {
                                InstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                            }
                        },
                        onEnableNotifications = {
                            BB10NotificationListenerService.openNotificationAccessSettings(context)
                        },
                        onRequestDefaultHome = requestDefaultHome,
                        modifier = Modifier.weight(1f)
                    )
                    BB10ActionBar(
                        onBack = onBack,
                        followTheme = true,
                        actions = listOf(
                            BB10ActionItem(
                                label = "One UI",
                                icon = Icons.Filled.Home,
                                isSignature = true,
                                onClick = {
                                    val ok = runCatching {
                                        DefaultLauncherHelper.launchHomeLauncherPackage(
                                            context,
                                            "com.sec.android.app.launcher"
                                        )
                                    }.getOrDefault(false)
                                    if (!ok) {
                                        runCatching { DefaultLauncherHelper.openHomeSettings(context) }
                                    }
                                }
                            ),
                            BB10ActionItem(
                                label = "Recargar",
                                icon = Icons.Filled.Refresh,
                                onClick = {
                                    coroutineScope.launch {
                                        InstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                                    }
                                }
                            ),
                            BB10ActionItem(
                                label = "Inicio",
                                icon = Icons.Filled.SwapHoriz,
                                onClick = requestDefaultHome
                            )
                        )
                    )
                }
            }
        }

        // Signature BB10 Left Slide-Out Hub Accounts & Folders Drawer
        AnimatedVisibility(
            visible = showDrawer,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it })
        ) {
            HubAccountsLeftDrawer(
                allMessages = allMessages,
                accounts = accounts,
                selectedFolder = selectedFolder,
                onSelectFolder = { folder ->
                    selectedFolder = folder
                    selectedCategory = HubCategory.ALL
                    showDrawer = false
                },
                onOpenAccountsConfig = {
                    showDrawer = false
                    showAccounts = true
                },
                onDismiss = { showDrawer = false }
            )
        }

        // BB10 Industrial Overflow Menu (Theme-aware Dark/Light)
        if (showOverflow) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable { showOverflow = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 58.dp)
                        .width(235.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                ) {
                    OverflowActionRow(
                        label = if (BB10ThemeState.isDark) "☀ Cambiar a Modo Claro" else "☾ Cambiar a Modo Oscuro"
                    ) {
                        BB10ThemeState.toggleThemeMode(context)
                        showOverflow = false
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("✓ Marcar Todo como Leído") {
                        BB10HubRepository.markAllRead()
                        showOverflow = false
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("☑ Selección Múltiple") {
                        showOverflow = false
                        filteredMessages.firstOrNull()?.let { selectedBulkIds.add(it.id) }
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow(
                        if (selectedFolder == HubDrawerFolder.ARCHIVED) "Volver a Todo el Hub" else "Ver Archivados"
                    ) {
                        selectedFolder = if (selectedFolder == HubDrawerFolder.ARCHIVED) {
                            HubDrawerFolder.ALL_HUB
                        } else {
                            HubDrawerFolder.ARCHIVED
                        }
                        showOverflow = false
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("Ver Borradores") {
                        selectedFolder = HubDrawerFolder.DRAFTS
                        showOverflow = false
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("Configurar IMAP / SMTP") {
                        showOverflow = false
                        showAccounts = true
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("Permiso Notificaciones Android") {
                        BB10NotificationListenerService.openNotificationAccessSettings(context)
                        showOverflow = false
                    }
                    BB10Divider(color = palette.divider)
                    OverflowActionRow("Launcher Predeterminado") {
                        showOverflow = false
                        requestDefaultHome()
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HubBulkSelectionHeader(
    selectedCount: Int,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onAction: (HubBulkAction) -> Unit
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.selectedRowBg)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Cancelar selección",
                tint = palette.inkPrimary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onClear)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$selectedCount seleccionados",
                color = palette.inkPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .clickable(onClick = onSelectAll)
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "TODOS",
                    color = BB10Colors.ElectricBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                imageVector = Icons.Filled.MarkEmailRead,
                contentDescription = "Leído",
                tint = BB10Colors.ElectricBlue,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onAction(HubBulkAction.MARK_READ) }
            )
            Icon(
                imageVector = Icons.Filled.Flag,
                contentDescription = "Bandera",
                tint = BB10Colors.BB10Orange,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onAction(HubBulkAction.FLAG) }
            )
            Icon(
                imageVector = Icons.Filled.Archive,
                contentDescription = "Archivar",
                tint = palette.inkSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onAction(HubBulkAction.ARCHIVE) }
            )
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Eliminar",
                tint = BB10Colors.AlertRed,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onAction(HubBulkAction.DELETE) }
            )
        }
    }
    BB10Divider(color = BB10Colors.ElectricBlue)
}

@Composable
private fun HubPinchAndAgendaControlBar(
    activePinchFilter: HubPinchFilter,
    onSelectPinchFilter: (HubPinchFilter) -> Unit,
    agendaExpanded: Boolean,
    agendaCount: Int,
    onToggleAgenda: () -> Unit
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        // Pull-down Upcoming Agenda handle strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (agendaExpanded) BB10Colors.ElectricBlue.copy(alpha = 0.14f)
                    else palette.surfaceSubtle
                )
                .clickable(onClick = onToggleAgenda)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PRÓXIMA AGENDA DE HOY ($agendaCount) • Desliza abajo o toca",
                    color = palette.inkPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (agendaExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = BB10Colors.ElectricBlue,
                modifier = Modifier.size(16.dp)
            )
        }
        BB10Divider(color = palette.divider)

        // Pinch-to-Filter Quick Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = "Filtro Pinch BB10",
                tint = BB10Colors.ElectricBlue,
                modifier = Modifier.size(15.dp)
            )
            HubPinchFilter.entries.forEach { filter ->
                val active = filter == activePinchFilter
                Box(
                    modifier = Modifier
                        .height(25.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (active) BB10Colors.ElectricBlue.copy(alpha = if (palette.isDark) 0.25f else 0.14f)
                            else palette.surfaceSubtle
                        )
                        .border(
                            1.dp,
                            if (active) BB10Colors.ElectricBlue else palette.divider,
                            RoundedCornerShape(3.dp)
                        )
                        .clickable { onSelectPinchFilter(filter) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        color = if (active) BB10Colors.ElectricBlue else palette.inkSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        BB10Divider(color = palette.divider)
    }
}

@Composable
private fun HubUpcomingAgendaPeekSection(
    items: List<HubAgendaItem>,
    showAddRow: Boolean,
    newTime: String,
    newTitle: String,
    onNewTimeChange: (String) -> Unit,
    onNewTitleChange: (String) -> Unit,
    onToggleAddRow: () -> Unit,
    onSaveNewItem: () -> Unit,
    onToggleCompleted: (String) -> Unit,
    onCollapse: () -> Unit
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.cardElevated)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CALENDARIO Y RECORDATORIOS EN HUB",
                style = BB10Typography.SectionHeader,
                fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(3.dp))
                        .clickable(onClick = onToggleAddRow)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showAddRow) "Cancelar" else "+ Evento",
                        color = BB10Colors.ElectricBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                        .clickable(onClick = onCollapse)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Ocultar",
                        color = palette.inkSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showAddRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BB10ThemedTextField(
                    value = newTime,
                    onValueChange = onNewTimeChange,
                    placeholder = "16:30",
                    modifier = Modifier.width(72.dp)
                )
                BB10ThemedTextField(
                    value = newTitle,
                    onValueChange = onNewTitleChange,
                    placeholder = "Nuevo evento o reunión...",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.ElectricBlue)
                        .clickable(onClick = onSaveNewItem)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "OK",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items.forEach { ev ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .clickable { onToggleCompleted(ev.id) }
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .background(ev.accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ev.timeLabel,
                    color = ev.accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(42.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = ev.title,
                        color = if (ev.isCompleted) palette.inkMuted else palette.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (ev.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ev.location,
                        color = palette.inkSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (ev.isCompleted) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (ev.isCompleted) BB10Colors.StatusGreen else palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        BB10Divider(color = BB10Colors.ElectricBlue.copy(alpha = 0.6f))
    }
}

@Composable
private fun HubDateSectionHeader(
    title: String,
    count: Int,
    unreadInSection: Int,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onMarkPriorRead: () -> Unit
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleCollapse)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    contentDescription = null,
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "$title ($count)",
                    color = palette.inkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            }

            if (unreadInSection > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(palette.surface)
                        .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(2.5.dp))
                        .clickable(onClick = onMarkPriorRead)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "✓ Leer anteriores",
                        color = BB10Colors.ElectricBlue,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        BB10Divider(color = palette.divider)
    }
}

@Composable
private fun HubAccountsLeftDrawer(
    allMessages: List<HubMessage>,
    accounts: List<MailAccountConfig>,
    selectedFolder: HubDrawerFolder,
    onSelectFolder: (HubDrawerFolder) -> Unit,
    onOpenAccountsConfig: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = BB10ThemeState.palette

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(276.dp)
                .fillMaxHeight()
                .background(palette.surface)
                .border(1.dp, palette.bevel)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "CUENTAS Y VISTAS HUB",
                        style = BB10Typography.SectionHeader,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${accounts.size} cuentas IMAP • Flujo unificado",
                        color = palette.inkSecondary,
                        fontSize = 10.5.sp
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar cajón",
                    tint = palette.inkSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            BB10Divider(color = BB10Colors.ElectricBlue)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(items = HubDrawerFolder.entries, key = { it.name }) { folder ->
                    val active = folder == selectedFolder
                    val badge = countForFolder(allMessages, folder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (active) palette.selectedRowBg else Color.Transparent)
                            .clickable { onSelectFolder(folder) }
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(42.dp)
                                .background(
                                    if (active) folder.stripeColor else folder.stripeColor.copy(alpha = 0.45f)
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = folder.label,
                            color = if (active) palette.inkPrimary else palette.inkSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (active) BB10Colors.ElectricBlue else palette.surfaceSubtle
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badge.toString(),
                                    color = if (active) Color.White else palette.inkPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    BB10Divider(color = palette.divider)
                }
            }

            BB10Divider(color = palette.bevel)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .clickable(onClick = onOpenAccountsConfig)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Configurar Cuentas IMAP / SMTP",
                    color = BB10Colors.ElectricBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Scrim to dismiss drawer
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }
}

/**
 * Authentic BB10 Hub Peek Curtain with Left Vertical Account Rail + Live Stream (Dark/Light reactive).
 */
@Composable
private fun Z30HubPeekOverlay(
    messages: List<HubMessage>,
    listenerConnected: Boolean
) {
    val palette = BB10ThemeState.palette
    val unreadCount = remember(messages) { messages.count { it.isUnread } }
    val peekItems = remember(messages) { messages.take(12) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Signature BB10 Vertical Account Icon Rail on the far left of Hub Peek!
        Column(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .background(if (palette.isDark) Color(0xFF0A0C10) else Color(0xFFE3E8EF))
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = Icons.Filled.Email,
                    contentDescription = "Hub",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
                if (unreadCount > 0) {
                    BB10RedSplatterDot(size = 9.dp)
                }
            }
            BB10Divider(color = palette.divider, modifier = Modifier.width(24.dp))
            HubSourceType.entries.take(6).forEach { st ->
                val hasUnread = messages.any { it.sourceType == st && it.isUnread }
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = st.iconVector(),
                        contentDescription = st.label,
                        tint = if (hasUnread) st.barColor else palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.divider)
        )

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BB10RedSplatterDot(size = 11.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "BLACKBERRY HUB PEEK",
                    style = BB10Typography.SectionHeader,
                    color = palette.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(BB10Colors.AlertRed)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$unreadCount NUEVOS",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            BB10Divider(color = palette.divider)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(items = peekItems, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (msg.isUnread) palette.unreadRowBg else palette.surface
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(54.dp)
                                    .background(msg.sourceType.barColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (msg.isUnread) {
                                BB10RedSplatterDot(size = 9.dp)
                            } else {
                                Icon(
                                    imageVector = msg.sourceType.iconVector(),
                                    contentDescription = null,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg.sender,
                                        color = palette.inkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (msg.isUnread) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatHubTimestamp(msg.timestampMillis),
                                        color = if (msg.isUnread) BB10Colors.ElectricBlue else palette.inkMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.subject,
                                    color = palette.inkSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        BB10Divider(color = palette.divider)
                    }
                }
            }

            BB10Divider(color = palette.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            if (listenerConnected) BB10Colors.StatusGreen else BB10Colors.ElectricBlue
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Flujo en vivo • Desliza a la derecha para abrir Hub",
                    color = palette.inkSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubThemedTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val palette = BB10ThemeState.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val active = index == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (active) palette.selectedRowBg else palette.surface)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title.uppercase(),
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = if (active) BB10Colors.ElectricBlue else palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(if (active) BB10Colors.ElectricBlue else Color.Transparent)
                    )
                }
            }
        }
        BB10Divider(color = palette.divider)
    }
}

@Composable
private fun NotificationAccessBanner(
    onEnable: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BB10Colors.BB10Orange.copy(alpha = if (palette.isDark) 0.16f else 0.11f))
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(46.dp)
                .background(BB10Colors.BB10Orange)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = Icons.Filled.NotificationsOff,
            contentDescription = null,
            tint = BB10Colors.BB10Orange,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 5.dp)) {
            Text(
                text = "Notificaciones en vivo desactivadas",
                color = palette.inkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = "Activa el permiso para recibir WhatsApp, Gmail y SMS aquí",
                color = palette.inkSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .height(26.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(BB10Colors.ElectricBlue)
                .clickable(onClick = onEnable)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ACTIVAR",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Cerrar",
            tint = palette.inkMuted,
            modifier = Modifier
                .size(15.dp)
                .clickable(onClick = onDismiss)
        )
    }
    BB10Divider(color = palette.divider)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubStreamRow(
    message: HubMessage,
    isMultiSelectMode: Boolean,
    isSelectedBulk: Boolean,
    actionsExpanded: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleActions: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleFlag: () -> Unit,
    onSnooze: (HubSnoozeOption) -> Unit,
    onClearSnooze: () -> Unit,
    onCallNumber: () -> Unit,
    onShareToRemember: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = BB10ThemeState.palette
    var snoozeRowOpen by remember(message.id, actionsExpanded) { mutableStateOf(false) }
    var swipeOffsetX by remember(message.id) { mutableFloatStateOf(0f) }

    val rowBg = when {
        isSelectedBulk -> palette.selectedRowBg
        message.isUnread -> palette.unreadRowBg
        else -> palette.surface
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Horizontal Swipe Action Underlay (Right swipe = Flag/Snooze, Left swipe = Delete)
            if (swipeOffsetX > 12f) {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .background(BB10Colors.BB10Orange)
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "DESTACAR / ACCIONES",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (swipeOffsetX < -12f) {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .background(BB10Colors.AlertRed)
                        .padding(end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "ELIMINAR",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(swipeOffsetX.roundToInt(), 0) }
                    .background(rowBg)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left account color strip
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(74.dp)
                        .background(message.sourceType.barColor)
                )
                Spacer(modifier = Modifier.width(9.dp))

                // Source icon or Bulk Checkbox + BB10 Red Asterisk Splatter badge
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (message.isUnread) message.sourceType.barColor.copy(alpha = 0.16f)
                            else palette.surfaceSubtle
                        )
                        .border(
                            1.dp,
                            when {
                                isSelectedBulk || actionsExpanded -> BB10Colors.ElectricBlue
                                message.isUnread -> message.sourceType.barColor.copy(alpha = 0.6f)
                                else -> palette.divider
                            },
                            RoundedCornerShape(3.dp)
                        )
                        .clickable {
                            if (isMultiSelectMode) onClick() else onToggleActions()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isMultiSelectMode) {
                        Icon(
                            imageVector = if (isSelectedBulk) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (isSelectedBulk) BB10Colors.ElectricBlue else palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = message.sourceType.iconVector(),
                            contentDescription = message.sourceType.label,
                            tint = if (message.isUnread) message.sourceType.barColor else palette.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (message.isUnread) {
                            BB10RedSplatterDot(
                                size = 9.5.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(1.5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.isHighPriority) {
                            Text(
                                text = "! ",
                                color = BB10Colors.AlertRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = message.sender,
                            color = palette.inkPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (message.isUnread) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (message.hasAttachments) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = "Adjunto",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (message.isStarred) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Prioridad",
                                tint = BB10Colors.BB10Orange,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatHubTimestamp(message.timestampMillis),
                            color = if (message.isUnread) BB10Colors.ElectricBlue else palette.inkMuted,
                            fontSize = 11.sp,
                            fontWeight = if (message.isUnread) FontWeight.Bold else FontWeight.Normal
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.subject,
                            color = if (message.isUnread) palette.inkPrimary else palette.inkSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (message.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (message.isDraft) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BB10Colors.AmberAccent.copy(alpha = 0.18f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "BORRADOR",
                                    color = BB10Colors.AmberAccent,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (message.isSnoozed) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BB10Colors.BB10Orange.copy(alpha = 0.16f))
                                    .border(1.dp, BB10Colors.BB10Orange.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = "Pospuesto",
                                    tint = BB10Colors.BB10Orange,
                                    modifier = Modifier.size(9.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = (message.snoozeLabel ?: "POSPUESTO").uppercase(),
                                    color = BB10Colors.BB10Orange,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (message.isLiveNotification) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BB10Colors.ElectricBlue.copy(alpha = 0.16f))
                                    .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "VIVO",
                                    color = BB10Colors.ElectricBlue,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message.preview,
                        color = palette.inkSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Direct 1-tap Call button right on Missed Call rows + right-edge swipe handle
                if (message.sourceType == HubSourceType.MISSED_CALL && !isMultiSelectMode) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(BB10Colors.StatusGreen.copy(alpha = 0.18f))
                            .border(1.dp, BB10Colors.StatusGreen, RoundedCornerShape(3.dp))
                            .clickable(onClick = onCallNumber),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Llamar",
                            tint = BB10Colors.StatusGreen,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                if (!isMultiSelectMode) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(54.dp)
                            .pointerInput(message.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        when {
                                            swipeOffsetX <= -95f -> {
                                                swipeOffsetX = 0f
                                                onDelete()
                                            }
                                            swipeOffsetX >= 85f -> {
                                                swipeOffsetX = 0f
                                                onToggleFlag()
                                            }
                                            else -> swipeOffsetX = 0f
                                        }
                                    },
                                    onDragCancel = { swipeOffsetX = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        swipeOffsetX = (swipeOffsetX + dragAmount).coerceIn(-190f, 160f)
                                    }
                                )
                            }
                            .clickable(onClick = onToggleActions),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (actionsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Acciones rápidas",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Expandable BB10.3 inline Hub Quick Actions
        if (actionsExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InlineRowActionChip(
                        label = if (message.isUnread) "Leído" else "No leído",
                        icon = if (message.isUnread) Icons.Filled.MarkEmailRead else Icons.Filled.MarkEmailUnread,
                        tint = BB10Colors.ElectricBlue,
                        onClick = onToggleRead,
                        modifier = Modifier.weight(1f)
                    )
                    InlineRowActionChip(
                        label = if (message.isStarred) "Destacado" else "Bandera",
                        icon = if (message.isStarred) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                        tint = BB10Colors.BB10Orange,
                        onClick = onToggleFlag,
                        modifier = Modifier.weight(1f)
                    )
                    InlineRowActionChip(
                        label = "Posponer",
                        icon = Icons.Filled.AccessTime,
                        tint = BB10Colors.BB10Orange,
                        onClick = { snoozeRowOpen = !snoozeRowOpen },
                        modifier = Modifier.weight(1f)
                    )
                    InlineRowActionChip(
                        label = if (message.isArchived) "Restaurar" else "Archivar",
                        icon = Icons.Filled.Archive,
                        tint = palette.inkSecondary,
                        onClick = onArchive,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (snoozeRowOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surface)
                            .border(1.dp, BB10Colors.BB10Orange.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HubSnoozeOption.entries.forEach { opt ->
                            val active = message.isSnoozed && message.snoozeLabel == opt.label
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(27.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (active) BB10Colors.BB10Orange else palette.surfaceSubtle)
                                    .clickable { onSnooze(opt) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = opt.label,
                                    color = if (active) Color.White else palette.inkPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (message.isSnoozed) {
                            Box(
                                modifier = Modifier
                                    .height(27.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .border(1.dp, BB10Colors.AlertRed, RoundedCornerShape(3.dp))
                                    .clickable(onClick = onClearSnooze)
                                    .padding(horizontal = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Quitar",
                                    color = BB10Colors.AlertRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InlineRowActionChip(
                        label = "Enviar a Remember",
                        icon = Icons.Filled.Share,
                        tint = BB10Colors.ElectricBlue,
                        onClick = onShareToRemember,
                        modifier = Modifier.weight(1.4f)
                    )
                    InlineRowActionChip(
                        label = "Eliminar",
                        icon = Icons.Filled.Delete,
                        tint = BB10Colors.AlertRed,
                        onClick = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        BB10Divider(color = palette.divider)
    }
}

@Composable
private fun InlineRowActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = modifier
            .height(31.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(palette.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(13.5.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = palette.inkPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverflowActionRow(
    label: String,
    onClick: () -> Unit
) {
    val palette = BB10ThemeState.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun countForFolder(all: List<HubMessage>, folder: HubDrawerFolder): Int = when (folder) {
    HubDrawerFolder.ALL_HUB -> all.count { !it.isArchived && !it.isDraft && it.isUnread }
    HubDrawerFolder.PRIORITY_HUB -> all.count { !it.isArchived && !it.isDraft && (it.isHighPriority || it.isStarred) }
    HubDrawerFolder.UNREAD -> all.count { !it.isArchived && !it.isDraft && it.isUnread }
    HubDrawerFolder.ATTACHMENTS -> all.count { !it.isArchived && !it.isDraft && it.hasAttachments }
    HubDrawerFolder.BBM -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.BBM }
    HubDrawerFolder.WHATSAPP -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.WHATSAPP }
    HubDrawerFolder.CORPORATE_MAIL -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.CORPORATE_EMAIL }
    HubDrawerFolder.PERSONAL_MAIL -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.PERSONAL_EMAIL }
    HubDrawerFolder.SMS -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.SMS }
    HubDrawerFolder.CALLS -> all.count { !it.isArchived && !it.isDraft && it.sourceType == HubSourceType.MISSED_CALL }
    HubDrawerFolder.SOCIAL_LIVE -> all.count {
        !it.isArchived && !it.isDraft &&
            (it.sourceType == HubSourceType.SOCIAL || it.sourceType == HubSourceType.LIVE_NOTIFICATION || it.sourceType == HubSourceType.SYSTEM_ALERT)
    }
    HubDrawerFolder.SNOOZED -> all.count { !it.isArchived && it.isSnoozed }
    HubDrawerFolder.SENT -> all.count { it.isSent && !it.isDraft }
    HubDrawerFolder.DRAFTS -> all.count { it.isDraft }
    HubDrawerFolder.ARCHIVED -> all.count { it.isArchived }
}

private fun groupMessagesByBB10Date(messages: List<HubMessage>): List<HubDateSection> {
    if (messages.isEmpty()) return emptyList()
    val esLocale = Locale("es", "ES")
    val todayCal = Calendar.getInstance()
    val yestCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val todayLabel = "HOY — " + SimpleDateFormat("EEE d MMM", esLocale).format(Date()).replace(".", "").uppercase(esLocale)
    val yestLabel = "AYER — " + SimpleDateFormat("EEE d MMM", esLocale).format(yestCal.time).replace(".", "").uppercase(esLocale)

    val todayList = mutableListOf<HubMessage>()
    val yestList = mutableListOf<HubMessage>()
    val olderList = mutableListOf<HubMessage>()

    messages.forEach { msg ->
        val c = Calendar.getInstance().apply { timeInMillis = msg.timestampMillis }
        val isToday = c.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            c.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
        val isYest = c.get(Calendar.YEAR) == yestCal.get(Calendar.YEAR) &&
            c.get(Calendar.DAY_OF_YEAR) == yestCal.get(Calendar.DAY_OF_YEAR)
        when {
            isToday -> todayList += msg
            isYest -> yestList += msg
            else -> olderList += msg
        }
    }

    return buildList {
        if (todayList.isNotEmpty()) {
            add(HubDateSection("today", todayLabel, todayList.maxOf { it.timestampMillis }, todayList))
        }
        if (yestList.isNotEmpty()) {
            add(HubDateSection("yesterday", yestLabel, yestList.maxOf { it.timestampMillis }, yestList))
        }
        if (olderList.isNotEmpty()) {
            add(HubDateSection("older", "ANTERIORES", olderList.maxOf { it.timestampMillis }, olderList))
        }
    }
}
