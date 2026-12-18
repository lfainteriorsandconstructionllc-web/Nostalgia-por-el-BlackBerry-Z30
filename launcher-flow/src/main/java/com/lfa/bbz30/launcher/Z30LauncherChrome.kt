package com.lfa.bbz30.launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.systemGestureExclusion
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10AsteriskSplatterBadge
import com.lfa.bbz30.designsystem.BB10Button
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10IconTile
import com.lfa.bbz30.designsystem.BB10ListRow
import com.lfa.bbz30.designsystem.BB10StatusBar
import com.lfa.bbz30.designsystem.BB10ThemeModeChip
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.BB10ThemedTextField
import com.lfa.bbz30.designsystem.BB10Typography
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledAppsStore
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookNativeIcon
import com.lfa.bbz30.designsystem.Z30ActiveFrame
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.resolveNativePlayBookSkin
import java.net.URLEncoder

/**
 * Authentic BlackBerry Z30 transparent top status bar with continuous 1:1 finger-tracking
 * pull-down for Quick Settings (`VelocityTracker` aware).
 */
@Composable
internal fun Z30PullDownStatusBar(
    darkText: Boolean = false,
    onPullDelta: (Float) -> Unit,
    onPullEnd: (Float) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = {
                        val vy = velocityTracker.calculateVelocity().y
                        onPullEnd(vy)
                    },
                    onDragCancel = { onPullEnd(0f) },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        onPullDelta(dragAmount)
                    }
                )
            }
    ) {
        BB10StatusBar(
            darkText = darkText,
            onClick = onTap
        )
    }
}

/**
 * Authentic BlackBerry Z30 (BB10.3.2) Page Indicator Row (`IMG_20151111_185226.png`):
 * - Page 0: `G` (Google Discover)
 * - Page 1: `✉` crisp white envelope + red `*` 6-spoke asterisk splatter badge (BlackBerry Hub)
 * - Page 2: `⌂` crisp white pentagon house icon (Active Frames Home)
 * - Page 3..N: `• • •` crisp white dots for each 4×5 App Grid page
 */
