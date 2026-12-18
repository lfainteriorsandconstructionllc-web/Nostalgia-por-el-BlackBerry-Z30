package com.lfa.bbz30.contacts

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class PhoneTab {
    DIALER,
    CALLS,
    CONTACTS
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED
}

data class ContactRecord(
    val id: String,
    val firstName: String,
    val lastName: String,
    val company: String,
    val role: String,
    val phone: String,
    val secondaryPhone: String = "",
    val email: String,
    val bbmPin: String,
    val notes: String = "",
    val accentColor: Color,
    val isFavorite: Boolean = false
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { phone }

    val initials: String
        get() {
            val f = firstName.trim().firstOrNull()?.uppercaseChar()
            val l = lastName.trim().firstOrNull()?.uppercaseChar()
            return when {
                f != null && l != null -> "$f$l"
                f != null -> f.toString()
                l != null -> l.toString()
                else -> "#"
            }
        }

    val sortLetter: Char
        get() = fullName.trim().firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

    val normalizedDigits: String
        get() = phone.filter { it.isDigit() }
}

data class CallLogEntry(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val direction: CallDirection,
    val timestampLabel: String,
    val durationLabel: String,
    val contactId: String? = null
)

data class ActiveCallSession(
    val callLogId: String,
    val displayName: String,
    val phoneNumber: String,
    val company: String,
    val accentColor: Color,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isOnHold: Boolean = false,
    val showKeypad: Boolean = false,
    val dtmfBuffer: String = "",
    val startedAtMillis: Long = System.currentTimeMillis()
)

object ContactsPhoneRepository {

    private const val PREFS_NAME = "z30_contacts_prefs"
    private const val KEY_CONTACTS_JSON = "contacts_v1"
    private const val KEY_CALL_LOGS_JSON = "call_logs_v1"

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var isInitialized: Boolean = false

    private val initLock = Any()

    private val _contacts = MutableStateFlow(createInitialContacts())
    val contacts: StateFlow<List<ContactRecord>> = _contacts.asStateFlow()

    private val _callLogs = MutableStateFlow(createInitialCalls())
    val callLogs: StateFlow<List<CallLogEntry>> = _callLogs.asStateFlow()

    fun initialize(context: Context) {
        if (isInitialized) return
        synchronized(initLock) {
            if (isInitialized) return
            runCatching {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                if (sp.contains(KEY_CONTACTS_JSON)) {
                    sp.getString(KEY_CONTACTS_JSON, null)?.let { raw ->
                        _contacts.value = deserializeContacts(raw).sortedBy { it.fullName.lowercase() }
                    }
                } else {
                    persistContactsLocked(_contacts.value, sp)
                }

                if (sp.contains(KEY_CALL_LOGS_JSON)) {
                    sp.getString(KEY_CALL_LOGS_JSON, null)?.let { raw ->
                        _callLogs.value = deserializeCallLogs(raw)
                    }
                } else {
                    persistCallLogsLocked(_callLogs.value, sp)
                }
            }
            isInitialized = true
        }
    }

    private fun persistContacts(list: List<ContactRecord>) {
        val sp = prefs ?: return
        runCatching { persistContactsLocked(list, sp) }
    }

