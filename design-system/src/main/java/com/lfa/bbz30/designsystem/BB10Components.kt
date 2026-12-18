package com.lfa.bbz30.designsystem

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BB10ActionItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean = false,
    val isSignature: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Iconic BB10.3 Red Circle + White 6-Spoke Asterisk (`*`) Notification Splatter Badge,
 * matching physical Z30 hardware (`IMG_20151111_185226.png` & `IMG_20151011_142636.png`).
 */
@Composable
fun BB10AsteriskSplatterBadge(
    size: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.48f
        drawCircle(
            color = BB10Colors.AlertRed,
            radius = r,
            center = Offset(cx, cy)
        )
        val spokeLen = r * 0.56f
        val spokeStroke = (this.size.minDimension * 0.13f).coerceAtLeast(1.2f)
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(
                    cx + (cos(angle) * spokeLen).toFloat(),
                    cy + (sin(angle) * spokeLen).toFloat()
                ),
                strokeWidth = spokeStroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Authentic BlackBerry Z30 (BB10.3.2) Transparent Status Bar (`IMG_20151111_185226.png`):
 * - Left: Horizontal live Android battery (red outline/fill when low, green when charging, white normal) + Bluetooth
 * - Center: Crisp thin `HH:mm` live clock
 * - Right: `4G LTE` stacked label + 7-pip BlackBerry emblem + 5 ascending vertical signal bars + Wi-Fi arcs
 */
private object BB10SystemStatusCache {
    var batteryPct by mutableIntStateOf(85)
    var isCharging by mutableStateOf(false)
    var nowMillis by mutableLongStateOf(System.currentTimeMillis())
    private var lastPollElapsedMs = 0L

    fun pollIfStale(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        nowMillis = now
        if (!force && (now - lastPollElapsedMs) < 20_000L) return
        lastPollElapsedMs = now
        runCatching {
            val intent = context.applicationContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryPct = ((level * 100f) / scale).toInt().coerceIn(1, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
    }
}

@Composable
fun BB10StatusBar(
    modifier: Modifier = Modifier,
    darkText: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        BB10SystemStatusCache.pollIfStale(context)
        while (true) {
            delay(20_000L)
            BB10SystemStatusCache.pollIfStale(context)
        }
    }

    val nowMillis = BB10SystemStatusCache.nowMillis
    val batteryPct = BB10SystemStatusCache.batteryPct
    val isCharging = BB10SystemStatusCache.isCharging

    val clockText = remember(nowMillis / 15_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }

    val fg = if (darkText) Color(0xFF14181F) else Color.White
    val textShadow = if (darkText) null else Shadow(
        color = Color(0xB3000000),
        offset = Offset(0f, 1f),
        blurRadius = 3f
    )
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val hasCenterCutout = cutoutTop > 6.dp
    val barHeight = if (hasCenterCutout) cutoutTop.coerceIn(32.dp, 40.dp) else 28.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Left cluster: Horizontal BB10 battery + % + Bluetooth glyph (+ clock clear of center punch-hole when cutout exists)
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 23.dp, height = 11.dp)) {
                val bodyW = size.width - 2.6.dp.toPx()
                val bodyH = size.height
                val strokePx = 1.2.dp.toPx()
                val lowBattery = batteryPct <= 20 && !isCharging
                val outlineColor = if (lowBattery) BB10Colors.AlertRed else fg
                val fillColor = when {
                    isCharging -> BB10Colors.StatusGreen
                    lowBattery -> BB10Colors.AlertRed
                    else -> fg
                }
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(0f, 0f),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx()),
                    style = Stroke(width = strokePx)
                )
                // Positive terminal nub
                val nubH = bodyH * 0.46f
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(bodyW + 0.6.dp.toPx(), (bodyH - nubH) / 2f),
                    size = Size(1.8.dp.toPx(), nubH),
                    cornerRadius = CornerRadius(0.8.dp.toPx(), 0.8.dp.toPx())
                )
                val pad = 2.1.dp.toPx()
                val maxInnerW = (bodyW - pad * 2f).coerceAtLeast(1f)
                val fillW = (maxInnerW * (batteryPct / 100f)).coerceAtLeast(1.5f)
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(pad, pad),
                    size = Size(fillW, (bodyH - pad * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(0.8.dp.toPx(), 0.8.dp.toPx())
                )
            }
            Text(
                text = "$batteryPct%",
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = fg.copy(alpha = 0.92f),
                    shadow = textShadow
                )
            )
            // Tiny BB10 Bluetooth rune
            Canvas(modifier = Modifier.size(width = 8.dp, height = 11.dp)) {
                val cx = size.width * 0.5f
                val p = Path().apply {
                    moveTo(cx, 1f)
                    lineTo(size.width * 0.9f, size.height * 0.28f)
                    lineTo(size.width * 0.15f, size.height * 0.74f)
                    moveTo(cx, 1f)
                    lineTo(cx, size.height - 1f)
                    lineTo(size.width * 0.9f, size.height * 0.72f)
                    lineTo(size.width * 0.15f, size.height * 0.26f)
                }
                drawPath(
                    path = p,
                    color = fg.copy(alpha = 0.86f),
                    style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            if (hasCenterCutout) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = clockText,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                        color = fg,
                        shadow = textShadow
                    )
                )
            }
        }

        // Center: Thin BB10.3 digital clock on non-cutout displays (avoids center punch-hole camera on Z Fold!)
        if (!hasCenterCutout) {
            Text(
                text = clockText,
                style = TextStyle(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp,
                    color = fg,
                    shadow = textShadow
                )
            )
        }

        // Right cluster: 4G LTE + 7-pip BlackBerry emblem + 5 ascending signal bars + Wi-Fi arcs
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "4G LTE",
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    color = fg,
                    shadow = textShadow
                )
            )
            // 7-pip BlackBerry status emblem
            Canvas(modifier = Modifier.size(12.dp)) {
                val w = size.width
                val h = size.height
                val pipW = w * 0.26f
                val pipH = h * 0.18f
                val cr = CornerRadius(pipH * 0.48f, pipH * 0.48f)
                val centers = listOf(
                    Offset(w * 0.19f, h * 0.25f),
                    Offset(w * 0.17f, h * 0.52f),
                    Offset(w * 0.50f, h * 0.21f),
                    Offset(w * 0.48f, h * 0.49f),
                    Offset(w * 0.46f, h * 0.77f),
                    Offset(w * 0.81f, h * 0.36f),
                    Offset(w * 0.79f, h * 0.64f)
                )
                centers.forEach { c ->
                    rotate(-12f, c) {
                        drawRoundRect(
                            color = fg,
                            topLeft = Offset(c.x - pipW / 2f, c.y - pipH / 2f),
                            size = Size(pipW, pipH),
                            cornerRadius = cr
                        )
                    }
                }
            }
            // 5 ascending vertical signal bars
            Canvas(modifier = Modifier.size(width = 15.dp, height = 11.dp)) {
                val barCount = 5
                val gap = 1.2.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val frac = 0.30f + (i * 0.175f)
                    val barH = size.height * frac
                    drawRect(
                        color = if (i < 4) fg else fg.copy(alpha = 0.42f),
                        topLeft = Offset(i * (barW + gap), size.height - barH),
                        size = Size(barW, barH)
                    )
                }
            }
            // Crisp Wi-Fi fan
            Canvas(modifier = Modifier.size(width = 12.dp, height = 11.dp)) {
                val origin = Offset(size.width / 2f, size.height * 0.88f)
                drawCircle(color = fg, radius = 1.2.dp.toPx(), center = origin)
                listOf(0.42f, 0.72f, 1.0f).forEach { scale ->
                    val r = size.width * 0.46f * scale
                    drawArc(
                        color = fg,
                        startAngle = 222f,
                        sweepAngle = 96f,
                        useCenter = false,
                        topLeft = Offset(origin.x - r, origin.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

/**
 * Compact 1-tap Dark Mode / Light Mode toggle button for headers & panels.
 */
@Composable
fun BB10ThemeModeChip(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = BB10ThemeState.isDark
    val palette = BB10ThemeState.palette

    Row(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(palette.surfaceSubtle)
            .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
            .clickable { BB10ThemeState.toggleThemeMode(context) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
            contentDescription = BB10ThemeState.mode.label,
            tint = if (isDark) BB10Colors.ElectricBlue else BB10Colors.BB10Orange,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = if (isDark) "OSCURO" else "CLARO",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = palette.inkPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun BB10Divider(
    modifier: Modifier = Modifier,
    color: Color = BB10Colors.HairlineDivider
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

@Composable
fun BB10TopHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    followTheme: Boolean = false,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = BB10ThemeState.palette
    val useLightHeader = followTheme && !palette.isDark
    val bgBrush = if (useLightHeader) {
        Brush.verticalGradient(colors = listOf(palette.headerStart, palette.headerEnd))
    } else {
        Brush.verticalGradient(colors = listOf(Color(0xD4273140), Color(0xE011161F)))
    }
    val titleColor = if (useLightHeader) palette.inkPrimary else BB10Colors.TextPrimary
    val subtitleColor = if (useLightHeader) palette.inkSecondary else BB10Colors.TextSecondary
    val dividerColor = if (useLightHeader) palette.divider else Color(0x479AB0CA)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgBrush)
    ) {
        // PlayBook top glass specular bevel line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (useLightHeader) Color.White else Color.White.copy(alpha = 0.24f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = BB10Typography.ScreenTitle.copy(color = titleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = BB10Typography.BodySecondary.copy(color = subtitleColor),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        BB10Divider(color = dividerColor)
    }
}

/**
 * Authentic BlackBerry 10.3 Bottom Action Bar (`IMG_20150322_214853.png`):
 * - Features BB10's iconic angled diagonal `/` hairline slash next to `<` Back and `⋮` More
 * - Supports both signature Dark hardware chrome and selectable Light theme chrome (`followTheme = true`).
 */
@Composable
fun BB10ActionBar(
    onBack: (() -> Unit)?,
    actions: List<BB10ActionItem>,
    onOverflowClick: (() -> Unit)? = null,
    followTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    val useLightBar = followTheme && !palette.isDark

    val barBgBrush = if (useLightBar) {
        Brush.verticalGradient(listOf(Color(0xEBEDF2F8), Color(0xDED4DDE8)))
    } else {
        Brush.verticalGradient(listOf(Color(0xCC242D3C), Color(0xE60E131B)))
    }
    val topBevel = if (useLightBar) Color.White else Color.White.copy(alpha = 0.28f)
    val slashColor = if (useLightBar) Color(0xFFAEBCCA) else Color(0x668EA3BC)
    val iconColor = if (useLightBar) Color(0xFF181D24) else BB10Colors.TextPrimary
    val labelColor = if (useLightBar) Color(0xFF4C5866) else BB10Colors.TextSecondary
    val accentColor = if (useLightBar) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.PlayBookCyan

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBgBrush)
    ) {
        BB10Divider(color = topBevel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Box(
                    modifier = Modifier
                        .width(54.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Atrás",
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                // Iconic BB10.3 angled diagonal `/` hairline slash separator
                BB10AngledActionSlash(color = slashColor)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { item ->
                    val highlight = item.selected || item.isSignature
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                when {
                                    item.isSignature -> accentColor.copy(alpha = if (useLightBar) 0.14f else 0.20f)
                                    item.selected -> BB10Colors.ElectricBlueGlow
                                    else -> Color.Transparent
                                }
                            )
                            .clickable(onClick = item.onClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(
                                    if (highlight) BB10Colors.ElectricBlue else Color.Transparent
                                )
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (highlight) accentColor else iconColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = BB10Typography.ActionLabel,
                                color = if (highlight) accentColor else labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (onOverflowClick != null) {
                BB10AngledActionSlash(color = slashColor)
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onOverflowClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Más",
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BB10AngledActionSlash(color: Color) {
    Canvas(
        modifier = Modifier
            .width(12.dp)
            .fillMaxHeight()
    ) {
        val topPad = size.height * 0.16f
        val botPad = size.height * 0.84f
        drawLine(
            color = color,
            start = Offset(size.width * 0.82f, topPad),
            end = Offset(size.width * 0.18f, botPad),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BB10TabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().background(BB10Colors.SurfaceElevated)) {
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
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = if (active) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (active) BB10Colors.ElectricBlue else Color.Transparent)
                    )
                }
            }
        }
        BB10Divider()
    }
}

@Composable
fun BB10Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false
) {
    val bgBrush = when {
        primary -> Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
        destructive -> Brush.verticalGradient(listOf(Color(0xFF7D2427), Color(0xFF541618)))
        else -> Brush.verticalGradient(listOf(Color(0xFF282A30), Color(0xFF1A1B20)))
    }
    val borderColor = when {
        primary -> Color(0xFF53D4FF)
        destructive -> Color(0xFFB9484B)
        else -> BB10Colors.MetallicBevel
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary) Color.Black else BB10Colors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun BB10ThemedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    val palette = BB10ThemeState.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.inputBorder, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = BB10Typography.BodySecondary,
                color = palette.inkMuted
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = BB10Typography.BodyPrimary.copy(color = palette.inkPrimary),
            cursorBrush = SolidColor(BB10Colors.ElectricBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BB10LightTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    followTheme: Boolean = false
) {
    if (followTheme) {
        BB10ThemedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            modifier = modifier,
            singleLine = singleLine
        )
        return
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(BB10Colors.LightSurface)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = BB10Typography.BodySecondary,
                color = BB10Colors.LightInkMuted
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
            cursorBrush = SolidColor(BB10Colors.ElectricBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BB10TextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF121316))
            .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = BB10Typography.BodySecondary,
                color = BB10Colors.TextMuted
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = BB10Typography.BodyPrimary,
            cursorBrush = SolidColor(BB10Colors.ElectricBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BB10ListRow(
    title: String,
    subtitle: String? = null,
    meta: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
    followTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    val rowBg = if (followTheme) palette.surface else BB10Colors.SurfaceDark
    val titleColor = if (followTheme) palette.inkPrimary else BB10Colors.TextPrimary
    val subColor = if (followTheme) palette.inkSecondary else BB10Colors.TextSecondary
    val divColor = if (followTheme) palette.divider else BB10Colors.HairlineDivider

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(rowBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = BB10Typography.BodyPrimary.copy(color = titleColor),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = BB10Typography.BodySecondary.copy(color = subColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!meta.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = meta,
                    fontSize = 11.sp,
                    color = subColor
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
        BB10Divider(color = divColor)
    }
}

fun Z30AppId.iconVector(): ImageVector = when (this) {
    Z30AppId.HUB -> Icons.Filled.Mail
    Z30AppId.BROWSER,
    Z30AppId.BLACKBERRY_WORLD,
    Z30AppId.WEATHER,
    Z30AppId.BB_BRIDGE -> Icons.Filled.Folder
    Z30AppId.CALCULATOR -> Icons.Filled.Calculate
    Z30AppId.CLOCK -> Icons.Filled.AccessTime
    Z30AppId.REMEMBER,
    Z30AppId.VOICE_NOTES -> Icons.Filled.Checklist
    Z30AppId.CALENDAR -> Icons.Filled.CalendarMonth
    Z30AppId.FILE_MANAGER,
    Z30AppId.DOCS_TO_GO,
    Z30AppId.PRINT_TO_GO -> Icons.Filled.Folder
    Z30AppId.CONTACTS_PHONE,
    Z30AppId.PHONE -> Icons.Filled.Phone
    Z30AppId.PICTURES,
    Z30AppId.MUSIC,
    Z30AppId.VIDEOS,
    Z30AppId.VIDEO_CAMERA -> Icons.Filled.PermMedia
    Z30AppId.SETTINGS -> Icons.Filled.Settings
}

// =========================================================================
// PLAYBOOK 3D MOLDED CALCULATOR KEYS & DIVIDER (PORTED FROM PLAYBOOK OS 2.1)
// =========================================================================

@Composable
fun PlayBookDivider(
    modifier: Modifier = Modifier,
    color: Color = PlayBookColors.LightBorder
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

enum class PlayBookKeyStyle {
    DIGIT_GRAPHITE,
    MEMORY_CYAN,
    BACKSPACE_SILVER,
    FUNCTION_SLATE,
    OPERATOR_STEEL,
    CLEAR_COPPER,
    EQUALS_CYAN
}

@Composable
fun PlayBookBevelKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PlayBookKeyStyle = PlayBookKeyStyle.DIGIT_GRAPHITE,
    subLabel: String? = null,
    cornerRadius: Dp = 6.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 20.sp
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val (topCol, midCol, botCol) = when (style) {
        PlayBookKeyStyle.DIGIT_GRAPHITE -> Triple(Color(0xFFFAFAFC), Color(0xFFE7EAEE), Color(0xFFD2D7DF))
        PlayBookKeyStyle.MEMORY_CYAN -> Triple(Color(0xFF3CC2F5), Color(0xFF199ED4), Color(0xFF0A7CAC))
        PlayBookKeyStyle.BACKSPACE_SILVER -> Triple(Color(0xFFC0C6CE), Color(0xFF9EA5AF), Color(0xFF818892))
        PlayBookKeyStyle.FUNCTION_SLATE -> Triple(Color(0xFF939AA4), Color(0xFF79808A), Color(0xFF616872))
        PlayBookKeyStyle.OPERATOR_STEEL -> Triple(Color(0xFF787E88), Color(0xFF5D636C), Color(0xFF474C54))
        PlayBookKeyStyle.CLEAR_COPPER -> Triple(Color(0xFFF66D42), Color(0xFFE04823), Color(0xFFBA2F10))
        PlayBookKeyStyle.EQUALS_CYAN -> Triple(Color(0xFF35C1F4), Color(0xFF179BD0), Color(0xFF0879A8))
    }

    val textColor = when (style) {
        PlayBookKeyStyle.DIGIT_GRAPHITE -> Color(0xFF2F3338)
        else -> Color.White
    }

    val borderColor = when (style) {
        PlayBookKeyStyle.DIGIT_GRAPHITE -> Color(0xFF9096A0)
        PlayBookKeyStyle.MEMORY_CYAN, PlayBookKeyStyle.EQUALS_CYAN -> Color(0xFF065275)
        PlayBookKeyStyle.CLEAR_COPPER -> Color(0xFF7D1B06)
        else -> Color(0xFF34383F)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topCol, midCol, botCol)))
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = if (style == PlayBookKeyStyle.DIGIT_GRAPHITE) 0.90f else 0.42f),
                start = Offset(3.dp.toPx(), 1.5.dp.toPx()),
                end = Offset(size.width - 3.dp.toPx(), 1.5.dp.toPx()),
                strokeWidth = 1.3.dp.toPx()
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(3.dp.toPx(), size.height - 1.5.dp.toPx()),
                end = Offset(size.width - 3.dp.toPx(), size.height - 1.5.dp.toPx()),
                strokeWidth = 1.3.dp.toPx()
            )
        }

        if (label == "←" || label == "⌫") {
            Canvas(modifier = Modifier.size(width = 28.dp, height = 18.dp)) {
                val w = size.width
                val h = size.height
                val arrow = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.12f)
                    lineTo(w * 0.44f, h * 0.34f)
                    lineTo(w * 0.90f, h * 0.34f)
                    lineTo(w * 0.90f, h * 0.66f)
                    lineTo(w * 0.44f, h * 0.66f)
                    lineTo(w * 0.44f, h * 0.88f)
                    close()
                }
                drawPath(path = Path().apply { addPath(arrow, Offset(0f, 1.2.dp.toPx())) }, color = Color(0x44000000))
                drawPath(path = arrow, color = Color.White)
            }
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = if (style == PlayBookKeyStyle.DIGIT_GRAPHITE) FontWeight.Normal else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BB10IconTile(
    appId: Z30AppId,
    size: Dp = 54.dp,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size)) {
        Z30BespokeIcon(
            appId = appId,
            size = size,
            modifier = Modifier.fillMaxSize()
        )
        if (badgeCount > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(3.dp))
                    .background(BB10Colors.AlertRed)
                    .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BB10AsteriskSplatterBadge(size = 8.dp)
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
