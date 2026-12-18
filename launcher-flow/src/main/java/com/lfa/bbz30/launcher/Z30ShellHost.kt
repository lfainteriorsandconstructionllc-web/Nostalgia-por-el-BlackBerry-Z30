package com.lfa.bbz30.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledAppsStore
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import com.lfa.bbz30.designsystem.Z30ActiveFrame
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.Z30LaunchOrigin
import com.lfa.bbz30.designsystem.Z30StockWallpaper
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.absoluteValue

private const val PAGE_DISCOVER = 0
private const val PAGE_HUB = 1
private const val PAGE_ACTIVE_FRAMES = 2
private const val PAGE_APP_GRID_START = 3

private const val MAX_ACTIVE_FRAMES = 12
private const val HUB_PEEK_OPEN_THRESHOLD = 0.33f
private const val MINIMIZE_RELEASE_THRESHOLD = 0.20f
private const val MINIMIZE_FLING_VELOCITY_PX = -650f
private const val PEEK_FLING_VELOCITY_PX = 650f
private const val QUICK_SETTINGS_OPEN_THRESHOLD = 0.24f
private const val QUICK_SETTINGS_FLING_PX = 550f

private const val FRAMES_PREFS_NAME = "z30_active_frames_store"
private const val KEY_FRAMES_JSON = "playbook_active_frames_v3"
private const val KEY_SEEDED_DEVICE_WINDOWS = "seeded_android_samsung_windows_v1"
private const val KEY_REMOVED_DESKTOP_KEYS = "removed_side_desktop_keys_v2"
private const val KEY_CUSTOM_DESKTOP_ORDER = "custom_side_desktop_order_v2"

/**
 * Spatial target offset for each 2×2 Active Frame card slot (`0=Top-Left`, `1=Top-Right`, `2=Bottom-Left`, `3=Bottom-Right`),
 * giving authentic BB10 Cascades spatial window open/close morphing directly from/into the card's 2×2 grid position!
 */
private fun slotTargetOffsets(slotIndex: Int, widthPx: Float, heightPx: Float): Pair<Float, Float> {
    val dx = widthPx * 0.235f
    val dy = heightPx * 0.175f
    return when (slotIndex.coerceIn(0, 3)) {
        0 -> -dx to -dy
        1 -> dx to -dy
        2 -> -dx to (dy * 0.65f)
        else -> dx to (dy * 0.65f)
    }
}

