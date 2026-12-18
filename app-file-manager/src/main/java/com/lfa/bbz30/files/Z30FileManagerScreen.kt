package com.lfa.bbz30.files

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10LightTextField
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private fun shareFileNode(context: Context, node: Z30FileNode) {
    val textContent = readSafePreviewText(node)
    val shareText = buildString {
        appendLine(node.name)
        appendLine("Path: ${node.path} (${formatFileSize(node.sizeBytes)})")
        if (!textContent.isNullOrBlank()) {
            appendLine()
            append(textContent)
        }
    }.trim()
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, node.name)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${node.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

@Composable
fun Z30FileManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val rootNode = remember(refreshTick) { buildFileSystemRoot(context) }
    val sandboxInfo = remember(refreshTick) { inspectSandboxStorage(context) }
    val categories = remember(rootNode) { buildQuickCategories(rootNode) }
    val allFiles = remember(rootNode) { flattenFiles(rootNode) }

    var activeTab by remember { mutableStateOf(FileManagerTab.BROWSE) }
    var currentPath by remember { mutableStateOf<String?>(null) } // null = Quick Categories Root
    var sortMode by remember { mutableStateOf(FileSortMode.NAME) }
    var sortAscending by remember { mutableStateOf(true) }
    var folderFilterQuery by remember { mutableStateOf("") }
    var globalSearchQuery by remember { mutableStateOf("") }
    var searchTypeFilter by remember { mutableStateOf<FileNodeType?>(null) }
    var previewFile by remember { mutableStateOf<Z30FileNode?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var createFolderTargetDir by remember { mutableStateOf<File?>(null) }
    var createFileTargetDir by remember { mutableStateOf<File?>(null) }
    var renameTargetNode by remember { mutableStateOf<Z30FileNode?>(null) }
    var deleteTargetNode by remember { mutableStateOf<Z30FileNode?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusTick) {
        if (statusTick > 0) {
            delay(2400L)
            statusMessage = null
        }
    }

    fun showStatus(msg: String) {
        statusMessage = msg
        statusTick++
    }

    val headerSubtitle = remember(activeTab, currentPath, allFiles.size) {
        when (activeTab) {
            FileManagerTab.BROWSE -> currentPath?.removePrefix("/")?.replace("/", " / ")
                ?: "DEVICE STORAGE · ${allFiles.size} FILES"
            FileManagerTab.SEARCH -> "GLOBAL INDEX · ${allFiles.size} ITEMS"
            FileManagerTab.INFO -> "STORAGE DIAGNOSTICS & SANDBOX"
        }
    }

    val handleBackNavigation: () -> Unit = {
        when {
            createFolderTargetDir != null -> createFolderTargetDir = null
            createFileTargetDir != null -> createFileTargetDir = null
            renameTargetNode != null -> renameTargetNode = null
            deleteTargetNode != null -> deleteTargetNode = null
            previewFile != null -> previewFile = null
            showOverflowMenu -> showOverflowMenu = false
            activeTab != FileManagerTab.BROWSE -> activeTab = FileManagerTab.BROWSE
            currentPath != null -> {
                val parent = parentPathOf(currentPath!!)
                currentPath = parent
                folderFilterQuery = ""
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BB10TopHeader(
                title = "File Manager",
                subtitle = headerSubtitle,
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeTab == FileManagerTab.BROWSE && currentPath != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(BB10Colors.CardSurfaceHigh)
                                    .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
                                    .clickable {
                                        currentPath = null
                                        folderFilterQuery = ""
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ROOT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = BB10Colors.ElectricBlue
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(BB10Colors.CardSurface)
                                .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = formatFileSize(sumSizeRecursive(rootNode)),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BB10Colors.TextSecondary
                            )
                        }
                    }
                }
            )

            if (statusMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BB10Colors.ElectricBlue)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusMessage!!,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                BB10Divider(color = BB10Colors.ElectricBluePressed)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
            ) {
                when (activeTab) {
                    FileManagerTab.BROWSE -> {
                        if (currentPath == null) {
                            RootCategoriesView(
                                rootNode = rootNode,
                                categories = categories,
                                sandboxInfo = sandboxInfo,
                                recentFiles = remember(allFiles) {
                                    allFiles.sortedByDescending { it.modifiedEpochMs }.take(5)
                                },
                                onOpenPath = { path ->
                                    currentPath = path
                                    folderFilterQuery = ""
                                },
                                onOpenFile = { previewFile = it },
                                onQuickNewFolder = {
                                    currentPath = "/Device/App Sandbox"
                                    createFolderTargetDir = context.filesDir
                                },
                                onQuickNewFile = {
                                    currentPath = "/Device/App Sandbox"
                                    createFileTargetDir = context.filesDir
                                }
                            )
                        } else {
                            val activeNode = findNodeByPath(rootNode, currentPath!!) ?: rootNode
                            DirectoryBrowserView(
                                directory = activeNode,
                                filterQuery = folderFilterQuery,
                                onFilterQueryChange = { folderFilterQuery = it },
                                sortMode = sortMode,
                                sortAscending = sortAscending,
                                onCycleSort = {
                                    sortMode = sortMode.next()
                                    sortAscending = sortMode == FileSortMode.NAME
                                },
                                onToggleSortOrder = { sortAscending = !sortAscending },
                                onNavigateToPath = { targetPath ->
                                    currentPath = targetPath
                                    folderFilterQuery = ""
                                },
                                onNavigateUp = {
                                    currentPath = parentPathOf(activeNode.path)
                                    folderFilterQuery = ""
                                },
                                onGoRootCategories = {
                                    currentPath = null
                                    folderFilterQuery = ""
                                },
                                onOpenFile = { previewFile = it },
                                onCreateFolder = {
                                    activeNode.realFile?.let { createFolderTargetDir = it }
                                },
                                onCreateTextFile = {
                                    activeNode.realFile?.let { createFileTargetDir = it }
                                },
                                onRenameNode = { node -> renameTargetNode = node },
                                onDeleteNode = { node -> deleteTargetNode = node }
                            )
                        }
                    }

                    FileManagerTab.SEARCH -> {
                        GlobalSearchView(
                            allFiles = allFiles,
                            query = globalSearchQuery,
                            onQueryChange = { globalSearchQuery = it },
                            typeFilter = searchTypeFilter,
                            onTypeFilterChange = { searchTypeFilter = it },
                            sortMode = sortMode,
                            sortAscending = sortAscending,
                            onCycleSort = {
                                sortMode = sortMode.next()
                                sortAscending = sortMode == FileSortMode.NAME
                            },
                            onOpenFile = { previewFile = it }
                        )
                    }

                    FileManagerTab.INFO -> {
                        StorageInfoView(
                            rootNode = rootNode,
                            categories = categories,
                            sandboxInfo = sandboxInfo,
                            onBrowseSandbox = {
                                activeTab = FileManagerTab.BROWSE
                                currentPath = "/Device/App Sandbox"
                                folderFilterQuery = ""
                            },
                            onRefresh = { refreshTick++ }
                        )
                    }
                }
            }

            BB10ActionBar(
                onBack = handleBackNavigation,
                actions = listOf(
                    BB10ActionItem(
                        label = "Browse",
                        icon = Icons.Filled.Folder,
                        selected = activeTab == FileManagerTab.BROWSE,
                        onClick = { activeTab = FileManagerTab.BROWSE }
                    ),
                    BB10ActionItem(
                        label = "Search",
                        icon = Icons.Filled.Search,
                        selected = activeTab == FileManagerTab.SEARCH,
                        onClick = { activeTab = FileManagerTab.SEARCH }
                    ),
                    BB10ActionItem(
                        label = "Info",
                        icon = Icons.Filled.Info,
                        selected = activeTab == FileManagerTab.INFO,
                        onClick = { activeTab = FileManagerTab.INFO }
                    )
                ),
                onOverflowClick = { showOverflowMenu = !showOverflowMenu }
            )
        }

        if (showOverflowMenu) {
            FileManagerOverflowMenu(
                sortMode = sortMode,
                onDismiss = { showOverflowMenu = false },
                onSelectSort = { mode ->
                    sortMode = mode
                    sortAscending = mode == FileSortMode.NAME
                    showOverflowMenu = false
                },
                onReturnCategories = {
                    activeTab = FileManagerTab.BROWSE
                    currentPath = null
                    folderFilterQuery = ""
                    showOverflowMenu = false
                },
                onRefreshSandbox = {
                    refreshTick++
                    showOverflowMenu = false
                }
            )
        }

        if (previewFile != null) {
            FilePropertiesPreviewOverlay(
                node = previewFile!!,
                onShare = { shareFileNode(context, it) },
                onSaveText = { node, updatedContent ->
                    val realFile = node.realFile
                    if (realFile != null) {
                        updateSandboxTextFile(context, realFile, updatedContent)
                            .onSuccess {
                                refreshTick++
                                previewFile = node.copy(
                                    textPreview = updatedContent,
                                    sizeBytes = realFile.length()
                                )
                                showStatus("Saved ${node.name}")
                            }
                            .onFailure { err ->
                                showStatus(err.message ?: "Could not save file")
                            }
                    }
                },
                onRename = { node ->
                    renameTargetNode = node
                },
                onDelete = { node ->
                    deleteTargetNode = node
                },
                onClose = { previewFile = null }
            )
        }

        if (createFolderTargetDir != null) {
            CreateFolderOverlay(
                parentDir = createFolderTargetDir!!,
                onDismiss = { createFolderTargetDir = null },
                onConfirm = { name ->
                    createSandboxFolder(context, createFolderTargetDir!!, name)
                        .onSuccess { created ->
                            createFolderTargetDir = null
                            refreshTick++
                            showStatus("Folder \"${created.name}\" created")
                        }
                        .onFailure { err ->
                            showStatus(err.message ?: "Failed to create folder")
                        }
                }
            )
        }

        if (createFileTargetDir != null) {
            CreateTextFileOverlay(
                parentDir = createFileTargetDir!!,
                onDismiss = { createFileTargetDir = null },
                onConfirm = { name, body ->
                    createSandboxTextFile(context, createFileTargetDir!!, name, body)
                        .onSuccess { created ->
                            createFileTargetDir = null
                            refreshTick++
                            showStatus("Created ${created.name}")
                        }
                        .onFailure { err ->
                            showStatus(err.message ?: "Failed to create file")
                        }
                }
            )
        }

        if (renameTargetNode != null) {
            val target = renameTargetNode!!
            RenameNodeOverlay(
                node = target,
                onDismiss = { renameTargetNode = null },
                onConfirm = { newName ->
                    val realFile = target.realFile
                    if (realFile != null) {
                        renameSandboxNode(context, realFile, newName)
                            .onSuccess { renamedFile ->
                                renameTargetNode = null
                                if (previewFile?.id == target.id) {
                                    previewFile = null
                                }
                                refreshTick++
                                showStatus("Renamed to ${renamedFile.name}")
                            }
                            .onFailure { err ->
                                showStatus(err.message ?: "Rename failed")
                            }
                    }
                }
            )
        }

        if (deleteTargetNode != null) {
            val target = deleteTargetNode!!
            DeleteConfirmOverlay(
                node = target,
                onDismiss = { deleteTargetNode = null },
                onConfirm = {
                    val realFile = target.realFile
                    if (realFile != null) {
                        deleteSandboxNode(context, realFile)
                            .onSuccess {
                                deleteTargetNode = null
                                if (previewFile?.id == target.id) {
                                    previewFile = null
                                }
                                if (currentPath == target.path) {
                                    currentPath = parentPathOf(target.path)
                                }
                                refreshTick++
                                showStatus("Deleted ${target.name}")
                            }
                            .onFailure { err ->
                                showStatus(err.message ?: "Delete failed")
                            }
                    }
                }
            )
        }
    }
}

