package com.lfa.bbz30.settings

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10ThemeMode
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.BB10Typography
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.Z30WallpaperState
import com.lfa.bbz30.designsystem.Z30WallpaperStyle
import kotlin.math.roundToInt

private enum class SoundProfile(val label: String) {
    NORMAL("Normal"),
    VIBRATE("Vibrar"),
    SILENT("Silencio")
}

@Composable
fun Z30QuickSettingsPanel(
    onDismiss: () -> Unit,
    onOpenApp: (Z30AppId) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = BB10ThemeState.palette
    val isDark = palette.isDark

    var isDefaultLauncher by remember {
        mutableStateOf(DefaultLauncherHelper.isDefaultHomeLauncher(context))
    }
    var currentHomeLabel by remember {
        mutableStateOf(DefaultLauncherHelper.currentHomeLauncherLabel(context))
    }
    var batteryPct by remember { mutableIntStateOf(87) }

    LaunchedEffect(context) {
        runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 87)
                val scl = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryPct = ((lvl * 100f) / scl).toInt().coerceIn(1, 100)
            }
        }
    }

    fun refreshLauncherStatus() {
        isDefaultLauncher = DefaultLauncherHelper.isDefaultHomeLauncher(context)
        currentHomeLabel = DefaultLauncherHelper.currentHomeLauncherLabel(context)
    }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshLauncherStatus()
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshLauncherStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var wifiEnabled by remember { mutableStateOf(true) }
    var bluetoothEnabled by remember { mutableStateOf(true) }
    var rotationLocked by remember { mutableStateOf(false) }
    var alarmEnabled by remember { mutableStateOf(true) }
    var bedsideMode by remember { mutableStateOf(false) }
    var soundProfileIndex by remember { mutableIntStateOf(0) }
    var flashlightOn by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0.76f) }
    var autoBrightness by remember { mutableStateOf(false) }
    var showSystemDetails by remember { mutableStateOf(false) }
    var sheetDragOffsetY by remember { mutableFloatStateOf(0f) }

    val soundProfile = SoundProfile.entries[soundProfileIndex]
    val effectiveBrightness = if (bedsideMode) (brightness * 0.45f).coerceAtLeast(0.12f) else brightness

    val sheetBg = if (isDark) Color(0xCC0F151F) else Color(0xE8EEF4FB)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x70000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val sheetShape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, sheetDragOffsetY.roundToInt().coerceAtMost(0)) }
                .clip(sheetShape)
                .background(sheetBg)
                .border(1.dp, palette.divider, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.bevel.copy(alpha = 0.8f))
            )

            QuickSettingsStatusHeader(
                wifiEnabled = wifiEnabled,
                bedsideMode = bedsideMode,
                flashlightOn = flashlightOn,
                batteryPct = batteryPct,
                onToggleDetails = { showSystemDetails = !showSystemDetails }
            )

            BB10Divider(color = palette.divider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // 1. Modo Oscuro / Modo Claro Direct Selector (Launcher & Hub Theme)
                BB10ThemeModeSelectorRow(
                    activeMode = BB10ThemeState.mode,
                    onSelectMode = { BB10ThemeState.setThemeMode(context, it) }
                )

                // 2. Default Android Home Launcher card
                BB10DefaultLauncherCard(
                    isDefaultLauncher = isDefaultLauncher,
                    currentHomeLabel = currentHomeLabel,
                    onRequestDefault = {
                        val roleIntent = DefaultLauncherHelper.createRoleHomeRequestIntent(context)
                        if (roleIntent != null) {
                            roleHomeLauncher.launch(roleIntent)
                        } else {
                            DefaultLauncherHelper.openHomeSettings(context)
                        }
                    },
                    onOpenHomeSettings = {
                        DefaultLauncherHelper.openHomeSettings(context)
                    }
                )

                // Row 1 of 2x4 BB10 industrial toggle grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BB10QuickToggleTile(
                        label = "Wi-Fi",
                        statusText = if (wifiEnabled) "BB-5G" else "Off",
                        icon = Icons.Filled.Wifi,
                        isActive = wifiEnabled,
                        onClick = { wifiEnabled = !wifiEnabled },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Bluetooth",
                        statusText = if (bluetoothEnabled) "Activo" else "Off",
                        icon = Icons.Filled.Bluetooth,
                        isActive = bluetoothEnabled,
                        onClick = { bluetoothEnabled = !bluetoothEnabled },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Rotación",
                        statusText = if (rotationLocked) "Fija" else "Auto",
                        icon = if (rotationLocked) Icons.Filled.ScreenLockRotation else Icons.Filled.ScreenRotation,
                        isActive = rotationLocked,
                        onClick = { rotationLocked = !rotationLocked },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Alarma",
                        statusText = if (alarmEnabled) "06:45" else "Off",
                        icon = Icons.Filled.Alarm,
                        isActive = alarmEnabled,
                        onClick = { alarmEnabled = !alarmEnabled },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2 of 2x4 BB10 industrial toggle grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BB10QuickToggleTile(
                        label = "Modo Noche",
                        statusText = if (bedsideMode) "Activo" else "Off",
                        icon = Icons.Filled.Bedtime,
                        isActive = bedsideMode,
                        onClick = { bedsideMode = !bedsideMode },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Sonido",
                        statusText = soundProfile.label,
                        icon = when (soundProfile) {
                            SoundProfile.NORMAL -> Icons.Filled.NotificationsActive
                            SoundProfile.VIBRATE -> Icons.Filled.Vibration
                            SoundProfile.SILENT -> Icons.Filled.NotificationsOff
                        },
                        isActive = soundProfile != SoundProfile.SILENT,
                        onClick = {
                            soundProfileIndex = (soundProfileIndex + 1) % SoundProfile.entries.size
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Linterna",
                        statusText = if (flashlightOn) "On" else "Off",
                        icon = if (flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        isActive = flashlightOn,
                        accentColor = if (flashlightOn) BB10Colors.AmberAccent else BB10Colors.ElectricBlue,
                        onClick = { flashlightOn = !flashlightOn },
                        modifier = Modifier.weight(1f)
                    )
                    BB10QuickToggleTile(
                        label = "Tema",
                        statusText = BB10ThemeState.mode.shortLabel,
                        icon = if (isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        isActive = true,
                        accentColor = if (isDark) BB10Colors.ElectricBlue else BB10Colors.BB10Orange,
                        onClick = { BB10ThemeState.toggleThemeMode(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Custom industrial BB10 brightness slider
                BB10IndustrialBrightnessSlider(
                    value = effectiveBrightness,
                    autoBrightness = autoBrightness,
                    bedsideDimmed = bedsideMode,
                    onValueChange = { newVal ->
                        autoBrightness = false
                        brightness = newVal.coerceIn(0.05f, 1f)
                    },
                    onToggleAuto = { autoBrightness = !autoBrightness }
                )

                // Z30 live wallpaper selector row (Z30 Silk | Z30 Prado | Z30 Carbon | Cobalt | Aurora)
                BB10WallpaperSelectorRow(
                    activeStyle = Z30WallpaperState.activeStyle,
                    onSelectStyle = { Z30WallpaperState.selectStyle(context, it) }
                )

                // Quick action telemetry bar (Clock / Hub / Device Info)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    if (bedsideMode) BB10Colors.AmberAccent
                                    else if (wifiEnabled) BB10Colors.StatusGreen
                                    else palette.inkMuted
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                bedsideMode -> "Modo Noche • Notificaciones silenciadas"
                                alarmEnabled -> "Alarma 06:45 AM • ${soundProfile.label}"
                                else -> "Sin alarmas • ${soundProfile.label}"
                            },
                            fontSize = 11.sp,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.surfaceSubtle)
                                .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                                .clickable { onOpenApp(Z30AppId.CLOCK) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "RELOJ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = BB10Colors.ElectricBlue
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.surfaceSubtle)
                                .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                                .clickable { showSystemDetails = !showSystemDetails }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Info del sistema",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showSystemDetails,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DIAGNÓSTICO DEL SISTEMA Z30",
                            style = BB10Typography.SectionHeader,
                            fontSize = 10.sp
                        )
                        SystemInfoRow("Modelo", "BlackBerry Z30 (STA100-2)")
                        SystemInfoRow("Sistema", "BB10.3.2.2876 (QNX Cascades)")
                        SystemInfoRow("Pantalla", "5.0\" Super AMOLED • 1280×720")
                        SystemInfoRow("Apariencia", BB10ThemeState.mode.label)
                    }
                }
            }

            // Bottom industrial drag/close handle
            BB10Divider(color = palette.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.headerStart, palette.headerEnd)
                        )
                    )
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (sheetDragOffsetY < -56f) {
                                    onDismiss()
                                }
                                sheetDragOffsetY = 0f
                            },
                            onDragCancel = { sheetDragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                sheetDragOffsetY = (sheetDragOffsetY + dragAmount).coerceIn(-240f, 0f)
                            }
                        )
                    }
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Cerrar ajustes rápidos",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        palette.bevel,
                                        BB10Colors.ElectricBlue,
                                        palette.bevel
                                    )
                                )
                            )
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BB10ThemeModeSelectorRow(
    activeMode: BB10ThemeMode,
    onSelectMode: (BB10ThemeMode) -> Unit
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TEMA VISUAL (LAUNCHER Y HUB)",
                style = BB10Typography.SectionHeader,
                fontSize = 10.5.sp,
                color = palette.inkSecondary
            )
            Text(
                text = activeMode.label.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = BB10Colors.ElectricBlue
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BB10ThemeMode.entries.forEach { mode ->
                val selected = mode == activeMode
                val isDarkItem = mode == BB10ThemeMode.DARK
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(
                                        BB10Colors.ElectricBlue.copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                                        BB10Colors.ElectricBlue.copy(alpha = if (palette.isDark) 0.12f else 0.08f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(palette.surfaceSubtle, palette.surface))
                            }
                        )
                        .border(
                            width = if (selected) 1.2.dp else 1.dp,
                            color = if (selected) BB10Colors.ElectricBlue else palette.divider,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isDarkItem) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = mode.label,
                            tint = if (selected) {
                                if (isDarkItem) BB10Colors.ElectricBlue else BB10Colors.BB10Orange
                            } else {
                                palette.inkSecondary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = mode.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.inkPrimary else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(BB10Colors.ElectricBlue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsStatusHeader(
    wifiEnabled: Boolean,
    bedsideMode: Boolean,
    flashlightOn: Boolean,
    batteryPct: Int,
    onToggleDetails: () -> Unit
) {
    val palette = BB10ThemeState.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.headerStart, palette.headerEnd)
                )
            )
            .clickable(onClick = onToggleDetails)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val dotRadius = 1.9.dp.toPx()
            val positions = listOf(
                Offset(0.22f, 0.25f), Offset(0.54f, 0.25f),
                Offset(0.22f, 0.52f), Offset(0.54f, 0.52f), Offset(0.84f, 0.40f),
                Offset(0.22f, 0.79f), Offset(0.54f, 0.79f)
            )
            positions.forEachIndexed { idx, rel ->
                drawCircle(
                    color = if (idx == 4) BB10Colors.ElectricBlue else palette.inkPrimary.copy(alpha = 0.85f),
                    radius = dotRadius,
                    center = Offset(size.width * rel.x, size.height * rel.y)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "BlackBerry Z30 • STA100",
                style = BB10Typography.ScreenTitle.copy(color = palette.inkPrimary),
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(if (wifiEnabled) "4G LTE • Wi-Fi Conectado" else "4G LTE • Datos Móviles")
                    if (bedsideMode) append(" • Modo Noche")
                    if (flashlightOn) append(" • Linterna")
                },
                style = BB10Typography.BodySecondary.copy(color = palette.inkSecondary),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 18.dp, height = 13.dp)) {
                val barCount = 5
                val gap = 1.5.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val frac = (i + 1) / barCount.toFloat()
                    val h = size.height * (0.26f + 0.74f * frac)
                    drawRect(
                        color = if (i < 4) BB10Colors.ElectricBlue else palette.bevel,
                        topLeft = Offset(i * (barW + gap), size.height - h),
                        size = Size(barW, h)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(modifier = Modifier.size(width = 24.dp, height = 12.dp)) {
                    val bodyW = size.width - 3.dp.toPx()
                    val low = batteryPct <= 20
                    drawRoundRect(
                        color = if (low) BB10Colors.AlertRed else palette.inkSecondary,
                        topLeft = Offset.Zero,
                        size = Size(bodyW, size.height),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawRect(
                        color = if (low) BB10Colors.AlertRed else palette.inkSecondary,
                        topLeft = Offset(bodyW + 1.dp.toPx(), size.height * 0.28f),
                        size = Size(2.dp.toPx(), size.height * 0.44f)
                    )
                    val pad = 2.dp.toPx()
                    drawRect(
                        color = if (low) BB10Colors.AlertRed else BB10Colors.StatusGreen,
                        topLeft = Offset(pad, pad),
                        size = Size((bodyW - pad * 2) * (batteryPct / 100f), size.height - pad * 2)
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "$batteryPct%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkPrimary
                )
            }
        }
    }
}