@Composable
fun Z30ShellHost(
    initialApp: Z30AppId? = null,
    homeGestureNonce: Int = 0,
    externalReturnNonce: Int = 0,
    unreadHubCount: Int = 3,
    liveAppSnippets: Map<String, Pair<String, String>> = emptyMap(),
    hubContent: @Composable (isPeek: Boolean, onClose: (() -> Unit)?) -> Unit,
    quickSettingsContent: @Composable (onDismiss: () -> Unit, onOpenApp: (Z30AppId) -> Unit) -> Unit,
    appContent: @Composable (appId: Z30AppId, onMinimize: () -> Unit, onSwitchApp: (Z30AppId) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val localView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val deviceApps by InstalledAppsStore.apps.collectAsState()
    var isDefaultLauncher by remember {
        mutableStateOf(DefaultLauncherHelper.isDefaultHomeLauncher(context))
    }

    LaunchedEffect(Unit) {
        InstalledAppsStore.loadIfNeeded(context)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
    val viewportWidthDp = maxWidth
    val viewportHeightDp = maxHeight
    val gridMetrics = remember(viewportWidthDp, viewportHeightDp) {
        computeDenseGridMetrics(viewportWidthDp = viewportWidthDp, viewportHeightDp = viewportHeightDp)
    }

    // Complete fixed catalog for the Bottom Slide-Up Vertical All-Apps Drawer (ALL apps live here permanently!)
    val allCatalogEntries = remember(deviceApps) {
        val officesApps = Z30AppId.entries.filter { it.inOfficesFolder }
        buildList {
            Z30AppId.entries.forEach { appId ->
                add(Z30GridEntry.BuiltIn(appId))
                if (appId == Z30AppId.BLACKBERRY_WORLD && officesApps.isNotEmpty()) {
                    add(Z30GridEntry.Folder(title = "OFFICES", apps = officesApps))
                }
            }
            deviceApps.forEach { add(Z30GridEntry.External(it)) }
        }
    }
    val allEntriesByKey = remember(allCatalogEntries) {
        allCatalogEntries.associateBy { it.entryKey }
    }
    val pkgFallbackMap = remember(allCatalogEntries) {
        allCatalogEntries.filterIsInstance<Z30GridEntry.External>()
            .associateBy { it.app.packageName }
    }

    // Customizable Side-Swiping Desktop Pages (next to Ventanas Activas!):
    // - By default ALL apps appear across all horizontal pages (1/14, 2/14, 3/14... so side-swiping glides through every page!).
    // - Users can freely remove any icon (`removedDesktopKeys`) without uninstalling, re-add any removed icon, or reorder icons (`customDesktopOrderKeys`)!
    val removedDesktopKeys = remember {
        mutableStateListOf<String>().apply {
            addAll(loadPersistedStringList(context, KEY_REMOVED_DESKTOP_KEYS))
        }
    }
    val customDesktopOrderKeys = remember {
        mutableStateListOf<String>().apply {
            addAll(loadPersistedStringList(context, KEY_CUSTOM_DESKTOP_ORDER))
        }
    }
    var isDesktopEditMode by remember { mutableStateOf(false) }
    var isDesktopPickerOpen by remember { mutableStateOf(false) }

    fun saveDesktopConfig() {
        persistStringList(context, KEY_REMOVED_DESKTOP_KEYS, removedDesktopKeys)
        persistStringList(context, KEY_CUSTOM_DESKTOP_ORDER, customDesktopOrderKeys)
    }

    // Memoized via `derivedStateOf` / `remember` so horizontal 120Hz page swipes do ZERO list allocations or recompositions!
    val resolvedDesktopEntries by remember(allCatalogEntries, allEntriesByKey, pkgFallbackMap) {
        derivedStateOf {
            val removedSet = removedDesktopKeys.toHashSet()
            buildList {
                val addedSet = HashSet<String>(allCatalogEntries.size + 8)
                for (key in customDesktopOrderKeys) {
                    if (key in removedSet || !addedSet.add(key)) continue
                    val resolved = allEntriesByKey[key] ?: if (key.startsWith("ext_")) {
                        val rest = key.removePrefix("ext_")
                        pkgFallbackMap.entries.firstOrNull { rest.startsWith("${it.key}_") }?.value
                    } else {
                        null
                    }
                    if (resolved != null) {
                        addedSet.add(resolved.entryKey)
                        add(resolved)
                    }
                }
                for (entry in allCatalogEntries) {
                    if (entry.entryKey !in removedSet && addedSet.add(entry.entryKey)) {
                        add(entry)
                    }
                }
            }
        }
    }

    val desktopShortcutKeySet by remember(allCatalogEntries, allEntriesByKey, pkgFallbackMap) {
        derivedStateOf {
            resolvedDesktopEntries.mapTo(HashSet(resolvedDesktopEntries.size + 4)) { it.entryKey }
        }
    }

    val appGridPages by remember(allCatalogEntries, allEntriesByKey, pkgFallbackMap, gridMetrics.appsPerPage) {
        derivedStateOf {
            if (resolvedDesktopEntries.isEmpty()) {
                listOf(emptyList())
            } else {
                resolvedDesktopEntries.chunked(gridMetrics.appsPerPage)
            }
        }
    }

    val totalPages = PAGE_APP_GRID_START + appGridPages.size
    val pagerState = rememberPagerState(
        initialPage = PAGE_ACTIVE_FRAMES,
        pageCount = { totalPages }
    )

    fun ensureCustomOrderInitialized(): MutableList<String> {
        val currentVisibleKeys = resolvedDesktopEntries.map { it.entryKey }
        customDesktopOrderKeys.clear()
        customDesktopOrderKeys.addAll(currentVisibleKeys)
        return customDesktopOrderKeys
    }

    fun addShortcutToDesktop(entryKey: String) {
        val wasRemoved = removedDesktopKeys.remove(entryKey)
        if (entryKey !in desktopShortcutKeySet || wasRemoved) {
            val order = ensureCustomOrderInitialized()
            order.remove(entryKey)
            val currentDesktopPageIdx = (pagerState.currentPage - PAGE_APP_GRID_START).coerceAtLeast(0)
            val insertPos = (currentDesktopPageIdx * gridMetrics.appsPerPage).coerceIn(0, order.size)
            order.add(insertPos, entryKey)
            saveDesktopConfig()
        }
    }

    fun removeShortcutFromDesktop(entryKey: String) {
        if (entryKey !in removedDesktopKeys) {
            removedDesktopKeys.add(entryKey)
            saveDesktopConfig()
        }
    }

    fun toggleShortcutOnDesktop(entryKey: String) {
        if (entryKey in desktopShortcutKeySet) {
            removeShortcutFromDesktop(entryKey)
        } else {
            addShortcutToDesktop(entryKey)
        }
    }

    fun moveDesktopShortcut(entryKey: String, delta: Int) {
        val order = ensureCustomOrderInitialized()
        val idx = order.indexOf(entryKey)
        if (idx >= 0) {
            val targetIdx = (idx + delta).coerceIn(0, order.lastIndex)
            if (targetIdx != idx) {
                order.removeAt(idx)
                order.add(targetIdx, entryKey)
                saveDesktopConfig()
            }
        }
    }

    fun moveDesktopShortcutToStart(entryKey: String) {
        val order = ensureCustomOrderInitialized()
        val idx = order.indexOf(entryKey)
        if (idx > 0) {
            order.removeAt(idx)
            order.add(0, entryKey)
            saveDesktopConfig()
        }
    }

    fun restoreDefaultDesktopShortcuts() {
        removedDesktopKeys.clear()
        customDesktopOrderKeys.clear()
        saveDesktopConfig()
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultLauncher = DefaultLauncherHelper.isDefaultHomeLauncher(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeFrames = remember {
        mutableStateListOf<Z30ActiveFrame>().apply {
            addAll(loadPersistedFrames(context))
        }
    }

    fun saveFrames() {
        persistFrames(context, activeFrames)
    }

    // Ensure Samsung & Android device apps also appear in Active Frames as live open windows out of the box!
    LaunchedEffect(deviceApps) {
        if (deviceApps.isNotEmpty()) {
            val sp = context.applicationContext.getSharedPreferences(FRAMES_PREFS_NAME, Context.MODE_PRIVATE)
            val alreadySeeded = sp.getBoolean(KEY_SEEDED_DEVICE_WINDOWS, false)
            if (!alreadySeeded) {
                sp.edit().putBoolean(KEY_SEEDED_DEVICE_WINDOWS, true).apply()
                val preferredFirst = deviceApps.firstOrNull {
                    it.packageName.contains("whatsapp", ignoreCase = true) ||
                        it.packageName.contains("telegram", ignoreCase = true) ||
                        it.packageName.contains("messaging", ignoreCase = true)
                }
                val preferredSamsung = deviceApps.firstOrNull {
                    (it.isSamsung && (it.packageName.contains("settings", ignoreCase = true) ||
                        it.packageName.contains("gallery", ignoreCase = true) ||
                        it.packageName.contains("galaxyapps", ignoreCase = true) ||
                        it.packageName.contains("sbrowser", ignoreCase = true))) ||
                        it.packageName == "com.android.settings"
                }
                val candidates = listOfNotNull(preferredFirst, preferredSamsung).distinctBy { it.packageName }
                var insertAt = 2.coerceAtMost(activeFrames.size)
                candidates.forEach { app ->
                    val frame = createExternalLiveFrame(app)
                    if (activeFrames.none { it.frameKey == frame.frameKey }) {
                        activeFrames.add(insertAt.coerceAtMost(activeFrames.size), frame)
                        insertAt++
                    }
                }
                while (activeFrames.size > MAX_ACTIVE_FRAMES) {
                    activeFrames.removeAt(activeFrames.lastIndex)
                }
                saveFrames()
            }
        }
    }

    var activeApp by remember { mutableStateOf(initialApp) }
    var activeLaunchOrigin by remember { mutableStateOf(Z30LaunchOrigin()) }
    var isSearchOpen by remember { mutableStateOf(false) }

    var containerWidthPx by remember { mutableFloatStateOf(1080f) }
    var containerHeightPx by remember { mutableFloatStateOf(1920f) }

    // iPhone / iOS Frontal Spring Zoom + 2D Finger-Tracking Home Indicator Gesture States
    var isDraggingWindow by remember { mutableStateOf(false) }
    var dragMinimizeFraction by remember { mutableFloatStateOf(0f) }
    var dragFingerDx by remember { mutableFloatStateOf(0f) }
    var dragFingerUpPx by remember { mutableFloatStateOf(0f) }
    val minimizeAnim = remember { Animatable(0f) }

    // External Android / Samsung App Frontal iPhone Return Settle Animation State
    var lastLaunchedExternalFrameKey by remember { mutableStateOf<String?>(null) }
    var pendingExternalReturn by remember { mutableStateOf(false) }
    val externalReturnAnim = remember { Animatable(0f) }

    var isDraggingPeek by remember { mutableStateOf(false) }
    var dragPeekFraction by remember { mutableFloatStateOf(0f) }
    val peekAnim = remember { Animatable(0f) }

    var isDraggingQuickSettings by remember { mutableStateOf(false) }
    var dragQuickSettingsFraction by remember { mutableFloatStateOf(0f) }
    val quickSettingsAnim = remember { Animatable(0f) }

    // PlayBook 1:1 Bottom-Edge Slide-Up Vertical Applications Drawer state (up to open, same gesture down to close!)
    var isDraggingAppTray by remember { mutableStateOf(false) }
    var wasTrayOpenAtDragStart by remember { mutableStateOf(false) }
    var dragAppTrayFraction by remember { mutableFloatStateOf(0f) }
    val appTrayAnim = remember { Animatable(0f) }

    // Zero-Recomposition Continuous State Readers (read ONLY inside `graphicsLayer` / `drawBehind` / `drawWithContent`!)
    fun readMinimize(): Float = if (isDraggingWindow) dragMinimizeFraction else minimizeAnim.value
    fun readPeek(): Float = if (isDraggingPeek) dragPeekFraction else peekAnim.value
    fun readQuickSettings(): Float = if (isDraggingQuickSettings) dragQuickSettingsFraction else quickSettingsAnim.value
    fun readAppTray(): Float = if (isDraggingAppTray) dragAppTrayFraction else appTrayAnim.value

    val isQuickSettingsVisible by remember {
        derivedStateOf { (if (isDraggingQuickSettings) dragQuickSettingsFraction else quickSettingsAnim.value) > 0.005f }
    }
    val isAppTrayVisible by remember {
        derivedStateOf { (if (isDraggingAppTray) dragAppTrayFraction else appTrayAnim.value) > 0.005f }
    }
    val isPeekVisible by remember {
        derivedStateOf { (if (isDraggingPeek) dragPeekFraction else peekAnim.value) > 0.005f }
    }
    val isPeekPastThreshold by remember {
        derivedStateOf { (if (isDraggingPeek) dragPeekFraction else peekAnim.value) >= HUB_PEEK_OPEN_THRESHOLD }
    }
    val isStatusBarVisibleInApp by remember {
        derivedStateOf { (if (isDraggingWindow) dragMinimizeFraction else minimizeAnim.value) < 0.28f }
    }

    fun closeAppTray() {
        isDraggingAppTray = false
        coroutineScope.launch {
            appTrayAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 560f)
            )
        }
    }

    fun openAppTray() {
        isDraggingAppTray = false
        coroutineScope.launch {
            appTrayAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 520f)
            )
        }
    }

    fun onAppTrayPullUpDelta(upDeltaPx: Float) {
        if (!isDraggingAppTray) {
            wasTrayOpenAtDragStart = appTrayAnim.value >= 0.85f
            dragAppTrayFraction = appTrayAnim.value
            isDraggingAppTray = true
        }
        val travel = (containerHeightPx * 0.44f).coerceAtLeast(240f)
        dragAppTrayFraction = (dragAppTrayFraction + (upDeltaPx / travel)).coerceIn(0f, 1f)
    }

    fun onAppTrayPullUpEnd(velocityY: Float) {
        val current = if (isDraggingAppTray) dragAppTrayFraction else appTrayAnim.value
        val startedOpen = wasTrayOpenAtDragStart
        isDraggingAppTray = false
        coroutineScope.launch {
            appTrayAnim.snapTo(current)
            val shouldOpen = if (startedOpen) {
                // Started open -> close cleanly as soon as user drags down >=18% or flicks downward!
                !(current <= 0.82f || velocityY >= 400f)
            } else {
                // Started closed -> open cleanly as soon as user drags up >=20% or flicks upward!
                current >= 0.20f || velocityY <= -450f
            }
            appTrayAnim.animateTo(
                targetValue = if (shouldOpen) 1f else 0f,
                initialVelocity = (-velocityY / (containerHeightPx * 0.5f)).coerceIn(-6f, 6f),
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 540f)
            )
        }
    }

    fun closeQuickSettings() {
        isDraggingQuickSettings = false
        coroutineScope.launch {
            quickSettingsAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = 580f
                )
            )
        }
    }

    fun openQuickSettings() {
        isDraggingQuickSettings = false
        coroutineScope.launch {
            quickSettingsAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 520f
                )
            )
        }
    }

    fun onQuickSettingsPullDelta(deltaPx: Float) {
        val start = if (isDraggingQuickSettings) dragQuickSettingsFraction else quickSettingsAnim.value
        isDraggingQuickSettings = true
        val travel = (containerHeightPx * 0.42f).coerceAtLeast(240f)
        dragQuickSettingsFraction = (start + (deltaPx / travel)).coerceIn(0f, 1f)
    }

    fun onQuickSettingsPullEnd(velocityY: Float) {
        val current = if (isDraggingQuickSettings) dragQuickSettingsFraction else quickSettingsAnim.value
        isDraggingQuickSettings = false
        coroutineScope.launch {
            quickSettingsAnim.snapTo(current)
            val shouldOpen = current >= QUICK_SETTINGS_OPEN_THRESHOLD || velocityY >= QUICK_SETTINGS_FLING_PX
            quickSettingsAnim.animateTo(
                targetValue = if (shouldOpen) 1f else 0f,
                initialVelocity = velocityY / (containerHeightPx * 0.5f),
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 540f
                )
            )
        }
    }

    fun promoteToActiveFrames(appId: Z30AppId): Int {
        if (appId == Z30AppId.HUB) return 0
        val existingIdx = activeFrames.indexOfFirst { !it.isExternalApp && it.appId == appId }
        if (existingIdx >= 0) {
            val frame = activeFrames.removeAt(existingIdx)
            activeFrames.add(0, frame)
        } else {
            activeFrames.add(0, createLiveFrameFor(appId, unreadHubCount))
            while (activeFrames.size > MAX_ACTIVE_FRAMES) {
                activeFrames.removeAt(activeFrames.lastIndex)
            }
        }
        saveFrames()
        return 0
    }

    fun promoteExternalToActiveFrames(app: InstalledDeviceApp) {
        val newFrame = createExternalLiveFrame(app)
        val existingIdx = activeFrames.indexOfFirst { it.frameKey == newFrame.frameKey }
        if (existingIdx >= 0) {
            activeFrames.removeAt(existingIdx)
        }
        activeFrames.add(0, newFrame)
        while (activeFrames.size > MAX_ACTIVE_FRAMES) {
            activeFrames.removeAt(activeFrames.lastIndex)
        }
        saveFrames()
    }

    fun launchExternalAppWithFrame(
        app: InstalledDeviceApp,
        origin: Z30LaunchOrigin = Z30LaunchOrigin()
    ) {
        localView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        isSearchOpen = false
        closeQuickSettings()
        closeAppTray()
        val extFrame = createExternalLiveFrame(app)
        lastLaunchedExternalFrameKey = extFrame.frameKey
        pendingExternalReturn = true
        promoteExternalToActiveFrames(app)
        DefaultLauncherHelper.launchPackage(
            context = context,
            packageName = app.packageName,
            activityName = app.activityName,
            origin = origin
        )
    }

    // When returning from any external Android/Samsung app, play a silky frontal iPhone Home settle!
    LaunchedEffect(externalReturnNonce) {
        if (externalReturnNonce > 0 && pendingExternalReturn) {
            pendingExternalReturn = false
            externalReturnAnim.snapTo(1f)
            externalReturnAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
            )
        }
    }

    LaunchedEffect(initialApp) {
        if (initialApp != null) {
            promoteToActiveFrames(initialApp)
            activeLaunchOrigin = Z30LaunchOrigin()
            activeApp = initialApp
        }
    }

    fun openApp(appId: Z30AppId, origin: Z30LaunchOrigin = Z30LaunchOrigin()) {
        localView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        closeQuickSettings()
        closeAppTray()
        isSearchOpen = false
        if (appId == Z30AppId.HUB) {
            activeApp?.let { promoteToActiveFrames(it) }
            coroutineScope.launch {
                isDraggingPeek = false
                isDraggingWindow = false
                peekAnim.snapTo(0f)
                minimizeAnim.snapTo(0f)
                activeApp = null
                pagerState.animateScrollToPage(
                    page = PAGE_HUB,
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 460f)
                )
            }
        } else {
            activeLaunchOrigin = origin
            promoteToActiveFrames(appId)
            coroutineScope.launch {
                isDraggingPeek = false
                isDraggingWindow = false
                dragFingerDx = 0f
                dragFingerUpPx = 0f
                peekAnim.snapTo(0f)
                // 1. Pre-mount app at 100% minimized center front (`minimizeAnim = 1f`) and wait 2 GPU frames
                //    so first composition + RenderNode texture upload complete BEFORE frame 0 — zero abrupt jump!
                minimizeAnim.snapTo(1f)
                activeApp = appId
                withFrameNanos { }
                withFrameNanos { }
                // 2. Slow, silky, organic iPhone S-curve frontal zoom (`scale 0.12 -> 1.00`, gentle start from rest!)
                minimizeAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 480,
                        easing = CubicBezierEasing(0.32f, 0.04f, 0.14f, 1.0f)
                    )
                )
            }
        }
    }

    fun minimizeActiveApp(initialVelocity: Float = 0f) {
        val current = activeApp ?: return
        localView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        promoteToActiveFrames(current)
        coroutineScope.launch {
            if (pagerState.currentPage != PAGE_ACTIVE_FRAMES) {
                pagerState.scrollToPage(PAGE_ACTIVE_FRAMES)
            }
            isDraggingPeek = false
            dragFingerDx = 0f
            dragFingerUpPx = 0f
            peekAnim.snapTo(0f)
            // Slow, silky, organic iPhone window shrink (`scale 1.00 -> 0.12`, visibly shrinking as a rounded window!)
            minimizeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 460,
                    easing = CubicBezierEasing(0.32f, 0.04f, 0.16f, 1.0f)
                )
            )
            activeApp = null
            minimizeAnim.snapTo(0f)
        }
    }

    fun closeFrame(frameKey: String) {
        activeFrames.removeAll { it.frameKey == frameKey }
        saveFrames()
    }

    fun restoreDefaultFrames() {
        activeFrames.clear()
        activeFrames.addAll(defaultZ30ActiveFrames())
        saveFrames()
    }

    fun launchCameraOrMedia() {
        val launchedCamera = runCatching {
            val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (camIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(camIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launchedCamera) {
            openApp(Z30AppId.VIDEO_CAMERA)
        }
    }

    LaunchedEffect(homeGestureNonce) {
        if (homeGestureNonce > 0) {
            if (pendingExternalReturn) {
                // Returning Home from an external Android/Samsung app: stay on the exact page it was launched from!
                return@LaunchedEffect
            }
            when {
                isQuickSettingsVisible -> closeQuickSettings()
                isDesktopPickerOpen -> isDesktopPickerOpen = false
                isDesktopEditMode -> isDesktopEditMode = false
                isSearchOpen -> isSearchOpen = false
                activeApp != null -> minimizeActiveApp()
                isAppTrayVisible -> closeAppTray()
                pagerState.currentPage != PAGE_ACTIVE_FRAMES -> {
                    pagerState.animateScrollToPage(
                        page = PAGE_ACTIVE_FRAMES,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 480f)
                    )
                }
                else -> Unit
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            isQuickSettingsVisible -> closeQuickSettings()
            isDesktopPickerOpen -> isDesktopPickerOpen = false
            isDesktopEditMode -> isDesktopEditMode = false
            isSearchOpen -> isSearchOpen = false
            activeApp != null -> minimizeActiveApp()
            isAppTrayVisible -> closeAppTray()
            pagerState.currentPage != PAGE_ACTIVE_FRAMES -> {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(
                        page = PAGE_ACTIVE_FRAMES,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 480f)
                    )
                }
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
            .onSizeChanged { size ->
                containerWidthPx = size.width.toFloat().coerceAtLeast(1f)
                containerHeightPx = size.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        // Layer 1: GPU-Cached PlayBook Wallpaper with zero-recomposition deferred parallax lambda!
        Z30StockWallpaper(
            parallaxProvider = {
                val denom = (totalPages - 1).coerceAtLeast(1).toFloat()
                ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / denom).coerceIn(0f, 1f)
            }
        )

        // Layer 2: Multi-Page Launcher HorizontalPager with iPhone Home-Screen Depth Recession (`graphicsLayer` only!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val appOpenDepth = if (activeApp != null) (1f - readMinimize()).coerceIn(0f, 1f) else 0f
                    val extReturnDepth = externalReturnAnim.value.coerceIn(0f, 1f)
                    val depth = maxOf(appOpenDepth, extReturnDepth * 0.72f)
                    if (depth > 0.001f) {
                        val s = 1f - (0.115f * depth)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - (0.30f * depth)).coerceIn(0.64f, 1f)
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapAnimationSpec = spring(dampingRatio = 0.92f, stiffness = 340f)
                ),
                key = { it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Butter-smooth 120Hz GPU page-transition interpolation (zero recomposition!)
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                .absoluteValue
                                .coerceIn(0f, 1f)
                            val scale = 1f - (0.032f * pageOffset)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (0.14f * pageOffset)
                        }
                ) {
                when {
                    page == PAGE_DISCOVER -> {
                        Z30GoogleDiscoverPage(
                            deviceApps = deviceApps,
                            onLaunchExternalApp = { app -> launchExternalAppWithFrame(app) },
                            onPullQuickSettingsDelta = ::onQuickSettingsPullDelta,
                            onPullQuickSettingsEnd = ::onQuickSettingsPullEnd,
                            onOpenQuickSettings = ::openQuickSettings
                        )
                    }

                    page == PAGE_HUB -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Z30PullDownStatusBar(
                                darkText = false,
                                onPullDelta = ::onQuickSettingsPullDelta,
                                onPullEnd = ::onQuickSettingsPullEnd,
                                onTap = ::openQuickSettings
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                hubContent(false, null)
                            }
                        }
                    }

                    page == PAGE_ACTIVE_FRAMES -> {
                        Z30ActiveFramesPage(
                            activeFrames = activeFrames,
                            deviceApps = deviceApps,
                            liveAppSnippets = liveAppSnippets,
                            returningFrameKey = lastLaunchedExternalFrameKey,
                            returnProgressProvider = { externalReturnAnim.value },
                            onOpenFrame = { frame, cardOrigin ->
                                if (frame.isExternalApp && frame.externalPackageName != null) {
                                    localView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    lastLaunchedExternalFrameKey = frame.frameKey
                                    pendingExternalReturn = true
                                    DefaultLauncherHelper.launchPackage(
                                        context = context,
                                        packageName = frame.externalPackageName!!,
                                        activityName = frame.externalActivityName,
                                        origin = cardOrigin
                                    )
                                } else {
                                    openApp(frame.appId, origin = cardOrigin)
                                }
                            },
                            onOpenExternalFloating = { frame ->
                                val pkg = frame.externalPackageName
                                if (!pkg.isNullOrBlank()) {
                                    DefaultLauncherHelper.launchPackageFreeformWindow(
                                        context = context,
                                        packageName = pkg,
                                        activityName = frame.externalActivityName
                                    )
                                }
                            },
                            onCloseFrame = ::closeFrame,
                            onClearAllFrames = {
                                activeFrames.clear()
                                saveFrames()
                            },
                            onRestoreDefaults = ::restoreDefaultFrames,
                            onPullQuickSettingsDelta = ::onQuickSettingsPullDelta,
                            onPullQuickSettingsEnd = ::onQuickSettingsPullEnd,
                            onOpenQuickSettings = ::openQuickSettings
                        )
                    }

                    else -> {
                        val gridIdx = (page - PAGE_APP_GRID_START).coerceIn(0, appGridPages.lastIndex)
                        Z30AppGridPage(
                            pageEntries = appGridPages[gridIdx],
                            gridColumns = gridMetrics.columns,
                            gridRows = gridMetrics.rows,
                            iconSize = gridMetrics.iconSize,
                            pageNumber = gridIdx + 1,
                            totalGridPages = appGridPages.size,
                            unreadHubCount = unreadHubCount,
                            isDefaultLauncher = isDefaultLauncher,
                            isDesktopEditMode = isDesktopEditMode,
                            onToggleDesktopEditMode = {
                                localView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                isDesktopEditMode = !isDesktopEditMode
                            },
                            onOpenAddIconsPicker = { isDesktopPickerOpen = true },
                            onRemoveFromDesktop = ::removeShortcutFromDesktop,
                            onMoveDesktopShortcut = ::moveDesktopShortcut,
                            onMoveDesktopShortcutToStart = ::moveDesktopShortcutToStart,
                            onRestoreDefaultDesktop = ::restoreDefaultDesktopShortcuts,
                            onRefreshDefaultStatus = {
                                isDefaultLauncher = DefaultLauncherHelper.isDefaultHomeLauncher(context)
                            },
                            onOpenBuiltInApp = ::openApp,
                            onLaunchExternalApp = ::launchExternalAppWithFrame,
                            onPinBuiltInToFrames = { appId ->
                                promoteToActiveFrames(appId)
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(PAGE_ACTIVE_FRAMES)
                                }
                            },
                            onPinExternalToFrames = { app ->
                                promoteExternalToActiveFrames(app)
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(PAGE_ACTIVE_FRAMES)
                                }
                            },
                            onPullQuickSettingsDelta = ::onQuickSettingsPullDelta,
                            onPullQuickSettingsEnd = ::onQuickSettingsPullEnd,
                            onOpenQuickSettings = ::openQuickSettings
                        )
                    }
                }
                }
            }

            // Authentic Z30 Page Indicator Strip: G | ✉* | ⌂ | • • • (recomposed ONLY when integer currentPage changes!)
            val settledCurrentPage by remember { derivedStateOf { pagerState.currentPage } }
            Z30PageIndicatorStrip(
                currentPage = settledCurrentPage,
                appGridPageCount = appGridPages.size,
                unreadHubCount = unreadHubCount,
                onSelectPage = { target ->
                    localView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    isSearchOpen = false
                    closeAppTray()
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = target.coerceIn(0, totalPages - 1),
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 440f)
                        )
                    }
                }
            )

            // PlayBook Smoked-Glass Dock + Bottom-Edge Slide-Up Tab
            Z30PersistentDock(
                isSearchOpen = isSearchOpen,
                isAppTrayOpen = isAppTrayVisible,
                onOpenPhone = {
                    val dockPhoneOrigin = Z30LaunchOrigin(
                        leftPx = (containerWidthPx * 0.12f).toInt(),
                        topPx = (containerHeightPx - 120f).toInt().coerceAtLeast(0),
                        widthPx = 120,
                        heightPx = 100
                    )
                    openApp(Z30AppId.PHONE, origin = dockPhoneOrigin)
                },
                onToggleSearch = {
                    localView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    isSearchOpen = !isSearchOpen
                },
                onOpenCameraOrMedia = ::launchCameraOrMedia,
                onPullUpTrayDelta = ::onAppTrayPullUpDelta,
                onPullUpTrayEnd = ::onAppTrayPullUpEnd,
                onToggleAppTray = {
                    localView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (isAppTrayVisible) closeAppTray() else openAppTray()
                }
            )
        }

        // Layer 2.5: PlayBook 1:1 Bottom-Edge Slide-Up Vertical-Only All-Apps Drawer (up to open, down anywhere to close!)
        if (isAppTrayVisible && activeApp == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 67.dp)
                    .graphicsLayer {
                        val tray = readAppTray().coerceIn(0f, 1f)
                        translationY = containerHeightPx * (1f - tray)
                        alpha = (tray * 1.35f).coerceIn(0f, 1f)
                    }
                    .background(Color(0xE00A0E16))
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                onAppTrayPullUpEnd(vy)
                            },
                            onDragCancel = { onAppTrayPullUpEnd(0f) },
                            onVerticalDrag = { change, dragAmount ->
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                onAppTrayPullUpDelta(-dragAmount)
                            }
                        )
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Z30PullDownStatusBar(
                        darkText = false,
                        onPullDelta = { delta -> onAppTrayPullUpDelta(-delta) },
                        onPullEnd = { vy -> onAppTrayPullUpEnd(vy) },
                        onTap = ::closeAppTray
                    )

                    Z30VerticalAllAppsDrawer(
                        allEntries = allCatalogEntries,
                        desktopShortcutKeySet = desktopShortcutKeySet,
                        gridColumns = gridMetrics.columns,
                        iconSize = gridMetrics.iconSize,
                        unreadHubCount = unreadHubCount,
                        drawerOpenFractionProvider = ::readAppTray,
                        onPullTrayUpDelta = ::onAppTrayPullUpDelta,
                        onPullTrayUpEnd = ::onAppTrayPullUpEnd,
                        onCloseDrawer = ::closeAppTray,
                        onOpenBuiltInApp = ::openApp,
                        onLaunchExternalApp = ::launchExternalAppWithFrame,
                        onAddShortcutToDesktop = ::addShortcutToDesktop,
                        onRemoveShortcutFromDesktop = ::removeShortcutFromDesktop,
                        onPinBuiltInToFrames = { appId ->
                            promoteToActiveFrames(appId)
                            closeAppTray()
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(PAGE_ACTIVE_FRAMES)
                            }
                        },
                        onPinExternalToFrames = { app ->
                            promoteExternalToActiveFrames(app)
                            closeAppTray()
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(PAGE_ACTIVE_FRAMES)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Layer 2.8: Smoked-Glass Multi-App Desktop Shortcut Picker Dialog
        if (isDesktopPickerOpen && activeApp == null) {
            Z30DesktopIconPickerDialog(
                allEntries = allCatalogEntries,
                desktopShortcutKeySet = desktopShortcutKeySet,
                onToggleShortcut = ::toggleShortcutOnDesktop,
                onRestoreAllShortcuts = ::restoreDefaultDesktopShortcuts,
                onDismiss = { isDesktopPickerOpen = false }
            )
        }

        // Layer 3: Universal Search Overlay (Dark & Light Mode reactive)
        AnimatedVisibility(
            visible = isSearchOpen && activeApp == null,
            enter = fadeIn(tween(140)) + slideInVertically(
                initialOffsetY = { it / 10 },
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 520f)
            ),
            exit = fadeOut(tween(120)) + slideOutVertically(
                targetOffsetY = { it / 10 },
                animationSpec = tween(140)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
                    .padding(bottom = 52.dp)
            ) {
                Z30UniversalSearchOverlay(
                    activeFrames = activeFrames,
                    unreadHubCount = unreadHubCount,
                    onDismiss = { isSearchOpen = false },
                    onOpenApp = { openApp(it) },
                    onLaunchExternalApp = { app -> launchExternalAppWithFrame(app) },
                    onOpenDiscover = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(PAGE_DISCOVER)
                        }
                    },
                    onOpenQuickSettings = {
                        isSearchOpen = false
                        openQuickSettings()
                    }
                )
            }
        }

        // Layer 4: Fullscreen Active App with 100% Zero-Recomposition GPU Frontal iPhone Zoom & Shrink!
        val currentApp = activeApp
        if (currentApp != null) {
            // Translucent iOS depth backdrop fades smoothly 1:1 behind the zooming/shrinking window (Draw phase only!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val openP = (1f - readMinimize()).coerceIn(0f, 1f)
                        drawRect(Color(0xFF05080E), alpha = (openP * 0.60f).coerceIn(0f, 0.60f))
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val minP = readMinimize().coerceIn(0f, 1f)
                        val openP = (1f - minP).coerceIn(0f, 1f)
                        val peekP = readPeek().coerceIn(0f, 1f)
                        val s = if (isDraggingWindow) {
                            (1f - 0.56f * minP).coerceIn(0.40f, 1f)
                        } else {
                            (0.12f + 0.88f * openP).coerceIn(0.12f, 1f)
                        }
                        transformOrigin = TransformOrigin.Center
                        scaleX = s
                        scaleY = s
                        translationX = if (isDraggingWindow) {
                            (dragFingerDx * 0.35f) + (peekP * containerWidthPx * 0.22f)
                        } else {
                            peekP * containerWidthPx * 0.24f
                        }
                        translationY = if (isDraggingWindow) {
                            (-dragFingerUpPx * 0.22f)
                        } else {
                            0f
                        }
                        // Stays 100% crisp & opaque down to ~41% window size so user clearly sees the window shrink!
                        alpha = if (isDraggingWindow) {
                            1f
                        } else {
                            ((openP - 0.02f) * 3.1f).coerceIn(0f, 1f)
                        }
                        val cornerDp = (44f * (minP * 1.65f).coerceIn(0f, 1f)).dp
                        clip = minP > 0.003f
                        shape = RoundedCornerShape(cornerDp)
                    }
                    .background(Color(0xF50D121A))
                    .drawWithContent {
                        drawContent()
                        val minP = readMinimize().coerceIn(0f, 1f)
                        if (minP > 0.012f) {
                            val cornerPx = (44f * (minP * 1.65f).coerceIn(0f, 1f)).dp.toPx()
                            val borderAlpha = (0.36f + minP * 0.48f).coerceIn(0f, 0.84f)
                            drawRoundRect(
                                color = Color.White.copy(alpha = borderAlpha),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (isStatusBarVisibleInApp) {
                        Z30PullDownStatusBar(
                            darkText = false,
                            onPullDelta = ::onQuickSettingsPullDelta,
                            onPullEnd = ::onQuickSettingsPullEnd,
                            onTap = ::openQuickSettings,
                            modifier = Modifier
                                .background(Color(0xD90A0E15))
                                .graphicsLayer {
                                    val minP = readMinimize().coerceIn(0f, 1f)
                                    alpha = ((0.28f - minP) / 0.28f).coerceIn(0f, 1f)
                                }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        appContent(
                            currentApp,
                            { minimizeActiveApp() },
                            { nextApp -> openApp(nextApp) }
                        )

                        // Left-Edge 1:1 Hub Peek Gesture Strip (`VelocityTracker` aware)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(22.dp)
                                .fillMaxHeight()
                                .pointerInput(currentApp, containerWidthPx) {
                                    val velocityTracker = VelocityTracker()
                                    var dragX = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            velocityTracker.resetTracking()
                                            val curPeek = readPeek()
                                            dragX = curPeek * containerWidthPx
                                            isDraggingPeek = true
                                            dragPeekFraction = curPeek
                                        },
                                        onDragEnd = {
                                            val vx = velocityTracker.calculateVelocity().x
                                            val finalPeek = dragPeekFraction
                                            isDraggingPeek = false
                                            coroutineScope.launch {
                                                peekAnim.snapTo(finalPeek)
                                                if (finalPeek >= HUB_PEEK_OPEN_THRESHOLD || vx >= PEEK_FLING_VELOCITY_PX) {
                                                    peekAnim.animateTo(
                                                        targetValue = 1f,
                                                        initialVelocity = vx / containerWidthPx,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.92f,
                                                            stiffness = 600f
                                                        )
                                                    )
                                                    promoteToActiveFrames(currentApp)
                                                    activeApp = null
                                                    minimizeAnim.snapTo(0f)
                                                    peekAnim.snapTo(0f)
                                                    pagerState.scrollToPage(PAGE_HUB)
                                                } else {
                                                    peekAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = 560f
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            val cur = dragPeekFraction
                                            isDraggingPeek = false
                                            coroutineScope.launch {
                                                peekAnim.snapTo(cur)
                                                peekAnim.animateTo(0f, spring(stiffness = 560f))
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            if (dragAmount > 0f || dragPeekFraction > 0f) {
                                                change.consume()
                                                dragX = (dragX + dragAmount).coerceIn(0f, containerWidthPx)
                                                dragPeekFraction = (dragX / containerWidthPx).coerceIn(0f, 1f)
                                            }
                                        }
                                    )
                                }
                        )
                    }

                    // Bottom iPhone Home Indicator Swipe-Up Gesture Bar (1:1 frontal zoom-down + optional Hub Peek!)
                    BottomCascadesFlowBezelBar(
                        minimizeProgressProvider = ::readMinimize,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        onGestureStart = {
                            isDraggingWindow = true
                            dragFingerDx = 0f
                            dragFingerUpPx = 0f
                            dragMinimizeFraction = minimizeAnim.value
                            if (pagerState.currentPage != PAGE_ACTIVE_FRAMES) {
                                coroutineScope.launch { pagerState.scrollToPage(PAGE_ACTIVE_FRAMES) }
                            }
                        },
                        onGestureUpdate = { upFraction, rightPeekFraction, rawDx, rawUpPx ->
                            dragMinimizeFraction = upFraction
                            dragFingerDx = rawDx
                            dragFingerUpPx = rawUpPx
                            if (rightPeekFraction > 0.08f || isDraggingPeek) {
                                isDraggingPeek = true
                                dragPeekFraction = rightPeekFraction
                            }
                        },
                        onGestureEnd = { finalUp, finalPeek, vx, vy ->
                            isDraggingWindow = false
                            val wasPeeking = isDraggingPeek && (finalPeek >= 0.08f)
                            isDraggingPeek = false

                            coroutineScope.launch {
                                minimizeAnim.snapTo(finalUp)
                                peekAnim.snapTo(finalPeek)

                                when {
                                    // L-Gesture completed to right -> Glide straight into BlackBerry Hub!
                                    wasPeeking && (finalPeek >= HUB_PEEK_OPEN_THRESHOLD || vx >= PEEK_FLING_VELOCITY_PX) -> {
                                        peekAnim.animateTo(
                                            targetValue = 1f,
                                            initialVelocity = vx / containerWidthPx,
                                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 600f)
                                        )
                                        promoteToActiveFrames(currentApp)
                                        activeApp = null
                                        minimizeAnim.snapTo(0f)
                                        peekAnim.snapTo(0f)
                                        pagerState.scrollToPage(PAGE_HUB)
                                    }

                                    // Upward swipe or quick upward flick -> Morph into Active Frame card!
                                    finalUp >= MINIMIZE_RELEASE_THRESHOLD || vy <= MINIMIZE_FLING_VELOCITY_PX -> {
                                        if (finalPeek > 0f) {
                                            launch { peekAnim.animateTo(0f, spring(stiffness = 600f)) }
                                        }
                                        minimizeActiveApp(initialVelocity = (-vy / (containerHeightPx * 0.4f)).coerceIn(0f, 6f))
                                    }

                                    // Cancel -> Snap crisply back to fullscreen app
                                    else -> {
                                        launch {
                                            peekAnim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = 560f
                                                )
                                            )
                                        }
                                        minimizeAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.88f,
                                                stiffness = 560f
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        onQuickTapMinimize = { minimizeActiveApp() }
                    )
                }

                if (isPeekVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val peekP = readPeek().coerceIn(0f, 1f)
                                drawRect(Color.Black, alpha = 0.52f * peekP)
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    isDraggingPeek = false
                                    coroutineScope.launch {
                                        peekAnim.animateTo(0f, spring(stiffness = 560f))
                                    }
                                }
                            )
                    )
                }
            }

            // Hub Peek Curtain sliding 1:1 from left edge
            if (isPeekVisible) {
                val thresholdReached = isPeekPastThreshold
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val peekP = readPeek().coerceIn(0f, 1f)
                            translationX = -containerWidthPx * (1f - peekP)
                        }
                        .background(BB10Colors.CanvasBlack)
                ) {
                    hubContent(true) {
                        isDraggingPeek = false
                        coroutineScope.launch {
                            peekAnim.animateTo(0f, spring(stiffness = 560f))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(if (thresholdReached) 2.5.dp else 1.2.dp)
                            .fillMaxHeight()
                            .background(
                                if (thresholdReached) BB10Colors.ElectricBlue
                                else BB10Colors.ElectricBlue.copy(alpha = 0.55f)
                            )
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 12.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(Color(0xE6101318))
                            .border(
                                1.dp,
                                if (thresholdReached) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                                RoundedCornerShape(2.5.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (thresholdReached) "SOLTAR PARA ABRIR HUB" else "HUB PEEK",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = if (thresholdReached) BB10Colors.ElectricBlue else BB10Colors.TextSecondary
                        )
                    }
                }
            }
        }

        // Layer 5: Top Quick Settings Pull-Down Overlay driven 1:1 in GPU `graphicsLayer`
        if (isQuickSettingsVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
                    .graphicsLayer {
                        val qs = readQuickSettings().coerceIn(0f, 1f)
                        translationY = -containerHeightPx * (1f - qs)
                        alpha = (qs * 1.35f).coerceIn(0f, 1f)
                    }
            ) {
                quickSettingsContent(
                    { closeQuickSettings() },
                    { appId -> openApp(appId) }
                )
            }
        }
    }
    }
}