@Composable
private fun RootCategoriesView(
    rootNode: Z30FileNode,
    categories: List<QuickCategoryTileData>,
    sandboxInfo: SandboxStorageInfo,
    recentFiles: List<Z30FileNode>,
    onOpenPath: (String) -> Unit,
    onOpenFile: (Z30FileNode) -> Unit,
    onQuickNewFolder: () -> Unit,
    onQuickNewFile: () -> Unit
) {
    val totalUsed = remember(rootNode) { sumSizeRecursive(rootNode) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Storage Overview Bar Card
        item(key = "storage-summary") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightSurface)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "INTERNAL STORAGE",
                        style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${formatFileSize(totalUsed)} indexed · 16.0 GB nominal",
                        fontSize = 11.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                StorageSegmentedBar(
                    segments = categories.take(5).map { it.accent to it.totalBytes.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categories.take(4).forEach { cat ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(cat.accent)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = cat.title,
                                fontSize = 10.sp,
                                color = BB10Colors.LightInkSecondary
                            )
                        }
                    }
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
        }

        // Real Writable Local Storage (My Files / App Sandbox) Quick Card
        item(key = "my-files-writable-card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPath("/Device/App Sandbox") },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BB10Colors.ElectricBlue.copy(alpha = 0.14f))
                            .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = "My Files",
                            tint = BB10Colors.ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MY FILES · APP SANDBOX",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = BB10Colors.ElectricBluePressed
                        )
                        Text(
                            text = "${sandboxInfo.realFileCount} local items · Writable storage",
                            fontSize = 11.sp,
                            color = BB10Colors.LightInkSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open My Files",
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FileManagerLightButton(
                        text = "+ Folder",
                        onClick = onQuickNewFolder,
                        modifier = Modifier.weight(1f)
                    )
                    FileManagerLightButton(
                        text = "+ Text File",
                        primary = true,
                        onClick = onQuickNewFile,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
        }

        // Quick Categories Header
        item(key = "cat-header") {
            SectionTitleStrip(title = "QUICK CATEGORIES", meta = "6 LOCATIONS")
        }

        // 2-Column Bright White Category Tiles Grid
        item(key = "cat-grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { tile ->
                            CategoryTileCard(
                                data = tile,
                                onClick = { onOpenPath(tile.targetPath) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
        }

        // Recent Files Section
        item(key = "recent-header") {
            SectionTitleStrip(title = "RECENT FILES", meta = "QUICK PREVIEW")
        }

        items(recentFiles, key = { "recent-${it.id}" }) { file ->
            FileListItemRow(
                node = file,
                showParentPath = true,
                onClick = { onOpenFile(file) }
            )
        }
    }
}

@Composable
private fun CategoryTileCard(
    data: QuickCategoryTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(BB10Colors.LightSurface)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        // Vivid category top highlight strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(data.accent)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(data.accent.copy(alpha = 0.14f))
                        .border(1.dp, data.accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = data.title,
                        tint = data.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BB10Colors.LightInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (data.fileCount == 1) "1 file" else "${data.fileCount} files",
                        fontSize = 11.sp,
                        color = BB10Colors.LightInkSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatFileSize(data.totalBytes),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = data.accent,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = BB10Colors.LightInkMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            // Crisp Size Ratio Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.LightSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(data.capacityRatio)
                        .fillMaxHeight()
                        .background(data.accent)
                )
            }
        }
    }
}

