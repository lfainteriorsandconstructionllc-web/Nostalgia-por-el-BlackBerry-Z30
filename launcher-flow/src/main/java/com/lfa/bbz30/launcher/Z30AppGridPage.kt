package com.lfa.bbz30.launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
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

internal sealed interface Z30GridEntry {
    val entryKey: String

    data class BuiltIn(val appId: Z30AppId) : Z30GridEntry {
        override val entryKey: String = "bb_${appId.name}"
    }

    data class Folder(val title: String, val apps: List<Z30AppId>) : Z30GridEntry {
        override val entryKey: String = "folder_${title.lowercase()}"
    }

    data class External(val app: InstalledDeviceApp) : Z30GridEntry {
        override val entryKey: String = "ext_${app.packageName}_${app.activityName}"
    }
}

internal data class Z30DenseGridMetrics(
    val columns: Int,
    val rows: Int,
    val iconSize: Dp
) {
    val appsPerPage: Int
        get() = (columns * rows).coerceAtLeast(1)
}

/**
 * Computes a Samsung One UI-sized (or slightly larger: 63dp–66dp) full-height App Grid matrix
 * so every icon is big, bold, and ultra-legible while rows still fill all the way to the bottom:
 * - Unfolded Galaxy Z Fold / Wide Tablet (~750dp × 832dp): 6 columns × 7 rows (42 large 66.dp apps/page!)
 * - Folded Galaxy Z Fold / Tall Phone (~411dp × 960dp): 4 columns × 8 rows (32 large 63.dp apps/page!)
 */
