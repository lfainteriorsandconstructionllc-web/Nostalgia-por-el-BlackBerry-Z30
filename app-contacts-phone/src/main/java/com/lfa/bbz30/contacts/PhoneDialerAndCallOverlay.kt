package com.lfa.bbz30.contacts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.PhoneForwarded
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.delay

private data class KeypadSpec(val digit: String, val letters: String)

private val bb10KeypadRows: List<List<KeypadSpec>> = listOf(
    listOf(KeypadSpec("1", "∞"), KeypadSpec("2", "ABC"), KeypadSpec("3", "DEF")),
    listOf(KeypadSpec("4", "GHI"), KeypadSpec("5", "JKL"), KeypadSpec("6", "MNO")),
    listOf(KeypadSpec("7", "PQRS"), KeypadSpec("8", "TUV"), KeypadSpec("9", "WXYZ")),
    listOf(KeypadSpec("*", ""), KeypadSpec("0", "+"), KeypadSpec("#", ""))
)

@Composable
internal fun BB10MonogramTile(
    initials: String,
    accentColor: Color,
    size: Dp = 40.dp,
    fontSize: Int = 15,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor,
                        accentColor.copy(alpha = 0.82f)
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.9f), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(2f, 1.5f),
                end = Offset(this.size.width - 2f, 1.5f),
                strokeWidth = 1.8f
            )
        }
        Text(
            text = initials,
            color = Color.White,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Z30DialerTab(
    dialedNumber: String,
    onDialedNumberChange: (String) -> Unit,
    t9Matches: List<ContactRecord>,
    lastCalledNumber: String?,
    onPlaceCall: (displayName: String, phoneNumber: String, contact: ContactRecord?) -> Unit,
    onSystemDial: (displayName: String, phoneNumber: String, contact: ContactRecord?) -> Unit = { _, _, _ -> },
    onQuickAddNumber: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        BB10TopHeader(
            title = "Phone",
            subtitle = "BlackBerry Z30 • HD Voice LTE"
        )

        // Smart T9 Contact Match Suggestion Bar (Crisp White)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(BB10Colors.LightSurface),
            contentAlignment = Alignment.CenterStart
        ) {
            val topMatch = t9Matches.firstOrNull()
            if (topMatch != null) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onDialedNumberChange(topMatch.phone) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BB10MonogramTile(
                        initials = topMatch.initials,
                        accentColor = topMatch.accentColor,
                        size = 34.dp,
                        fontSize = 13
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = topMatch.fullName,
                                color = BB10Colors.LightInkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (t9Matches.size > 1) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+${t9Matches.size - 1} more",
                                    color = BB10Colors.ElectricBluePressed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "${topMatch.phone} • ${topMatch.company}",
                            color = BB10Colors.LightInkSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BB10Colors.StatusGreen.copy(alpha = 0.16f))
                            .border(1.dp, BB10Colors.StatusGreen, RoundedCornerShape(4.dp))
                            .clickable { onPlaceCall(topMatch.fullName, topMatch.phone, topMatch) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Call ${topMatch.fullName}",
                            tint = Color(0xFF1F9A52),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (dialedNumber.isEmpty()) {
                            "Smart Dial ready — enter digits or T9 contact name"
                        } else {
                            "No contact match • Tap SAVE to store number"
                        },
                        color = BB10Colors.LightInkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (dialedNumber.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(BB10Colors.LightCanvas)
                                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                                .clickable { onQuickAddNumber(dialedNumber) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = "Save Contact",
                                    tint = BB10Colors.ElectricBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "SAVE",
                                    color = BB10Colors.LightInkPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Bright Crisp #F5F8FB Dialed-Number Display with Sharp #14181D Digits
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .background(Color(0xFFF5F8FB))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                val formatted = formatDialedNumber(dialedNumber)
                Text(
                    text = formatted.ifEmpty { "Enter number" },
                    color = if (formatted.isEmpty()) BB10Colors.LightInkMuted else BB10Colors.LightInkPrimary,
                    fontSize = when {
                        formatted.length > 15 -> 24.sp
                        formatted.length > 11 -> 28.sp
                        else -> 34.sp
                    },
                    fontWeight = if (formatted.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dialedNumber.isNotEmpty()) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BB10Colors.LightSurface)
                        .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                        .combinedClickable(
                            onClick = { onDialedNumberChange(dialedNumber.dropLast(1)) },
                            onLongClick = { onDialedNumberChange("") }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = BB10Colors.LightInkPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Authentic BB10 Z30 Bright Crisp 3x4 Keypad with #D4DCE4 1dp Gridlines
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.LightDivider)
                .padding(bottom = 1.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            bb10KeypadRows.forEach { rowSpecs ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    rowSpecs.forEach { key ->
                        BB10DialKey(
                            spec = key,
                            onClick = {
                                if (dialedNumber.length < 22) {
                                    onDialedNumberChange(dialedNumber + key.digit)
                                }
                            },
                            onLongClick = if (key.digit == "0") {
                                {
                                    if (dialedNumber.length < 22) {
                                        onDialedNumberChange("$dialedNumber+")
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        // Bold Vibrant #2ECC71 Emerald Call Action Strip + System Dial Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightCanvas)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.35f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF34D87B), BB10Colors.StatusGreen, Color(0xFF21A459))
                        )
                    )
                    .border(1.dp, Color(0xFF1F9A52), RoundedCornerShape(4.dp))
                    .clickable {
                        val numberToCall = dialedNumber.trim().ifEmpty { lastCalledNumber.orEmpty() }
                        if (numberToCall.isNotEmpty()) {
                            val matched = ContactsPhoneRepository.findContactByNumber(numberToCall)
                                ?: t9Matches.firstOrNull()
                            val display = matched?.fullName ?: formatDialedNumber(numberToCall)
                            onPlaceCall(display, numberToCall, matched)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Call",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = if (dialedNumber.isEmpty() && lastCalledNumber != null) "REDIAL" else "CALL",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1
                    )
                }
            }

            // Real Android System Dialer (Intent.ACTION_DIAL tel:...)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(BB10Colors.LightSurface, BB10Colors.LightSubtle)
                        )
                    )
                    .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(4.dp))
                    .clickable {
                        val numberToCall = dialedNumber.trim().ifEmpty { lastCalledNumber.orEmpty() }
                        if (numberToCall.isNotEmpty()) {
                            val matched = ContactsPhoneRepository.findContactByNumber(numberToCall)
                                ?: t9Matches.firstOrNull()
                            val display = matched?.fullName ?: formatDialedNumber(numberToCall)
                            onSystemDial(display, numberToCall, matched)
                        }
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PhoneForwarded,
                        contentDescription = "System Dial",
                        tint = BB10Colors.ElectricBluePressed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SYSTEM DIAL",
                        color = BB10Colors.ElectricBluePressed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BB10DialKey(
    spec: KeypadSpec,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(BB10Colors.LightSurface)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = spec.digit,
                color = BB10Colors.LightInkPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal
            )
            if (spec.letters.isNotEmpty()) {
                Text(
                    text = spec.letters,
                    color = BB10Colors.ElectricBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp
                )
            }
        }
    }
}

@Composable
internal fun Z30ActiveCallOverlay(
    session: ActiveCallSession,
    onToggleMute: () -> Unit,
    onToggleKeypad: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onAppendDtmf: (String) -> Unit,
    onEndCall: (elapsedSeconds: Int) -> Unit
) {
    var elapsedSeconds by remember(session.callLogId) { mutableIntStateOf(0) }

    LaunchedEffect(session.callLogId, session.isOnHold) {
        while (true) {
            delay(1000L)
            if (!session.isOnHold) {
                elapsedSeconds += 1
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1014), BB10Colors.CanvasBlack, Color(0xFF0A0A0D))
                )
            )
    ) {
        // Active Call Status Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color(0xFF10171A))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (session.isOnHold) BB10Colors.AmberAccent else BB10Colors.StatusGreen)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (session.isOnHold) "CALL ON HOLD" else "ACTIVE CALL • HD VOICE LTE",
                style = BB10Typography.SectionHeader,
                color = if (session.isOnHold) BB10Colors.AmberAccent else BB10Colors.StatusGreen,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatCallDuration(elapsedSeconds),
                color = BB10Colors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        BB10Divider(color = BB10Colors.MetallicBevel)

        // Caller identity section
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!session.showKeypad) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val baseR = size.minDimension * 0.34f
                        val maxR = size.minDimension * 0.49f
                        val r = baseR + (maxR - baseR) * pulseProgress
                        val ringColor = if (session.isOnHold) BB10Colors.AmberAccent else BB10Colors.StatusGreen
                        drawCircle(
                            color = ringColor.copy(alpha = (1f - pulseProgress) * 0.55f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 2.5f)
                        )
                    }
                    val initials = session.displayName
                        .split(" ")
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .take(2)
                        .joinToString("")
                        .ifEmpty { "#" }
                    BB10MonogramTile(
                        initials = initials,
                        accentColor = session.accentColor,
                        size = 76.dp,
                        fontSize = 26
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = session.displayName,
                color = BB10Colors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatDialedNumber(session.phoneNumber),
                color = BB10Colors.ElectricBlue,
                fontSize = 15.sp,
                letterSpacing = 0.8.sp
            )
            if (session.company.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = session.company,
                    color = BB10Colors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    session.isOnHold -> "ON HOLD — ${formatCallDuration(elapsedSeconds)}"
                    elapsedSeconds == 0 -> "DIALING..."
                    else -> formatCallDuration(elapsedSeconds)
                },
                color = if (session.isOnHold) BB10Colors.AmberAccent else BB10Colors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.5.sp
            )

            // Embedded In-Call DTMF Keypad when toggled
            if (session.showKeypad) {
                Spacer(modifier = Modifier.height(12.dp))
                if (session.dtmfBuffer.isNotEmpty()) {
                    Text(
                        text = session.dtmfBuffer,
                        color = BB10Colors.ElectricBlue,
                        fontSize = 16.sp,
                        letterSpacing = 2.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                        .background(BB10Colors.CanvasBlack)
                        .padding(1.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    bb10KeypadRows.forEach { rowSpecs ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            rowSpecs.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(BB10Colors.CardSurface)
                                        .clickable { onAppendDtmf(key.digit) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key.digit,
                                        color = BB10Colors.TextPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // In-Call Industrial Controls Grid (Mute, Keypad, Speaker, Hold)
        BB10Divider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceElevated)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CallControlTile(
                label = if (session.isMuted) "Muted" else "Mute",
                icon = if (session.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                active = session.isMuted,
                onClick = onToggleMute,
                modifier = Modifier.weight(1f)
            )
            CallControlTile(
                label = "Keypad",
                icon = Icons.Filled.Dialpad,
                active = session.showKeypad,
                onClick = onToggleKeypad,
                modifier = Modifier.weight(1f)
            )
            CallControlTile(
                label = "Speaker",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                active = session.isSpeaker,
                onClick = onToggleSpeaker,
                modifier = Modifier.weight(1f)
            )
            CallControlTile(
                label = if (session.isOnHold) "Resume" else "Hold",
                icon = if (session.isOnHold) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                active = session.isOnHold,
                onClick = onToggleHold,
                modifier = Modifier.weight(1f)
            )
        }

        // Bold BB10 Red End Call Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E0F12))
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFEB4B4F), BB10Colors.AlertRed, Color(0xFF9F1F22))
                        )
                    )
                    .border(1.dp, Color(0xFFFF7B7E), RoundedCornerShape(4.dp))
                    .clickable { onEndCall(elapsedSeconds) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "END CALL",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CallControlTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) BB10Colors.ElectricBlueGlow else BB10Colors.CardSurface)
            .border(
                1.dp,
                if (active) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (active) BB10Colors.ElectricBlue else Color.Transparent)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) BB10Colors.ElectricBlue else BB10Colors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = if (active) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