@Composable
internal fun Z30PageIndicatorStrip(
    currentPage: Int,
    appGridPageCount: Int,
    unreadHubCount: Int,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Page 0: Google Discover ("G")
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 24.dp)
                .semantics { contentDescription = "Google Discover" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelectPage(0) }
                ),
            contentAlignment = Alignment.Center
        ) {
            val active = currentPage == 0
            if (active) {
                Z30GoogleGLogo(size = 14.dp)
            } else {
                Canvas(modifier = Modifier.size(13.dp)) {
                    val alpha = 0.62f
                    val r = size.minDimension * 0.38f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawArc(
                        color = Color.White.copy(alpha = alpha),
                        startAngle = 35f,
                        sweepAngle = 295f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = c,
                        end = Offset(c.x + r, c.y),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Page 1: BlackBerry Hub (`✉` crisp white envelope + red `*` splatter badge)
        Box(
            modifier = Modifier
                .size(width = 30.dp, height = 24.dp)
                .semantics { contentDescription = "BlackBerry Hub" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelectPage(1) }
                ),
            contentAlignment = Alignment.Center
        ) {
            val active = currentPage == 1
            val tint = if (active) Color.White else Color.White.copy(alpha = 0.62f)
            Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(width = 15.dp, height = 11.dp)) {
                    val strokePx = if (active) 1.55.dp.toPx() else 1.25.dp.toPx()
                    drawRoundRect(
                        color = tint,
                        size = size,
                        cornerRadius = CornerRadius(1.4.dp.toPx(), 1.4.dp.toPx()),
                        style = Stroke(width = strokePx)
                    )
                    val flap = Path().apply {
                        moveTo(0.8.dp.toPx(), 1.dp.toPx())
                        lineTo(size.width / 2f, size.height * 0.58f)
                        lineTo(size.width - 0.8.dp.toPx(), 1.dp.toPx())
                    }
                    drawPath(
                        path = flap,
                        color = tint,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                if (unreadHubCount > 0) {
                    BB10AsteriskSplatterBadge(
                        size = 8.5.dp,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Page 2: Active Frames Home (`⌂` crisp white pentagon house icon, matching real Z30!)
        Box(
            modifier = Modifier
                .size(width = 30.dp, height = 24.dp)
                .semantics { contentDescription = "Inicio Active Frames" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelectPage(2) }
                ),
            contentAlignment = Alignment.Center
        ) {
            val active = currentPage == 2
            Canvas(modifier = Modifier.size(15.dp)) {
                val w = size.width
                val h = size.height
                val house = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.46f)
                    lineTo(w * 0.88f, h * 0.88f)
                    lineTo(w * 0.12f, h * 0.88f)
                    lineTo(w * 0.12f, h * 0.46f)
                    close()
                }
                if (active) {
                    drawPath(path = house, color = Color.White)
                } else {
                    drawPath(
                        path = house,
                        color = Color.White.copy(alpha = 0.62f),
                        style = Stroke(width = 1.45.dp.toPx(), join = StrokeJoin.Round)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Pages 3..N: App Grid page dots (`• • •` matching real Z30!)
        val visibleDots = appGridPageCount.coerceIn(1, 8)
        for (dotIdx in 0 until visibleDots) {
            val pageIndex = 3 + dotIdx
            val active = currentPage == pageIndex ||
                (dotIdx == visibleDots - 1 && currentPage >= pageIndex)
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 24.dp)
                    .semantics { contentDescription = "Aplicaciones página ${dotIdx + 1}" }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelectPage(pageIndex) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(10.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = if (active) Color.White else Color.White.copy(alpha = 0.54f),
                        radius = if (active) 3.4.dp.toPx() else 2.2.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}

/**
 * Authentic BlackBerry Z30 (BB10.3.2) Transparent Bottom 3-Icon Dock (`IMG_20151111_185226.png` & `IMG_20150201_180904.png`):
 * - No opaque grey box or top divider line; floats cleanly over a subtle bottom legibility gradient
 * - Pure crisp white sculpted BB10 glyphs: Teléfono (left) | Búsqueda Universal (center) | Cámara (right)
 */
/**
 * Translucent Smoked-Glass (`Acristalado`) PlayBook Bottom Dock + Bottom-Edge Pull-Up Tab (`Pestaña Deslizable`):
 * - Excludes Android system gestures (`systemGestureExclusion()`) so bottom-edge upward drags never jump to Samsung One UI
 * - Sliding upward anywhere on the bottom tab or dock slides the PlayBook Applications Screen 1:1 upward from the bottom edge!
 */
@Composable
internal fun Z30PersistentDock(
    isSearchOpen: Boolean,
    isAppTrayOpen: Boolean = false,
    onOpenPhone: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenCameraOrMedia: () -> Unit,
    onPullUpTrayDelta: (Float) -> Unit = {},
    onPullUpTrayEnd: (Float) -> Unit = {},
    onToggleAppTray: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    val currentOnDelta by rememberUpdatedState(onPullUpTrayDelta)
    val currentOnEnd by rememberUpdatedState(onPullUpTrayEnd)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .systemGestureExclusion()
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
                    )
                    val pointerId = down.id
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var totalDx = 0f
                    var totalDy = 0f
                    var draggingVertical = false

                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            if (draggingVertical) {
                                val vy = velocityTracker.calculateVelocity().y
                                currentOnEnd(vy)
                            }
                            break
                        }

                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val dx = change.position.x - change.previousPosition.x
                        val dy = change.position.y - change.previousPosition.y
                        totalDx += dx
                        totalDy += dy

                        if (draggingVertical) {
                            change.consume()
                            currentOnDelta(-dy)
                            continue
                        }

                        if (kotlin.math.abs(totalDy) > slop && kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx)) {
                            draggingVertical = true
                            change.consume()
                            currentOnDelta(-(totalDy - if (totalDy > 0f) slop else -slop))
                        }
                    }
                }
            }
            .background(
                if (palette.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(PlayBookColors.GlassDockTop, PlayBookColors.GlassDockBottom)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB8F5FAFF), Color(0xCCD4E0EE))
                    )
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = if (palette.isDark) 0.34f else 0.75f))
        )

        // Raised PlayBook Bottom Pull-Up Tab ("▲ APLICACIONES") sitting cleanly above Android's 16dp mandatory edge line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleAppTray
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x55001E2E))
                    .border(
                        0.8.dp,
                        if (isAppTrayOpen) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.36f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(PlayBookColors.PlayBookCyan)
                )
                Text(
                    text = if (isAppTrayOpen) "▼ ESCRITORIO" else "▲ APLICACIONES",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = Color.White
                )
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(PlayBookColors.PlayBookCyan)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DockTransparentSlot(
                description = "Teléfono",
                highlighted = false,
                onClick = onOpenPhone,
                modifier = Modifier.weight(1f)
            ) {
                DockWhitePhoneGlyph()
            }

            DockTransparentSlot(
                description = "Búsqueda Universal",
                highlighted = isSearchOpen,
                onClick = onToggleSearch,
                modifier = Modifier.weight(1f)
            ) {
                DockWhiteMagnifierGlyph(highlighted = isSearchOpen)
            }

            DockTransparentSlot(
                description = "Cámara y Multimedia",
                highlighted = false,
                onClick = onOpenCameraOrMedia,
                modifier = Modifier.weight(1f)
            ) {
                DockWhiteCameraGlyph()
            }
        }
    }
}