@Composable
private fun DirectoryBrowserView(
    directory: Z30FileNode,
    filterQuery: String,
    onFilterQueryChange: (String) -> Unit,
    sortMode: FileSortMode,
    sortAscending: Boolean,
    onCycleSort: () -> Unit,
    onToggleSortOrder: () -> Unit,
    onNavigateToPath: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onGoRootCategories: () -> Unit,
    onOpenFile: (Z30FileNode) -> Unit,
    onCreateFolder: () -> Unit,
    onCreateTextFile: () -> Unit,
    onRenameNode: (Z30FileNode) -> Unit,
    onDeleteNode: (Z30FileNode) -> Unit
) {
    val isWritableSandbox = directory.isRealLocalFile && directory.realFile != null
    val segments = remember(directory.path) {
        val parts = directory.path.split('/').filter { it.isNotBlank() }
        var acc = ""
        parts.map { part ->
            acc = "$acc/$part"
            part to acc
        }
    }

    val sortedChildren = remember(directory, filterQuery, sortMode, sortAscending) {
        val q = filterQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) {
            directory.children
        } else {
            directory.children.filter { it.name.lowercase(Locale.US).contains(q) }
        }
        sortNodes(filtered, sortMode, sortAscending)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        // Breadcrumb Navigation Bar (Crisp light surface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(BB10Colors.LightSurface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
                    .clickable(onClick = onGoRootCategories),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Categories Home",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                segments.forEachIndexed { index, (label, path) ->
                    val isLast = index == segments.lastIndex
                    if (index > 0) {
                        Text(
                            text = "/",
                            fontSize = 12.sp,
                            color = BB10Colors.LightInkMuted,
                            modifier = Modifier.padding(horizontal = 5.dp)
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLast) BB10Colors.ElectricBluePressed else BB10Colors.LightInkSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable(enabled = !isLast) { onNavigateToPath(path) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(BB10Colors.LightCanvas)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
                    .clickable(onClick = onNavigateUp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = "Up One Level",
                        tint = BB10Colors.LightInkPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "UP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = BB10Colors.LightInkPrimary
                    )
                }
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Inline Filter + Sort Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BB10LightTextField(
                value = filterQuery,
                onValueChange = onFilterQueryChange,
                placeholder = "Filter in ${directory.name}...",
                modifier = Modifier.weight(1f)
            )
            SortControlChip(
                sortMode = sortMode,
                ascending = sortAscending,
                onCycleSort = onCycleSort,
                onToggleOrder = onToggleSortOrder
            )
        }
        BB10Divider(color = BB10Colors.LightDivider)

        // Writable Local Storage Action Strip (+ Folder / + Text File) inside App Sandbox
        if (isWritableSandbox) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFEBF7FC))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.LightSurface)
                        .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(3.dp))
                        .clickable(onClick = onCreateFolder)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = "New Folder",
                        tint = BB10Colors.ElectricBluePressed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ FOLDER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = BB10Colors.ElectricBluePressed
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BB10Colors.ElectricBlue)
                        .border(1.dp, BB10Colors.ElectricBluePressed, RoundedCornerShape(3.dp))
                        .clickable(onClick = onCreateTextFile)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = "New Text File",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ TEXT FILE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = Color.White
                    )
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
        }

        // Directory Item Listing
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.LightCanvas),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            // Explicit Parent Directory Row
            item(key = "parent-dir-row") {
                val parentLabel = parentPathOf(directory.path)?.substringAfterLast('/') ?: "Quick Categories"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BB10Colors.LightSubtle.copy(alpha = 0.6f))
                        .clickable(onClick = onNavigateUp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(BB10Colors.LightSurface)
                                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = "Parent",
                                tint = BB10Colors.ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "..",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BB10Colors.LightInkPrimary
                            )
                            Text(
                                text = "Back to $parentLabel",
                                fontSize = 11.sp,
                                color = BB10Colors.LightInkSecondary
                            )
                        }
                    }
                    BB10Divider(color = BB10Colors.LightDivider)
                }
            }

            if (sortedChildren.isEmpty()) {
                item(key = "empty-dir") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                filterQuery.isNotBlank() -> "No files match \"$filterQuery\""
                                isWritableSandbox -> "My Files is empty — tap + Folder or + Text File above"
                                else -> "Folder is empty"
                            },
                            style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                        )
                    }
                }
            } else {
                items(sortedChildren, key = { it.id }) { node ->
                    val canMutate = isWritableSandbox && node.isRealLocalFile && node.realFile != null
                    FileListItemRow(
                        node = node,
                        showParentPath = false,
                        onClick = {
                            if (node.isDirectory) {
                                onNavigateToPath(node.path)
                            } else {
                                onOpenFile(node)
                            }
                        },
                        onRename = if (canMutate) {
                            { onRenameNode(node) }
                        } else null,
                        onDelete = if (canMutate) {
                            { onDeleteNode(node) }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchView(
    allFiles: List<Z30FileNode>,
    query: String,
    onQueryChange: (String) -> Unit,
    typeFilter: FileNodeType?,
    onTypeFilterChange: (FileNodeType?) -> Unit,
    sortMode: FileSortMode,
    sortAscending: Boolean,
    onCycleSort: () -> Unit,
    onOpenFile: (Z30FileNode) -> Unit
) {
    val results = remember(allFiles, query, typeFilter, sortMode, sortAscending) {
        val q = query.trim().lowercase(Locale.US)
        val filtered = allFiles.filter { node ->
            val matchesQuery = q.isEmpty() ||
                node.name.lowercase(Locale.US).contains(q) ||
                node.path.lowercase(Locale.US).contains(q)
            val matchesType = typeFilter == null || node.type == typeFilter
            matchesQuery && matchesType
        }
        sortNodes(filtered, sortMode, sortAscending)
    }

    val filterOptions = listOf(
        null to "ALL",
        FileNodeType.DOCUMENT to "DOCS",
        FileNodeType.IMAGE to "IMG",
        FileNodeType.AUDIO to "AUDIO",
        FileNodeType.VIDEO to "VIDEO"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.LightCanvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BB10LightTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Search filename or path...",
                modifier = Modifier.weight(1f)
            )
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BB10Colors.LightSurface)
                        .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = BB10Colors.LightInkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // File Type Filter Row + Sort
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSurface)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            filterOptions.forEach { (type, label) ->
                val active = typeFilter == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) Color(0xFFE0F4FC) else BB10Colors.LightCanvas)
                        .border(
                            width = 1.dp,
                            color = if (active) BB10Colors.ElectricBlue else BB10Colors.LightDivider,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clickable { onTypeFilterChange(type) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) BB10Colors.ElectricBluePressed else BB10Colors.LightInkSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.LightSubtle)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${results.size} MATCHING FILES",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(BB10Colors.LightSurface)
                    .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
                    .clickable(onClick = onCycleSort)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "SORT: ${sortMode.label.uppercase(Locale.US)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = BB10Colors.ElectricBluePressed
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No files found matching your search",
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(results, key = { "search-${it.id}" }) { file ->
                    FileListItemRow(
                        node = file,
                        showParentPath = true,
                        onClick = { onOpenFile(file) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageInfoView(
    rootNode: Z30FileNode,
    categories: List<QuickCategoryTileData>,
    sandboxInfo: SandboxStorageInfo,
    onBrowseSandbox: () -> Unit,
    onRefresh: () -> Unit
) {
    val totalIndexed = remember(rootNode) { sumSizeRecursive(rootNode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(BB10Colors.LightCanvas)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Storage Breakdown Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "DEVICE STORAGE BREAKDOWN",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatFileSize(totalIndexed),
                    style = BB10Typography.DisplayHero.copy(color = BB10Colors.LightInkPrimary),
                    fontSize = 30.sp
                )
                Text(
                    text = "${countFilesRecursive(rootNode)} total indexed files across 6 roots",
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary)
                )
                Spacer(modifier = Modifier.height(12.dp))
                StorageSegmentedBar(
                    segments = categories.take(5).map { it.accent to it.totalBytes.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                categories.take(5).forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(cat.accent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cat.title,
                            style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${cat.fileCount} files",
                            fontSize = 11.sp,
                            color = BB10Colors.LightInkSecondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatFileSize(cat.totalBytes),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BB10Colors.LightInkPrimary
                        )
                    }
                    BB10Divider(color = BB10Colors.LightDivider.copy(alpha = 0.7f))
                }
            }
        }

        // Local Android Sandbox Inspection Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "REAL APP SANDBOX INSPECTION",
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
            )
            PropertyMetaRow(label = "Directory", value = sandboxInfo.filesDirPath)
            PropertyMetaRow(
                label = "Access Mode",
                value = when {
                    sandboxInfo.readable && sandboxInfo.writable -> "Read / Write (App Sandbox)"
                    sandboxInfo.readable -> "Read-Only Safe Scan"
                    else -> "Restricted"
                }
            )
            PropertyMetaRow(label = "Sandbox Entries", value = "${sandboxInfo.realFileCount} real entries")
            PropertyMetaRow(label = "Partition Free", value = formatFileSize(sandboxInfo.usableBytes))

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileManagerLightButton(
                    text = "Refresh Scan",
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f)
                )
                FileManagerLightButton(
                    text = "Open Sandbox",
                    primary = true,
                    onClick = onBrowseSandbox,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FileListItemRow(
    node: Z30FileNode,
    showParentPath: Boolean,
    onClick: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BB10Colors.LightSurface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Crisp BB10 File Type Badge
            Column(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(node.type.accentColor.copy(alpha = 0.13f))
                    .border(1.dp, node.type.accentColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = node.iconVector(),
                    contentDescription = node.type.displayName,
                    tint = node.type.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = node.extensionLabel(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = node.type.accentColor,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitleText = when {
                    node.isDirectory -> {
                        val count = node.children.size
                        val tag = if (node.isRealLocalFile) " · Sandbox" else ""
                        "${if (count == 1) "1 item" else "$count items"}$tag · ${node.modifiedAt}"
                    }
                    showParentPath -> {
                        val parent = parentPathOf(node.path)?.removePrefix("/") ?: "Device"
                        "$parent · ${node.modifiedAt}"
                    }
                    else -> "${node.type.displayName} · ${node.modifiedAt}"
                }
                Text(
                    text = subtitleText,
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkSecondary),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            if (onRename != null && onDelete != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(BB10Colors.LightCanvas)
                            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(3.dp))
                            .clickable(onClick = onRename),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DriveFileRenameOutline,
                            contentDescription = "Rename",
                            tint = BB10Colors.ElectricBluePressed,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFFDF0F0))
                            .border(1.dp, BB10Colors.AlertRed.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete",
                            tint = BB10Colors.AlertRed,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } else if (node.isDirectory) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Open Folder",
                    tint = BB10Colors.LightInkMuted,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = formatFileSize(node.sizeBytes),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BB10Colors.LightInkSecondary
                )
            }
        }
        BB10Divider(color = BB10Colors.LightDivider)
    }
}

