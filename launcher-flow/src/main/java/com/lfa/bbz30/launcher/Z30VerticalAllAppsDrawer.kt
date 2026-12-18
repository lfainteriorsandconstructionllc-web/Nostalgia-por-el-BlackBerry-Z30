package com.lfa.bbz30.launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10IconTile
import com.lfa.bbz30.designsystem.BB10ThemeModeChip
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledAppsStore
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookNativeIcon
import com.lfa.bbz30.designsystem.PlayBookSmokedGlassFolderIcon
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.Z30LaunchOrigin
import com.lfa.bbz30.designsystem.resolveNativePlayBookSkin
import kotlinx.coroutines.launch

internal fun Z30GridEntry.displayTitle(): String = when (this) {
    is Z30GridEntry.BuiltIn -> appId.title
    is Z30GridEntry.Folder -> title
    is Z30GridEntry.External -> app.label
}

/**
 * Permanent Vertical-Only Slide-Up All-Apps Drawer ("Cajón de Todas las Aplicaciones"):
 * - Contains ALL PlayBook, Samsung, and Android apps permanently fixed in alphabetical/PlayBook order.
 * - Scrolls ONLY vertically (up and down) — zero horizontal side-paging!
 * - Slides smoothly back down to the desktop with the exact reverse downward swipe gesture:
 *   either by dragging downward anywhere once at the top of the vertical grid (via NestedScrollConnection)
 *   or by dragging downward on the top header/handle bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Z30VerticalAllAppsDrawer(
    allEntries: List<Z30GridEntry>,
    desktopShortcutKeySet: Set<String>,
    gridColumns: Int,
    iconSize: Dp,
    unreadHubCount: Int,
    drawerOpenFractionProvider: () -> Float,
    onPullTrayUpDelta: (Float) -> Unit,
    onPullTrayUpEnd: (Float) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenBuiltInApp: (Z30AppId, Z30LaunchOrigin) -> Unit,
    onLaunchExternalApp: (InstalledDeviceApp, Z30LaunchOrigin) -> Unit,
    onAddShortcutToDesktop: (String) -> Unit,
    onRemoveShortcutFromDesktop: (String) -> Unit,
    onPinBuiltInToFrames: (Z30AppId) -> Unit,
    onPinExternalToFrames: (InstalledDeviceApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val localView = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val palette = BB10ThemeState.palette
    val gridState = rememberLazyGridState()

    val currentOpenFractionProvider by rememberUpdatedState(drawerOpenFractionProvider)
    val currentOnPullDelta by rememberUpdatedState(onPullTrayUpDelta)
    val currentOnPullEnd by rememberUpdatedState(onPullTrayUpEnd)

    var searchQuery by remember { mutableStateOf("") }
    var usePlayBookSkins by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedMenuEntry by remember { mutableStateOf<Z30GridEntry?>(null) }
    var openedFolder by remember { mutableStateOf<Z30GridEntry.Folder?>(null) }
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }

    val isAtTopOfGrid by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        }
    }

    val filteredEntries = remember(allEntries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            allEntries
        } else {
            allEntries.filter { entry ->
                entry.displayTitle().lowercase().contains(q) ||
                    (entry is Z30GridEntry.External && entry.app.packageName.lowercase().contains(q))
            }
        }
    }

    val alphabetLetters = remember {
        listOf("★", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z")
    }
    val letterTargetIndexMap = remember(filteredEntries) {
        val map = HashMap<String, Int>(32)
        map["★"] = 0
        filteredEntries.forEachIndexed { idx, entry ->
            if (entry is Z30GridEntry.External) {
                val first = entry.app.label.trim().firstOrNull()?.uppercaseChar()
                if (first != null && first in 'A'..'Z') {
                    map.putIfAbsent(first.toString(), idx)
                }
            }
        }
        map
    }

    val trayShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 8.dp, bottomEnd = 8.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(gridState) {
                // Full-screen `PointerEventPass.Initial` interceptor so dragging DOWNWARD ANYWHERE on the screen
                // (icons, center, bottom, sides, search bar, header) slides the drawer 1:1 down to close,
                // while dragging UPWARD lets `LazyVerticalGrid` scroll all 559+ apps freely at 120 FPS!
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    // Leave the rightmost 26.dp strip free for the A-Z Fast Alphabet Scrubber Rail!
                    if (down.position.x > size.width - 26.dp.toPx() && down.position.y > 90.dp.toPx()) {
                        return@awaitEachGesture
                    }
                    val pointerId = down.id
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var totalDx = 0f
                    var totalDy = 0f
                    var decidedScrollUpList = false
                    var pullingDrawer = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            if (pullingDrawer || currentOpenFractionProvider() < 0.992f) {
                                val vy = velocityTracker.calculateVelocity().y
                                currentOnPullEnd(vy)
                            }
                            break
                        }

                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (pullingDrawer) {
                            change.consume()
                            currentOnPullDelta(-delta.y)
                            continue
                        }

                        if (decidedScrollUpList) {
                            // User started scrolling upward into the apps list; let LazyVerticalGrid handle this gesture.
                            // Exception: if during the same gesture they reversed downward AND reached item 0, take over!
                            if (delta.y > 2f &&
                                gridState.firstVisibleItemIndex == 0 &&
                                gridState.firstVisibleItemScrollOffset == 0
                            ) {
                                pullingDrawer = true
                                decidedScrollUpList = false
                                change.consume()
                                currentOnPullDelta(-delta.y)
                            }
                            continue
                        }

                        if (kotlin.math.abs(totalDy) > slop && kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx) * 1.1f) {
                            if (totalDy > 0f) {
                                // Finger moving DOWNWARD anywhere on the screen!
                                val atTop = gridState.firstVisibleItemIndex == 0 &&
                                    gridState.firstVisibleItemScrollOffset == 0
                                if (atTop || down.position.y < 140.dp.toPx()) {
                                    pullingDrawer = true
                                    change.consume()
                                    currentOnPullDelta(-(totalDy - slop))
                                } else {
                                    // List is scrolled down -> let LazyVerticalGrid scroll back up toward item 0 first;
                                    // once it hits item 0, the block above seamlessly takes over to pull the drawer down!
                                    decidedScrollUpList = true
                                }
                            } else {
                                // Finger moving UPWARD -> let LazyVerticalGrid scroll all 559+ apps freely!
                                decidedScrollUpList = true
                            }
                        }
                    }
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Top Handle + Header ("Desliza hacia abajo para bajar el cajón")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                onPullTrayUpEnd(vy)
                            },
                            onDragCancel = { onPullTrayUpEnd(0f) },
                            onVerticalDrag = { change, dragAmount ->
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                onPullTrayUpDelta(-dragAmount)
                            }
                        )
                    }
            ) {
                // Pill handle bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCloseDrawer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PlayBookColors.PlayBookCyan)
                        )
                        Text(
                            text = "▼ DESLIZAR ABAJO PARA CERRAR",
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PlayBookColors.PlayBookCyan)
                        )
                    }
                }

                // Utility & Instant Search Ribbon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x8A141C28))
                            .border(0.85.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "TODAS (${filteredEntries.size})",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Compact Instant Filter Box
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x88111822))
                            .border(0.8.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = PlayBookColors.PlayBookCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Filtrar todas las apps (vertical ↑↓)...",
                                    fontSize = 10.5.sp,
                                    color = Color.White.copy(alpha = 0.50f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(PlayBookColors.PlayBookCyan),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (usePlayBookSkins) Color(0x780088C6) else Color(0x66151C26))
                            .border(
                                0.85.dp,
                                if (usePlayBookSkins) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.25f),
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { usePlayBookSkins = !usePlayBookSkins }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                            Text("3D", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    BB10ThemeModeChip()

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x80141C28))
                            .border(0.85.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                            .clickable(enabled = !isRefreshing) {
                                coroutineScope.launch {
                                    isRefreshing = true
                                    try {
                                        InstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                                    } finally {
                                        isRefreshing = false
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar aplicaciones",
                            tint = if (isRefreshing) PlayBookColors.PlayBookCyan else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x80141C28))
                            .border(0.85.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(5.dp))
                            .clickable(onClick = onCloseDrawer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Bajar cajón",
                            tint = PlayBookColors.PlayBookCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Continuous Vertical-Only Smoked-Glass All-Apps Grid (NO horizontal swipe!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .clip(trayShape)
                    .background(
                        if (palette.isDark) {
                            Brush.verticalGradient(
                                listOf(Color(0x8C1C2534), Color(0xA6101620), Color(0xBD090C12))
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(0x90EBF3FC), Color(0x82CCE0F2), Color(0x96B6CCE4))
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.72f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        ),
                        shape = trayShape
                    )
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns.coerceAtLeast(4)),
                    state = gridState,
                    contentPadding = PaddingValues(start = 8.dp, end = 24.dp, top = 10.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = filteredEntries,
                        key = { it.entryKey }
                    ) { entry ->
                        val isOnDesktop = entry.entryKey in desktopShortcutKeySet
                        val tileOriginHolder = remember(entry.entryKey) { MutableLaunchOriginHolder() }
                        Box(
                            modifier = Modifier
                                .iosElasticPress(pressedScale = 0.91f)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    tileOriginHolder.origin = Z30LaunchOrigin(
                                        leftPx = pos.x.toInt(),
                                        topPx = pos.y.toInt(),
                                        widthPx = coords.size.width,
                                        heightPx = coords.size.height,
                                        isFromWindowCard = false
                                    )
                                },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (entry) {
                                is Z30GridEntry.BuiltIn -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .combinedClickable(
                                                onClick = { onOpenBuiltInApp(entry.appId, tileOriginHolder.origin) },
                                                onLongClick = { selectedMenuEntry = entry }
                                            )
                                            .padding(horizontal = 1.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        BB10IconTile(
                                            appId = entry.appId,
                                            size = iconSize,
                                            badgeCount = if (entry.appId == Z30AppId.HUB) unreadHubCount else 0
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = entry.appId.title,
                                            style = DrawerAppLabelStyle,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                is Z30GridEntry.Folder -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .combinedClickable(
                                                onClick = { openedFolder = entry },
                                                onLongClick = { selectedMenuEntry = entry }
                                            )
                                            .padding(horizontal = 1.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        PlayBookSmokedGlassFolderIcon(
                                            apps = entry.apps,
                                            size = iconSize
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = entry.title,
                                            style = DrawerAppLabelStyle,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                is Z30GridEntry.External -> {
                                    DrawerExternalAppTile(
                                        app = entry.app,
                                        iconSize = iconSize,
                                        usePlayBookSkin = usePlayBookSkins,
                                        isOnDesktop = isOnDesktop,
                                        onClick = { onLaunchExternalApp(entry.app, tileOriginHolder.origin) },
                                        onLongClick = { selectedMenuEntry = entry }
                                    )
                                }
                            }
                        }
                    }
                }

                // Right-Edge A–Z Fast Alphabet Scrubber Rail (instant jump across 550+ apps with haptic tick!)
                if (searchQuery.isEmpty() && filteredEntries.size > 24) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(20.dp)
                            .padding(vertical = 8.dp, horizontal = 1.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x520D1420))
                            .pointerInput(letterTargetIndexMap) {
                                awaitEachGesture {
                                    val first = awaitFirstDown(requireUnconsumed = false)
                                    first.consume()
                                    var lastLetter = ""

                                    fun scrubAt(yPx: Float) {
                                        val h = size.height.coerceAtLeast(1)
                                        val idx = ((yPx / h) * alphabetLetters.size)
                                            .toInt()
                                            .coerceIn(0, alphabetLetters.lastIndex)
                                        val letter = alphabetLetters[idx]
                                        if (letter != lastLetter) {
                                            lastLetter = letter
                                            activeScrubLetter = letter
                                            localView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            val targetIdx = letterTargetIndexMap[letter]
                                            if (targetIdx != null) {
                                                coroutineScope.launch {
                                                    gridState.scrollToItem(targetIdx)
                                                }
                                            }
                                        }
                                    }

                                    scrubAt(first.position.y)
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull() ?: break
                                        if (!ch.pressed) {
                                            activeScrubLetter = null
                                            break
                                        }
                                        ch.consume()
                                        scrubAt(ch.position.y)
                                    }
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        alphabetLetters.forEach { letter ->
                            val highlighted = activeScrubLetter == letter
                            Text(
                                text = letter,
                                fontSize = if (highlighted) 9.5.sp else 7.6.sp,
                                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (highlighted) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.68f),
                                lineHeight = 8.5.sp
                            )
                        }
                    }
                }

                // Floating Smoked-Glass Big Letter HUD while scrubbing A–Z
                val hudLetter = activeScrubLetter
                if (hudLetter != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(76.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xDD142030))
                            .border(1.4.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = hudLetter,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Subtle status hint when scrolled down vs at top
                if (!isAtTopOfGrid) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 26.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xCC101824))
                            .border(0.9.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(14.dp))
                            .clickable {
                                coroutineScope.launch { gridState.animateScrollToItem(0) }
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "↑ Subir al inicio",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Folder Popup inside Vertical All-Apps Drawer
        val activeFolder = openedFolder
        if (activeFolder != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openedFolder = null }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val popupShape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(popupShape)
                        .background(Brush.verticalGradient(listOf(Color(0xCC293446), Color(0xDE131924))))
                        .border(1.2.dp, Color.White.copy(alpha = 0.45f), popupShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(activeFolder.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp).clickable { openedFolder = null }
                        )
                    }
                    BB10Divider(color = Color.White.copy(alpha = 0.22f))
                    activeFolder.apps.chunked(3).forEach { rowApps ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowApps.forEach { appId ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            openedFolder = null
                                            onOpenBuiltInApp(appId, Z30LaunchOrigin())
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    BB10IconTile(appId = appId, size = 56.dp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(appId.title, style = DrawerAppLabelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            repeat(3 - rowApps.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // Long-Press Menu in Vertical All-Apps Drawer (Fixed Apps -> Add/Remove Desktop Shortcut without uninstalling!)
        val menuTarget = selectedMenuEntry
        if (menuTarget != null) {
            val inDesktop = menuTarget.entryKey in desktopShortcutKeySet
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x90000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { selectedMenuEntry = null }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val dlgShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(dlgShape)
                        .background(palette.surface)
                        .border(1.1.dp, palette.glassWindowRim, dlgShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = menuTarget.displayTitle(),
                            color = palette.inkPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Fija en el cajón vertical • Todas las aplicaciones",
                            color = PlayBookColors.PlayBookCyan,
                            fontSize = 11.sp
                        )
                    }
                    BB10Divider(color = PlayBookColors.PlayBookCyan)

                    if (menuTarget !is Z30GridEntry.Folder) {
                        DrawerMenuActionRow(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            label = "Abrir aplicación",
                            onClick = {
                                selectedMenuEntry = null
                                when (menuTarget) {
                                    is Z30GridEntry.BuiltIn -> onOpenBuiltInApp(menuTarget.appId, Z30LaunchOrigin())
                                    is Z30GridEntry.External -> onLaunchExternalApp(menuTarget.app, Z30LaunchOrigin())
                                    is Z30GridEntry.Folder -> Unit
                                }
                            }
                        )
                        BB10Divider(color = palette.divider)
                    }

                    DrawerMenuActionRow(
                        icon = if (inDesktop) Icons.Filled.DeleteOutline else Icons.Filled.Add,
                        label = if (inDesktop) {
                            "Quitar icono del escritorio lateral"
                        } else {
                            "Añadir icono al escritorio lateral"
                        },
                        tint = if (inDesktop) Color(0xFFFF6B6B) else BB10Colors.StatusGreen,
                        onClick = {
                            val key = menuTarget.entryKey
                            selectedMenuEntry = null
                            if (inDesktop) {
                                onRemoveShortcutFromDesktop(key)
                            } else {
                                onAddShortcutToDesktop(key)
                            }
                        }
                    )

                    if (menuTarget !is Z30GridEntry.Folder) {
                        BB10Divider(color = palette.divider)
                        DrawerMenuActionRow(
                            icon = Icons.Filled.PushPin,
                            label = "Añadir a Ventanas Activas",
                            onClick = {
                                selectedMenuEntry = null
                                when (menuTarget) {
                                    is Z30GridEntry.BuiltIn -> onPinBuiltInToFrames(menuTarget.appId)
                                    is Z30GridEntry.External -> onPinExternalToFrames(menuTarget.app)
                                    is Z30GridEntry.Folder -> Unit
                                }
                            }
                        )
                    }

                    if (menuTarget is Z30GridEntry.External) {
                        BB10Divider(color = palette.divider)
                        DrawerMenuActionRow(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            label = "Abrir en modo ventana flotante",
                            onClick = {
                                selectedMenuEntry = null
                                onPinExternalToFrames(menuTarget.app)
                                DefaultLauncherHelper.launchPackageFreeformWindow(
                                    context = context,
                                    packageName = menuTarget.app.packageName,
                                    activityName = menuTarget.app.activityName
                                )
                            }
                        )
                        BB10Divider(color = palette.divider)
                        DrawerMenuActionRow(
                            icon = Icons.Filled.Info,
                            label = "Información del sistema",
                            onClick = {
                                selectedMenuEntry = null
                                runCatching {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${menuTarget.app.packageName}")
                                    ).apply {
                                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerExternalAppTile(
    app: InstalledDeviceApp,
    iconSize: Dp,
    usePlayBookSkin: Boolean,
    isOnDesktop: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val playBookSkin = remember(app.packageName, app.label, usePlayBookSkin) {
        if (usePlayBookSkin) resolveNativePlayBookSkin(app.packageName, app.label) else null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            if (playBookSkin != null) {
                PlayBookNativeIcon(iconId = playBookSkin, size = iconSize)
            } else if (app.icon != null) {
                Image(
                    bitmap = app.icon!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val brand = Color(app.brandColorArgb)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(iconSize * 0.22f))
                        .background(Brush.verticalGradient(listOf(brand, brand.copy(alpha = 0.72f))))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(iconSize * 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(app.label.take(1).uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            if (!isOnDesktop) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD1C2430))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Retirada del escritorio lateral",
                        tint = PlayBookColors.PlayBookCyan,
                        modifier = Modifier.size(9.5.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = app.label,
            style = DrawerAppLabelStyle,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerMenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = PlayBookColors.PlayBookCyan,
    onClick: () -> Unit
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = label, color = palette.inkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Smoked-Glass Multi-App Shortcut Picker Modal for the Side-Swiping Customizable Desktop:
 * Lets the user check/uncheck ANY PlayBook, Samsung, or Android app to place or remove its
 * shortcut icon on the horizontal Desktop pages without ever uninstalling the app!
 */
