package com.lfa.bbz30.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import java.time.LocalTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val DialOuterRingColor = Color(0xFF22252C)
private val DialBevelInner = Color(0xFF15181E)
private val DialTickMinor = Color(0xFF3E444F)
private val DialTickMajor = Color(0xFF8C96A3)

/**
 * Iconic BlackBerry 10 (Z30) Draggable Circular Alarm Dial.
 * - Pure AMOLED #000000 center face with live analog hour/minute/second hands.
 * - #22252C perimeter track with glowing #00A8DF arc and interactive 360-degree draggable handle.
 * - Dragging around 12 o'clock seamlessly flips AM/PM; snaps to 5-minute increments for precision.
 */
@Composable
fun BB10CircularAlarmDial(
    currentTime: LocalTime,
    alarm: AlarmEntry,
    use24Hour: Boolean,
    onAlarmTimeChange: (newHour24: Int, newMinute: Int) -> Unit,
    onToggleAmPm: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var lastAngleDeg by remember { mutableFloatStateOf(0f) }

    val latestAlarm by rememberUpdatedState(alarm)
    val latestOnChange by rememberUpdatedState(onAlarmTimeChange)

    fun angleFromPosition(pos: Offset, size: IntSize): Float {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val dx = pos.x - cx
        val dy = pos.y - cy
        // 0 deg at 12 o'clock, increasing clockwise [0, 360)
        val raw = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
        return ((raw % 360f) + 360f) % 360f
    }

    fun applyAngle(angleDeg: Float, crossedNoonDelta: Int) {
        // 360 deg = 12 hours = 720 minutes -> snap to 5-minute increments
        val totalMinutes12 = (((angleDeg / 360f) * 720f) / 5f).roundToInt() * 5
        val normalizedMinutes12 = ((totalMinutes12 % 720) + 720) % 720
        val hourIn12 = normalizedMinutes12 / 60
        val minute = normalizedMinutes12 % 60
        val currentlyPm = latestAlarm.isPm
        val nextPm = if (crossedNoonDelta != 0) !currentlyPm else currentlyPm
        val hour24 = (hourIn12 % 12) + if (nextPm) 12 else 0
        latestOnChange(hour24, minute)
    }

    val alarmMinutesIn12 = (alarm.hour24 % 12) * 60 + alarm.minute
    val alarmAngleDeg = (alarmMinutesIn12 / 720f) * 360f

    val currentMinutesIn12 = (currentTime.hour % 12) * 60f + currentTime.minute + currentTime.second / 60f
    val currentTimeAngleDeg = (currentMinutesIn12 / 720f) * 360f

    val sweepToAlarm = ((alarmAngleDeg - currentTimeAngleDeg) + 360f) % 360f

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width <= 0) return@detectTapGestures
                    val cx = canvasSize.width / 2f
                    val cy = canvasSize.height / 2f
                    val dist = kotlin.math.hypot(tapOffset.x - cx, tapOffset.y - cy)
                    val maxR = minOf(cx, cy)
                    // Respond to taps on the outer alarm ring track
                    if (dist >= maxR * 0.62f) {
                        val angle = angleFromPosition(tapOffset, canvasSize)
                        applyAngle(angle, 0)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (canvasSize.width <= 0) return@detectDragGestures
                        isDragging = true
                        val angle = angleFromPosition(startOffset, canvasSize)
                        lastAngleDeg = angle
                        applyAngle(angle, 0)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, _ ->
                        if (canvasSize.width <= 0) return@detectDragGestures
                        change.consume()
                        val angle = angleFromPosition(change.position, canvasSize)
                        val crossed = when {
                            lastAngleDeg > 300f && angle < 60f -> 1
                            lastAngleDeg < 60f && angle > 300f -> -1
                            else -> 0
                        }
                        lastAngleDeg = angle
                        applyAngle(angle, crossed)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = minDim * 0.415f
            val ringStrokeWidth = minDim * 0.068f
            val faceRadius = ringRadius - ringStrokeWidth * 0.55f

            // Outer ambient bezel shadow & metallic rim
            drawCircle(
                color = Color(0xFF0A0B0E),
                radius = ringRadius + ringStrokeWidth * 0.72f,
                center = center
            )
            drawCircle(
                color = BB10Colors.MetallicBevel.copy(alpha = 0.55f),
                radius = ringRadius + ringStrokeWidth * 0.54f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Main #22252C outer alarm track ring
            drawCircle(
                color = DialOuterRingColor,
                radius = ringRadius,
                center = center,
                style = Stroke(width = ringStrokeWidth)
            )

            // Inner metallic separator between track and AMOLED face
            drawCircle(
                color = DialBevelInner,
                radius = faceRadius + 2.dp.toPx(),
                center = center
            )

            // Pure #000000 AMOLED watch face with subtle industrial center depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A0C10), BB10Colors.CanvasBlack),
                    center = center,
                    radius = faceRadius
                ),
                radius = faceRadius,
                center = center
            )

            // Subtle inner guide ring
            drawCircle(
                color = BB10Colors.HairlineDivider.copy(alpha = 0.65f),
                radius = faceRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Glowing #00A8DF arc along outer track showing alarm lead time
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val startAngle = currentTimeAngleDeg - 90f

            if (alarm.enabled || isDragging) {
                // Soft outer electric-blue glow arc
                drawArc(
                    color = BB10Colors.ElectricBlue.copy(alpha = if (isDragging) 0.34f else 0.20f),
                    startAngle = startAngle,
                    sweepAngle = if (sweepToAlarm < 3f) 360f else sweepToAlarm,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringStrokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Crisp primary #00A8DF arc
                drawArc(
                    color = BB10Colors.ElectricBlue.copy(alpha = if (alarm.enabled) 0.92f else 0.45f),
                    startAngle = startAngle,
                    sweepAngle = if (sweepToAlarm < 3f) 360f else sweepToAlarm,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringStrokeWidth * 0.42f, cap = StrokeCap.Round)
                )
            }

            // 60 crisp minute/hour tick marks around the AMOLED dial edge
            for (i in 0 until 60) {
                val isQuarter = i % 15 == 0
                val isHour = i % 5 == 0
                val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                val outerR = faceRadius - 5.dp.toPx()
                val tickLen = when {
                    isQuarter -> 12.dp.toPx()
                    isHour -> 8.dp.toPx()
                    else -> 4.dp.toPx()
                }
                val innerR = outerR - tickLen
                val start = Offset(
                    center.x + (outerR * cos(angleRad)).toFloat(),
                    center.y + (outerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = when {
                        isQuarter -> BB10Colors.TextPrimary.copy(alpha = 0.85f)
                        isHour -> DialTickMajor
                        else -> DialTickMinor
                    },
                    start = start,
                    end = end,
                    strokeWidth = when {
                        isQuarter -> 2.dp.toPx()
                        isHour -> 1.5.dp.toPx()
                        else -> 1.dp.toPx()
                    },
                    cap = StrokeCap.Butt
                )
            }

            // Subtle analog hands (kept understated so central digital readout stays crisp)
            val hourAngleRad = (((currentTime.hour % 12) + currentTime.minute / 60.0) * 30.0 - 90.0) * PI / 180.0
            val minuteAngleRad = ((currentTime.minute + currentTime.second / 60.0) * 6.0 - 90.0) * PI / 180.0
            val secondAngleRad = ((currentTime.second + currentTime.nano / 1_000_000_000.0) * 6.0 - 90.0) * PI / 180.0

            // Hour hand
            drawLine(
                color = BB10Colors.TextSecondary.copy(alpha = 0.32f),
                start = center,
                end = Offset(
                    center.x + (faceRadius * 0.46f * cos(hourAngleRad)).toFloat(),
                    center.y + (faceRadius * 0.46f * sin(hourAngleRad)).toFloat()
                ),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Minute hand
            drawLine(
                color = BB10Colors.TextPrimary.copy(alpha = 0.35f),
                start = center,
                end = Offset(
                    center.x + (faceRadius * 0.68f * cos(minuteAngleRad)).toFloat(),
                    center.y + (faceRadius * 0.68f * sin(minuteAngleRad)).toFloat()
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Sweeping live second hand (BB10 crisp Electric Blue precision needle)
            val secTipR = faceRadius - 10.dp.toPx()
            val secTailR = faceRadius * 0.14f
            drawLine(
                color = BB10Colors.ElectricBlue.copy(alpha = 0.72f),
                start = Offset(
                    center.x - (secTailR * cos(secondAngleRad)).toFloat(),
                    center.y - (secTailR * sin(secondAngleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (secTipR * cos(secondAngleRad)).toFloat(),
                    center.y + (secTipR * sin(secondAngleRad)).toFloat()
                ),
                strokeWidth = 1.25.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Sweeping second tip dot on inner perimeter
            drawCircle(
                color = BB10Colors.ElectricBlue,
                radius = 2.5.dp.toPx(),
                center = Offset(
                    center.x + (secTipR * cos(secondAngleRad)).toFloat(),
                    center.y + (secTipR * sin(secondAngleRad)).toFloat()
                )
            )

            // Interactive 360° Draggable Alarm Handle on the outer ring
            val knobRad = (alarmAngleDeg - 90.0) * PI / 180.0
            val knobCenter = Offset(
                center.x + (ringRadius * cos(knobRad)).toFloat(),
                center.y + (ringRadius * sin(knobRad)).toFloat()
            )
            val knobRadius = if (isDragging) 17.dp.toPx() else 14.dp.toPx()
            val activeAccent = if (alarm.enabled || isDragging) BB10Colors.ElectricBlue else BB10Colors.TextMuted

            // Outer radial glow halo around the knob
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (isDragging) 0.58f else 0.35f),
                        Color.Transparent
                    ),
                    center = knobCenter,
                    radius = knobRadius * 2.1f
                ),
                radius = knobRadius * 2.1f,
                center = knobCenter
            )
            // Dark industrial knob body
            drawCircle(
                color = Color(0xFF0E1217),
                radius = knobRadius,
                center = knobCenter
            )
            // Electric blue outer border ring on knob
            drawCircle(
                color = activeAccent,
                radius = knobRadius,
                center = knobCenter,
                style = Stroke(width = if (isDragging) 3.dp.toPx() else 2.2.dp.toPx())
            )
            // Bright inner core dot
            drawCircle(
                color = if (alarm.enabled || isDragging) Color(0xFF8BE5FF) else BB10Colors.TextSecondary,
                radius = knobRadius * 0.34f,
                center = knobCenter
            )
        }

        // Center crisp digital readout inside the AMOLED face
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = if (isDragging) "DRAG ALARM" else if (alarm.enabled) "ALARM SET" else "ALARM OFF",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = if (alarm.enabled || isDragging) BB10Colors.ElectricBlue else BB10Colors.TextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = alarm.formattedTime(use24Hour),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.0).sp,
                    color = if (alarm.enabled || isDragging) BB10Colors.TextPrimary else BB10Colors.TextSecondary,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
                if (!use24Hour) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (alarm.enabled || isDragging) BB10Colors.ElectricBlueGlow
                                else BB10Colors.CardSurface
                            )
                            .border(
                                1.dp,
                                if (alarm.enabled || isDragging) BB10Colors.ElectricBlue.copy(alpha = 0.7f)
                                else BB10Colors.HairlineDivider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable(onClick = onToggleAmPm)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = alarm.periodLabel(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (alarm.enabled || isDragging) BB10Colors.ElectricBlue else BB10Colors.TextSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Live current time secondary indicator
            val liveFormatted = if (use24Hour) {
                String.format(Locale.US, "%02d:%02d:%02d", currentTime.hour, currentTime.minute, currentTime.second)
            } else {
                val h = currentTime.hour % 12
                val h12 = if (h == 0) 12 else h
                val p = if (currentTime.hour >= 12) "PM" else "AM"
                String.format(Locale.US, "%d:%02d:%02d %s", h12, currentTime.minute, currentTime.second, p)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = if (alarm.enabled) BB10Colors.ElectricBlue else BB10Colors.TextMuted,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "NOW $liveFormatted",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = BB10Colors.TextSecondary,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