@Composable
private fun SortControlChip(
    sortMode: FileSortMode,
    ascending: Boolean,
    onCycleSort: () -> Unit,
    onToggleOrder: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(BB10Colors.LightSurface)
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onCycleSort)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = "Sort Mode",
                tint = BB10Colors.ElectricBlue,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = sortMode.label.uppercase(Locale.US),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = BB10Colors.LightInkPrimary
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight(0.6f)
                .background(BB10Colors.LightDivider)
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onToggleOrder)
                .padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (ascending) "▲" else "▼",
                fontSize = 10.sp,
                color = BB10Colors.ElectricBluePressed
            )
        }
    }
}

@Composable
private fun FilePropertiesPreviewOverlay(
    node: Z30FileNode,
    onShare: (Z30FileNode) -> Unit,
    onSaveText: (Z30FileNode, String) -> Unit,
    onRename: (Z30FileNode) -> Unit,
    onDelete: (Z30FileNode) -> Unit,
    onClose: () -> Unit
) {
    val previewText = remember(node) { readSafePreviewText(node) }
    val canEditText = node.isRealLocalFile && node.realFile != null && node.isTextPreviewable()
    val canMutate = node.isRealLocalFile && node.realFile != null
    var isEditing by remember(node.id) { mutableStateOf(false) }
    var editableBody by remember(node.id, previewText) { mutableStateOf(previewText.orEmpty()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(node.type.accentColor)
            )

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightSurface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(node.type.accentColor.copy(alpha = 0.14f))
                        .border(1.dp, node.type.accentColor, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = node.iconVector(),
                        contentDescription = null,
                        tint = node.type.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.name,
                        style = BB10Typography.BodyPrimary.copy(color = BB10Colors.LightInkPrimary),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${node.type.displayName} · .${node.extensionLabel().lowercase(Locale.US)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = node.type.accentColor
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = BB10Colors.LightInkSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onClose)
                )
            }
            BB10Divider(color = BB10Colors.LightDivider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FILE PROPERTIES",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed)
                )
                PropertyMetaRow(label = "Path", value = node.path)
                PropertyMetaRow(label = "Type", value = "${node.type.displayName} (${node.extensionLabel()})")
                PropertyMetaRow(label = "Size", value = "${formatFileSize(node.sizeBytes)} (${node.sizeBytes} bytes)")
                PropertyMetaRow(label = "Modified", value = node.modifiedAt)
                PropertyMetaRow(
                    label = "Source",
                    value = if (node.isRealLocalFile) "Local Android App Sandbox" else "Z30 Device Storage"
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "EDIT TEXT FILE" else "QUICK PREVIEW",
                        style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                        modifier = Modifier.weight(1f)
                    )
                    if (canEditText) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isEditing) BB10Colors.ElectricBlue else BB10Colors.LightCanvas)
                                .border(
                                    1.dp,
                                    if (isEditing) BB10Colors.ElectricBluePressed else BB10Colors.LightDivider,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable {
                                    if (isEditing) {
                                        onSaveText(node, editableBody)
                                        isEditing = false
                                    } else {
                                        isEditing = true
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isEditing) "SAVE TEXT" else "EDIT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isEditing) Color.White else BB10Colors.ElectricBluePressed
                            )
                        }
                    }
                }

                if (isEditing && canEditText) {
                    BB10LightTextField(
                        value = editableBody,
                        onValueChange = { editableBody = it },
                        placeholder = "Enter file content...",
                        singleLine = false,
                        modifier = Modifier.height(140.dp)
                    )
                } else if (previewText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFF6F8FB))
                            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = previewText.ifBlank { "(Empty text file)" },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = BB10Colors.LightInkPrimary
                        )
                    }
                } else {
                    IndustrialMediaPreviewCard(node = node)
                }
            }

            BB10Divider(color = BB10Colors.LightDivider)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canMutate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FileManagerLightButton(
                            text = "Rename",
                            onClick = { onRename(node) },
                            modifier = Modifier.weight(1f)
                        )
                        FileManagerLightButton(
                            text = "Delete",
                            destructive = true,
                            onClick = { onDelete(node) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FileManagerLightButton(
                        text = "Share",
                        onClick = { onShare(node) },
                        modifier = Modifier.weight(1f)
                    )
                    FileManagerLightButton(
                        text = "Close",
                        primary = true,
                        onClick = onClose,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun IndustrialMediaPreviewCard(node: Z30FileNode) {
    val accent = node.type.accentColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFF6F8FB))
            .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(4.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            when (node.type) {
                FileNodeType.AUDIO -> {
                    val bars = 28
                    val barW = size.width / (bars * 1.6f)
                    for (i in 0 until bars) {
                        val hFactor = ((i * 7 + 3) % 10 + 2) / 12f
                        val barH = size.height * hFactor
                        val x = i * (size.width / bars) + 4f
                        drawRect(
                            color = accent.copy(alpha = 0.82f),
                            topLeft = Offset(x, (size.height - barH) / 2f),
                            size = Size(barW, barH)
                        )
                    }
                }
                else -> {
                    // Technical industrial wireframe grid preview
                    val step = 18.dp.toPx()
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(
                            color = BB10Colors.LightDivider,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(
                            color = BB10Colors.LightDivider,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                    drawRect(
                        color = accent.copy(alpha = 0.16f),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.16f),
                        size = Size(size.width * 0.64f, size.height * 0.68f)
                    )
                    drawLine(
                        color = accent,
                        start = Offset(size.width * 0.18f, size.height * 0.16f),
                        end = Offset(size.width * 0.82f, size.height * 0.16f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${node.type.displayName} binary asset · ${node.extensionLabel()} (${formatFileSize(node.sizeBytes)})",
            fontSize = 11.sp,
            color = BB10Colors.LightInkSecondary
        )
    }
}

@Composable
private fun StorageSegmentedBar(
    segments: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(BB10Colors.LightSubtle)
    ) {
        var currentX = 0f
        segments.forEach { (color, value) ->
            val segWidth = (value / total) * size.width
            if (segWidth > 0f) {
                drawRect(
                    color = color,
                    topLeft = Offset(currentX, 0f),
                    size = Size(segWidth, size.height)
                )
                currentX += segWidth + 2f
            }
        }
    }
}

@Composable
private fun SectionTitleStrip(title: String, meta: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BB10Colors.LightSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = meta,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = BB10Colors.LightInkSecondary
            )
        }
        BB10Divider(color = BB10Colors.LightDivider)
    }
}

@Composable
private fun PropertyMetaRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label.uppercase(Locale.US),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = BB10Colors.LightInkSecondary,
                modifier = Modifier.width(82.dp)
            )
            Text(
                text = value,
                fontSize = 12.sp,
                color = BB10Colors.LightInkPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        BB10Divider(color = BB10Colors.LightDivider.copy(alpha = 0.7f))
    }
}