@Composable
private fun DockTransparentSlot(
    description: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (highlighted) {
            Canvas(modifier = Modifier.size(38.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x5500A8DF), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.5f
                )
            }
        }
        iconContent()
    }
}

@Composable
private fun DockWhitePhoneGlyph() {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val handset = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            cubicTo(w * 0.31f, h * 0.12f, w * 0.37f, h * 0.15f, w * 0.40f, h * 0.23f)
            lineTo(w * 0.43f, h * 0.31f)
            cubicTo(w * 0.44f, h * 0.36f, w * 0.41f, h * 0.40f, w * 0.37f, h * 0.43f)
            cubicTo(w * 0.41f, h * 0.52f, w * 0.48f, h * 0.59f, w * 0.57f, h * 0.63f)
            cubicTo(w * 0.60f, h * 0.59f, w * 0.64f, h * 0.56f, w * 0.69f, h * 0.57f)
            lineTo(w * 0.77f, h * 0.60f)
            cubicTo(w * 0.85f, h * 0.63f, w * 0.88f, h * 0.69f, w * 0.84f, h * 0.75f)
            lineTo(w * 0.78f, h * 0.82f)
            cubicTo(w * 0.72f, h * 0.88f, w * 0.61f, h * 0.88f, w * 0.48f, h * 0.80f)
            cubicTo(w * 0.35f, h * 0.72f, w * 0.28f, h * 0.65f, w * 0.20f, h * 0.52f)
            cubicTo(w * 0.12f, h * 0.39f, w * 0.12f, h * 0.28f, w * 0.18f, h * 0.22f)
            close()
        }
        // Subtle drop shadow for daylight wallpaper legibility
        drawPath(
            path = handset,
            color = Color(0x55000000),
            style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round)
        )
        drawPath(path = handset, color = Color.White)
    }
}