@Composable
private fun BottomCascadesFlowBezelBar(
    minimizeProgressProvider: () -> Float,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onGestureStart: () -> Unit,
    onGestureUpdate: (upFraction: Float, rightPeekFraction: Float, rawDx: Float, rawUpPx: Float) -> Unit,
    onGestureEnd: (finalUp: Float, finalPeek: Float, vx: Float, vy: Float) -> Unit,
    onQuickTapMinimize: () -> Unit
) {
    // Sleek iPhone-style Home Indicator Bar raised cleanly above Samsung Wallet's 15dp bottom edge!
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .systemGestureExclusion()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x880D121A), Color(0xE0070A10))
                )
            )
            .padding(bottom = 10.dp)
            .pointerInput(containerWidthPx, containerHeightPx) {
                val velocityTracker = VelocityTracker()
                var accumUpPx = 0f
                var accumDx = 0f

                detectDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        accumUpPx = 0f
                        accumDx = 0f
                        onGestureStart()
                    },
                    onDragEnd = {
                        val vel = velocityTracker.calculateVelocity()
                        val upFrac = (accumUpPx / (containerHeightPx * 0.30f)).coerceIn(0f, 1f)
                        val peekFrac = if (accumUpPx > 32f && accumDx > 60f) {
                            (accumDx / (containerWidthPx * 0.72f)).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        onGestureEnd(upFrac, peekFrac, vel.x, vel.y)
                    },
                    onDragCancel = {
                        onGestureEnd(0f, 0f, 0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        accumUpPx = (accumUpPx - dragAmount.y).coerceAtLeast(0f)
                        accumDx += dragAmount.x
                        val upFrac = (accumUpPx / (containerHeightPx * 0.30f)).coerceIn(0f, 1f)
                        val peekFrac = if (accumUpPx > 32f && accumDx > 60f) {
                            (accumDx / (containerWidthPx * 0.72f)).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        onGestureUpdate(upFrac, peekFrac, accumDx, accumUpPx)
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onQuickTapMinimize
            ),
        contentAlignment = Alignment.Center
    ) {
        // Authentic iPhone Home Indicator Pill (`134.dp × 4.8.dp`, GPU-animated without recomposition!)
        Box(
            modifier = Modifier
                .width(134.dp)
                .height(4.8.dp)
                .graphicsLayer {
                    val p = minimizeProgressProvider()
                    val active = p > 0.04f
                    scaleX = if (active) 1.10f else 1f
                    alpha = if (active) 0.98f else 0.84f
                }
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White)
        )
    }
}