    private fun persistContactsLocked(list: List<ContactRecord>, sp: SharedPreferences) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("firstName", c.firstName)
                    put("lastName", c.lastName)
                    put("company", c.company)
                    put("role", c.role)
                    put("phone", c.phone)
                    put("secondaryPhone", c.secondaryPhone)
                    put("email", c.email)
                    put("bbmPin", c.bbmPin)
                    put("notes", c.notes)
                    put("accentColorArgb", c.accentColor.toArgb())
                    put("isFavorite", c.isFavorite)
                }
            )
        }
        sp.edit().putString(KEY_CONTACTS_JSON, arr.toString()).apply()
    }

    private fun deserializeContacts(json: String): List<ContactRecord> {
        val arr = JSONArray(json)
        val result = ArrayList<ContactRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val colorArgb = obj.optInt("accentColorArgb", 0xFF00A8DF.toInt())
            result += ContactRecord(
                id = obj.optString("id", "c-$i"),
                firstName = obj.optString("firstName", ""),
                lastName = obj.optString("lastName", ""),
                company = obj.optString("company", ""),
                role = obj.optString("role", ""),
                phone = obj.optString("phone", ""),
                secondaryPhone = obj.optString("secondaryPhone", ""),
                email = obj.optString("email", ""),
                bbmPin = obj.optString("bbmPin", ""),
                notes = obj.optString("notes", ""),
                accentColor = Color(colorArgb),
                isFavorite = obj.optBoolean("isFavorite", false)
            )
        }
        return result
    }

    private fun persistCallLogs(list: List<CallLogEntry>) {
        val sp = prefs ?: return
        runCatching { persistCallLogsLocked(list, sp) }
    }

    private fun persistCallLogsLocked(list: List<CallLogEntry>, sp: SharedPreferences) {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("displayName", entry.displayName)
                    put("phoneNumber", entry.phoneNumber)
                    put("direction", entry.direction.name)
                    put("timestampLabel", entry.timestampLabel)
                    put("durationLabel", entry.durationLabel)
                    if (entry.contactId != null) put("contactId", entry.contactId)
                }
            )
        }
        sp.edit().putString(KEY_CALL_LOGS_JSON, arr.toString()).apply()
    }

    private fun deserializeCallLogs(json: String): List<CallLogEntry> {
        val arr = JSONArray(json)
        val result = ArrayList<CallLogEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val dirName = obj.optString("direction", CallDirection.OUTGOING.name)
            val direction = runCatching { CallDirection.valueOf(dirName) }
                .getOrDefault(CallDirection.OUTGOING)
            result += CallLogEntry(
                id = obj.optString("id", "log-$i"),
                displayName = obj.optString("displayName", ""),
                phoneNumber = obj.optString("phoneNumber", ""),
                direction = direction,
                timestampLabel = obj.optString("timestampLabel", ""),
                durationLabel = obj.optString("durationLabel", ""),
                contactId = obj.optString("contactId", "").takeIf { it.isNotBlank() }
            )
        }
        return result
    }

    fun addContact(contact: ContactRecord) {
        var updated: List<ContactRecord> = emptyList()
        _contacts.update { list ->
            updated = (list + contact).sortedBy { it.fullName.lowercase() }
            updated
        }
        persistContacts(updated)
    }

    fun deleteContact(id: String) {
        var updated: List<ContactRecord> = emptyList()
        _contacts.update { list ->
            updated = list.filterNot { it.id == id }
            updated
        }
        persistContacts(updated)
    }

    fun toggleFavorite(id: String) {
        var updated: List<ContactRecord> = emptyList()
        _contacts.update { list ->
            updated = list.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
            updated
        }
        persistContacts(updated)
    }

    fun logOutgoingCall(displayName: String, phoneNumber: String, contactId: String?): String {
        val id = "call-${UUID.randomUUID()}"
        val timeStr = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        val entry = CallLogEntry(
            id = id,
            displayName = displayName,
            phoneNumber = phoneNumber,
            direction = CallDirection.OUTGOING,
            timestampLabel = timeStr,
            durationLabel = "Calling...",
            contactId = contactId
        )
        var updated: List<CallLogEntry> = emptyList()
        _callLogs.update {
            updated = listOf(entry) + it
            updated
        }
        persistCallLogs(updated)
        return id
    }

    fun logSystemDialCall(displayName: String, phoneNumber: String, contactId: String?): String {
        val id = "call-${UUID.randomUUID()}"
        val timeStr = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        val entry = CallLogEntry(
            id = id,
            displayName = displayName,
            phoneNumber = phoneNumber,
            direction = CallDirection.OUTGOING,
            timestampLabel = timeStr,
            durationLabel = "System Dial",
            contactId = contactId
        )
        var updated: List<CallLogEntry> = emptyList()
        _callLogs.update {
            updated = listOf(entry) + it
            updated
        }
        persistCallLogs(updated)
        return id
    }

    fun finalizeCallDuration(callLogId: String, elapsedSeconds: Int) {
        val formatted = formatCallDuration(elapsedSeconds)
        var updated: List<CallLogEntry> = emptyList()
        _callLogs.update { list ->
            updated = list.map { entry ->
                if (entry.id == callLogId) entry.copy(durationLabel = formatted) else entry
            }
            updated
        }
        persistCallLogs(updated)
    }

    fun findContactByNumber(rawNumber: String): ContactRecord? {
        val digits = rawNumber.filter { it.isDigit() }
        if (digits.length < 4) return null
        return _contacts.value.firstOrNull { c ->
            val cDigits = c.normalizedDigits
            cDigits.isNotEmpty() && (cDigits.endsWith(digits) || digits.endsWith(cDigits))
        }
    }

    fun matchT9Contacts(dialInput: String): List<ContactRecord> {
        val digits = dialInput.filter { it.isDigit() }
        if (digits.isEmpty()) return emptyList()
        return _contacts.value.filter { contact ->
            contact.normalizedDigits.contains(digits) ||
                toT9Sequence(contact.fullName).contains(digits) ||
                toT9Sequence(contact.firstName).startsWith(digits) ||
                toT9Sequence(contact.lastName).startsWith(digits)
        }.take(4)
    }

    private fun toT9Sequence(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text.uppercase()) {
            val digit = when (ch) {
                'A', 'B', 'C' -> '2'
                'D', 'E', 'F' -> '3'
                'G', 'H', 'I' -> '4'
                'J', 'K', 'L' -> '5'
                'M', 'N', 'O' -> '6'
                'P', 'Q', 'R', 'S' -> '7'
                'T', 'U', 'V' -> '8'
                'W', 'X', 'Y', 'Z' -> '9'
                else -> null
            }
            if (digit != null) sb.append(digit)
        }
        return sb.toString()
    }

    private fun createInitialContacts(): List<ContactRecord> = listOf(
        ContactRecord(
            id = "c-1",
            firstName = "Alex",
            lastName = "Mercer",
            company = "Waterloo Systems",
            role = "Principal Architect",
            phone = "+1 (519) 555-0102",
            secondaryPhone = "+1 (519) 555-0188",
            email = "a.mercer@waterloo-ops.com",
            bbmPin = "2B9A14E0",
            notes = "Lead contact for QNX kernel & RF testing.",
            accentColor = Color(0xFF00A8DF),
            isFavorite = true
        ),
        ContactRecord(
            id = "c-2",
            firstName = "Beatrice",
            lastName = "Lindqvist",
            company = "Nordic Telecom",
            role = "VP Carrier Relations",
            phone = "+1 (416) 555-0121",
            email = "b.lindqvist@nordictelecom.se",
            bbmPin = "2C4F88D2",
            notes = "LTE roaming certification partner.",
            accentColor = Color(0xFF2980B9)
        ),
        ContactRecord(
            id = "c-3",
            firstName = "Claire",
            lastName = "Bennett",
            company = "Personal",
            role = "Architect",
            phone = "+1 (647) 555-0167",
            email = "claire.b@mailservice.net",
            bbmPin = "2A19E4C1",
            notes = "Weekend lakehouse itinerary organizer.",
            accentColor = Color(0xFF16A085),
            isFavorite = true
        ),
        ContactRecord(
            id = "c-4",
            firstName = "David",
            lastName = "Kowalski",
            company = "Enterprise Security",
            role = "BES10 Administrator",
            phone = "+1 (519) 555-0194",
            email = "d.kowalski@waterloo-ops.com",
            bbmPin = "2B55C901",
            notes = "S/MIME & BlackBerry Balance certificates.",
            accentColor = Color(0xFFE67E22)
        ),
        ContactRecord(
            id = "c-5",
            firstName = "Elena",
            lastName = "Rostova",
            company = "Waterloo Systems",
            role = "VP Operations",
            phone = "+1 (519) 555-0135",
            secondaryPhone = "+1 (519) 555-0199",
            email = "e.rostova@waterloo-ops.com",
            bbmPin = "2D04A7B8",
            notes = "Weekly executive briefing every Monday 09:00.",
            accentColor = Color(0xFF00A8DF),
            isFavorite = true
        ),
        ContactRecord(
            id = "c-6",
            firstName = "Gabriel",
            lastName = "Vargas",
            company = "Vargas & Partners",
            role = "Corporate Counsel",
            phone = "+1 (416) 555-0173",
            email = "gvargas@vargaslaw.ca",
            bbmPin = "2F88E112",
            notes = "IP and NDA contract review.",
            accentColor = Color(0xFF34495E)
        ),
        ContactRecord(
            id = "c-7",
            firstName = "Hannah",
            lastName = "Okafor",
            company = "Apex Semiconductors",
            role = "Hardware PM",
            phone = "+1 (408) 555-0142",
            email = "h.okafor@apexsemi.com",
            bbmPin = "2E31D9A0",
            notes = "AMOLED display driver supplier.",
            accentColor = Color(0xFF27AE60)
        ),
        ContactRecord(
            id = "c-8",
            firstName = "Kenji",
            lastName = "Takahashi",
            company = "Kyoto Acoustics",
            role = "Audio Lead",
            phone = "+1 (604) 555-0159",
            email = "k.takahashi@kyotoacoustics.jp",
            bbmPin = "2C17B6F4",
            notes = "Z30 stereo Natural Sound calibration.",
            accentColor = Color(0xFF2980B9)
        ),
        ContactRecord(
            id = "c-9",
            firstName = "Marcus",
            lastName = "Chen",
            company = "Waterloo Systems",
            role = "Firmware Engineering Lead",
            phone = "+1 (519) 555-0118",
            email = "m.chen@waterloo-ops.com",
            bbmPin = "2B8F4C19",
            notes = "Test units & baseband diagnostics.",
            accentColor = Color(0xFF2ECC71),
            isFavorite = true
        ),
        ContactRecord(
            id = "c-10",
            firstName = "Nadia",
            lastName = "Al-Mansoor",
            company = "Global Logistics",
            role = "EMEA Director",
            phone = "+44 20 7946 0183",
            email = "n.almansoor@globallog.co.uk",
            bbmPin = "2A77F3E2",
            notes = "London & Dubai distribution hubs.",
            accentColor = Color(0xFFD35400)
        ),
        ContactRecord(
            id = "c-11",
            firstName = "Oliver",
            lastName = "Grant",
            company = "Grant Capital",
            role = "Managing Partner",
            phone = "+1 (212) 555-0184",
            email = "ogrant@grantcapital.com",
            bbmPin = "2D92C118",
            notes = "Quarterly investor calls.",
            accentColor = Color(0xFF5D6D7E)
        ),
        ContactRecord(
            id = "c-12",
            firstName = "Sofia",
            lastName = "Morales",
            company = "Personal",
            role = "Industrial Designer",
            phone = "+1 (416) 555-0148",
            email = "sofia.morales@studio-m.ca",
            bbmPin = "2B12D44C",
            notes = "Arriving on AC742.",
            accentColor = Color(0xFF1ABC9C)
        )
    ).sortedBy { it.fullName.lowercase() }

    private fun createInitialCalls(): List<CallLogEntry> = listOf(
        CallLogEntry(
            id = "log-1",
            displayName = "David Kowalski",
            phoneNumber = "+1 (519) 555-0194",
            direction = CallDirection.MISSED,
            timestampLabel = "10:14 AM",
            durationLabel = "Missed (2)",
            contactId = "c-4"
        ),
        CallLogEntry(
            id = "log-2",
            displayName = "Elena Rostova",
            phoneNumber = "+1 (519) 555-0135",
            direction = CallDirection.INCOMING,
            timestampLabel = "9:40 AM",
            durationLabel = "08:24",
            contactId = "c-5"
        ),
        CallLogEntry(
            id = "log-3",
            displayName = "Marcus Chen",
            phoneNumber = "+1 (519) 555-0118",
            direction = CallDirection.OUTGOING,
            timestampLabel = "Yesterday",
            durationLabel = "04:12",
            contactId = "c-9"
        ),
        CallLogEntry(
            id = "log-4",
            displayName = "+1 (800) 555-0190",
            phoneNumber = "+1 (800) 555-0190",
            direction = CallDirection.MISSED,
            timestampLabel = "Yesterday",
            durationLabel = "Missed",
            contactId = null
        ),
        CallLogEntry(
            id = "log-5",
            displayName = "Sofia Morales",
            phoneNumber = "+1 (416) 555-0148",
            direction = CallDirection.INCOMING,
            timestampLabel = "Yesterday",
            durationLabel = "14:05",
            contactId = "c-12"
        ),
        CallLogEntry(
            id = "log-6",
            displayName = "Alex Mercer",
            phoneNumber = "+1 (519) 555-0102",
            direction = CallDirection.OUTGOING,
            timestampLabel = "Mon",
            durationLabel = "06:47",
            contactId = "c-1"
        ),
        CallLogEntry(
            id = "log-7",
            displayName = "Nadia Al-Mansoor",
            phoneNumber = "+44 20 7946 0183",
            direction = CallDirection.INCOMING,
            timestampLabel = "Sun",
            durationLabel = "19:31",
            contactId = "c-10"
        )
    )
}

