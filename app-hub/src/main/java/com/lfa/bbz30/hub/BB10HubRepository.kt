package com.lfa.bbz30.hub

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.lfa.bbz30.designsystem.BB10Colors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object BB10HubRepository {

    private const val PREFS_NAME = "z30_hub_prefs"
    private const val KEY_MESSAGES_JSON = "hub_messages_v2"
    private const val KEY_ACCOUNTS_JSON = "hub_accounts_v2"
    private const val KEY_AGENDA_JSON = "hub_agenda_v1"

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var isInitialized: Boolean = false

    private val initLock = Any()

    private val _messages = MutableStateFlow(createInitialMessages())
    val messages: StateFlow<List<HubMessage>> = _messages.asStateFlow()

    private val _accounts = MutableStateFlow(createInitialAccounts())
    val accounts: StateFlow<List<MailAccountConfig>> = _accounts.asStateFlow()

    private val _agendaItems = MutableStateFlow(createInitialAgenda())
    val agendaItems: StateFlow<List<HubAgendaItem>> = _agendaItems.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    fun initialize(context: Context) {
        if (isInitialized) return
        synchronized(initLock) {
            if (isInitialized) return
            runCatching {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                if (sp.contains(KEY_MESSAGES_JSON)) {
                    val raw = sp.getString(KEY_MESSAGES_JSON, null)
                    if (raw != null) {
                        val loaded = deserializeMessages(raw)
                        val liveCurrent = _messages.value.filter { it.isLiveNotification }
                        val loadedKeys = loaded.mapNotNull { it.notificationKey }.toSet()
                        val merged = (liveCurrent.filterNot { it.notificationKey in loadedKeys } + loaded)
                            .sortedByDescending { it.timestampMillis }
                        _messages.value = merged
                    }
                } else {
                    persistMessagesLocked(_messages.value, sp)
                }

                if (sp.contains(KEY_ACCOUNTS_JSON)) {
                    val raw = sp.getString(KEY_ACCOUNTS_JSON, null)
                    if (raw != null) {
                        val loaded = deserializeAccounts(raw)
                        if (loaded.isNotEmpty()) {
                            _accounts.value = loaded
                        }
                    }
                } else {
                    persistAccountsLocked(_accounts.value, sp)
                }

                if (sp.contains(KEY_AGENDA_JSON)) {
                    val raw = sp.getString(KEY_AGENDA_JSON, null)
                    if (raw != null) {
                        val loaded = deserializeAgenda(raw)
                        if (loaded.isNotEmpty()) {
                            _agendaItems.value = loaded
                        }
                    }
                } else {
                    persistAgendaLocked(_agendaItems.value, sp)
                }
            }
            isInitialized = true
        }
    }

    private fun persistMessages(list: List<HubMessage>) {
        val sp = prefs ?: return
        runCatching { persistMessagesLocked(list, sp) }
    }

    private fun persistMessagesLocked(list: List<HubMessage>, sp: SharedPreferences) {
        val arr = JSONArray()
        list.forEach { msg ->
            val repliesArr = JSONArray()
            msg.replies.forEach { reply ->
                repliesArr.put(
                    JSONObject().apply {
                        put("id", reply.id)
                        put("sender", reply.sender)
                        put("body", reply.body)
                        put("timestampMillis", reply.timestampMillis)
                        put("isOutgoing", reply.isOutgoing)
                    }
                )
            }
            val attArr = JSONArray()
            msg.attachments.forEach { attArr.put(it) }

            arr.put(
                JSONObject().apply {
                    put("id", msg.id)
                    if (msg.notificationKey != null) put("notificationKey", msg.notificationKey)
                    put("sender", msg.sender)
                    put("senderAddress", msg.senderAddress)
                    put("subject", msg.subject)
                    put("preview", msg.preview)
                    put("body", msg.body)
                    put("timestampMillis", msg.timestampMillis)
                    put("sourceType", msg.sourceType.name)
                    put("accountLabel", msg.accountLabel)
                    put("isUnread", msg.isUnread)
                    put("isStarred", msg.isStarred)
                    put("isHighPriority", msg.isHighPriority)
                    put("isArchived", msg.isArchived)
                    put("isDraft", msg.isDraft)
                    put("isSent", msg.isSent)
                    put("attachments", attArr)
                    if (msg.snoozedUntilMillis != null) put("snoozedUntilMillis", msg.snoozedUntilMillis)
                    if (msg.snoozeLabel != null) put("snoozeLabel", msg.snoozeLabel)
                    put("isLiveNotification", msg.isLiveNotification)
                    if (msg.packageName != null) put("packageName", msg.packageName)
                    put("replies", repliesArr)
                }
            )
        }
        sp.edit().putString(KEY_MESSAGES_JSON, arr.toString()).apply()
    }

    private fun deserializeMessages(json: String): List<HubMessage> {
        val arr = JSONArray(json)
        val result = ArrayList<HubMessage>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val sourceName = obj.optString("sourceType", HubSourceType.CORPORATE_EMAIL.name)
            val sourceType = runCatching { HubSourceType.valueOf(sourceName) }
                .getOrDefault(HubSourceType.CORPORATE_EMAIL)
            val repliesArr = obj.optJSONArray("replies")
            val replies = mutableListOf<HubReply>()
            if (repliesArr != null) {
                for (r in 0 until repliesArr.length()) {
                    val rObj = repliesArr.optJSONObject(r) ?: continue
                    replies += HubReply(
                        id = rObj.optString("id", "reply-$r"),
                        sender = rObj.optString("sender", "Tú"),
                        body = rObj.optString("body", ""),
                        timestampMillis = rObj.optLong("timestampMillis", System.currentTimeMillis()),
                        isOutgoing = rObj.optBoolean("isOutgoing", true)
                    )
                }
            }
            val attArr = obj.optJSONArray("attachments")
            val attachments = mutableListOf<String>()
            if (attArr != null) {
                for (a in 0 until attArr.length()) {
                    val name = attArr.optString(a, "").trim()
                    if (name.isNotEmpty()) attachments += name
                }
            }
            val snoozedUntil = if (obj.has("snoozedUntilMillis") && !obj.isNull("snoozedUntilMillis")) {
                obj.optLong("snoozedUntilMillis", 0L).takeIf { it > 0L }
            } else {
                null
            }
            val snoozeLbl = if (obj.has("snoozeLabel") && !obj.isNull("snoozeLabel")) {
                obj.optString("snoozeLabel", "").takeIf { it.isNotBlank() }
            } else {
                null
            }
            result += HubMessage(
                id = obj.optString("id", "hub-$i"),
                notificationKey = obj.optString("notificationKey", "").takeIf { it.isNotBlank() },
                sender = obj.optString("sender", ""),
                senderAddress = obj.optString("senderAddress", ""),
                subject = obj.optString("subject", ""),
                preview = obj.optString("preview", ""),
                body = obj.optString("body", ""),
                timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                sourceType = sourceType,
                accountLabel = obj.optString("accountLabel", sourceType.label),
                isUnread = obj.optBoolean("isUnread", false),
                isStarred = obj.optBoolean("isStarred", false),
                isHighPriority = obj.optBoolean("isHighPriority", false),
                isArchived = obj.optBoolean("isArchived", false),
                isDraft = obj.optBoolean("isDraft", false),
                isSent = obj.optBoolean("isSent", false),
                attachments = attachments,
                snoozedUntilMillis = snoozedUntil,
                snoozeLabel = snoozeLbl,
                isLiveNotification = obj.optBoolean("isLiveNotification", false),
                packageName = obj.optString("packageName", "").takeIf { it.isNotBlank() },
                replies = replies
            )
        }
        return result
    }

    private fun persistAccounts(list: List<MailAccountConfig>) {
        val sp = prefs ?: return
        runCatching { persistAccountsLocked(list, sp) }
    }

    private fun persistAccountsLocked(list: List<MailAccountConfig>, sp: SharedPreferences) {
        val arr = JSONArray()
        list.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("displayName", acc.displayName)
                    put("email", acc.email)
                    put("password", acc.password)
                    put("imapHost", acc.imapHost)
                    put("imapPort", acc.imapPort)
                    put("smtpHost", acc.smtpHost)
                    put("smtpPort", acc.smtpPort)
                    put("useSslTls", acc.useSslTls)
                    put("accentColorArgb", acc.accentColor.toArgb())
                    put("lastStatus", acc.lastStatus)
                }
            )
        }
        sp.edit().putString(KEY_ACCOUNTS_JSON, arr.toString()).apply()
    }

    private fun deserializeAccounts(json: String): List<MailAccountConfig> {
        val arr = JSONArray(json)
        val result = ArrayList<MailAccountConfig>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val colorArgb = obj.optInt("accentColorArgb", 0xFF00A8DF.toInt())
            result += MailAccountConfig(
                id = obj.optString("id", "acc-$i"),
                displayName = obj.optString("displayName", "Cuenta de Correo"),
                email = obj.optString("email", ""),
                password = obj.optString("password", ""),
                imapHost = obj.optString("imapHost", "imap.example.com"),
                imapPort = obj.optInt("imapPort", 993),
                smtpHost = obj.optString("smtpHost", "smtp.example.com"),
                smtpPort = obj.optInt("smtpPort", 465),
                useSslTls = obj.optBoolean("useSslTls", true),
                accentColor = Color(colorArgb),
                lastStatus = obj.optString("lastStatus", "Sincronizado")
            )
        }
        return result
    }

    private fun persistAgenda(list: List<HubAgendaItem>) {
        val sp = prefs ?: return
        runCatching { persistAgendaLocked(list, sp) }
    }

    private fun persistAgendaLocked(list: List<HubAgendaItem>, sp: SharedPreferences) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("timeLabel", item.timeLabel)
                    put("title", item.title)
                    put("location", item.location)
                    put("accentArgb", item.accentColor.toArgb())
                    put("isCompleted", item.isCompleted)
                }
            )
        }
        sp.edit().putString(KEY_AGENDA_JSON, arr.toString()).apply()
    }

    private fun deserializeAgenda(json: String): List<HubAgendaItem> {
        val arr = JSONArray(json)
        val list = ArrayList<HubAgendaItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list += HubAgendaItem(
                id = o.optString("id", "ag-$i"),
                timeLabel = o.optString("timeLabel", "14:30"),
                title = o.optString("title", "Evento"),
                location = o.optString("location", "Sala Principal"),
                accentColor = Color(o.optInt("accentArgb", 0xFF00A8DF.toInt())),
                isCompleted = o.optBoolean("isCompleted", false)
            )
        }
        return list
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun upsertLiveNotification(message: HubMessage) {
        val key = message.notificationKey
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { current ->
            val withoutExisting = if (key != null) {
                current.filterNot { it.notificationKey == key }
            } else {
                current.filterNot { it.id == message.id }
            }
            updatedList = (listOf(message) + withoutExisting).sortedByDescending { it.timestampMillis }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun removeLiveNotification(notificationKey: String) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { current ->
            updatedList = current.filterNot { it.notificationKey == notificationKey }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun markRead(id: String, read: Boolean) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) msg.copy(isUnread = !read) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun toggleRead(id: String) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) msg.copy(isUnread = !msg.isUnread) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun toggleStar(id: String) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) msg.copy(isStarred = !msg.isStarred) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun snoozeMessage(id: String, option: HubSnoozeOption) {
        val targetMillis = option.computeTargetMillis()
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) {
                    msg.copy(
                        snoozedUntilMillis = targetMillis,
                        snoozeLabel = option.label,
                        isUnread = false
                    )
                } else {
                    msg
                }
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun clearSnooze(id: String) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) msg.copy(snoozedUntilMillis = null, snoozeLabel = null) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun archiveMessage(id: String, archived: Boolean = true) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == id) msg.copy(isArchived = archived, isUnread = false) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun deleteMessage(id: String) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.filterNot { it.id == id }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun markAllRead() {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { it.copy(isUnread = false) }
            updatedList
        }
        persistMessages(updatedList)
    }

    /**
     * Signature BB10 Hub feature: "Marcar anteriores como leídos" (`Mark Prior Read`)
     * invoked directly from any Date Header!
     */
    fun markReadAtOrBefore(cutoffMillis: Long) {
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.timestampMillis <= cutoffMillis) msg.copy(isUnread = false) else msg
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun performBulkAction(ids: Set<String>, action: HubBulkAction) {
        if (ids.isEmpty()) return
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = when (action) {
                HubBulkAction.MARK_READ -> list.map { if (it.id in ids) it.copy(isUnread = false) else it }
                HubBulkAction.MARK_UNREAD -> list.map { if (it.id in ids) it.copy(isUnread = true) else it }
                HubBulkAction.FLAG -> list.map { if (it.id in ids) it.copy(isStarred = true) else it }
                HubBulkAction.ARCHIVE -> list.map { if (it.id in ids) it.copy(isArchived = true, isUnread = false) else it }
                HubBulkAction.DELETE -> list.filterNot { it.id in ids }
            }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun addQuickReply(messageId: String, replyText: String) {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        val reply = HubReply(
            id = "reply-${UUID.randomUUID()}",
            sender = "Tú",
            body = trimmed,
            timestampMillis = now,
            isOutgoing = true
        )
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            updatedList = list.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        isUnread = false,
                        snoozedUntilMillis = null,
                        snoozeLabel = null,
                        timestampMillis = now,
                        preview = "Tú: $trimmed",
                        replies = msg.replies + reply
                    )
                } else {
                    msg
                }
            }.sortedByDescending { it.timestampMillis }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun composeNewMessage(
        recipient: String,
        subject: String,
        body: String,
        sourceType: HubSourceType,
        accountLabel: String,
        isHighPriority: Boolean = false,
        attachments: List<String> = emptyList(),
        existingDraftId: String? = null
    ) {
        val now = System.currentTimeMillis()
        val cleanRecipient = recipient.trim().ifEmpty { "Destinatario" }
        val cleanSubject = subject.trim().ifEmpty { "(Sin asunto)" }
        val cleanBody = body.trim().ifEmpty { "Enviado desde mi BlackBerry Z30." }
        val newMsg = HubMessage(
            id = "sent-${UUID.randomUUID()}",
            sender = "Para: $cleanRecipient",
            senderAddress = cleanRecipient,
            subject = cleanSubject,
            preview = cleanBody.lineSequence().firstOrNull().orEmpty(),
            body = cleanBody,
            timestampMillis = now,
            sourceType = sourceType,
            accountLabel = accountLabel,
            isUnread = false,
            isHighPriority = isHighPriority,
            isSent = true,
            isDraft = false,
            attachments = attachments,
            replies = listOf(
                HubReply(
                    id = "init-${UUID.randomUUID()}",
                    sender = "Tú ($accountLabel)",
                    body = cleanBody,
                    timestampMillis = now,
                    isOutgoing = true
                )
            )
        )
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            val cleaned = if (existingDraftId != null) list.filterNot { it.id == existingDraftId } else list
            updatedList = (listOf(newMsg) + cleaned).sortedByDescending { it.timestampMillis }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun saveDraftMessage(
        existingDraftId: String?,
        recipient: String,
        subject: String,
        body: String,
        sourceType: HubSourceType,
        accountLabel: String,
        isHighPriority: Boolean,
        attachments: List<String>
    ) {
        val now = System.currentTimeMillis()
        val cleanRecipient = recipient.trim().ifEmpty { "(Sin destinatario)" }
        val cleanSubject = subject.trim().ifEmpty { "(Borrador sin asunto)" }
        val draft = HubMessage(
            id = existingDraftId ?: "draft-${UUID.randomUUID()}",
            sender = "[Borrador] $cleanRecipient",
            senderAddress = recipient.trim(),
            subject = cleanSubject,
            preview = body.trim().ifEmpty { "Borrador guardado en BlackBerry Hub" },
            body = body,
            timestampMillis = now,
            sourceType = sourceType,
            accountLabel = accountLabel,
            isUnread = false,
            isHighPriority = isHighPriority,
            isDraft = true,
            isSent = false,
            attachments = attachments
        )
        var updatedList: List<HubMessage> = emptyList()
        _messages.update { list ->
            val withoutOld = list.filterNot { it.id == draft.id }
            updatedList = (listOf(draft) + withoutOld).sortedByDescending { it.timestampMillis }
            updatedList
        }
        persistMessages(updatedList)
    }

    fun addAgendaItem(timeLabel: String, title: String, location: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val newItem = HubAgendaItem(
            id = "ag-${UUID.randomUUID()}",
            timeLabel = timeLabel.trim().ifEmpty { "16:00" },
            title = cleanTitle,
            location = location.trim().ifEmpty { "BlackBerry Calendar" },
            accentColor = BB10Colors.ElectricBlue
        )
        var updated: List<HubAgendaItem> = emptyList()
        _agendaItems.update { cur ->
            updated = cur + newItem
            updated
        }
        persistAgenda(updated)
    }

    fun toggleAgendaCompleted(id: String) {
        var updated: List<HubAgendaItem> = emptyList()
        _agendaItems.update { cur ->
            updated = cur.map { if (it.id == id) it.copy(isCompleted = !it.isCompleted) else it }
            updated
        }
        persistAgenda(updated)
    }

    fun saveAccount(config: MailAccountConfig) {
        var updatedList: List<MailAccountConfig> = emptyList()
        _accounts.update { list ->
            val exists = list.any { it.id == config.id }
            updatedList = if (exists) {
                list.map { if (it.id == config.id) config else it }
            } else {
                list + config
            }
            updatedList
        }
        persistAccounts(updatedList)
    }

    fun deleteAccount(id: String) {
        var updatedList: List<MailAccountConfig> = emptyList()
        _accounts.update { list ->
            updatedList = list.filterNot { it.id == id }
            updatedList
        }
        persistAccounts(updatedList)
    }

    suspend fun testMailServerConnection(
        host: String,
        port: Int,
        useSsl: Boolean
    ): ConnectionTestState = withContext(Dispatchers.IO) {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) {
            return@withContext ConnectionTestState.Failure("Ingresa un servidor válido.")
        }
        if (port !in 1..65535) {
            return@withContext ConnectionTestState.Failure("El puerto debe estar entre 1 y 65535.")
        }
        val start = System.currentTimeMillis()
        try {
            if (useSsl) {
                val factory = SSLSocketFactory.getDefault()
                (factory.createSocket() as SSLSocket).use { sslSocket ->
                    sslSocket.soTimeout = 3500
                    sslSocket.connect(InetSocketAddress(trimmedHost, port), 3500)
                    sslSocket.startHandshake()
                    val elapsed = System.currentTimeMillis() - start
                    val protocol = sslSocket.session?.protocol ?: "TLS"
                    ConnectionTestState.Success(
                        "Conectado a $trimmedHost:$port ($protocol, ${elapsed}ms)"
                    )
                }
            } else {
                Socket().use { socket ->
                    socket.soTimeout = 3500
                    socket.connect(InetSocketAddress(trimmedHost, port), 3500)
                    val elapsed = System.currentTimeMillis() - start
                    ConnectionTestState.Success(
                        "TCP conectado a $trimmedHost:$port (${elapsed}ms)"
                    )
                }
            }
        } catch (e: Exception) {
            val reason = e.localizedMessage?.take(96) ?: e.javaClass.simpleName
            ConnectionTestState.Failure("Error de conexión: $reason")
        }
    }

    private fun createInitialAgenda(): List<HubAgendaItem> = listOf(
        HubAgendaItem(
            id = "ag-1",
            timeLabel = "09:30",
            title = "Revisión Ejecutiva Arquitectura Z30",
            location = "Sala Waterloo B • Microsoft Teams",
            accentColor = Color(0xFF00A8DF)
        ),
        HubAgendaItem(
            id = "ag-2",
            timeLabel = "14:30",
            title = "Demo Firmware BB10.3.2 & Calibración AMOLED",
            location = "Laboratorio QNX • Piso 3",
            accentColor = Color(0xFF2ECC71)
        ),
        HubAgendaItem(
            id = "ag-3",
            timeLabel = "18:00",
            title = "Cierre Trimestral & Sincronización Hub",
            location = "Oficina Principal",
            accentColor = Color(0xFFEB7F1A)
        )
    )

    private fun createInitialAccounts(): List<MailAccountConfig> = listOf(
        MailAccountConfig(
            id = "acc-work",
            displayName = "Correo Trabajo",
            email = "director@waterloo-ops.com",
            password = "••••••••••••",
            imapHost = "imap.waterloo-ops.com",
            imapPort = 993,
            smtpHost = "smtp.waterloo-ops.com",
            smtpPort = 465,
            useSslTls = true,
            accentColor = Color(0xFF00A8DF),
            lastStatus = "Sincronizado • SSL/TLS"
        ),
        MailAccountConfig(
            id = "acc-personal",
            displayName = "Correo Personal",
            email = "alex.vance@gmail.com",
            password = "••••••••••",
            imapHost = "imap.gmail.com",
            imapPort = 993,
            smtpHost = "smtp.gmail.com",
            smtpPort = 587,
            useSslTls = true,
            accentColor = Color(0xFF4A90E2),
            lastStatus = "Sincronizado • SSL/TLS"
        )
    )

    private fun createInitialMessages(): List<HubMessage> {
        val now = System.currentTimeMillis()
        val minute = 60_000L
        val hour = 60 * minute
        return listOf(
            HubMessage(
                id = "hub-1",
                sender = "Elena Rostova",
                senderAddress = "e.rostova@waterloo-ops.com",
                subject = "Presentación Q4 y Firma de Arquitectura BB10",
                preview = "Adjunto el informe ejecutivo Q4 y las métricas de despliegue antes de la junta.",
                body = "Equipo,\n\nAdjunto los hitos revisados del Q4 y las métricas de despliegue de hardware antes de la reunión ejecutiva de mañana a las 09:30.\n\nPor favor revisen la sección 3 y respondan con su aprobación antes de las 17:30.\n\nSaludos,\nElena Rostova\nVP Operaciones",
                timestampMillis = now - 6 * minute,
                sourceType = HubSourceType.CORPORATE_EMAIL,
                accountLabel = "Correo Trabajo",
                isUnread = true,
                isStarred = true,
                isHighPriority = true,
                attachments = listOf("Q4_Executive_Deck.pdf", "Hardware_Telemetry.xlsx")
            ),
            HubMessage(
                id = "hub-2",
                sender = "Marcus Chen (BBM)",
                senderAddress = "PIN: 2B8F4C19",
                subject = "BBM • Sala de Conferencias B",
                preview = "R — ¿Seguimos confirmados para la demo del Z30 a las 14:30? Llevo las unidades.",
                body = "¿Seguimos confirmados para la demo del firmware Z30 a las 14:30? Llevo dos unidades Super AMOLED calibradas y el analizador de batería. Envíame un PING cuando subas a la Sala B.",
                timestampMillis = now - 19 * minute,
                sourceType = HubSourceType.BBM,
                accountLabel = "BBM",
                isUnread = true
            ),
            HubMessage(
                id = "hub-2w",
                sender = "Equipo Diseño QNX",
                senderAddress = "+1 (519) 555-0182",
                subject = "WhatsApp • Revisión de Interfaz BB10",
                preview = "Carlos: Acabo de subir las capturas Super AMOLED y la guía actualizada.",
                body = "Carlos: Acabo de subir las capturas de referencia Super AMOLED y la guía de interfaz actualizada. Todo listo para la demo de mañana.",
                timestampMillis = now - 31 * minute,
                sourceType = HubSourceType.WHATSAPP,
                accountLabel = "WhatsApp",
                isUnread = true,
                attachments = listOf("Guia_Interfaz_BB10.pdf")
            ),
            HubMessage(
                id = "hub-3",
                sender = "David Kowalski",
                senderAddress = "+15195550194",
                subject = "Llamada perdida (2)",
                preview = "Llamada de voz HD LTE de +1 (519) 555-0194 • Sin buzón de voz",
                body = "Tienes 2 llamadas perdidas de David Kowalski (+1 519-555-0194).\n\nÚltimo intento: Voz HD 4G LTE.\nToca Llamar Ahora o envía una respuesta rápida por SMS.",
                timestampMillis = now - 48 * minute,
                sourceType = HubSourceType.MISSED_CALL,
                accountLabel = "Teléfono",
                isUnread = true,
                isHighPriority = true
            ),
            HubMessage(
                id = "hub-4",
                sender = "BlackBerry Balance",
                senderAddress = "secops@waterloo-ops.com",
                subject = "Certificado TLS Corporativo Renovado",
                preview = "El perímetro de trabajo renovó el certificado S/MIME por 365 días.",
                body = "Aviso Automático:\n\nTu certificado empresarial S/MIME e IMAP/TLS se ha renovado satisfactoriamente.\n\n• Dispositivo: BlackBerry Z30 (STA100-5)\n• Perímetro: Balance Trabajo\n• Cifrado: TLS 1.3 / AES-256-GCM",
                timestampMillis = now - 2 * hour,
                sourceType = HubSourceType.SYSTEM_ALERT,
                accountLabel = "Sistema",
                isUnread = false
            ),
            HubMessage(
                id = "hub-5",
                sender = "Sofía Morales",
                senderAddress = "+14165550148",
                subject = "SMS • Confirmación Vuelo AC742",
                preview = "¡Ya aterricé! Recogiendo el auto ahora, nos vemos para cenar a las 7:00 PM.",
                body = "¡Ya aterricé puntual! Estoy recogiendo el auto en este momento, nos vemos para cenar alrededor de las 7:00 PM. Avísame si cambió la reserva.",
                timestampMillis = now - 5 * hour,
                sourceType = HubSourceType.SMS,
                accountLabel = "SMS",
                isUnread = false
            ),
            HubMessage(
                id = "hub-6",
                sender = "Claire Bennett",
                senderAddress = "claire.b@gmail.com",
                subject = "Itinerario Fin de Semana en el Lago",
                preview = "Reservé el muelle para el sábado a las 10:00 AM. Traigan chaquetas abrigadas.",
                body = "¡Hola!\n\nConfirmé el muelle de la marina para el sábado a las 10:00 AM. El clima estará despejado todo el fin de semana.\n\n¡Nos vemos el viernes!\n— Claire",
                timestampMillis = now - 26 * hour,
                sourceType = HubSourceType.PERSONAL_EMAIL,
                accountLabel = "Correo Personal",
                isUnread = false,
                attachments = listOf("Reserva_Marina.ics")
            ),
            HubMessage(
                id = "hub-7",
                sender = "Infraestructura IT",
                senderAddress = "infra@waterloo-ops.com",
                subject = "Ventana de Mantenimiento IMAP/SMTP",
                preview = "Conmutación de 5 minutos programada para el domingo a las 02:00 UTC.",
                body = "Aviso de mantenimiento:\n\nLos nodos primarios IMAP/SMTP realizarán una actualización de seguridad este domingo a las 02:00 UTC. Las sesiones ActiveSync e IMAP IDLE se reconectarán automáticamente en 30 segundos.",
                timestampMillis = now - 52 * hour,
                sourceType = HubSourceType.CORPORATE_EMAIL,
                accountLabel = "Correo Trabajo",
                isUnread = false
            )
        )
    }
}