@Composable
private fun BB10QuickToggleTile(
    label: String,
    statusText: String,
    icon: ImageVector,
    isActive: Boolean,
    accentColor: Color = BB10Colors.ElectricBlue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    val tileShape = RoundedCornerShape(3.dp)
    val iconTint by animateColorAsState(
        targetValue = if (isActive) accentColor else palette.inkMuted,
        animationSpec = tween(160),
        label = "toggle_icon_tint"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) palette.bevel else palette.divider,
        animationSpec = tween(160),
        label = "toggle_border"
    )
    val barColor by animateColorAsState(
        targetValue = if (isActive) accentColor else palette.divider,
        animationSpec = tween(160),
        label = "toggle_bar"
    )

    val bgColors = if (palette.isDark) {
        if (isActive) listOf(Color(0xFF1F242D), Color(0xFF141820))
        else listOf(Color(0xFF15171C), Color(0xFF0E1014))
    } else {
        if (isActive) listOf(Color(0xFFFFFFFF), Color(0xFFEAF3FA))
        else listOf(Color(0xFFF8FAFC), Color(0xFFECEFF4))
    }

    Box(
        modifier = modifier
            .height(72.dp)
            .clip(tileShape)
            .background(Brush.verticalGradient(colors = bgColors))
            .border(1.dp, borderColor, tileShape)
            .clickable(onClick = onClick)
    ) {
        if (isActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accentColor.copy(alpha = if (palette.isDark) 0.20f else 0.12f)),
                        startY = size.height * 0.48f,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, size.height * 0.48f),
                    size = Size(size.width, size.height * 0.52f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isActive) palette.inkPrimary else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isActive) accentColor else palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(barColor)
        )
    }
}