fun formatCallDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatDialedNumber(raw: String): String {
    val clean = raw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
    if (clean.contains('*') || clean.contains('#') || clean.startsWith('+')) {
        return clean
    }
    return when (clean.length) {
        in 0..3 -> clean
        in 4..7 -> "${clean.substring(0, 3)}-${clean.substring(3)}"
        in 8..10 -> "(${clean.substring(0, 3)}) ${clean.substring(3, 6)}-${clean.substring(6)}"
        else -> clean
    }
}

fun launchSystemDialer(context: Context, phoneNumber: String) {
    val clean = phoneNumber.trim()
    if (clean.isEmpty()) return
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}")).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun launchSmsComposer(context: Context, phoneNumber: String) {
    val clean = phoneNumber.trim()
    if (clean.isEmpty()) return
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(clean)}")).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun launchEmailComposer(context: Context, email: String, subject: String = "") {
    val clean = email.trim()
    if (clean.isEmpty()) return
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(clean)}")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(clean))
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun shareContactInfo(context: Context, contact: ContactRecord) {
    runCatching {
        val details = buildString {
            appendLine(contact.fullName)
            val org = listOf(contact.role, contact.company).filter { it.isNotBlank() }.joinToString(" • ")
            if (org.isNotBlank()) appendLine(org)
            if (contact.phone.isNotBlank()) appendLine("Phone: ${contact.phone}")
            if (contact.secondaryPhone.isNotBlank()) appendLine("Secondary: ${contact.secondaryPhone}")
            if (contact.email.isNotBlank()) appendLine("Email: ${contact.email}")
            if (contact.bbmPin.isNotBlank()) appendLine("BBM PIN: ${contact.bbmPin}")
            if (contact.notes.isNotBlank()) appendLine("Notes: ${contact.notes}")
        }.trim()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Contact: ${contact.fullName}")
            putExtra(Intent.EXTRA_TEXT, details)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Contact").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
