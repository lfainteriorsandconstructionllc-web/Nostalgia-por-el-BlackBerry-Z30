package com.lfa.bbz30.contacts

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.PhoneForwarded
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import java.util.UUID

@Composable
fun Z30ContactsPhoneScreen(
    onBack: () -> Unit,
    initialContactsMode: Boolean = false
) {
    val context = LocalContext.current
    remember(context) {
        ContactsPhoneRepository.initialize(context)
        true
    }

    val contacts by ContactsPhoneRepository.contacts.collectAsState()
    val callLogs by ContactsPhoneRepository.callLogs.collectAsState()

    var currentTab by remember(initialContactsMode) {
        mutableStateOf(if (initialContactsMode) PhoneTab.CONTACTS else PhoneTab.DIALER)
    }
    var dialedNumber by remember { mutableStateOf("") }
    var contactSearchQuery by remember { mutableStateOf("") }
    var selectedContactId by remember { mutableStateOf<String?>(null) }
    var showAddModal by remember { mutableStateOf(false) }
    var prefillPhoneForAdd by remember { mutableStateOf("") }
    var activeCall by remember { mutableStateOf<ActiveCallSession?>(null) }

    fun startCall(displayName: String, phoneNumber: String, contact: ContactRecord?) {
        val logId = ContactsPhoneRepository.logOutgoingCall(
            displayName = displayName,
            phoneNumber = phoneNumber,
            contactId = contact?.id
        )
        activeCall = ActiveCallSession(
            callLogId = logId,
            displayName = displayName,
            phoneNumber = phoneNumber,
            company = contact?.company.orEmpty(),
            accentColor = contact?.accentColor ?: BB10Colors.ElectricBlue
        )
    }

    fun startSystemDial(displayName: String, phoneNumber: String, contact: ContactRecord?) {
        ContactsPhoneRepository.logSystemDialCall(
            displayName = displayName,
            phoneNumber = phoneNumber,
            contactId = contact?.id
        )
        launchSystemDialer(context, phoneNumber)
    }

    // Active Call Full-Screen Overlay takes priority
    val ongoing = activeCall
    if (ongoing != null) {
        Z30ActiveCallOverlay(
            session = ongoing,
            onToggleMute = { activeCall = ongoing.copy(isMuted = !ongoing.isMuted) },
            onToggleKeypad = { activeCall = ongoing.copy(showKeypad = !ongoing.showKeypad) },
            onToggleSpeaker = { activeCall = ongoing.copy(isSpeaker = !ongoing.isSpeaker) },
            onToggleHold = { activeCall = ongoing.copy(isOnHold = !ongoing.isOnHold) },
            onAppendDtmf = { digit -> activeCall = ongoing.copy(dtmfBuffer = ongoing.dtmfBuffer + digit) },
            onEndCall = { seconds ->
                ContactsPhoneRepository.finalizeCallDuration(ongoing.callLogId, seconds)
                activeCall = null
            }
        )
        return
    }

    if (showAddModal) {
        AddContactModal(
            initialPhone = prefillPhoneForAdd,
            onCancel = {
                showAddModal = false
                prefillPhoneForAdd = ""
            },
            onSave = { newContact ->
                ContactsPhoneRepository.addContact(newContact)
                showAddModal = false
                prefillPhoneForAdd = ""
                currentTab = PhoneTab.CONTACTS
                selectedContactId = newContact.id
            }
        )
        return
    }

    val selectedContact = remember(contacts, selectedContactId) {
        selectedContactId?.let { id -> contacts.firstOrNull { it.id == id } }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideHorizontal = maxWidth >= 580.dp

    if (!isWideHorizontal && selectedContact != null) {
        ContactProfileView(
            contact = selectedContact,
            callLogs = callLogs.filter {
                it.contactId == selectedContact.id ||
                    it.phoneNumber.filter(Char::isDigit) == selectedContact.normalizedDigits
            },
            onBack = { selectedContactId = null },
            onCall = { number -> startCall(selectedContact.fullName, number, selectedContact) },
            onSystemDial = { number -> startSystemDial(selectedContact.fullName, number, selectedContact) },
            onSms = { number -> launchSmsComposer(context, number) },
            onEmail = { email -> launchEmailComposer(context, email) },
            onShare = { shareContactInfo(context, selectedContact) },
            onToggleFavorite = { ContactsPhoneRepository.toggleFavorite(selectedContact.id) },
            onDelete = {
                ContactsPhoneRepository.deleteContact(selectedContact.id)
                selectedContactId = null
            }
        )
        return@BoxWithConstraints
    }

    val t9Matches = remember(dialedNumber, contacts) {
        ContactsPhoneRepository.matchT9Contacts(dialedNumber)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        Box(
            modifier = Modifier
                .weight(if (isWideHorizontal) 0.46f else 1f)
                .fillMaxHeight()
        ) {
            when (currentTab) {
                PhoneTab.DIALER -> {
                    Z30DialerTab(
                        dialedNumber = dialedNumber,
                        onDialedNumberChange = { dialedNumber = it },
                        t9Matches = t9Matches,
                        lastCalledNumber = callLogs.firstOrNull()?.phoneNumber,
                        onPlaceCall = { display, number, contact ->
                            startCall(display, number, contact)
                        },
                        onSystemDial = { display, number, contact ->
                            startSystemDial(display, number, contact)
                        },
                        onQuickAddNumber = { num ->
                            prefillPhoneForAdd = num
                            showAddModal = true
                        }
                    )
                }

                PhoneTab.CALLS -> {
                    CallsLogTab(
                        callLogs = callLogs,
                        contacts = contacts,
                        onCallBack = { entry ->
                            val contact = entry.contactId?.let { id ->
                                contacts.firstOrNull { it.id == id }
                            }
                            startCall(entry.displayName, entry.phoneNumber, contact)
                        },
                        onOpenContact = { contactId ->
                            selectedContactId = contactId
                        }
                    )
                }

                PhoneTab.CONTACTS -> {
                    ContactsDirectoryTab(
                        contacts = contacts,
                        searchQuery = contactSearchQuery,
                        onSearchQueryChange = { contactSearchQuery = it },
                        onSelectContact = { selectedContactId = it.id },
                        onQuickCall = { c -> startCall(c.fullName, c.phone, c) },
                        onSystemDial = { c -> startSystemDial(c.fullName, c.phone, c) },
                        onSms = { c -> launchSmsComposer(context, c.phone) },
                        onEmail = { c -> launchEmailComposer(context, c.email) },
                        onShare = { c -> shareContactInfo(context, c) }
                    )
                }
            }
        }

        if (isWideHorizontal) {
            val paneContact = selectedContact ?: contacts.firstOrNull()
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(BB10Colors.LightDivider)
            )
            Box(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
            ) {
                if (paneContact != null) {
                    ContactProfileView(
                        contact = paneContact,
                        callLogs = callLogs.filter {
                            it.contactId == paneContact.id ||
                                it.phoneNumber.filter(Char::isDigit) == paneContact.normalizedDigits
                        },
                        onBack = { selectedContactId = null },
                        onCall = { number -> startCall(paneContact.fullName, number, paneContact) },
                        onSystemDial = { number -> startSystemDial(paneContact.fullName, number, paneContact) },
                        onSms = { number -> launchSmsComposer(context, number) },
                        onEmail = { email -> launchEmailComposer(context, email) },
                        onShare = { shareContactInfo(context, paneContact) },
                        onToggleFavorite = { ContactsPhoneRepository.toggleFavorite(paneContact.id) },
                        onDelete = {
                            ContactsPhoneRepository.deleteContact(paneContact.id)
                            selectedContactId = null
                        }
                    )
                }
            }
        }
        }

        BB10ActionBar(
            onBack = onBack,
            actions = listOf(
                BB10ActionItem(
                    label = "Dialer",
                    icon = Icons.Filled.Dialpad,
                    selected = currentTab == PhoneTab.DIALER,
                    onClick = { currentTab = PhoneTab.DIALER }
                ),
                BB10ActionItem(
                    label = "Calls",
                    icon = Icons.Filled.History,
                    selected = currentTab == PhoneTab.CALLS,
                    onClick = { currentTab = PhoneTab.CALLS }
                ),
                BB10ActionItem(
                    label = "Contacts",
                    icon = Icons.Filled.Contacts,
                    selected = currentTab == PhoneTab.CONTACTS,
                    onClick = { currentTab = PhoneTab.CONTACTS }
                ),
                BB10ActionItem(
                    label = "+ Add",
                    icon = Icons.Filled.PersonAdd,
                    onClick = {
                        prefillPhoneForAdd = ""
                        showAddModal = true
                    }
                )
            )
        )
    }
    }
}