@Composable
private fun BB10IndustrialBrightnessSlider(
    value: Float,
    autoBrightness: Boolean,
    bedsideDimmed: Boolean,
    onValueChange: (Float) -> Unit,
    onToggleAuto: () -> Unit
) {
    val palette = BB10ThemeState.palette
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val percent = (value * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Brightness6,
                    contentDescription = "Brillo",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (bedsideDimmed) "BRILLO (MODO NOCHE)" else "BRILLO",
                    style = BB10Typography.SectionHeader,
                    fontSize = 10.5.sp,
                    color = palette.inkSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$percent%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BB10Colors.ElectricBlue
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (autoBrightness) BB10Colors.ElectricBlueGlow else palette.surfaceSubtle
                        )
                        .border(
                            1.dp,
                            if (autoBrightness) BB10Colors.ElectricBlue else palette.divider,
                            RoundedCornerShape(3.dp)
                        )
                        .clickable(onClick = onToggleAuto)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "AUTO",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (autoBrightness) BB10Colors.ElectricBlue else palette.inkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onValueChange((offset.x / trackWidthPx).coerceIn(0.05f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onValueChange((change.position.x / trackWidthPx).coerceIn(0.05f, 1f))
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val recessedBg = if (palette.isDark) Color(0xFF0A0B0D) else Color(0xFFDDE3EC)
            val frameCol = palette.divider
            val bevelCol = palette.bevel

            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 10.dp.toPx()
                val trackY = (size.height - trackH) / 2f
                val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val clamped = value.coerceIn(0f, 1f)
                val fillW = (size.width * clamped).coerceAtLeast(4f)

                drawRoundRect(
                    color = recessedBg,
                    topLeft = Offset(0f, trackY),
                    size = Size(size.width, trackH),
                    cornerRadius = corner
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF007EA8), BB10Colors.ElectricBlue)
                    ),
                    topLeft = Offset(0f, trackY),
                    size = Size(fillW, trackH),
                    cornerRadius = corner
                )
                val ticks = 10
                for (i in 1 until ticks) {
                    val x = size.width * (i / ticks.toFloat())
                    drawLine(
                        color = Color.Black.copy(alpha = 0.25f),
                        start = Offset(x, trackY + 1.dp.toPx()),
                        end = Offset(x, trackY + trackH - 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                drawRoundRect(
                    color = frameCol,
                    topLeft = Offset(0f, trackY),
                    size = Size(size.width, trackH),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )

                val thumbW = 14.dp.toPx()
                val thumbH = 22.dp.toPx()
                val thumbX = (fillW - thumbW / 2f).coerceIn(0f, size.width - thumbW)
                val thumbY = (size.height - thumbH) / 2f
                val thumbCorner = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF3A3E47), Color(0xFF1F2127)),
                        startY = thumbY,
                        endY = thumbY + thumbH
                    ),
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = thumbCorner
                )
                drawRoundRect(
                    color = bevelCol,
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = thumbCorner,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    color = BB10Colors.ElectricBlue,
                    start = Offset(thumbX + thumbW / 2f, thumbY + 4.dp.toPx()),
                    end = Offset(thumbX + thumbW / 2f, thumbY + thumbH - 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Square
                )
            }
        }
    }
}