internal fun computeDenseGridMetrics(
    viewportWidthDp: Dp,
    viewportHeightDp: Dp,
    chromeReservedHeightDp: Dp = 156.dp
): Z30DenseGridMetrics {
    val isUnfoldedWide = viewportWidthDp >= 580.dp
    val usableWidth = (viewportWidthDp - 16.dp).coerceAtLeast(260.dp)
    val usableHeight = (viewportHeightDp - chromeReservedHeightDp).coerceAtLeast(280.dp)

    return if (isUnfoldedWide) {
        val cols = (usableWidth / 115.dp).toInt().coerceIn(6, 7)
        val iconSize = 66.dp
        val rowUnit = 93.dp // 66.dp icon + 3.dp gap + 15.dp label + 9.dp min vertical breathing room
        val rows = (usableHeight / rowUnit).toInt().coerceIn(5, 8)
        Z30DenseGridMetrics(columns = cols, rows = rows, iconSize = iconSize)
    } else {
        val cols = (usableWidth / 92.dp).toInt().coerceIn(4, 5)
        val iconSize = 63.dp
        val rowUnit = 90.dp // 63.dp icon + 3.dp gap + 15.dp label + 9.dp min vertical breathing room
        val rows = (usableHeight / rowUnit).toInt().coerceIn(6, 9)
        Z30DenseGridMetrics(columns = cols, rows = rows, iconSize = iconSize)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Z30AppGridPage(
    pageEntries: List<Z30GridEntry>,
    gridColumns: Int,
    gridRows: Int,
    iconSize: Dp,
    pageNumber: Int,
    totalGridPages: Int,
    unreadHubCount: Int,
    isDefaultLauncher: Boolean,
    isDesktopEditMode: Boolean = false,
    onToggleDesktopEditMode: () -> Unit = {},
    onOpenAddIconsPicker: () -> Unit = {},
    onRemoveFromDesktop: (String) -> Unit = {},
    onMoveDesktopShortcut: (entryKey: String, delta: Int) -> Unit = { _, _ -> },
    onMoveDesktopShortcutToStart: (String) -> Unit = {},
    onRestoreDefaultDesktop: () -> Unit = {},
    onRefreshDefaultStatus: () -> Unit,
    onOpenBuiltInApp: (Z30AppId, Z30LaunchOrigin) -> Unit,
    onLaunchExternalApp: (InstalledDeviceApp, Z30LaunchOrigin) -> Unit,
    onPinBuiltInToFrames: (Z30AppId) -> Unit,
    onPinExternalToFrames: (InstalledDeviceApp) -> Unit,
    onPullQuickSettingsDelta: (Float) -> Unit,
    onPullQuickSettingsEnd: (Float) -> Unit,
    onOpenQuickSettings: () -> Unit,
    showTopStatusBar: Boolean = true,
    onCloseSlideUpTray: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val palette = BB10ThemeState.palette

    var isRefreshing by remember { mutableStateOf(false) }
    var usePlayBookSkinsForAndroid by remember { mutableStateOf(true) }
    var selectedEntryMenu by remember { mutableStateOf<Z30GridEntry?>(null) }
    var openedFolder by remember { mutableStateOf<Z30GridEntry.Folder?>(null) }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshDefaultStatus()
    }

    val trayShape = RoundedCornerShape(10.dp)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showTopStatusBar) {
                Z30PullDownStatusBar(
                    darkText = false,
                    onPullDelta = onPullQuickSettingsDelta,
                    onPullEnd = onPullQuickSettingsEnd,
                    onTap = onOpenQuickSettings
                )
            }

            // Zero-SubcomposeLayout Smoked-Glass Customizable Desktop Ribbon (120Hz butter-smooth paging!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                val isCompactRibbon = gridColumns <= 4
                val chipPadH = if (isCompactRibbon) 5.5.dp else 8.dp
                val chipFont = if (isCompactRibbon) 8.8.sp else 9.5.sp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x8A141C28))
                                .border(0.85.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(4.dp))
                                .padding(horizontal = chipPadH, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isCompactRibbon) "ESCR. $pageNumber/$totalGridPages" else "ESCRITORIO $pageNumber/$totalGridPages",
                                fontSize = chipFont,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }

                        // `+ Añadir` button to freely add/remove app shortcuts on the Side Desktop!
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x800F6E43))
                                .border(0.85.dp, BB10Colors.StatusGreen, RoundedCornerShape(4.dp))
                                .clickable(onClick = onOpenAddIconsPicker)
                                .padding(horizontal = chipPadH, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Añadir iconos al escritorio",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.5.dp)
                                )
                                Text(
                                    text = "Añadir",
                                    fontSize = chipFont,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        // `Editar` / `Listo` toggle to remove or reorder Desktop icons without uninstalling!
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isDesktopEditMode) Color(0xCC0088C6) else Color(0x751B2738)
                                )
                                .border(
                                    0.85.dp,
                                    if (isDesktopEditMode) Color.White else PlayBookColors.PlayBookCyan,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable(onClick = onToggleDesktopEditMode)
                                .padding(horizontal = chipPadH, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDesktopEditMode) Icons.Filled.Check else Icons.Filled.Edit,
                                    contentDescription = "Editar escritorio",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = if (isDesktopEditMode) "Listo" else "Editar",
                                    fontSize = chipFont,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!isDefaultLauncher || !isCompactRibbon) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isDefaultLauncher) Color(0x75167D42) else Color(0x750076A8)
                                    )
                                    .border(
                                        0.85.dp,
                                        if (isDefaultLauncher) BB10Colors.StatusGreen else PlayBookColors.PlayBookCyan,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        if (isDefaultLauncher) {
                                            DefaultLauncherHelper.openHomeSettings(context)
                                        } else {
                                            val roleIntent = DefaultLauncherHelper.createRoleHomeRequestIntent(context)
                                            if (roleIntent != null) {
                                                roleHomeLauncher.launch(roleIntent)
                                            } else {
                                                DefaultLauncherHelper.openHomeSettings(context)
                                            }
                                        }
                                    }
                                    .padding(horizontal = chipPadH, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.5.dp)
                                    )
                                    Text(
                                        text = if (isDefaultLauncher) "Inicio" else "Fijar",
                                        fontSize = chipFont,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (usePlayBookSkinsForAndroid) Color(0x780088C6) else Color(0x66151C26)
                                )
                                .border(
                                    0.85.dp,
                                    if (usePlayBookSkinsForAndroid) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.25f),
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable { usePlayBookSkinsForAndroid = !usePlayBookSkinsForAndroid }
                                .padding(horizontal = 5.5.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Iconos PlayBook 3D",
                                    tint = Color.White,
                                    modifier = Modifier.size(9.5.dp)
                                )
                                Text(
                                    text = "3D",
                                    fontSize = chipFont,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BB10ThemeModeChip()

                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x80141C28))
                                .border(0.85.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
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
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        if (onCloseSlideUpTray != null) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x80141C28))
                                    .border(0.85.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(4.dp))
                                    .clickable(onClick = onCloseSlideUpTray),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Bajar bandeja",
                                    tint = PlayBookColors.PlayBookCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Zero-SubcomposeLayout Full-Height Translucent Smoked-Glass (`Acristalado`) App Tray Matrix (120Hz!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .clip(trayShape)
                    .background(
                        if (palette.isDark) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x821C2534),
                                    Color(0x9C101620),
                                    Color(0xB3090C12)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x8AEBF3FC),
                                    Color(0x7ACCE0F2),
                                    Color(0x8FB6CCE4)
                                )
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
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                if (pageEntries.isEmpty()) {
                    // Empty customizable desktop state
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Escritorio Lateral Personalizable",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Añade aquí solo los iconos que quieras tener a mano al lado de tus ventanas.\nTodas tus aplicaciones siguen fijas deslizando desde abajo hacia arriba.",
                            fontSize = 12.sp,
                            color = PlayBookColors.TextSilver,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(PlayBookColors.PlayBookCyan)
                                    .clickable(onClick = onOpenAddIconsPicker)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("+ Añadir iconos", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0x881A2535))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                    .clickable(onClick = onRestoreDefaultDesktop)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Restaurar favoritos", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                } else {
                val safeCols = gridColumns.coerceAtLeast(4)
                val safeRows = gridRows.coerceAtLeast(5)
                val addButtonLinearIdx = pageEntries.size.takeIf { it < safeCols * safeRows } ?: -1
                val rowSlices = remember(pageEntries, safeCols) {
                    pageEntries.chunked(safeCols)
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (r in 0 until safeRows) {
                        val rowItems = rowSlices.getOrNull(r).orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until safeCols) {
                                val linearIdx = r * safeCols + c
                                val entry = rowItems.getOrNull(c)
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        entry != null -> {
                                            val tileOriginHolder = remember(entry.entryKey) {
                                                MutableLaunchOriginHolder()
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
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
                                                                    onClick = {
                                                                        if (isDesktopEditMode) {
                                                                            selectedEntryMenu = entry
                                                                        } else {
                                                                            onOpenBuiltInApp(entry.appId, tileOriginHolder.origin)
                                                                        }
                                                                    },
                                                                    onLongClick = { selectedEntryMenu = entry }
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
                                                                style = GridAppLabelStyle,
                                                                textAlign = TextAlign.Center,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (isDesktopEditMode) {
                                                                DesktopReorderMiniBar(
                                                                    onMovePrev = { onMoveDesktopShortcut(entry.entryKey, -1) },
                                                                    onMoveNext = { onMoveDesktopShortcut(entry.entryKey, 1) }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    is Z30GridEntry.Folder -> {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .combinedClickable(
                                                                    onClick = {
                                                                        if (isDesktopEditMode) {
                                                                            selectedEntryMenu = entry
                                                                        } else {
                                                                            openedFolder = entry
                                                                        }
                                                                    },
                                                                    onLongClick = { selectedEntryMenu = entry }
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
                                                                style = GridAppLabelStyle,
                                                                textAlign = TextAlign.Center,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (isDesktopEditMode) {
                                                                DesktopReorderMiniBar(
                                                                    onMovePrev = { onMoveDesktopShortcut(entry.entryKey, -1) },
                                                                    onMoveNext = { onMoveDesktopShortcut(entry.entryKey, 1) }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    is Z30GridEntry.External -> {
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalAlignment = Alignment.CenterHorizontally
                                                        ) {
                                                            InstalledDeviceAppGridTile(
                                                                app = entry.app,
                                                                iconSize = iconSize,
                                                                usePlayBookSkin = usePlayBookSkinsForAndroid,
                                                                onClick = {
                                                                    if (isDesktopEditMode) {
                                                                        selectedEntryMenu = entry
                                                                    } else {
                                                                        onLaunchExternalApp(entry.app, tileOriginHolder.origin)
                                                                    }
                                                                },
                                                                onLongClick = { selectedEntryMenu = entry }
                                                            )
                                                            if (isDesktopEditMode) {
                                                                DesktopReorderMiniBar(
                                                                    onMovePrev = { onMoveDesktopShortcut(entry.entryKey, -1) },
                                                                    onMoveNext = { onMoveDesktopShortcut(entry.entryKey, 1) }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                // 1-Tap Remove Badge (`✕`) in Edit Mode (removes shortcut ONLY, never uninstalls!)
                                                if (isDesktopEditMode) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(end = 6.dp)
                                                            .size(21.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFFE03A3E))
                                                            .border(1.1.dp, Color.White, CircleShape)
                                                            .clickable { onRemoveFromDesktop(entry.entryKey) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = "Quitar icono del escritorio",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        linearIdx == addButtonLinearIdx -> {
                                            // Translucent `+ Añadir icono` slot right on the customizable Desktop grid!
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(onClick = onOpenAddIconsPicker)
                                                    .padding(horizontal = 1.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(iconSize)
                                                        .clip(RoundedCornerShape(iconSize * 0.22f))
                                                        .background(Color(0x380088C6))
                                                        .border(
                                                            1.2.dp,
                                                            PlayBookColors.PlayBookCyan.copy(alpha = 0.72f),
                                                            RoundedCornerShape(iconSize * 0.22f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Add,
                                                        contentDescription = "Añadir icono al escritorio",
                                                        tint = PlayBookColors.PlayBookCyan,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "Añadir icono",
                                                    style = GridAppLabelStyle.copy(color = PlayBookColors.PlayBookCyan),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        else -> Spacer(modifier = Modifier.size(iconSize))
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // Translucent Smoked-Glass PlayBook `OFFICES` Folder Popup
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
                        .shadow(16.dp, popupShape)
                        .clip(popupShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xCC293446),
                                    Color(0xDE131924)
                                )
                            )
                        )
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
                        Column {
                            Text(
                                text = activeFolder.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Carpeta Acristalada PlayBook • ${activeFolder.apps.size} apps",
                                fontSize = 11.sp,
                                color = PlayBookColors.TextSilver
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x55000000))
                                .border(0.8.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .clickable { openedFolder = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar carpeta", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }

                    BB10Divider(color = Color.White.copy(alpha = 0.22f))

                    val rows = activeFolder.apps.chunked(3)
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                    BB10IconTile(appId = appId, size = 52.dp)
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = appId.title,
                                        style = GridAppLabelStyle,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(3 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Smoked-Glass Long-Press Context Dialog (supports BuiltIn, External, AND Folder shortcuts on Desktop!)
        val menuTarget = selectedEntryMenu
        if (menuTarget != null) {
            val title = when (menuTarget) {
                is Z30GridEntry.BuiltIn -> menuTarget.appId.title
                is Z30GridEntry.External -> menuTarget.app.label
                is Z30GridEntry.Folder -> menuTarget.title
            }
            val subtitle = when (menuTarget) {
                is Z30GridEntry.BuiltIn -> "Acceso directo en Escritorio Lateral • Nativa PlayBook"
                is Z30GridEntry.External -> "Acceso directo en Escritorio Lateral • ${menuTarget.app.packageName}"
                is Z30GridEntry.Folder -> "Carpeta en Escritorio Lateral"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x90000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { selectedEntryMenu = null }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val dlgShape = RoundedCornerShape(8.dp)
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
                            text = title,
                            color = palette.inkPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = palette.inkSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BB10Divider(color = PlayBookColors.PlayBookCyan)

                    AppContextActionRow(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        label = if (menuTarget is Z30GridEntry.Folder) "Abrir carpeta" else "Abrir aplicación",
                        onClick = {
                            selectedEntryMenu = null
                            when (menuTarget) {
                                is Z30GridEntry.BuiltIn -> onOpenBuiltInApp(menuTarget.appId, Z30LaunchOrigin())
                                is Z30GridEntry.External -> onLaunchExternalApp(menuTarget.app, Z30LaunchOrigin())
                                is Z30GridEntry.Folder -> openedFolder = menuTarget
                            }
                        }
                    )
                    BB10Divider(color = palette.divider)

                    AppContextActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        label = "Quitar icono del escritorio (sin desinstalar)",
                        iconTint = Color(0xFFFF6B6B),
                        onClick = {
                            val key = menuTarget.entryKey
                            selectedEntryMenu = null
                            onRemoveFromDesktop(key)
                        }
                    )
                    BB10Divider(color = palette.divider)

                    AppContextActionRow(
                        icon = Icons.Filled.Edit,
                        label = if (isDesktopEditMode) "Mover al inicio del escritorio" else "Modo editar / mover iconos",
                        onClick = {
                            val key = menuTarget.entryKey
                            selectedEntryMenu = null
                            if (isDesktopEditMode) {
                                onMoveDesktopShortcutToStart(key)
                            } else {
                                onToggleDesktopEditMode()
                            }
                        }
                    )

                    if (menuTarget !is Z30GridEntry.Folder) {
                        BB10Divider(color = palette.divider)
                        AppContextActionRow(
                            icon = Icons.Filled.PushPin,
                            label = "Añadir a Ventanas Activas",
                            onClick = {
                                selectedEntryMenu = null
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
                        AppContextActionRow(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            label = "Abrir en modo ventana flotante",
                            onClick = {
                                selectedEntryMenu = null
                                onPinExternalToFrames(menuTarget.app)
                                DefaultLauncherHelper.launchPackageFreeformWindow(
                                    context = context,
                                    packageName = menuTarget.app.packageName,
                                    activityName = menuTarget.app.activityName
                                )
                            }
                        )
                        BB10Divider(color = palette.divider)
                        AppContextActionRow(
                            icon = Icons.Filled.Info,
                            label = "Información del sistema",
                            onClick = {
                                selectedEntryMenu = null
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

@Composable
private fun DesktopReorderMiniBar(
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit
) {
    Row(
        modifier = Modifier.padding(top = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 20.dp, height = 13.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xBB162232))
                .border(0.6.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                .clickable(onClick = onMovePrev),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Mover antes",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(width = 20.dp, height = 13.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xBB162232))
                .border(0.6.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                .clickable(onClick = onMoveNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Mover después",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun AppContextActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = PlayBookColors.PlayBookCyan,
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = palette.inkPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstalledDeviceAppGridTile(
    app: InstalledDeviceApp,
    iconSize: Dp,
    usePlayBookSkin: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconShape = RoundedCornerShape(iconSize * 0.22f)
    val playBookSkin = remember(app.packageName, app.label, usePlayBookSkin) {
        if (usePlayBookSkin) resolveNativePlayBookSkin(app.packageName, app.label) else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (playBookSkin != null) {
            PlayBookNativeIcon(
                iconId = playBookSkin,
                size = iconSize
            )
        } else {
            val iconBitmap = app.icon
            if (iconBitmap != null) {
                // Full Samsung One UI / PlayBook scale without shrinking inside an extra dark padded frame!
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(iconSize)
                )
            } else {
                val brand = Color(app.brandColorArgb)
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .shadow(
                            elevation = 5.dp,
                            shape = iconShape,
                            ambientColor = Color(0xCC000000),
                            spotColor = Color(0xCC000000)
                        )
                        .clip(iconShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(brand, brand.copy(alpha = 0.72f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.35f), iconShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = app.label,
            style = GridAppLabelStyle,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val GridAppLabelStyle = TextStyle(
    fontSize = 11.8.sp,
    fontWeight = FontWeight.SemiBold,
    color = Color.White,
    lineHeight = 13.2.sp,
    shadow = Shadow(
        color = Color(0xE6000000),
        offset = Offset(0f, 1.2f),
        blurRadius = 1.6f
    )
)