private fun persistFrames(context: Context, frames: List<Z30ActiveFrame>) {
    runCatching {
        val arr = JSONArray()
        frames.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("appId", f.appId.name)
                    put("primaryLine", f.primaryLine)
                    put("secondaryLine", f.secondaryLine)
                    put("badgeCount", f.badgeCount)
                    if (f.externalPackageName != null) put("externalPackageName", f.externalPackageName)
                    if (f.externalActivityName != null) put("externalActivityName", f.externalActivityName)
                    if (f.externalLabel != null) put("externalLabel", f.externalLabel)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(FRAMES_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FRAMES_JSON, arr.toString())
            .apply()
    }
}

private fun loadPersistedFrames(context: Context): List<Z30ActiveFrame> {
    return runCatching {
        val sp = context.applicationContext.getSharedPreferences(FRAMES_PREFS_NAME, Context.MODE_PRIVATE)
        if (!sp.contains(KEY_FRAMES_JSON)) return@runCatching defaultZ30ActiveFrames()
        val raw = sp.getString(KEY_FRAMES_JSON, null) ?: return@runCatching defaultZ30ActiveFrames()
        val arr = JSONArray(raw)
        val list = ArrayList<Z30ActiveFrame>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val appId = runCatching { Z30AppId.valueOf(o.optString("appId")) }.getOrDefault(Z30AppId.CALCULATOR)
            list += Z30ActiveFrame(
                appId = appId,
                primaryLine = o.optString("primaryLine", appId.title),
                secondaryLine = o.optString("secondaryLine", appId.subtitle),
                badgeCount = o.optInt("badgeCount", 0),
                externalPackageName = o.optString("externalPackageName", "").takeIf { it.isNotBlank() },
                externalActivityName = o.optString("externalActivityName", "").takeIf { it.isNotBlank() },
                externalLabel = o.optString("externalLabel", "").takeIf { it.isNotBlank() }
            )
        }
        list
    }.getOrDefault(defaultZ30ActiveFrames())
}

private fun persistStringList(context: Context, prefKey: String, keys: List<String>) {
    runCatching {
        val arr = JSONArray()
        keys.forEach { arr.put(it) }
        context.applicationContext
            .getSharedPreferences(FRAMES_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(prefKey, arr.toString())
            .apply()
    }
}

private fun loadPersistedStringList(context: Context, prefKey: String): List<String> {
    return runCatching {
        val sp = context.applicationContext.getSharedPreferences(FRAMES_PREFS_NAME, Context.MODE_PRIVATE)
        if (!sp.contains(prefKey)) return@runCatching emptyList()
        val raw = sp.getString(prefKey, null) ?: return@runCatching emptyList()
        val arr = JSONArray(raw)
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val k = arr.optString(i, "").trim()
            if (k.isNotEmpty() && k !in list) list.add(k)
        }
        list
    }.getOrDefault(emptyList())
}
