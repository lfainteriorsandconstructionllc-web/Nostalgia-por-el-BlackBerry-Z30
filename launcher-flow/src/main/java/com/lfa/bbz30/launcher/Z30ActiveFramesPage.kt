package com.lfa.bbz30.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookNativeIcon
import com.lfa.bbz30.designsystem.Z30ActiveFrame
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.Z30BespokeIcon
import com.lfa.bbz30.designsystem.Z30LaunchOrigin
import com.lfa.bbz30.designsystem.resolveNativePlayBookSkin
import kotlinx.coroutines.launch

internal class MutableLaunchOriginHolder(
    var origin: Z30LaunchOrigin = Z30LaunchOrigin()
)

/**
 * Zero-recomposition GPU-only iPhone tactile press squish (`1.0f -> 0.93f -> 1.0f`):
 * observes finger down/up on `PointerEventPass.Initial` without consuming events and applies scale
 * exclusively inside `Modifier.graphicsLayer` at 120 Hz!
 */
internal fun Modifier.iosElasticPress(pressedScale: Float = 0.93f): Modifier = composed {
    val scaleAnim = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    this
        .pointerInput(pressedScale) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                scope.launch {
                    scaleAnim.animateTo(
                        targetValue = pressedScale,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 900f)
                    )
                }
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.none { it.pressed }) break
                }
                scope.launch {
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f)
                    )
                }
            }
        }
        .graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
        }
}

@Composable
internal fun Z30ActiveFramesPage(
    activeFrames: List<Z30ActiveFrame>,
    deviceApps: List<InstalledDeviceApp>,
    liveAppSnippets: Map<String, Pair<String, String>> = emptyMap(),
    returningFrameKey: String? = null,
    returnProgressProvider: (() -> Float)? = null,
    onOpenFrame: (frame: Z30ActiveFrame, origin: Z30LaunchOrigin) -> Unit,
    onOpenExternalFloating: ((Z30ActiveFrame) -> Unit)? = null,
    onCloseFrame: (String) -> Unit,
    onClearAllFrames: () -> Unit = {},
    onRestoreDefaults: () -> Unit,
    onPullQuickSettingsDelta: (Float) -> Unit,
    onPullQuickSettingsEnd: (Float) -> Unit,
    onOpenQuickSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clock = rememberLiveClockReadout()
    val appExactMap = remember(deviceApps) {
        deviceApps.associateBy { "${it.packageName}_${it.activityName}" }
    }
    val pkgAppMap = remember(deviceApps) {
        deviceApps.associateBy { it.packageName }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Z30PullDownStatusBar(
            darkText = false,
            onPullDelta = onPullQuickSettingsDelta,
            onPullEnd = onPullQuickSettingsEnd,
            onTap = onOpenQuickSettings
        )

        if (activeFrames.isEmpty()) {
            EmptyActiveFramesWatermarkView(
                watermarkDate = clock.watermarkDate,
                onRestoreDefaults = onRestoreDefaults,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            // Compact Smoked-Glass Multitasking Header Strip ("X ventanas activas • Cerrar todas")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(BB10Colors.StatusGreen)
                    )
                    Text(
                        text = "${activeFrames.size} ventanas abiertas",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                if (activeFrames.size > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x66141D2B))
                            .border(0.8.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onClearAllFrames)
                            .padding(horizontal = 9.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = "Cerrar todas",
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextSilver
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(
                    items = activeFrames,
                    key = { _, item -> item.frameKey }
                ) { _, frame ->
                    val extApp = if (frame.isExternalApp) {
                        appExactMap["${frame.externalPackageName}_${frame.externalActivityName}"]
                            ?: pkgAppMap[frame.externalPackageName]
                    } else {
                        null
                    }
                    val liveSnippet = if (frame.isExternalApp) {
                        liveAppSnippets[frame.externalPackageName?.lowercase()]
                            ?: liveAppSnippets[frame.displayTitle.lowercase()]
                    } else {
                        null
                    }
                    val isReturningCard = returningFrameKey != null && frame.frameKey == returningFrameKey
                    PlayBookSmokedGlassWindowCard(
                        frame = frame,
                        externalApp = extApp,
                        liveSnippet = liveSnippet,
                        clock = clock,
                        isReturningCard = isReturningCard,
                        returnProgressProvider = returnProgressProvider,
                        onOpenWithOrigin = { capturedOrigin -> onOpenFrame(frame, capturedOrigin) },
                        onOpenFloating = if (frame.isExternalApp && onOpenExternalFloating != null) {
                            { onOpenExternalFloating(frame) }
                        } else {
                            null
                        },
                        onClose = { onCloseFrame(frame.frameKey) }
                    )
                }
            }
        }
    }
}