@Composable
internal fun Z30DesktopIconPickerDialog(
    allEntries: List<Z30GridEntry>,
    desktopShortcutKeySet: Set<String>,
    onToggleShortcut: (String) -> Unit,
    onRestoreAllShortcuts: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = BB10ThemeState.palette
    var filterQuery by remember { mutableStateOf("") }

    val filtered = remember(allEntries, filterQuery, desktopShortcutKeySet) {
        val q = filterQuery.trim().lowercase()
        val base = if (q.isEmpty()) allEntries
        else allEntries.filter { it.displayTitle().lowercase().contains(q) }
        // Put removed apps first so re-adding a removed icon takes 1 instant tap!
        base.sortedBy { it.entryKey in desktopShortcutKeySet }
    }
    val removedCount = (allEntries.size - desktopShortcutKeySet.size).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val dlgShape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(540.dp)
                .clip(dlgShape)
                .background(palette.surface)
                .border(1.2.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.7f), dlgShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd)))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Configurar Iconos del Escritorio",
                        color = palette.inkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (removedCount > 0) {
                            "$removedCount iconos retirados (arriba) • Marca o quita a tu gusto"
                        } else {
                            "Todas las apps visibles en el escritorio lateral • Quita o añade a tu gusto"
                        },
                        color = PlayBookColors.PlayBookCyan,
                        fontSize = 11.sp
                    )
                }
                if (removedCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x552ECC71))
                            .border(0.9.dp, BB10Colors.StatusGreen, RoundedCornerShape(6.dp))
                            .clickable(onClick = onRestoreAllShortcuts)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Mostrar todas", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PlayBookColors.PlayBookCyan)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("LISTO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // Search box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x33000000))
                    .border(0.9.dp, palette.divider, RoundedCornerShape(7.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = PlayBookColors.PlayBookCyan, modifier = Modifier.size(15.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (filterQuery.isEmpty()) {
                        Text("Buscar aplicación para añadir o quitar...", fontSize = 12.sp, color = palette.inkSecondary)
                    }
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.inkPrimary, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(PlayBookColors.PlayBookCyan),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filterQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Limpiar",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(15.dp).clickable { filterQuery = "" }
                    )
                }
            }

            BB10Divider(color = palette.divider)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(
                    items = filtered,
                    key = { it.entryKey }
                ) { entry ->
                    val checked = entry.entryKey in desktopShortcutKeySet
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleShortcut(entry.entryKey) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (entry) {
                            is Z30GridEntry.BuiltIn -> BB10IconTile(appId = entry.appId, size = 36.dp)
                            is Z30GridEntry.Folder -> PlayBookSmokedGlassFolderIcon(apps = entry.apps, size = 36.dp)
                            is Z30GridEntry.External -> {
                                if (entry.app.icon != null) {
                                    Image(
                                        bitmap = entry.app.icon!!,
                                        contentDescription = entry.app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(36.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(entry.app.brandColorArgb)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(entry.app.label.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayTitle(),
                                color = palette.inkPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (entry) {
                                    is Z30GridEntry.BuiltIn -> "PlayBook Nativa"
                                    is Z30GridEntry.Folder -> "Carpeta PlayBook"
                                    is Z30GridEntry.External -> if (entry.app.isSamsung) "Samsung Galaxy" else "Android"
                                },
                                color = palette.inkSecondary,
                                fontSize = 10.5.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (checked) Color(0x332ECC71) else Color(0x280088C6)
                                )
                                .border(
                                    1.dp,
                                    if (checked) BB10Colors.StatusGreen else PlayBookColors.PlayBookCyan,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (checked) "✓ En escritorio" else "+ Añadir",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (checked) BB10Colors.StatusGreen else PlayBookColors.PlayBookCyan
                            )
                        }
                    }
                    BB10Divider(color = palette.divider.copy(alpha = 0.45f))
                }
            }
        }
    }
}

private val DrawerAppLabelStyle = TextStyle(
    fontSize = 11.8.sp,
    fontWeight = FontWeight.SemiBold,
    color = Color.White,
    lineHeight = 13.2.sp,
    shadow = androidx.compose.ui.graphics.Shadow(
        color = Color(0xE6000000),
        offset = Offset(0f, 1.2f),
        blurRadius = 1.6f
    )
)
