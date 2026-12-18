package com.lfa.bbz30.hub

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10AsteriskSplatterBadge
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10ThemeModeChip
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.BB10ThemedTextField
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Iconic BB10 Red Circle + White 6-Spoke Asterisk (`*`) Notification Badge.
 */
@Composable
fun BB10RedSplatterDot(
    size: Dp = 11.dp,
    modifier: Modifier = Modifier
) {
    BB10AsteriskSplatterBadge(size = size, modifier = modifier)
}

fun HubSourceType.iconVector(): ImageVector = when (this) {
    HubSourceType.CORPORATE_EMAIL, HubSourceType.PERSONAL_EMAIL -> Icons.Filled.Email
    HubSourceType.BBM -> Icons.AutoMirrored.Filled.Chat
    HubSourceType.WHATSAPP -> Icons.Filled.Forum
    HubSourceType.SMS -> Icons.Filled.Sms
    HubSourceType.MISSED_CALL -> Icons.AutoMirrored.Filled.PhoneMissed
    HubSourceType.SOCIAL -> Icons.Filled.Public
    HubSourceType.SYSTEM_ALERT -> Icons.Filled.Security
    HubSourceType.LIVE_NOTIFICATION -> Icons.Filled.Notifications
}

fun formatHubTimestamp(timestampMillis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
    } else {
        val diffDays = ((System.currentTimeMillis() - timestampMillis) / 86_400_000L).toInt()
        if (diffDays <= 1) "Ayer" else SimpleDateFormat("d MMM", Locale("es", "ES")).format(Date(timestampMillis))
    }
}