/**
 * Authentic PlayBook OS 2.1 Translucent Smoked-Glass (`Acristalado`) Window Card
 * with specular glass bevel, live miniature PlayBook app viewport, translucent
 * frosted glass footer bar, and glossy mirror reflection strip underneath!
 */
@Composable
private fun PlayBookSmokedGlassWindowCard(
    frame: Z30ActiveFrame,
    externalApp: InstalledDeviceApp?,
    liveSnippet: Pair<String, String>?,
    clock: Z30ClockReadout,
    isReturningCard: Boolean = false,
    returnProgressProvider: (() -> Float)? = null,
    onOpenWithOrigin: (Z30LaunchOrigin) -> Unit,
    onOpenFloating: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val externalIcon = externalApp?.icon
    val palette = BB10ThemeState.palette
    val outerShape = RoundedCornerShape(10.dp)
    val viewportShape = RoundedCornerShape(6.dp)
    val originHolder = remember { MutableLaunchOriginHolder() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .iosElasticPress(pressedScale = 0.96f)
            .then(
                if (isReturningCard && returnProgressProvider != null) {
                    Modifier.graphicsLayer {
                        val p = returnProgressProvider().coerceIn(0f, 1f)
                        val settle = 1f + (0.18f * p)
                        scaleX = settle
                        scaleY = settle
                    }
                } else {
                    Modifier
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main Translucent Smoked-Glass (`Acristalado`) Window Shell
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    originHolder.origin = Z30LaunchOrigin(
                        leftPx = pos.x.toInt(),
                        topPx = pos.y.toInt(),
                        widthPx = coords.size.width,
                        heightPx = coords.size.height,
                        isFromWindowCard = true
                    )
                }
                .shadow(
                    elevation = 7.dp,
                    shape = outerShape,
                    ambientColor = Color(0xBB000000),
                    spotColor = Color(0xCC000000)
                )
                .clip(outerShape)
                .background(
                    if (palette.isDark) {
                        // Translucent smoked-glass bezel so live PlayBook wallpaper refracts subtly around & behind!
                        Brush.verticalGradient(
                            listOf(
                                Color(0x9E3D4859),
                                Color(0xA8202836),
                                Color(0xBD121720)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xE0FFFFFF),
                                Color(0xCCE0EAF5),
                                Color(0xC2CAD7E6)
                            )
                        )
                    }
                )
                .border(
                    width = 1.15.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.56f else 0.90f),
                            palette.glassWindowRim,
                            Color(0x55364354)
                        )
                    ),
                    shape = outerShape
                )
                .clickable { onOpenWithOrigin(originHolder.origin) }
        ) {
            // Top Specular Glass Catch-Light Hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.75f))
            )

            // Live Miniature PlayBook Window Viewport inside the smoked-glass frame (`3.5.dp` glass bezel!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 3.5.dp, end = 3.5.dp, top = 3.dp, bottom = 2.dp)
                    .clip(viewportShape)
                    .border(0.75.dp, Color.White.copy(alpha = 0.24f), viewportShape)
            ) {
                if (frame.isExternalApp) {
                    ExternalAppOpenWindowPreview(
                        frame = frame,
                        icon = externalIcon,
                        brandColor = Color(externalApp?.brandColorArgb ?: 0xFF009CEB.toInt()),
                        isSamsungApp = externalApp?.isSamsung == true,
                        liveSnippet = liveSnippet,
                        clock = clock,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PlayBookWindowLivePreview(
                        frame = frame,
                        clock = clock
                    )
                }

                // Subtle diagonal PlayBook glass window sheen over upper-left 36% of the window glass!
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sheen = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.68f, 0f)
                        lineTo(size.width * 0.24f, size.height * 0.42f)
                        lineTo(0f, size.height * 0.42f)
                        close()
                    }
                    drawPath(
                        path = sheen,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.11f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.42f
                        )
                    )
                }
            }

            // Translucent Smoked-Glass Window Footer Bar (`[3D PlayBook Icon | Title | Smoked ✕]`)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = if (palette.isDark) 0.26f else 0.65f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(33.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.frameFooterTop, palette.frameFooterBg)
                        )
                    )
                    .padding(start = 7.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (frame.isExternalApp) {
                    val skin = resolveNativePlayBookSkin(
                        frame.externalPackageName.orEmpty(),
                        frame.displayTitle
                    )
                    when {
                        skin != null -> PlayBookNativeIcon(iconId = skin, size = 21.dp)
                        externalIcon != null -> Image(
                            bitmap = externalIcon,
                            contentDescription = frame.displayTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        else -> Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(PlayBookColors.PlayBookCyan),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = frame.displayTitle.take(1).uppercase(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Z30BespokeIcon(
                        appId = frame.appId,
                        size = 21.dp
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = frame.displayTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.frameFooterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (onOpenFloating != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                if (palette.isDark) Color(0x550088C6) else Color(0x280078B8)
                            )
                            .border(
                                0.7.dp,
                                PlayBookColors.PlayBookCyan.copy(alpha = 0.65f),
                                CircleShape
                            )
                            .clickable(onClick = onOpenFloating),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Abrir ${frame.displayTitle} en ventana flotante",
                            tint = palette.frameFooterInk,
                            modifier = Modifier.size(11.5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                }

                // Smoked-glass circular/rounded `✕` close button matching PlayBook Active Cards!
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color(0x55000000) else Color(0x24161B22)
                        )
                        .border(
                            0.7.dp,
                            if (palette.isDark) Color.White.copy(alpha = 0.28f) else Color(0x40161B22),
                            CircleShape
                        )
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar ${frame.displayTitle}",
                        tint = palette.frameFooterInk.copy(alpha = 0.88f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Authentic PlayBook Glossy Mirror Reflection Strip beneath the smoked-glass window card!
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .height(10.dp)
                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.17f),
                            PlayBookColors.PlayBookCyan.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun PlayBookWindowLivePreview(
    frame: Z30ActiveFrame,
    clock: Z30ClockReadout
) {
    when (frame.appId) {
        Z30AppId.CALCULATOR -> PlayBookMiniCalculatorWindowPreview()
        Z30AppId.REMEMBER,
        Z30AppId.VOICE_NOTES -> PlayBookMiniGroovyNotesPreview(isVoice = frame.appId == Z30AppId.VOICE_NOTES)
        Z30AppId.BROWSER -> PlayBookMiniBrowserPreview()
        Z30AppId.CALENDAR -> PlayBookMiniCalendarPreview(clock = clock)
        Z30AppId.HUB -> PlayBookMiniMessagesPreview(unreadCount = frame.badgeCount)
        Z30AppId.CLOCK -> PlayBookMiniClockPreview(clock = clock)
        Z30AppId.CONTACTS_PHONE,
        Z30AppId.PHONE -> PlayBookMiniContactsPreview(isDialer = frame.appId == Z30AppId.PHONE)
        Z30AppId.PICTURES,
        Z30AppId.MUSIC,
        Z30AppId.VIDEOS,
        Z30AppId.VIDEO_CAMERA -> PlayBookMiniMediaPreview(appId = frame.appId)
        Z30AppId.FILE_MANAGER,
        Z30AppId.DOCS_TO_GO,
        Z30AppId.PRINT_TO_GO -> PlayBookMiniFilesAndDocsPreview(appId = frame.appId)
        Z30AppId.WEATHER -> PlayBookMiniWeatherPreview()
        Z30AppId.BLACKBERRY_WORLD,
        Z30AppId.BB_BRIDGE,
        Z30AppId.SETTINGS -> PlayBookMiniGlassUtilityPreview(frame = frame)
    }
}

/**
 * 1:1 Exact PlayBook 2-Panel Calculator Window Preview (`04_home_tarjeta_activa_calculadora.jpg`):
 * - Left 37%: Petrol-Teal metallic panel (#0C72A3 -> #00527A) + "Cálculos" white paper roll header
 *   + warm yellow-cream 15-tooth sawtooth paper tape ("65×2 = 130", "Borrar") + debossed 7-pip "PlayBook" emblem!
 * - Right 63%: Dark-graphite housing (#4C5057 -> #383C42) + sunken espresso-brown LCD ("Ans^(2)")
 *   + exact 6×5 3D cyan / silver-arrow / orange-C / ice-white / steel-slate / tall-cyan-= PlayBook keys!
 */
@Composable
private fun PlayBookMiniCalculatorWindowPreview() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardH = maxHeight
        val leftW = maxWidth * 0.37f
        val tapePadH = (leftW * 0.06f).coerceIn(3.dp, 7.dp)
        val teethH = (cardH * 0.036f).coerceIn(4.5.dp, 8.dp)
        val lcdH = (cardH * 0.19f).coerceIn(25.dp, 42.dp)
        val bodyPad = (cardH * 0.024f).coerceIn(3.dp, 6.dp)

        Row(modifier = Modifier.fillMaxSize()) {
            // Left 37%: Petrol-teal metallic background + warm yellow-cream serrated paper tape + debossed PlayBook logo
            Box(
                modifier = Modifier
                    .weight(0.37f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                PlayBookColors.CalcPetrolTop,
                                PlayBookColors.CalcPetrolMid,
                                PlayBookColors.CalcPetrolBottom
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = tapePadH)
                ) {
                    // White paper roll top header ("Cálculos anteriores")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(PlayBookColors.CalcPaperRollHeader, Color(0xFFDDE5EC))
                                )
                            )
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cálculos ant.",
                            fontSize = 5.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF282D34),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFB5A574))
                    )

                    // Warm yellow-cream paper tape body (#F6E8B8 -> #EAD79C)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        PlayBookColors.CalcPaperYellowTop,
                                        PlayBookColors.CalcPaperYellowMid,
                                        PlayBookColors.CalcPaperYellowBottom
                                    )
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "65×2 =",
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2A2C2E),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "130",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF141619),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "🗑 Borrar todo",
                            fontSize = 5.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF3A3D42),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 15 sharp sawtooth bottom teeth casting shadow onto Petrol-Teal
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(teethH)
                    ) {
                        val teeth = 13
                        val step = size.width / teeth
                        val shadowOffsetY = size.height * 0.25f
                        val toothH = size.height - shadowOffsetY

                        val shadowPath = Path().apply {
                            moveTo(0f, shadowOffsetY)
                            lineTo(size.width, shadowOffsetY)
                            for (i in teeth - 1 downTo 0) {
                                lineTo(i * step + step * 0.5f, size.height)
                                lineTo(i * step, shadowOffsetY)
                            }
                            close()
                        }
                        drawPath(shadowPath, Color(0x5C001D2E))

                        val paperPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            for (i in teeth - 1 downTo 0) {
                                lineTo(i * step + step * 0.5f, toothH)
                                lineTo(i * step, 0f)
                            }
                            close()
                        }
                        drawPath(paperPath, PlayBookColors.CalcPaperYellowBottom)
                    }
                }

                // Debossed 7-pip emblem + "PlayBook" text in lower Petrol-Teal zone
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    Canvas(modifier = Modifier.size(9.dp)) {
                        val pipW = size.width * 0.24f
                        val pipH = size.height * 0.18f
                        val coords = listOf(
                            0.08f to 0.14f, 0.36f to 0.14f,
                            0.04f to 0.42f, 0.32f to 0.42f, 0.62f to 0.32f,
                            0.28f to 0.70f, 0.58f to 0.60f
                        )
                        coords.forEach { (rx, ry) ->
                            drawOval(
                                color = Color(0xFF003550),
                                topLeft = Offset(size.width * rx, size.height * ry),
                                size = Size(pipW, pipH)
                            )
                        }
                    }
                    Text(
                        text = "PlayBook",
                        style = TextStyle(
                            fontSize = 7.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF003550),
                            shadow = Shadow(
                                color = Color(0x5058CCF5),
                                offset = Offset(0f, 0.8f),
                                blurRadius = 0.5f
                            )
                        ),
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(1.2.dp)
                        .background(Color(0xAA07131C))
                )
            }

            // Right 63%: Dark-graphite housing + recessed espresso LCD ("Ans^(2)") + exact 6×5 3D keys
            Column(
                modifier = Modifier
                    .weight(0.63f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(PlayBookColors.CalcGraphiteTop, PlayBookColors.CalcGraphiteBottom)
                        )
                    )
                    .padding(bodyPad),
                verticalArrangement = Arrangement.spacedBy(bodyPad)
            ) {
                // Dark espresso-brown recessed mini LCD showing crisp white "Ans^(2)"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(lcdH)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1A1D22))
                        .padding(0.9.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF443934),
                                0.50f to PlayBookColors.CalcLcdTop,
                                0.54f to Color(0xFF2D2522),
                                1.0f to PlayBookColors.CalcLcdBottom
                            )
                        )
                        .border(0.65.dp, Color(0x66848A94), RoundedCornerShape(2.5.dp))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "Ans^(2)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Exact 6×5 3D beveled miniature PlayBook keypad
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val gap = 1.8.dp
                    val keyW = ((maxWidth - gap * 5) / 6f).value.coerceAtLeast(10f)
                    val keyH = ((maxHeight - gap * 4) / 5f).value.coerceAtLeast(12f)

                    val digitSp = minOf(keyH * 0.48f, keyW * 0.54f).coerceIn(6.5f, 11f).sp
                    val memSp = minOf(keyH * 0.32f, keyW * 0.36f).coerceIn(4.8f, 7.5f).sp
                    val opSp = minOf(keyH * 0.38f, keyW * 0.44f).coerceIn(5.5f, 9f).sp
                    val equalsSp = minOf(keyH * 0.52f, keyW * 0.60f).coerceIn(7.5f, 12f).sp

                    val cyanBg = Brush.verticalGradient(listOf(Color(0xFF35C2F5), Color(0xFF0A84B8)))
                    val silverBackBg = Brush.verticalGradient(listOf(Color(0xFFC4CBD4), Color(0xFF8B939E)))
                    val orangeBg = Brush.verticalGradient(listOf(Color(0xFFF66D42), Color(0xFFCC3514)))
                    val whiteNumBg = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD6DEE8)))
                    val opSlateBg = Brush.verticalGradient(listOf(Color(0xFF828A95), Color(0xFF535963)))
                    val equalsCyanBg = Brush.verticalGradient(listOf(Color(0xFF35C1F4), Color(0xFF0879A8)))

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        // Row 1: M+, M-, MR, MC, ←, C
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            listOf("M+", "M-", "MR", "MC", "←", "C").forEachIndexed { idx, lbl ->
                                val bg = when (idx) {
                                    in 0..3 -> cyanBg
                                    4 -> silverBackBg
                                    else -> orangeBg
                                }
                                MiniCalcKeyCell(
                                    label = lbl,
                                    bg = bg,
                                    textColor = Color.White,
                                    fontSize = if (idx in 0..3) memSp else opSp,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        // Row 2: 7, 8, 9, (-), (, )
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            listOf("7", "8", "9", "(-)", "(", ")").forEachIndexed { idx, lbl ->
                                val isNum = idx < 3
                                MiniCalcKeyCell(
                                    label = lbl,
                                    bg = if (isNum) whiteNumBg else opSlateBg,
                                    textColor = if (isNum) Color(0xFF1A1F26) else Color.White,
                                    fontSize = if (isNum) digitSp else memSp,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        // Rows 3-5 left 5 cols + right tall cyan "="
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(3f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            Column(
                                modifier = Modifier.weight(5f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                listOf(
                                    listOf("4", "5", "6", "x²", "√"),
                                    listOf("1", "2", "3", "×", "÷")
                                ).forEach { rowKeys ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(gap)
                                    ) {
                                        rowKeys.forEachIndexed { idx, lbl ->
                                            val isNum = idx < 3
                                            MiniCalcKeyCell(
                                                label = lbl,
                                                bg = if (isNum) whiteNumBg else opSlateBg,
                                                textColor = if (isNum) Color(0xFF1A1F26) else Color.White,
                                                fontSize = if (isNum) digitSp else opSp,
                                                modifier = Modifier.weight(1f).fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(gap)
                                ) {
                                    MiniCalcKeyCell("0", whiteNumBg, Color(0xFF1A1F26), digitSp, Modifier.weight(2f).fillMaxHeight())
                                    MiniCalcKeyCell(".", whiteNumBg, Color(0xFF1A1F26), digitSp, Modifier.weight(1f).fillMaxHeight())
                                    MiniCalcKeyCell("+", opSlateBg, Color.White, opSp, Modifier.weight(1f).fillMaxHeight())
                                    MiniCalcKeyCell("−", opSlateBg, Color.White, opSp, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                            MiniCalcKeyCell(
                                label = "=",
                                bg = equalsCyanBg,
                                textColor = Color.White,
                                fontSize = equalsSp,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCalcKeyCell(
    label: String,
    bg: Brush,
    textColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val outerShape = RoundedCornerShape(2.5.dp)
    val innerShape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .clip(outerShape)
            .background(PlayBookColors.CalcChannelDark)
            .padding(0.6.dp)
            .clip(innerShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (label == "←") {
            Canvas(modifier = Modifier.fillMaxSize(0.55f)) {
                val w = size.width
                val h = size.height
                val cy = h * 0.5f
                val path = Path().apply {
                    moveTo(w * 0.08f, cy)
                    lineTo(w * 0.48f, h * 0.14f)
                    lineTo(w * 0.48f, h * 0.35f)
                    lineTo(w * 0.92f, h * 0.35f)
                    lineTo(w * 0.92f, h * 0.65f)
                    lineTo(w * 0.48f, h * 0.65f)
                    lineTo(w * 0.48f, h * 0.86f)
                    close()
                }
                drawPath(path, Color.White)
            }
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun PlayBookMiniGroovyNotesPreview(isVoice: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E12))
            .padding(2.5.dp)
    ) {
        Column(
            modifier = Modifier
                .width(9.dp)
                .fillMaxHeight()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                PlayBookColors.GroovyTabOrange,
                PlayBookColors.GroovyTabLavender,
                PlayBookColors.GroovyTabPink,
                PlayBookColors.GroovyTabPurple,
                PlayBookColors.GroovyTabGreen
            ).forEach { col ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(topStart = 2.5.dp, bottomStart = 2.5.dp))
                        .background(col)
                )
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight()
                    .background(PlayBookColors.GroovyCreamPage)
                    .padding(3.5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.GroovyMonthOchre)
                        .padding(horizontal = 2.5.dp, vertical = 1.dp)
                ) {
                    Text("DEC 2026", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                }
                Text("18  Notas Z30", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D1610), maxLines = 1)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.GroovyMonthOchre)
                        .padding(horizontal = 2.5.dp, vertical = 1.dp)
                ) {
                    Text("OCT 2013", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                }
                Text("28  Untitled", fontSize = 5.8.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1D1610), maxLines = 1)
                Text("15  Atajos BB10", fontSize = 5.8.sp, color = Color(0xFF4C3C2A), maxLines = 1)
            }

            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0A0C0F)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(6) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(2.2.dp)
                                .background(Color(0xFFD5DCE4))
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight()
                    .background(Color.White)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var y = 18.dp.toPx()
                    while (y < size.height) {
                        drawLine(PlayBookColors.GroovyRuledLine, Offset(0f, y), Offset(size.width, y), 0.7.dp.toPx())
                        y += 11.dp.toPx()
                    }
                }
                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isVoice) "Nota de Voz" else "Notas Z30", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF14181E))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                        )
                    }
                    Text("Category: General", fontSize = 5.3.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3A414A), maxLines = 1)
                    Text(if (isVoice) "● REC 00:18 Estudio" else "Cuaderno clásico de espiral BB10.", fontSize = 6.2.sp, color = if (isVoice) Color(0xFFD32F2F) else Color(0xFF181C22), maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniBrowserPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B3F72))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFFDCE3EC), Color(0xFFC2CCD8))))
                .padding(start = 4.dp, end = 4.dp, top = 2.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(Color.White)
                    .padding(horizontal = 5.dp, vertical = 0.5.dp)
            ) {
                Text("PlayBook Portal", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(Color(0xFFCBD4DF))
                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
            ) {
                Text("Wikipedia", fontSize = 5.2.sp, color = PlayBookColors.InkSecondary, maxLines = 1)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)))
                .padding(horizontal = 5.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("◀ ▶", fontSize = 5.sp, color = PlayBookColors.InkSecondary)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(Color.White)
                    .border(0.5.dp, Color(0xFFAAB5C4), RoundedCornerShape(2.5.dp))
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            ) {
                Text("https://blackberry.com/playbook", fontSize = 5.3.sp, color = PlayBookColors.PlayBookRoyalBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF072347), Color(0xFF0E4D88), Color(0xFF177BC4), Color(0xFF0A396B))
                    )
                )
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(Color(0xD8FFFFFF))
                        .padding(horizontal = 6.dp, vertical = 3.5.dp)
                ) {
                    Column {
                        Text("PLAYBOOK PORTAL", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B3D70))
                        Text("HTML5 WebKit • Speed Dial", fontSize = 5.sp, color = PlayBookColors.PlayBookRoyalBlue)
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "News" to Color(0xFF1E7CC8),
                        "Docs" to Color(0xFF1F9A58),
                        "Clima" to Color(0xFFEB831C)
                    ).forEach { (lbl, col) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(Color(0xE8F6FBFF))
                                .padding(3.5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(col))
                            Text(lbl, fontSize = 5.3.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary, maxLines = 1)
                            Box(modifier = Modifier.fillMaxWidth(0.8f).height(2.5.dp).background(col.copy(alpha = 0.35f)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniCalendarPreview(clock: Z30ClockReadout) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF8CD738), Color(0xFF59A818)))
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${clock.shortMonthUpper} 2026", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("HOY ${clock.shortDayNum}", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFEAF7DC))
                        .border(0.8.dp, Color(0xFF66B821), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(clock.shortDayNum, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF285E09))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AGENDA PLAYBOOK", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRoyalBlue)
                    Text("14:30 Revisión Suite", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFE6F3FD))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(2.5.dp).height(11.dp).background(PlayBookColors.PlayBookRoyalBlue))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("10:00 Sincronización QNX", fontSize = 6.2.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary, maxLines = 1)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFECF8E5))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(2.5.dp).height(11.dp).background(Color(0xFF59A818)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("17:00 Diseño Acristalado", fontSize = 6.2.sp, color = PlayBookColors.InkSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniMessagesPreview(unreadCount: Int) {
    Column(modifier = Modifier.fillMaxSize().background(PlayBookColors.PaperWhite)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .background(Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("BLACKBERRY HUB", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRoyalBlue)
            Text("${unreadCount.coerceAtLeast(1)} nuevos", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRed)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            listOf(
                Triple("Marcus Vance", "BES Policy & PlayBook UI", true),
                Triple("Elena Rostova", "Calculadora 2-Panel lista", true),
                Triple("BBM Equipo QNX", "Ping! Sincronización OK", false)
            ).forEachIndexed { i, (sender, subj, unread) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i == 0) Color(0xFFD9ECFC) else PlayBookColors.PaperOffWhite)
                        .border(0.5.dp, PlayBookColors.LightBorder, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (unread) PlayBookColors.PlayBookCyan else Color.Transparent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sender, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary, maxLines = 1)
                        Text(subj, fontSize = 5.6.sp, color = PlayBookColors.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniClockPreview(clock: Z30ClockReadout) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF16293D), Color(0xFF090C12)))),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(8.dp)
        ) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val r = size.minDimension / 2f
                drawCircle(color = Color(0xFF17212C), radius = r)
                drawCircle(color = PlayBookColors.PlayBookCyan.copy(alpha = 0.75f), radius = r, style = Stroke(2.dp.toPx()))
                drawLine(Color.White, center, Offset(center.x, center.y - r * 0.55f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(PlayBookColors.PlayBookCyan, center, Offset(center.x + r * 0.6f, center.y + r * 0.15f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            Column {
                Text("${clock.hourText}:${clock.minuteText}", fontSize = 17.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PlayBookColors.TextBright)
                Text("BEDSIDE MODE", fontSize = 5.8.sp, color = PlayBookColors.PlayBookCyan, fontWeight = FontWeight.Bold)
                Text("Alarma 07:00 AM", fontSize = 6.2.sp, color = PlayBookColors.TextSilver)
            }
        }
    }
}

@Composable
private fun PlayBookMiniContactsPreview(isDialer: Boolean) {
    if (isDialer) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF13261D), Color(0xFF0B1310))))
                .padding(7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("TELÉFONO HD • 4G LTE", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = Color(0xFF47E884))
            Text("+1 (519) 555-0100", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        r.forEach { d ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(15.dp)
                                    .clip(RoundedCornerShape(2.5.dp))
                                    .background(Color(0x4434495E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(d, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    } else {
        Row(modifier = Modifier.fillMaxSize().background(PlayBookColors.PaperWhite)) {
            Column(
                modifier = Modifier.weight(0.44f).fillMaxHeight().background(PlayBookColors.SidebarSilver).padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("CONTACTS", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F8A4C))
                listOf("A. Chen", "D. Mercer", "E. Ross").forEachIndexed { i, name ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(if (i == 0) Color(0xFFD6F2E0) else PlayBookColors.PaperWhite)
                            .padding(horizontal = 4.dp, vertical = 2.5.dp)
                    ) {
                        Text(name, fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary, maxLines = 1)
                    }
                }
            }
            Column(
                modifier = Modifier.weight(0.56f).fillMaxHeight().padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF239B56)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AC", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("Alex Chen", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary, maxLines = 1)
                Text("PIN: 28F9C410", fontSize = 5.8.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.PlayBookRoyalBlue, maxLines = 1)
                Text("VP QNX Systems", fontSize = 5.5.sp, color = PlayBookColors.InkSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlayBookMiniMediaPreview(appId: Z30AppId) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF10131A))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val colors = when (appId) {
                Z30AppId.PICTURES -> listOf(Color(0xFF28B5F5), Color(0xFF4CAF50), Color(0xFFFFB300))
                Z30AppId.MUSIC -> listOf(Color(0xFF00A8E8), Color(0xFF1E7CC8), Color(0xFF6C3483))
                else -> listOf(Color(0xFF7D3C98), Color(0xFF1F618D), Color(0xFFB9770E))
            }
            colors.forEach { c ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(c, Color(0xFF12151C))))
                        .border(0.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1A202B))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (appId) {
                    Z30AppId.PICTURES -> "Galería HD • 1080p"
                    Z30AppId.MUSIC -> "♫ Stereo • Midnight"
                    Z30AppId.VIDEO_CAMERA -> "● REC 1080p Camcorder"
                    else -> "▶ Cine PlayBook 1080p"
                },
                fontSize = 6.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright,
                maxLines = 1
            )
            Box(modifier = Modifier.width(28.dp).height(2.5.dp).background(PlayBookColors.PlayBookCyan))
        }
    }
}