@Composable
private fun DockWhiteMagnifierGlyph(highlighted: Boolean) {
    Canvas(modifier = Modifier.size(25.dp)) {
        val w = size.width
        val h = size.height
        val lensCenter = Offset(w * 0.43f, h * 0.43f)
        val lensRadius = w * 0.26f
        val fg = if (highlighted) BB10Colors.ElectricBlue else Color.White

        drawCircle(
            color = Color(0x4D000000),
            radius = lensRadius,
            center = Offset(lensCenter.x, lensCenter.y + 1f),
            style = Stroke(width = 2.8.dp.toPx())
        )
        drawCircle(
            color = fg,
            radius = lensRadius,
            center = lensCenter,
            style = Stroke(width = 2.1.dp.toPx())
        )
        val startOffset = lensRadius * 0.72f
        drawLine(
            color = fg,
            start = Offset(lensCenter.x + startOffset, lensCenter.y + startOffset),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun DockWhiteCameraGlyph() {
    Canvas(modifier = Modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val strokePx = 1.85.dp.toPx()

        val bodyLeft = w * 0.12f
        val bodyTop = h * 0.28f
        val bodyW = w * 0.76f
        val bodyH = h * 0.50f
        val cr = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        // Drop shadow
        drawRoundRect(
            color = Color(0x4D000000),
            topLeft = Offset(bodyLeft, bodyTop + 1f),
            size = Size(bodyW, bodyH),
            cornerRadius = cr,
            style = Stroke(width = strokePx + 1f)
        )
        // Top viewfinder prism
        val prism = Path().apply {
            moveTo(w * 0.34f, bodyTop)
            lineTo(w * 0.40f, h * 0.19f)
            lineTo(w * 0.60f, h * 0.19f)
            lineTo(w * 0.66f, bodyTop)
        }
        drawPath(
            path = prism,
            color = Color.White,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Crisp BB10 white outline camera body
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = cr,
            style = Stroke(width = strokePx)
        )
        // Center lens ring + shutter dot
        drawCircle(
            color = Color.White,
            radius = w * 0.155f,
            center = Offset(w * 0.50f, h * 0.53f),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = Color.White,
            radius = 1.3.dp.toPx(),
            center = Offset(w * 0.75f, h * 0.38f)
        )
    }
}

@Composable
internal fun Z30UniversalSearchOverlay(
    activeFrames: List<Z30ActiveFrame>,
    unreadHubCount: Int,
    onDismiss: () -> Unit,
    onOpenApp: (Z30AppId) -> Unit,
    onLaunchExternalApp: (InstalledDeviceApp) -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenQuickSettings: () -> Unit
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette
    val deviceApps by InstalledAppsStore.apps.collectAsState()

    LaunchedEffect(Unit) {
        InstalledAppsStore.loadIfNeeded(context)
    }

    var query by remember { mutableStateOf("") }
    val normalized = query.trim().lowercase()

    val matchedApps = remember(normalized) {
        Z30AppId.entries.filter { app ->
            normalized.isEmpty() ||
                app.title.lowercase().contains(normalized) ||
                app.subtitle.lowercase().contains(normalized)
        }
    }

    val matchedDeviceApps = remember(normalized, deviceApps) {
        deviceApps.filter { app ->
            normalized.isEmpty() ||
                app.label.lowercase().contains(normalized) ||
                app.packageName.lowercase().contains(normalized)
        }
    }

    val matchedFrames = remember(normalized, activeFrames) {
        activeFrames.filter { frame ->
            normalized.isNotEmpty() && (
                frame.displayTitle.lowercase().contains(normalized) ||
                    frame.primaryLine.lowercase().contains(normalized) ||
                    frame.secondaryLine.lowercase().contains(normalized)
                )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas.copy(alpha = 0.97f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.headerStart, palette.headerEnd)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "BÚSQUEDA UNIVERSAL Z30",
                    style = BB10Typography.SectionHeader,
                    modifier = Modifier.weight(1f)
                )
                BB10ThemeModeChip()
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surfaceSubtle)
                        .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar búsqueda",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BB10ThemedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Buscar en Z30, Hub, apps o Google...",
                    modifier = Modifier.weight(1f)
                )
                if (query.isNotEmpty()) {
                    BB10Button(
                        text = "Limpiar",
                        onClick = { query = "" }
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
            if (query.isNotBlank()) {
                item(key = "google_web_query") {
                    BB10ListRow(
                        title = "Buscar \"$query\" en Google",
                        subtitle = "Abrir búsqueda web directa",
                        meta = "WEB",
                        followTheme = true,
                        leading = { Z30GoogleGLogo(size = 28.dp) },
                        onClick = {
                            onDismiss()
                            runCatching {
                                val url = "https://www.google.com/search?q=${URLEncoder.encode(query.trim(), "UTF-8")}"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                }
            }

            item(key = "open_google_discover") {
                BB10ListRow(
                    title = "Google Discover",
                    subtitle = "Noticias en directo, clima y mercados en el Launcher",
                    meta = "FEED",
                    followTheme = true,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.surfaceSubtle)
                                .border(1.dp, palette.divider, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Explore,
                                contentDescription = null,
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    onClick = {
                        onDismiss()
                        onOpenDiscover()
                    }
                )
            }

            if (matchedFrames.isNotEmpty()) {
                item(key = "header_frames") {
                    SearchSectionBanner("ACTIVE FRAMES (${matchedFrames.size})")
                }
                items(matchedFrames, key = { "frame_${it.frameKey}" }) { frame ->
                    BB10ListRow(
                        title = "${frame.displayTitle} — ${frame.primaryLine}",
                        subtitle = frame.secondaryLine,
                        meta = "ACTIVA",
                        followTheme = true,
                        leading = {
                            BB10IconTile(appId = frame.appId, size = 36.dp)
                        },
                        onClick = {
                            onDismiss()
                            if (frame.isExternalApp && frame.externalPackageName != null) {
                                DefaultLauncherHelper.launchPackage(
                                    context,
                                    frame.externalPackageName!!,
                                    frame.externalActivityName
                                )
                            } else {
                                onOpenApp(frame.appId)
                            }
                        }
                    )
                }
            }

            if (matchedApps.isNotEmpty()) {
                item(key = "header_apps") {
                    SearchSectionBanner("APLICACIONES NATIVAS PLAYBOOK (${matchedApps.size})")
                }
                items(matchedApps, key = { "app_${it.name}" }) { app ->
                    BB10ListRow(
                        title = app.title,
                        subtitle = app.subtitle,
                        followTheme = true,
                        leading = {
                            BB10IconTile(
                                appId = app,
                                size = 36.dp,
                                badgeCount = if (app == Z30AppId.HUB) unreadHubCount else 0
                            )
                        },
                        onClick = {
                            onDismiss()
                            onOpenApp(app)
                        }
                    )
                }
            }

            if (matchedDeviceApps.isNotEmpty()) {
                item(key = "header_device_apps") {
                    SearchSectionBanner("APPS DEL TELÉFONO (${matchedDeviceApps.size})")
                }
                items(
                    items = matchedDeviceApps,
                    key = { "dev_${it.packageName}_${it.activityName}" }
                ) { devApp ->
                    BB10ListRow(
                        title = devApp.label,
                        subtitle = devApp.packageName,
                        meta = when {
                            devApp.isGoogle -> "GOOGLE"
                            devApp.isSamsung -> "SISTEMA"
                            else -> "APP"
                        },
                        followTheme = true,
                        leading = {
                            val skin = resolveNativePlayBookSkin(devApp.packageName, devApp.label)
                            if (skin != null) {
                                PlayBookNativeIcon(iconId = skin, size = 36.dp)
                            } else {
                                val iconShape = RoundedCornerShape(6.dp)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(iconShape)
                                        .background(palette.surfaceSubtle)
                                        .border(0.8.dp, palette.divider, iconShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val iconBitmap = devApp.icon
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = devApp.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                        )
                                    } else {
                                        Text(
                                            text = devApp.label.take(1).uppercase(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BB10Colors.ElectricBlue
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            onDismiss()
                            onLaunchExternalApp(devApp)
                        }
                    )
                }
            }

            item(key = "header_actions") {
                SearchSectionBanner("CONTROLES DEL DISPOSITIVO")
            }

            item(key = "action_quick_settings") {
                BB10ListRow(
                    title = "Panel de Ajustes Rápidos",
                    subtitle = "Modo Oscuro/Claro, Wi-Fi, Bluetooth, Brillo y Fondos Z30",
                    followTheme = true,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.surfaceSubtle)
                                .border(1.dp, palette.bevel, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = BB10Colors.ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        onDismiss()
                        onOpenQuickSettings()
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchSectionBanner(title: String) {
    val palette = BB10ThemeState.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle)
    ) {
        Text(
            text = title,
            style = BB10Typography.SectionHeader,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
        BB10Divider(color = palette.divider)
    }
}