@Composable
private fun BB10WallpaperSelectorRow(
    activeStyle: Z30WallpaperStyle,
    onSelectStyle: (Z30WallpaperStyle) -> Unit
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Wallpaper,
                    contentDescription = "Fondo de pantalla",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "FONDO DE PANTALLA Z30",
                    style = BB10Typography.SectionHeader,
                    fontSize = 10.5.sp,
                    color = palette.inkSecondary
                )
            }
            Text(
                text = activeStyle.label.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = BB10Colors.ElectricBlue
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Z30WallpaperStyle.entries.forEach { style ->
                val selected = style == activeStyle
                val swatchColors = when (style) {
                    Z30WallpaperStyle.PLAYBOOK_MEDALLION -> listOf(Color(0xFF4C525C), Color(0xFFD5DCE4))
                    Z30WallpaperStyle.PLAYBOOK_CLASSIC_BLUE -> listOf(Color(0xFF0E5293), Color(0xFF56D6FF))
                    Z30WallpaperStyle.PLAYBOOK_CARBON -> listOf(Color(0xFF1F242D), Color(0xFF00A8E8))
                    Z30WallpaperStyle.PLAYBOOK_AURORA -> listOf(Color(0xFF073B42), Color(0xFF4DF8E8))
                    Z30WallpaperStyle.PLAYBOOK_COBALT -> listOf(Color(0xFF10204C), Color(0xFF6BA6FF))
                    Z30WallpaperStyle.Z30_BLUE_SILK -> listOf(Color(0xFF06254C), Color(0xFF00A8DF))
                    Z30WallpaperStyle.Z30_PASTORAL_SKY -> listOf(Color(0xFF1E73DA), Color(0xFF4F922C))
                }
                val itemShape = RoundedCornerShape(3.dp)

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(itemShape)
                        .background(if (selected) palette.selectedRowBg else palette.surfaceSubtle)
                        .border(
                            width = 1.dp,
                            color = if (selected) BB10Colors.ElectricBlue else palette.divider,
                            shape = itemShape
                        )
                        .clickable { onSelectStyle(style) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Brush.linearGradient(swatchColors))
                                .border(
                                    0.75.dp,
                                    Color.White.copy(alpha = 0.65f),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = style.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.inkPrimary else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(BB10Colors.ElectricBlue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BB10DefaultLauncherCard(
    isDefaultLauncher: Boolean,
    currentHomeLabel: String,
    onRequestDefault: () -> Unit,
    onOpenHomeSettings: () -> Unit
) {
    val palette = BB10ThemeState.palette
    val cardShape = RoundedCornerShape(3.dp)
    val accentBorder = if (isDefaultLauncher) {
        BB10Colors.StatusGreen.copy(alpha = 0.65f)
    } else {
        BB10Colors.ElectricBlue.copy(alpha = 0.65f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(palette.surface)
            .border(1.dp, accentBorder, cardShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isDefaultLauncher) BB10Colors.StatusGreen.copy(alpha = 0.16f)
                        else BB10Colors.ElectricBlue.copy(alpha = 0.16f)
                    )
                    .border(
                        0.9.dp,
                        if (isDefaultLauncher) BB10Colors.StatusGreen.copy(alpha = 0.7f)
                        else BB10Colors.ElectricBlue.copy(alpha = 0.7f),
                        RoundedCornerShape(3.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Inicio Predeterminado",
                    tint = if (isDefaultLauncher) BB10Colors.StatusGreen else BB10Colors.ElectricBlue,
                    modifier = Modifier.size(15.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Inicio Predeterminado",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isDefaultLauncher) "Activo: BB Z30 Suite" else "Actual: $currentHomeLabel",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDefaultLauncher) BB10Colors.StatusGreen else BB10Colors.BB10Orange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isDefaultLauncher) BB10Colors.StatusGreen.copy(alpha = 0.18f)
                        else BB10Colors.ElectricBlue
                    )
                    .clickable(onClick = if (isDefaultLauncher) onOpenHomeSettings else onRequestDefault)
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isDefaultLauncher) "AJUSTES" else "ACTIVAR",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDefaultLauncher) BB10Colors.StatusGreen else Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SystemInfoRow(label: String, value: String) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.inkMuted
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkPrimary
        )
    }
}
