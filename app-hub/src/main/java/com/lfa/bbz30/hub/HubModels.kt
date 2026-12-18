package com.lfa.bbz30.hub

import androidx.compose.ui.graphics.Color
import com.lfa.bbz30.designsystem.BB10Colors
import java.util.Calendar

enum class HubSnoozeOption(val label: String) {
    FIFTEEN_MIN("15m"),
    ONE_HOUR("1h"),
    THIS_EVENING("Esta tarde"),
    TOMORROW("Mañana");

    fun computeTargetMillis(nowMillis: Long = System.currentTimeMillis()): Long = when (this) {
        FIFTEEN_MIN -> nowMillis + 15 * 60_000L
        ONE_HOUR -> nowMillis + 60 * 60_000L
        THIS_EVENING -> {
            Calendar.getInstance().apply {
                timeInMillis = nowMillis
                if (get(Calendar.HOUR_OF_DAY) >= 18) {
                    add(Calendar.HOUR_OF_DAY, 3)
                } else {
                    set(Calendar.HOUR_OF_DAY, 18)
                    set(Calendar.MINUTE, 0)
                }
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        TOMORROW -> {
            Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    }
}

enum class HubPinchFilter(val label: String) {
    ALL("Todos"),
    UNREAD("No leídos"),
    PRIORITY("Prioritarios ★"),
    ATTACHMENTS("Adjuntos 📎"),
    SNOOZED("Pospuestos ⏰")
}

enum class HubDrawerFolder(
    val label: String,
    val stripeColor: Color
) {
    ALL_HUB("Todo el Hub", Color(0xFF00A8DF)),
    PRIORITY_HUB("Hub Prioritario", Color(0xFFE03A3E)),
    UNREAD("Solo No Leídos", Color(0xFF00A8DF)),
    ATTACHMENTS("Con Adjuntos", Color(0xFF8E44AD)),
    BBM("BBM Messenger", Color(0xFF2ECC71)),
    WHATSAPP("WhatsApp", Color(0xFF25D366)),
    CORPORATE_MAIL("Correo Trabajo", Color(0xFF00A8DF)),
    PERSONAL_MAIL("Correo Personal", Color(0xFF4A90E2)),
    SMS("SMS / Mensajes", Color(0xFF1ABC9C)),
    CALLS("Llamadas", Color(0xFFE03A3E)),
    SOCIAL_LIVE("Social y Alertas", Color(0xFFF39C12)),
    SNOOZED("Pospuestos", Color(0xFFEB7F1A)),
    SENT("Enviados", Color(0xFF5C7CFA)),
    DRAFTS("Borradores", Color(0xFF95A5A6)),
    ARCHIVED("Archivados", Color(0xFF607D8B))
}

enum class HubBulkAction {
    MARK_READ,
    MARK_UNREAD,
    FLAG,
    ARCHIVE,
    DELETE
}

enum class HubEcosystem(
    val label: String,
    val accentColor: Color
) {
    BLACKBERRY("BlackBerry", Color(0xFF00A8DF)),
    GOOGLE("Google", Color(0xFF4285F4)),
    SAMSUNG("Samsung", Color(0xFF2B6CF6))
}

enum class HubCategory(val label: String) {
    ALL("Todo"),
    EMAIL("Correo"),
    MESSAGES("Mensajes"),
    CALLS_ALERTS("Llamadas/Alertas")
}

enum class HubSourceType(
    val label: String,
    val category: HubCategory,
    val barColor: Color
) {
    CORPORATE_EMAIL("Correo Trabajo", HubCategory.EMAIL, Color(0xFF00A8DF)),
    PERSONAL_EMAIL("Correo Personal", HubCategory.EMAIL, Color(0xFF4A90E2)),
    BBM("BBM", HubCategory.MESSAGES, Color(0xFF2ECC71)),
    WHATSAPP("WhatsApp", HubCategory.MESSAGES, Color(0xFF25D366)),
    SMS("SMS", HubCategory.MESSAGES, Color(0xFF1ABC9C)),
    MISSED_CALL("Llamada", HubCategory.CALLS_ALERTS, Color(0xFFE03A3E)),
    SOCIAL("Social", HubCategory.CALLS_ALERTS, Color(0xFF9B59B6)),
    SYSTEM_ALERT("Sistema BB10", HubCategory.CALLS_ALERTS, Color(0xFFF39C12)),
    LIVE_NOTIFICATION("Alerta en Vivo", HubCategory.CALLS_ALERTS, Color(0xFF00A8DF))
}

data class HubAgendaItem(
    val id: String,
    val timeLabel: String,
    val title: String,
    val location: String,
    val accentColor: Color = BB10Colors.ElectricBlue,
    val isCompleted: Boolean = false
)

data class HubReply(
    val id: String,
    val sender: String,
    val body: String,
    val timestampMillis: Long,
    val isOutgoing: Boolean = true
)

data class HubMessage(
    val id: String,
    val notificationKey: String? = null,
    val sender: String,
    val senderAddress: String,
    val subject: String,
    val preview: String,
    val body: String,
    val timestampMillis: Long,
    val sourceType: HubSourceType,
    val accountLabel: String,
    val isUnread: Boolean,
    val isStarred: Boolean = false,
    val isHighPriority: Boolean = false,
    val isArchived: Boolean = false,
    val isDraft: Boolean = false,
    val isSent: Boolean = false,
    val attachments: List<String> = emptyList(),
    val snoozedUntilMillis: Long? = null,
    val snoozeLabel: String? = null,
    val isLiveNotification: Boolean = false,
    val packageName: String? = null,
    val replies: List<HubReply> = emptyList()
) {
    val isSnoozed: Boolean
        get() = snoozedUntilMillis != null && snoozedUntilMillis > 0L

    val hasAttachments: Boolean
        get() = attachments.isNotEmpty()
}

data class MailAccountConfig(
    val id: String,
    val displayName: String,
    val email: String,
    val password: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String,
    val smtpPort: Int = 465,
    val useSslTls: Boolean = true,
    val accentColor: Color = BB10Colors.ElectricBlue,
    val lastStatus: String = "Sincronizado"
)

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data class Testing(val detail: String) : ConnectionTestState
    data class Success(val message: String) : ConnectionTestState
    data class Failure(val message: String) : ConnectionTestState
}