@Composable
private fun PlayBookMiniFilesAndDocsPreview(appId: Z30AppId) {
    Column(modifier = Modifier.fillMaxSize().background(PlayBookColors.PaperWhite)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .background(Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (appId) {
                    Z30AppId.DOCS_TO_GO -> "DOCS TO GO"
                    Z30AppId.PRINT_TO_GO -> "PRINT TO GO"
                    else -> "/shared/documents"
                },
                fontSize = 5.8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.PlayBookRoyalBlue
            )
            Text("42.8 GB", fontSize = 5.5.sp, color = PlayBookColors.InkSecondary)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            val rows = when (appId) {
                Z30AppId.DOCS_TO_GO -> listOf(
                    "Word • Propuesta_PlayBook.docx" to Color(0xFF1E7CC8),
                    "Sheet • Presupuesto_QNX.xlsx" to Color(0xFF2B9E28),
                    "Slides • Keynote_OS21.pptx" to Color(0xFFE0640E)
                )
                Z30AppId.PRINT_TO_GO -> listOf(
                    "PDF • Factura_PlayBook.pdf" to Color(0xFF1E7CC8),
                    "PDF • Plano_Cascades.pdf" to Color(0xFF239B56),
                    "TXT • Cinta_Calc_130.txt" to Color(0xFFEB831C)
                )
                else -> listOf(
                    "▸ documents (14 archivos)" to Color(0xFF1E7CC8),
                    "▸ photos (PlayBook HD)" to Color(0xFF00A8E8),
                    "▸ downloads (Archive.zip)" to Color(0xFF5D6D7E)
                )
            }
            rows.forEach { (label, accent) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(PlayBookColors.PaperOffWhite)
                        .border(0.5.dp, PlayBookColors.LightBorder, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(accent))
                    Text(label, fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniWeatherPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF125FA8), Color(0xFF1C87D4), Color(0xFF0B3766)))
            )
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("WATERLOO", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC9ECFF))
                    Text("18°C", fontSize = 22.sp, fontWeight = FontWeight.Light, color = Color.White)
                }
                Z30BespokeIcon(appId = Z30AppId.WEATHER, size = 34.dp)
            }
            Text("Despejado • Máx 21° / Mín 11°", fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFE082), maxLines = 1)
        }
    }
}