fun shareHubMessageToRemember(context: Context, message: HubMessage) {
    runCatching {
        val shareBody = buildString {
            appendLine("[BlackBerry Hub • ${message.accountLabel}]")
            appendLine("De: ${message.sender} (${message.senderAddress})")
            appendLine("Asunto: ${message.subject}")
            if (message.attachments.isNotEmpty()) {
                appendLine("Adjuntos: ${message.attachments.joinToString(", ")}")
            }
            if (message.isSnoozed) {
                appendLine("Pospuesto: ${message.snoozeLabel ?: "Activo"}")
            }
            appendLine()
            append(message.body)
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, message.subject)
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        val chooser = Intent.createChooser(sendIntent, "Enviar a Remember / Compartir").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

fun launchHubDialerIntent(context: Context, rawNumber: String) {
    runCatching {
        val digits = rawNumber.filter { it.isDigit() || it == '+' }
        val uri = if (digits.isNotBlank()) Uri.parse("tel:$digits") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun launchHubSmsIntent(context: Context, rawNumber: String, body: String) {
    runCatching {
        val digits = rawNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun launchHubEmailIntent(
    context: Context,
    recipient: String,
    subject: String,
    body: String
) {
    runCatching {
        val cleanRecipient = recipient.trim()
        val mailtoUri = if (cleanRecipient.contains("@")) {
            Uri.parse("mailto:${Uri.encode(cleanRecipient)}")
        } else {
            Uri.parse("mailto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            if (cleanRecipient.contains("@")) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(cleanRecipient))
            }
            if (subject.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
            if (body.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, body)
            }
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@Composable
internal fun HubMessageDetailView(
    message: HubMessage,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPreviousMessage: () -> Unit,
    onNextMessage: () -> Unit,
    onBack: () -> Unit,
    onToggleUnread: () -> Unit,
    onToggleStar: () -> Unit,
    onSnooze: (HubSnoozeOption) -> Unit,
    onClearSnooze: () -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onSendReply: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette
    var quickReplyText by remember(message.id) { mutableStateOf("") }
    var showSnoozePicker by remember(message.id) { mutableStateOf(false) }
    var attachmentNotice by remember(message.id) { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    val isPhoneOrSms = message.sourceType == HubSourceType.MISSED_CALL ||
        message.sourceType == HubSourceType.SMS ||
        message.senderAddress.any { it.isDigit() } && message.senderAddress.contains("+")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        BB10TopHeader(
            title = message.accountLabel,
            subtitle = message.sourceType.label,
            followTheme = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Authentic BB10 Hub Prev / Next message arrows (`▲` / `▼`)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfaceSubtle)
                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                            .clickable(enabled = hasPrevious, onClick = onPreviousMessage),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Mensaje anterior",
                            tint = if (hasPrevious) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfaceSubtle)
                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                            .clickable(enabled = hasNext, onClick = onNextMessage),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Mensaje siguiente",
                            tint = if (hasNext) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (message.isSnoozed || showSnoozePicker) BB10Colors.BB10Orange.copy(alpha = 0.20f)
                                else palette.surfaceSubtle
                            )
                            .border(
                                1.dp,
                                if (message.isSnoozed || showSnoozePicker) BB10Colors.BB10Orange else palette.divider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { showSnoozePicker = !showSnoozePicker },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = "Posponer",
                            tint = if (message.isSnoozed || showSnoozePicker) BB10Colors.BB10Orange else palette.inkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (message.isStarred) BB10Colors.AmberAccent.copy(alpha = 0.20f)
                                else palette.surfaceSubtle
                            )
                            .border(
                                1.dp,
                                if (message.isStarred) BB10Colors.AmberAccent else palette.divider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable(onClick = onToggleStar),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (message.isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Destacar",
                            tint = if (message.isStarred) BB10Colors.AmberAccent else palette.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    BB10ThemeModeChip()
                }
            }
        )

        // Snooze Quick Picker Bar (15m | 1h | Esta tarde | Mañana)
        if (showSnoozePicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = BB10Colors.BB10Orange,
                    modifier = Modifier.size(15.dp)
                )
                HubSnoozeOption.entries.forEach { option ->
                    val selected = message.snoozeLabel == option.label && message.isSnoozed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (selected) BB10Colors.BB10Orange else palette.surface)
                            .border(
                                1.dp,
                                if (selected) BB10Colors.BB10Orange else palette.divider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable {
                                onSnooze(option)
                                showSnoozePicker = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            color = if (selected) Color.White else palette.inkPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                if (message.isSnoozed) {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surface)
                            .border(1.dp, BB10Colors.AlertRed, RoundedCornerShape(3.dp))
                            .clickable {
                                onClearSnooze()
                                showSnoozePicker = false
                            }
                            .padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "QUITAR",
                            color = BB10Colors.AlertRed,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            BB10Divider(color = palette.divider)
        }

        if (message.isSnoozed && !showSnoozePicker) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.BB10Orange.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = BB10Colors.BB10Orange,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "POSPUESTO (${message.snoozeLabel ?: "Activo"}) • Regresará al Hub",
                    color = palette.inkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "QUITAR",
                    color = BB10Colors.BB10Orange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onClearSnooze)
                )
            }
            BB10Divider(color = palette.divider)
        }

        // Accent bar + message header card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(88.dp)
                    .background(message.sourceType.barColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isHighPriority) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(2.dp))
                                .background(BB10Colors.AlertRed)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "! ALTA",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = message.sender,
                        style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatHubTimestamp(message.timestampMillis),
                        fontSize = 11.sp,
                        color = BB10Colors.ElectricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message.senderAddress,
                    style = BB10Typography.BodySecondary.copy(color = palette.inkSecondary),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = message.subject,
                    color = palette.inkPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        BB10Divider(color = palette.divider)

        // Direct Call / SMS action bar for Call Log & Phone entries
        if (isPhoneOrSms) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.StatusGreen)
                        .clickable { launchHubDialerIntent(context, message.senderAddress) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Llamar Ahora",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(3.dp))
                        .clickable {
                            launchHubSmsIntent(context, message.senderAddress, quickReplyText)
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sms,
                        contentDescription = null,
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Responder SMS",
                        color = BB10Colors.ElectricBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            BB10Divider(color = palette.divider)
        }

        // Attachments Bar (if message has files)
        if (message.attachments.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = null,
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    message.attachments.forEach { fileName ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.card)
                                .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                                .clickable {
                                    attachmentNotice = "Adjunto verificado en caché BB10: $fileName"
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fileName,
                                color = palette.inkPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (attachmentNotice != null) {
                    Text(
                        text = attachmentNotice!!,
                        color = BB10Colors.ElectricBlue,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            BB10Divider(color = palette.divider)
        }

        // Message body and conversation thread
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.canvas)
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = message.body,
                    style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                    lineHeight = 21.sp
                )
            }

            if (message.replies.isNotEmpty()) {
                Text(
                    text = "CONVERSACIÓN (${message.replies.size})",
                    style = BB10Typography.SectionHeader,
                    modifier = Modifier.padding(top = 4.dp)
                )
                message.replies.forEach { reply ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.unreadRowBg)
                            .border(
                                1.dp,
                                BB10Colors.ElectricBlue.copy(alpha = 0.45f),
                                RoundedCornerShape(3.dp)
                            )
                            .padding(11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reply.sender,
                                color = BB10Colors.ElectricBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatHubTimestamp(reply.timestampMillis),
                                fontSize = 11.sp,
                                color = palette.inkSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = reply.body,
                            style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Quick Inline Reply Bar + Email App / Remember Share
        BB10Divider(color = palette.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceSubtle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BB10ThemedTextField(
                    value = quickReplyText,
                    onValueChange = { quickReplyText = it },
                    placeholder = "Respuesta rápida a ${message.sender.substringBefore(" ")}...",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed)
                            )
                        )
                        .border(1.dp, Color(0xFF0088B8), RoundedCornerShape(3.dp))
                        .clickable {
                            if (quickReplyText.isNotBlank()) {
                                onSendReply(quickReplyText)
                                quickReplyText = ""
                            }
                        }
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar respuesta",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ENVIAR",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                        .clickable {
                            val replySubject = if (message.subject.startsWith("Re:", ignoreCase = true)) {
                                message.subject
                            } else {
                                "Re: ${message.subject}"
                            }
                            launchHubEmailIntent(
                                context = context,
                                recipient = message.senderAddress,
                                subject = replySubject,
                                body = quickReplyText.ifBlank { "\n\n--- Mensaje Original ---\n${message.body}" }
                            )
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = BB10Colors.ElectricBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Abrir en App Correo",
                            color = BB10Colors.ElectricBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                        .clickable(onClick = onShare)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Remember",
                            color = palette.inkPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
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
                    label = if (message.isUnread) "Leído" else "No leído",
                    icon = Icons.Filled.MarkEmailUnread,
                    selected = message.isUnread,
                    onClick = onToggleUnread
                ),
                BB10ActionItem(
                    label = if (message.isStarred) "Destacado" else "Bandera",
                    icon = if (message.isStarred) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                    selected = message.isStarred,
                    onClick = onToggleStar
                ),
                BB10ActionItem(
                    label = if (message.isArchived) "Restaurar" else "Archivar",
                    icon = Icons.Filled.Archive,
                    onClick = onArchive
                ),
                BB10ActionItem(
                    label = "Eliminar",
                    icon = Icons.Filled.Delete,
                    onClick = onDelete
                )
            )
        )
    }
}

@Composable
internal fun HubComposeSheet(
    accounts: List<MailAccountConfig>,
    initialDraft: HubMessage? = null,
    onCancel: () -> Unit,
    onSaveDraft: (
        draftId: String?,
        recipient: String,
        subject: String,
        body: String,
        sourceType: HubSourceType,
        accountLabel: String,
        isHighPriority: Boolean,
        attachments: List<String>
    ) -> Unit,
    onSend: (
        recipient: String,
        subject: String,
        body: String,
        sourceType: HubSourceType,
        accountLabel: String,
        isHighPriority: Boolean,
        attachments: List<String>,
        existingDraftId: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette

    val channels = remember(accounts) {
        val mailChannels = accounts.mapIndexed { index, acc ->
            val st = if (index == 0) HubSourceType.CORPORATE_EMAIL else HubSourceType.PERSONAL_EMAIL
            Triple(acc.displayName, st, acc.displayName)
        }
        mailChannels + listOf(
            Triple("BBM", HubSourceType.BBM, "BBM"),
            Triple("WhatsApp", HubSourceType.WHATSAPP, "WhatsApp"),
            Triple("SMS", HubSourceType.SMS, "SMS")
        )
    }

    var selectedChannelIndex by remember(initialDraft) {
        val match = initialDraft?.let { draft ->
            channels.indexOfFirst { it.second == draft.sourceType }.takeIf { it >= 0 }
        } ?: 0
        mutableIntStateOf(match)
    }
    var recipient by remember(initialDraft) { mutableStateOf(initialDraft?.senderAddress.orEmpty()) }
    var subject by remember(initialDraft) {
        mutableStateOf(
            initialDraft?.subject?.takeUnless { it == "(Borrador sin asunto)" }.orEmpty()
        )
    }
    var body by remember(initialDraft) { mutableStateOf(initialDraft?.body.orEmpty()) }
    var isHighPriority by remember(initialDraft) { mutableStateOf(initialDraft?.isHighPriority == true) }
    val attachments = remember(initialDraft) {
        mutableStateListOf<String>().apply {
            initialDraft?.attachments?.let { addAll(it) }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val sampleAttachments = listOf("Reporte_Z30.pdf", "Captura_Pantalla.png", "Notas_Voz.m4a")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        BB10TopHeader(
            title = if (initialDraft != null) "Editar Borrador" else "Redactar en Hub",
            subtitle = "Compositor Unificado BlackBerry 10",
            followTheme = true,
            trailing = { BB10ThemeModeChip() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.canvas)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                text = "CUENTA / CANAL DE ENVÍO",
                style = BB10Typography.SectionHeader
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                channels.forEachIndexed { idx, (label, srcType, _) ->
                    val active = idx == selectedChannelIndex
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) palette.selectedRowBg else palette.surface)
                            .border(
                                1.dp,
                                if (active) srcType.barColor else palette.divider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { selectedChannelIndex = idx }
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) srcType.barColor else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // High Priority & Quick Attachment Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isHighPriority) BB10Colors.AlertRed.copy(alpha = 0.18f) else palette.surface
                        )
                        .border(
                            1.dp,
                            if (isHighPriority) BB10Colors.AlertRed else palette.divider,
                            RoundedCornerShape(3.dp)
                        )
                        .clickable { isHighPriority = !isHighPriority }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PriorityHigh,
                        contentDescription = null,
                        tint = if (isHighPriority) BB10Colors.AlertRed else palette.inkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isHighPriority) "Alta Prioridad (!)" else "Prioridad Normal",
                        color = if (isHighPriority) BB10Colors.AlertRed else palette.inkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                        .clickable {
                            val next = sampleAttachments.firstOrNull { it !in attachments }
                                ?: "Documento_${attachments.size + 1}.pdf"
                            attachments.add(next)
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = null,
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+ Adjuntar archivo",
                        color = palette.inkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    attachments.forEach { att ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.surfaceSubtle)
                                .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📎 $att",
                                color = palette.inkPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Quitar adjunto",
                                tint = palette.inkMuted,
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { attachments.remove(att) }
                            )
                        }
                    }
                }
            }

            Text(text = "PARA", style = BB10Typography.SectionHeader)
            BB10ThemedTextField(
                value = recipient,
                onValueChange = {
                    recipient = it
                    validationError = null
                },
                placeholder = "correo@empresa.com, teléfono o PIN BBM",
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "ASUNTO", style = BB10Typography.SectionHeader)
            BB10ThemedTextField(
                value = subject,
                onValueChange = { subject = it },
                placeholder = "Asunto del mensaje",
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "MENSAJE", style = BB10Typography.SectionHeader)
            BB10ThemedTextField(
                value = body,
                onValueChange = {
                    body = it
                    validationError = null
                },
                placeholder = "Escribe tu mensaje...",
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = BB10Colors.AlertRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HubThemedActionButton(
                    text = "Guardar Borrador",
                    onClick = {
                        val chosen = channels.getOrElse(selectedChannelIndex) {
                            Triple("Correo Trabajo", HubSourceType.CORPORATE_EMAIL, "Correo Trabajo")
                        }
                        onSaveDraft(
                            initialDraft?.id,
                            recipient,
                            subject,
                            body,
                            chosen.second,
                            chosen.third,
                            isHighPriority,
                            attachments.toList()
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                HubThemedActionButton(
                    text = "Enviar Mensaje",
                    primary = true,
                    onClick = {
                        if (recipient.isBlank()) {
                            validationError = "Ingresa un destinatario o PIN."
                        } else if (body.isBlank() && subject.isBlank()) {
                            validationError = "Escribe un asunto o cuerpo de mensaje."
                        } else {
                            val chosen = channels.getOrElse(selectedChannelIndex) {
                                Triple("Correo Trabajo", HubSourceType.CORPORATE_EMAIL, "Correo Trabajo")
                            }
                            onSend(
                                recipient,
                                subject,
                                body,
                                chosen.second,
                                chosen.third,
                                isHighPriority,
                                attachments.toList(),
                                initialDraft?.id
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        BB10ActionBar(
            onBack = onCancel,
            followTheme = true,
            actions = listOf(
                BB10ActionItem(
                    label = "Enviar",
                    icon = Icons.AutoMirrored.Filled.Send,
                    isSignature = true,
                    onClick = {
                        if (recipient.isNotBlank()) {
                            val chosen = channels.getOrElse(selectedChannelIndex) {
                                Triple("Correo Trabajo", HubSourceType.CORPORATE_EMAIL, "Correo Trabajo")
                            }
                            onSend(
                                recipient,
                                subject,
                                body,
                                chosen.second,
                                chosen.third,
                                isHighPriority,
                                attachments.toList(),
                                initialDraft?.id
                            )
                        } else {
                            validationError = "Ingresa un destinatario."
                        }
                    }
                ),
                BB10ActionItem(
                    label = "Borrador",
                    icon = Icons.Filled.Save,
                    onClick = {
                        val chosen = channels.getOrElse(selectedChannelIndex) {
                            Triple("Correo Trabajo", HubSourceType.CORPORATE_EMAIL, "Correo Trabajo")
                        }
                        onSaveDraft(
                            initialDraft?.id,
                            recipient,
                            subject,
                            body,
                            chosen.second,
                            chosen.third,
                            isHighPriority,
                            attachments.toList()
                        )
                    }
                ),
                BB10ActionItem(
                    label = "App Correo",
                    icon = Icons.Filled.Email,
                    onClick = {
                        launchHubEmailIntent(
                            context = context,
                            recipient = recipient,
                            subject = subject,
                            body = body
                        )
                    }
                )
            )
        )
    }
}

@Composable
internal fun HubAccountsConfigSheet(
    accounts: List<MailAccountConfig>,
    onBack: () -> Unit,
    onSaveAccount: (MailAccountConfig) -> Unit,
    onDeleteAccount: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val palette = BB10ThemeState.palette

    var editingId by remember { mutableStateOf<String?>(null) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var imapHost by remember { mutableStateOf("imap.gmail.com") }
    var imapPort by remember { mutableStateOf("993") }
    var smtpHost by remember { mutableStateOf("smtp.gmail.com") }
    var smtpPort by remember { mutableStateOf("465") }
    var useSslTls by remember { mutableStateOf(true) }
    var testState by remember { mutableStateOf<ConnectionTestState>(ConnectionTestState.Idle) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }

    fun loadForEdit(account: MailAccountConfig) {
        editingId = account.id
        displayName = account.displayName
        email = account.email
        password = account.password
        imapHost = account.imapHost
        imapPort = account.imapPort.toString()
        smtpHost = account.smtpHost
        smtpPort = account.smtpPort.toString()
        useSslTls = account.useSslTls
        testState = ConnectionTestState.Idle
        saveFeedback = null
    }

    fun resetForm() {
        editingId = null
        displayName = ""
        email = ""
        password = ""
        imapHost = "imap.gmail.com"
        imapPort = "993"
        smtpHost = "smtp.gmail.com"
        smtpPort = "465"
        useSslTls = true
        testState = ConnectionTestState.Idle
        saveFeedback = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        BB10TopHeader(
            title = "Cuentas del Hub",
            subtitle = "Configuración IMAP / SMTP & SSL/TLS",
            followTheme = true,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BB10ThemeModeChip()
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfaceSubtle)
                            .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                            .clickable { resetForm() }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Nueva Cuenta",
                                tint = BB10Colors.ElectricBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "NUEVA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.canvas)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                text = "CUENTAS INTEGRADAS (${accounts.size})",
                style = BB10Typography.SectionHeader
            )

            accounts.forEach { acc ->
                val isSelected = editingId == acc.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isSelected) palette.selectedRowBg else palette.card)
                        .border(
                            1.dp,
                            if (isSelected) BB10Colors.ElectricBlue else palette.divider,
                            RoundedCornerShape(3.dp)
                        )
                        .clickable { loadForEdit(acc) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(36.dp)
                            .background(acc.accentColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.displayName,
                            style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${acc.email} • ${acc.imapHost}:${acc.imapPort}",
                            style = BB10Typography.BodySecondary.copy(color = palette.inkSecondary),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = acc.lastStatus,
                            color = BB10Colors.StatusGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (accounts.size > 1) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(BB10Colors.AlertRed.copy(alpha = 0.14f))
                                .border(1.dp, BB10Colors.AlertRed.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                .clickable {
                                    onDeleteAccount(acc.id)
                                    if (editingId == acc.id) resetForm()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar cuenta",
                                tint = BB10Colors.AlertRed,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            BB10Divider(color = palette.divider)

            Text(
                text = if (editingId != null) "EDITAR CUENTA" else "AÑADIR CUENTA IMAP / SMTP",
                style = BB10Typography.SectionHeader
            )

            BB10ThemedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = "Etiqueta (ej. Correo Corporativo)",
                modifier = Modifier.fillMaxWidth()
            )
            BB10ThemedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Correo electrónico (usuario@dominio.com)",
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.inputBg)
                    .border(1.dp, palette.inputBorder, RoundedCornerShape(3.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (password.isEmpty()) {
                        Text(
                            text = "Contraseña o App Password",
                            style = BB10Typography.BodySecondary,
                            color = palette.inkMuted
                        )
                    }
                    BasicTextField(
                        value = password,
                        onValueChange = { password = it },
                        singleLine = true,
                        textStyle = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(BB10Colors.ElectricBlue),
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = "Mostrar contraseña",
                    tint = palette.inkSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { showPassword = !showPassword }
                )
            }

            Text(text = "SERVIDOR ENTRADA IMAP", style = BB10Typography.SectionHeader)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BB10ThemedTextField(
                    value = imapHost,
                    onValueChange = { imapHost = it },
                    placeholder = "imap.servidor.com",
                    modifier = Modifier.weight(1f)
                )
                BB10ThemedTextField(
                    value = imapPort,
                    onValueChange = { imapPort = it.filter(Char::isDigit).take(5) },
                    placeholder = "993",
                    modifier = Modifier.width(84.dp)
                )
            }

            Text(text = "SERVIDOR SALIDA SMTP", style = BB10Typography.SectionHeader)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BB10ThemedTextField(
                    value = smtpHost,
                    onValueChange = { smtpHost = it },
                    placeholder = "smtp.servidor.com",
                    modifier = Modifier.weight(1f)
                )
                BB10ThemedTextField(
                    value = smtpPort,
                    onValueChange = { smtpPort = it.filter(Char::isDigit).take(5) },
                    placeholder = "465",
                    modifier = Modifier.width(84.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .clickable {
                        useSslTls = !useSslTls
                        if (imapPort == "993" && !useSslTls) imapPort = "143"
                        else if (imapPort == "143" && useSslTls) imapPort = "993"
                        if (smtpPort == "465" && !useSslTls) smtpPort = "587"
                        else if (smtpPort == "587" && useSslTls) smtpPort = "465"
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cifrado SSL / TLS",
                        style = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (useSslTls) "Socket seguro TLS activo" else "Conexión TCP estándar",
                        style = BB10Typography.BodySecondary.copy(color = palette.inkSecondary),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                BB10IndustrialSwitch(checked = useSslTls)
            }

            when (val st = testState) {
                ConnectionTestState.Idle -> Unit
                is ConnectionTestState.Testing -> StatusReadoutBox(Icons.Filled.WifiTethering, BB10Colors.ElectricBlue, st.detail)
                is ConnectionTestState.Success -> StatusReadoutBox(Icons.Filled.CheckCircle, BB10Colors.StatusGreen, st.message)
                is ConnectionTestState.Failure -> StatusReadoutBox(Icons.Filled.ErrorOutline, BB10Colors.AlertRed, st.message)
            }

            if (saveFeedback != null) {
                StatusReadoutBox(Icons.Filled.CheckCircle, BB10Colors.ElectricBlue, saveFeedback!!)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubThemedActionButton(
                    text = "Probar Conexión",
                    onClick = {
                        val portNum = imapPort.toIntOrNull() ?: if (useSslTls) 993 else 143
                        testState = ConnectionTestState.Testing(
                            "Conectando a ${imapHost.trim()}:$portNum..."
                        )
                        saveFeedback = null
                        scope.launch {
                            testState = BB10HubRepository.testMailServerConnection(
                                host = imapHost,
                                port = portNum,
                                useSsl = useSslTls
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                HubThemedActionButton(
                    text = "Guardar Cuenta",
                    primary = true,
                    onClick = {
                        val cleanEmail = email.trim()
                        if (cleanEmail.isEmpty()) {
                            testState = ConnectionTestState.Failure("Ingresa un correo electrónico.")
                        } else {
                            val config = MailAccountConfig(
                                id = editingId ?: "acc-${UUID.randomUUID()}",
                                displayName = displayName.trim().ifEmpty { cleanEmail.substringBefore('@') },
                                email = cleanEmail,
                                password = password,
                                imapHost = imapHost.trim().ifEmpty { "imap.gmail.com" },
                                imapPort = imapPort.toIntOrNull() ?: 993,
                                smtpHost = smtpHost.trim().ifEmpty { "smtp.gmail.com" },
                                smtpPort = smtpPort.toIntOrNull() ?: 465,
                                useSslTls = useSslTls,
                                accentColor = if (useSslTls) BB10Colors.ElectricBlue else BB10Colors.AmberAccent,
                                lastStatus = when (testState) {
                                    is ConnectionTestState.Success -> "Verificado • ${if (useSslTls) "SSL/TLS" else "TCP"}"
                                    else -> "Guardado • ${if (useSslTls) "SSL/TLS" else "TCP"}"
                                }
                            )
                            onSaveAccount(config)
                            editingId = config.id
                            saveFeedback = "Cuenta '${config.displayName}' guardada."
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        BB10ActionBar(
            onBack = onBack,
            followTheme = true,
            actions = listOf(
                BB10ActionItem(
                    label = "Nueva Cuenta",
                    icon = Icons.Filled.Add,
                    onClick = { resetForm() }
                )
            )
        )
    }
}

@Composable
internal fun HubThemedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    val palette = BB10ThemeState.palette
    val bgBrush = if (primary) {
        Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
    } else {
        Brush.verticalGradient(listOf(palette.surface, palette.surfaceSubtle))
    }
    val borderColor = if (primary) Color(0xFF0088B8) else palette.divider
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary) Color.White else palette.inkPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun BB10IndustrialSwitch(checked: Boolean) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .width(64.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (checked) palette.selectedRowBg else palette.surfaceSubtle)
            .border(
                1.dp,
                if (checked) BB10Colors.ElectricBlue else palette.divider,
                RoundedCornerShape(3.dp)
            )
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ON",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = BB10Colors.ElectricBlue
                )
            }
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(BB10Colors.ElectricBlue)
            )
        } else {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.inkMuted)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OFF",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun StatusReadoutBox(
    icon: ImageVector,
    accent: Color,
    text: String
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = palette.inkPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