@Composable
private fun FileManagerLightButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false
) {
    val bgBrush = when {
        primary -> Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
        destructive -> Brush.verticalGradient(listOf(BB10Colors.AlertRed, Color(0xFFB82B2E)))
        else -> Brush.verticalGradient(listOf(BB10Colors.LightSurface, BB10Colors.LightSubtle))
    }
    val borderColor = when {
        primary -> Color(0xFF0088B8)
        destructive -> Color(0xFF9F2225)
        else -> BB10Colors.LightDivider
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (primary || destructive) Color.White else BB10Colors.LightInkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CreateFolderOverlay(
    parentDir: File,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "NEW FOLDER",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                    fontSize = 12.sp
                )
                Text(
                    text = "Location: ${parentDir.name}",
                    fontSize = 11.sp,
                    color = BB10Colors.LightInkSecondary
                )
                BB10LightTextField(
                    value = folderName,
                    onValueChange = {
                        folderName = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    placeholder = "e.g. Project Notes"
                )
                if (showError) {
                    Text(
                        text = "Enter a valid folder name",
                        fontSize = 11.sp,
                        color = BB10Colors.AlertRed
                    )
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileManagerLightButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                FileManagerLightButton(
                    text = "Create Folder",
                    primary = true,
                    onClick = {
                        if (sanitizeLocalName(folderName).isEmpty()) {
                            showError = true
                        } else {
                            onConfirm(folderName)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CreateTextFileOverlay(
    parentDir: File,
    onDismiss: () -> Unit,
    onConfirm: (fileName: String, content: String) -> Unit
) {
    var fileName by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "NEW TEXT FILE (.TXT)",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                    fontSize = 12.sp
                )
                Text(
                    text = "Location: ${parentDir.name}",
                    fontSize = 11.sp,
                    color = BB10Colors.LightInkSecondary
                )
                BB10LightTextField(
                    value = fileName,
                    onValueChange = {
                        fileName = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    placeholder = "e.g. field_log.txt"
                )
                if (showError) {
                    Text(
                        text = "Enter a valid file name",
                        fontSize = 11.sp,
                        color = BB10Colors.AlertRed
                    )
                }
                BB10LightTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = "Write file contents...",
                    singleLine = false,
                    modifier = Modifier.height(120.dp)
                )
            }
            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileManagerLightButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                FileManagerLightButton(
                    text = "Create File",
                    primary = true,
                    onClick = {
                        if (sanitizeLocalName(fileName).isEmpty()) {
                            showError = true
                        } else {
                            onConfirm(fileName, body)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RenameNodeOverlay(
    node: Z30FileNode,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newName by remember(node.id) { mutableStateOf(node.name) }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.ElectricBlue)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (node.isDirectory) "RENAME FOLDER" else "RENAME FILE",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.ElectricBluePressed),
                    fontSize = 12.sp
                )
                BB10LightTextField(
                    value = newName,
                    onValueChange = {
                        newName = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    placeholder = "Enter new name"
                )
                if (showError) {
                    Text(
                        text = "Name cannot be empty",
                        fontSize = 11.sp,
                        color = BB10Colors.AlertRed
                    )
                }
            }
            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileManagerLightButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                FileManagerLightButton(
                    text = "Rename",
                    primary = true,
                    onClick = {
                        if (sanitizeLocalName(newName).isEmpty()) {
                            showError = true
                        } else {
                            onConfirm(newName)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DeleteConfirmOverlay(
    node: Z30FileNode,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BB10Colors.LightSurface)
                .border(1.dp, BB10Colors.LightDivider, RoundedCornerShape(6.dp))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(BB10Colors.AlertRed)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (node.isDirectory) "DELETE FOLDER" else "DELETE FILE",
                    style = BB10Typography.SectionHeader.copy(color = BB10Colors.AlertRed),
                    fontSize = 12.sp
                )
                Text(
                    text = "Permanently delete \"${node.name}\"${if (node.isDirectory) " and all of its contents" else ""} from local App Sandbox?",
                    style = BB10Typography.BodySecondary.copy(color = BB10Colors.LightInkPrimary),
                    fontSize = 13.sp
                )
            }
            BB10Divider(color = BB10Colors.LightDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BB10Colors.LightCanvas)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileManagerLightButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                FileManagerLightButton(
                    text = "Delete",
                    destructive = true,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FileManagerOverflowMenu(
    sortMode: FileSortMode,
    onDismiss: () -> Unit,
    onSelectSort: (FileSortMode) -> Unit,
    onReturnCategories: () -> Unit,
    onRefreshSandbox: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            modifier = Modifier
                .padding(end = 8.dp, bottom = 62.dp)
                .width(220.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BB10Colors.SurfaceElevated)
                .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(4.dp))
                .clickable(enabled = false) {}
        ) {
            FileOverflowAction(
                icon = Icons.Filled.Home,
                label = "Quick Categories",
                onClick = onReturnCategories
            )
            BB10Divider()
            FileOverflowAction(
                icon = Icons.Filled.Refresh,
                label = "Refresh Local Sandbox",
                onClick = onRefreshSandbox
            )
            BB10Divider()
            FileSortMode.entries.forEach { mode ->
                FileOverflowAction(
                    icon = Icons.AutoMirrored.Filled.Sort,
                    label = "Sort by ${mode.label}${if (mode == sortMode) " ✓" else ""}",
                    onClick = { onSelectSort(mode) }
                )
                if (mode != FileSortMode.entries.last()) {
                    BB10Divider()
                }
            }
        }
    }
}

@Composable
private fun FileOverflowAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BB10Colors.ElectricBlue,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = BB10Typography.BodyPrimary,
            fontSize = 13.sp
        )
    }
}

private fun sortNodes(
    nodes: List<Z30FileNode>,
    mode: FileSortMode,
    ascending: Boolean
): List<Z30FileNode> {
    val comparator = when (mode) {
        FileSortMode.NAME -> compareBy<Z30FileNode> { it.name.lowercase(Locale.US) }
        FileSortMode.SIZE -> compareBy<Z30FileNode> { it.sizeBytes }.thenBy { it.name.lowercase(Locale.US) }
        FileSortMode.DATE -> compareBy<Z30FileNode> { it.modifiedEpochMs }.thenBy { it.name.lowercase(Locale.US) }
    }
    val orderedComparator = if (ascending) comparator else comparator.reversed()
    // Keep directories grouped before files
    return nodes.sortedWith(compareByDescending<Z30FileNode> { it.isDirectory }.then(orderedComparator))
}