@Composable
private fun PlayBookMiniGlassUtilityPreview(frame: Z30ActiveFrame) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F6FA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(PlayBookColors.PlayBookRoyalBlue, PlayBookColors.PlayBookCyan)
                    )
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = frame.displayTitle.uppercase(),
                fontSize = 6.8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = "ACTIVA",
                fontSize = 5.6.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB8ECFF)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White)
                    .border(0.6.dp, Color(0xFFD5DFEC), RoundedCornerShape(5.dp))
                    .padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Z30BespokeIcon(appId = frame.appId, size = 24.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(frame.primaryLine, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17202B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(frame.secondaryLine, fontSize = 5.8.sp, color = Color(0xFF526072), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .border(0.5.dp, Color(0xFFDCE4EF), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PlayBook OS 2.1 • Sincronizado", fontSize = 5.8.sp, color = Color(0xFF283444), fontWeight = FontWeight.Medium)
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(BB10Colors.StatusGreen))
            }
        }
    }
}

@Composable
private fun EmptyActiveFramesWatermarkView(
    watermarkDate: String,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = watermarkDate,
                style = TextStyle(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.5).sp,
                    color = Color.White.copy(alpha = 0.82f),
                    shadow = Shadow(
                        color = Color(0x99000000),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x78182230))
                    .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onRestoreDefaults)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Restaurar ventanas PlayBook",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}