@Composable
private fun CallsLogTab(
    callLogs: List<CallLogEntry>,
    contacts: List<ContactRecord>,
    onCallBack: (CallLogEntry) -> Unit,
    onOpenContact: (String) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) }
    val filteredLogs = remember(callLogs, filterIndex) {
        if (filterIndex == 1) callLogs.filter { it.direction == CallDirection.MISSED } else callLogs
    }
    val missedCount = remember(callLogs) { callLogs.count { it.direction == CallDirection.MISSED } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        BB10TopHeader(
            title = "Recent Calls",
            subtitle = "${callLogs.size} total • $missedCount missed"
        )
        ContactsLightTabStrip(
            tabs = listOf("All Calls", "Missed ($missedCount)"),
            selectedIndex = filterIndex,
            onSelect = { filterIndex = it }
        )

        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recent calls",
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
            ) {
                items(items = filteredLogs, key = { it.id }) { entry ->
                    val isMissed = entry.direction == CallDirection.MISSED
                    val dirIcon = when (entry.direction) {
                        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                    }
                    val dirColor = when (entry.direction) {
                        CallDirection.INCOMING -> BB10Colors.ElectricBlue
                        CallDirection.OUTGOING -> Color(0xFF1F9A52)
                        CallDirection.MISSED -> BB10Colors.AlertRed
                    }
                    val matchedContact = entry.contactId?.let { id ->
                        contacts.firstOrNull { it.id == id }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isMissed) Color(0xFFFFF4F4) else BB10Colors.LightSurface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (matchedContact != null) {
                                        onOpenContact(matchedContact.id)
                                    } else {
                                        onCallBack(entry)
                                    }
                                }
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(66.dp)
                                    .background(if (isMissed) BB10Colors.AlertRed else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(dirColor.copy(alpha = 0.12f))
                                    .border(1.dp, dirColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = dirIcon,
                                    contentDescription = entry.direction.name,
                                    tint = dirColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = entry.displayName,
                                    color = if (isMissed) BB10Colors.AlertRed else BB10Colors.LightInkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = if (isMissed) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${entry.phoneNumber} • ${entry.durationLabel}",
                                    color = BB10Colors.LightInkSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = entry.timestampLabel,
                                color = BB10Colors.LightInkMuted,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BB10Colors.StatusGreen.copy(alpha = 0.15f))
                                    .border(1.dp, BB10Colors.StatusGreen, RoundedCornerShape(4.dp))
                                    .clickable { onCallBack(entry) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "Call Back",
                                    tint = Color(0xFF1F9A52),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        BB10Divider(color = BB10Colors.LightDivider)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsDirectoryTab(
    contacts: List<ContactRecord>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectContact: (ContactRecord) -> Unit,
    onQuickCall: (ContactRecord) -> Unit,
    onSystemDial: (ContactRecord) -> Unit,
    onSms: (ContactRecord) -> Unit,
    onEmail: (ContactRecord) -> Unit,
    onShare: (ContactRecord) -> Unit
) {
    val filtered = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter { c ->
            c.fullName.lowercase().contains(q) ||
                c.company.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.email.lowercase().contains(q) ||
                c.bbmPin.lowercase().contains(q)
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.sortLetter }.toSortedMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        BB10TopHeader(
            title = "Contacts",
            subtitle = "${filtered.size} of ${contacts.size} entries"
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching contacts for \"$searchQuery\"",
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
            ) {
                grouped.forEach { (letter, groupContacts) ->
                    item(key = "hdr-$letter") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BB10Colors.LightSubtle)
                        ) {
                            Text(
                                text = letter.toString(),
                                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                            BB10Divider(color = BB10Colors.LightDivider)
                        }
                    }
                    items(items = groupContacts, key = { it.id }) { contact ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BB10Colors.LightSurface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectContact(contact) }
                                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BB10MonogramTile(
                                    initials = contact.initials,
                                    accentColor = contact.accentColor,
                                    size = 38.dp,
                                    fontSize = 14
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = contact.fullName,
                                            style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (contact.isFavorite) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = "Favorite",
                                                tint = BB10Colors.BB10Orange,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (contact.company.isNotBlank()) {
                                            "${contact.role} • ${contact.company}"
                                        } else {
                                            contact.phone
                                        },
                                        style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(BB10Colors.StatusGreen.copy(alpha = 0.14f))
                                        .border(1.dp, BB10Colors.StatusGreen.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                        .clickable { onQuickCall(contact) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Phone,
                                        contentDescription = "Call ${contact.fullName}",
                                        tint = Color(0xFF1F9A52),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            // Crisp BB10 System Actions Strip on every contact card (Dial, SMS, Email, Share)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 64.dp, end = 14.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContactCardMiniAction(
                                    label = "Dial",
                                    icon = Icons.AutoMirrored.Filled.PhoneForwarded,
                                    tint = Color(0xFF1F9A52),
                                    onClick = { onSystemDial(contact) },
                                    modifier = Modifier.weight(1f)
                                )
                                ContactCardMiniAction(
                                    label = "SMS",
                                    icon = Icons.Filled.Sms,
                                    tint = BB10Colors.ElectricBluePressed,
                                    onClick = { onSms(contact) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (contact.email.isNotBlank()) {
                                    ContactCardMiniAction(
                                        label = "Email",
                                        icon = Icons.Filled.Email,
                                        tint = BB10Colors.ElectricBluePressed,
                                        onClick = { onEmail(contact) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ContactCardMiniAction(
                                    label = "Share",
                                    icon = Icons.Filled.Share,
                                    tint = BB10Colors.LightInkSecondary,
                                    onClick = { onShare(contact) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            BB10Divider(color = BB10Colors.LightDivider)
                        }
                    }
                }
            }
        }

        // Persistent Bottom BB10 Light Search Bar docked directly above BB10ActionBar
        BB10Divider(color = BB10Colors.LightDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search",
                tint = BB10Colors.ElectricBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BB10LightTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search contacts, company, BBM PIN...",
                modifier = Modifier.weight(1f)
            )
            if (searchQuery.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BB10Colors.LightSurface)
                        .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                        .clickable { onSearchQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = BB10Colors.LightInkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactProfileView(
    contact: ContactRecord,
    callLogs: List<CallLogEntry>,
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onSystemDial: (String) -> Unit,
    onSms: (String) -> Unit,
    onEmail: (String) -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    var profileTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        BB10TopHeader(
            title = "Contact Profile",
            subtitle = contact.company.ifBlank { "Personal Contact" },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BB10Colors.CardSurface)
                            .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                            .clickable(onClick = onShare),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Contact",
                            tint = BB10Colors.ElectricBlue,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BB10Colors.CardSurface)
                            .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (contact.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (contact.isFavorite) BB10Colors.AmberAccent else BB10Colors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        // Hero identity strip (Crisp white)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSurface)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BB10MonogramTile(
                initials = contact.initials,
                accentColor = contact.accentColor,
                size = 56.dp,
                fontSize = 21
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.fullName,
                    color = BB10Colors.LightInkPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.role.isNotBlank() || contact.company.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listOf(contact.role, contact.company)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        color = BB10Colors.ElectricBluePressed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = contact.phone,
                    color = BB10Colors.LightInkSecondary,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BB10Colors.StatusGreen)
                    .border(1.dp, Color(0xFF1F9A52), RoundedCornerShape(4.dp))
                    .clickable { onCall(contact.phone) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Call",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "CALL",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Real Android System Actions Bar (System Dial, SMS, Email, Share)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ContactCardMiniAction(
                label = "System Dial",
                icon = Icons.AutoMirrored.Filled.PhoneForwarded,
                tint = Color(0xFF1F9A52),
                onClick = { onSystemDial(contact.phone) },
                modifier = Modifier.weight(1.25f)
            )
            ContactCardMiniAction(
                label = "SMS",
                icon = Icons.Filled.Sms,
                tint = BB10Colors.ElectricBluePressed,
                onClick = { onSms(contact.phone) },
                modifier = Modifier.weight(1f)
            )
            if (contact.email.isNotBlank()) {
                ContactCardMiniAction(
                    label = "Email",
                    icon = Icons.Filled.Email,
                    tint = BB10Colors.ElectricBluePressed,
                    onClick = { onEmail(contact.email) },
                    modifier = Modifier.weight(1f)
                )
            }
            ContactCardMiniAction(
                label = "Share",
                icon = Icons.Filled.Share,
                tint = BB10Colors.LightInkPrimary,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
        }
        BB10Divider(color = BB10Colors.LightDivider)

        ContactsLightTabStrip(
            tabs = listOf("Details", "Communications (${callLogs.size})"),
            selectedIndex = profileTab,
            onSelect = { profileTab = it }
        )

        if (profileTab == 0) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ContactDetailCard(
                    icon = Icons.Filled.Phone,
                    label = "MOBILE / WORK PHONE",
                    value = contact.phone,
                    accent = Color(0xFF1F9A52),
                    onClick = { onCall(contact.phone) }
                )
                if (contact.secondaryPhone.isNotBlank()) {
                    ContactDetailCard(
                        icon = Icons.Filled.Phone,
                        label = "SECONDARY LINE",
                        value = contact.secondaryPhone,
                        accent = BB10Colors.ElectricBlue,
                        onClick = { onCall(contact.secondaryPhone) }
                    )
                }
                if (contact.email.isNotBlank()) {
                    ContactDetailCard(
                        icon = Icons.Filled.Email,
                        label = "EMAIL ADDRESS (TAP TO COMPOSE)",
                        value = contact.email,
                        accent = BB10Colors.ElectricBlue,
                        onClick = { onEmail(contact.email) }
                    )
                }
                if (contact.bbmPin.isNotBlank()) {
                    ContactDetailCard(
                        icon = Icons.Filled.Key,
                        label = "BBM PIN",
                        value = contact.bbmPin,
                        accent = Color(0xFF1F9A52)
                    )
                }
                if (contact.company.isNotBlank()) {
                    ContactDetailCard(
                        icon = Icons.Filled.Business,
                        label = "ORGANIZATION",
                        value = listOf(contact.company, contact.role)
                            .filter { it.isNotBlank() }
                            .joinToString(" — "),
                        accent = BB10Colors.LightInkSecondary
                    )
                }
                if (contact.notes.isNotBlank()) {
                    ContactDetailCard(
                        icon = Icons.AutoMirrored.Filled.Notes,
                        label = "NOTES",
                        value = contact.notes,
                        accent = BB10Colors.BB10Orange
                    )
                }
            }
        } else {
            // Recent Communications Tab
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (callLogs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(BB10Colors.LightSurface)
                                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "No recent calls logged with ${contact.firstName}. Tap Call below to start a session.",
                                style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                            )
                        }
                    }
                } else {
                    items(items = callLogs, key = { it.id }) { log ->
                        val color = when (log.direction) {
                            CallDirection.INCOMING -> BB10Colors.ElectricBlue
                            CallDirection.OUTGOING -> Color(0xFF1F9A52)
                            CallDirection.MISSED -> BB10Colors.AlertRed
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(BB10Colors.LightSurface)
                                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                                .clickable { onCall(log.phoneNumber) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.direction.name.lowercase().replaceFirstChar { it.uppercase() }} Call",
                                    color = if (log.direction == CallDirection.MISSED) BB10Colors.AlertRed else BB10Colors.LightInkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${log.phoneNumber} • ${log.durationLabel}",
                                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary),
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = log.timestampLabel,
                                color = BB10Colors.LightInkMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        BB10ActionBar(
            onBack = onBack,
            actions = listOf(
                BB10ActionItem(
                    label = "Call",
                    icon = Icons.Filled.Call,
                    isSignature = true,
                    onClick = { onCall(contact.phone) }
                ),
                BB10ActionItem(
                    label = "Share",
                    icon = Icons.Filled.Share,
                    onClick = onShare
                ),
                BB10ActionItem(
                    label = if (contact.isFavorite) "Unstar" else "Favorite",
                    icon = if (contact.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    selected = contact.isFavorite,
                    onClick = onToggleFavorite
                ),
                BB10ActionItem(
                    label = "Delete",
                    icon = Icons.Filled.Delete,
                    onClick = onDelete
                )
            )
        )
    }
}

@Composable
private fun ContactCardMiniAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(BB10Colors.LightCanvas)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = BB10Colors.LightInkPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ContactDetailCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(BB10Colors.LightSurface)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = BB10Colors.LightInkSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun AddContactModal(
    initialPhone: String,
    onCancel: () -> Unit,
    onSave: (ContactRecord) -> Unit
) {
    val palette = listOf(
        Color(0xFF00A8DF),
        Color(0xFF2ECC71),
        Color(0xFFEB7F1A),
        Color(0xFF2980B9),
        Color(0xFF16A085)
    )
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(initialPhone) }
    var company by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var bbmPin by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var colorIndex by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        BB10TopHeader(
            title = "New Contact",
            subtitle = "Add to Z30 Directory"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.LightCanvas)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "IDENTITY",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BB10LightTextField(
                    value = firstName,
                    onValueChange = {
                        firstName = it
                        errorMsg = null
                    },
                    placeholder = "First Name",
                    modifier = Modifier.weight(1f)
                )
                BB10LightTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    placeholder = "Last Name",
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "PHONE & CHANNELS",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
            )
            BB10LightTextField(
                value = phone,
                onValueChange = {
                    phone = it
                    errorMsg = null
                },
                placeholder = "Phone Number (+1 519-555-0100)",
                modifier = Modifier.fillMaxWidth()
            )
            BB10LightTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            BB10LightTextField(
                value = bbmPin,
                onValueChange = { bbmPin = it.uppercase().take(8) },
                placeholder = "BBM PIN (8 hex chars, optional)",
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "WORK & NOTES",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BB10LightTextField(
                    value = company,
                    onValueChange = { company = it },
                    placeholder = "Company",
                    modifier = Modifier.weight(1f)
                )
                BB10LightTextField(
                    value = role,
                    onValueChange = { role = it },
                    placeholder = "Title / Role",
                    modifier = Modifier.weight(1f)
                )
            }
            BB10LightTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Notes...",
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
            )

            Text(
                text = "BADGE ACCENT",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                palette.forEachIndexed { idx, color ->
                    val selected = idx == colorIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                            .border(
                                if (selected) 2.5.dp else 1.dp,
                                if (selected) BB10Colors.LightInkPrimary else BB10Colors.LightDivider,
                                RoundedCornerShape(4.dp)
                            )
                            .clickable { colorIndex = idx }
                    )
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = BB10Colors.AlertRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ContactsLightButton(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                )
                ContactsLightButton(
                    text = "Save Contact",
                    primary = true,
                    onClick = {
                        if (firstName.isBlank() && lastName.isBlank()) {
                            errorMsg = "Please enter at least a first or last name."
                        } else if (phone.isBlank()) {
                            errorMsg = "Please enter a phone number."
                        } else {
                            onSave(
                                ContactRecord(
                                    id = "c-${UUID.randomUUID()}",
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    company = company.trim(),
                                    role = role.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    bbmPin = bbmPin.trim().ifEmpty {
                                        UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
                                    },
                                    notes = notes.trim(),
                                    accentColor = palette[colorIndex]
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        BB10ActionBar(
            onBack = onCancel,
            actions = emptyList()
        )
    }
}

@Composable
private fun ContactsLightTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BB10Colors.LightSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val active = index == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (active) Color(0xFFF0F8FC) else BB10Colors.LightSurface)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = if (active) BB10Colors.ElectricBluePressed else BB10Colors.LightInkSecondary,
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
        BB10Divider(color = BB10Colors.LightDivider)
    }
}

@Composable
private fun ContactsLightButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    val bgBrush = if (primary) {
        Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
    } else {
        Brush.verticalGradient(listOf(BB10Colors.LightSurface, BB10Colors.LightSubtle))
    }
    val borderColor = if (primary) Color(0xFF0088B8) else BB10Colors.LightDivider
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
            color = if (primary) Color.White else BB10Colors.LightInkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
