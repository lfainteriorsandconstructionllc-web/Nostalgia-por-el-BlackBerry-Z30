package com.lfa.bbz30.browser

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ChromeReaderMode
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TabletMac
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookDivider
import com.lfa.bbz30.designsystem.PlayBookTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class BrowserDrawerTab(val label: String) {
    BOOKMARKS("BOOKMARKS"),
    HISTORY("HISTORY")
}

@Composable
fun PlayBookBrowserShellScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val persisted = remember(context) { BrowserPersistence.load(context) }

    val webViewPool = rememberPlayBookWebViewPool()
    var tabs by remember { mutableStateOf(BrowserDefaults.initialTabs()) }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    var nextTabCounter by remember { mutableIntStateOf(2) }
    var bookmarks by remember { mutableStateOf(persisted.bookmarks) }
    var history by remember { mutableStateOf(persisted.history) }
    var showBookmarksDrawer by remember { mutableStateOf(false) }
    var drawerTab by remember { mutableStateOf(BrowserDrawerTab.BOOKMARKS) }

    // Find in Page state
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveOrdinal by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember { mutableStateOf(activeTab.displayUrl) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(bookmarks) {
        BrowserPersistence.saveBookmarks(context, bookmarks)
    }

    LaunchedEffect(history) {
        BrowserPersistence.saveHistory(context, history)
    }

    LaunchedEffect(activeTab.id, activeTab.displayUrl) {
        urlInput = activeTab.displayUrl
    }

    LaunchedEffect(activeTab.id) {
        if (showFindBar) {
            if (activeTab.url == PLAYBOOK_HOME_URL) {
                showFindBar = false
                findQuery = ""
                findActiveOrdinal = 0
                findTotalMatches = 0
            } else if (findQuery.isNotBlank()) {
                webViewPool.findInPage(activeTab.id, findQuery)
            }
        }
    }

    fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url == PLAYBOOK_HOME_URL) return
        val top = history.firstOrNull()
        if (top != null && top.url.equals(url, ignoreCase = true)) {
            if (title.isNotBlank() && top.title != title) {
                history = listOf(top.copy(title = title)) + history.drop(1)
            }
            return
        }
        val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
        val entry = BrowserHistoryEntry(
            id = "hist_${System.currentTimeMillis()}",
            title = title.ifBlank { extractHostLabel(url) },
            url = url,
            visitedAt = stamp
        )
        history = (listOf(entry) + history).take(80)
    }

    fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        tabs = tabs.map { if (it.id == tabId) transform(it) else it }
    }

    fun navigateTab(tabId: String, rawInput: String) {
        val normalized = normalizeBrowserInput(rawInput)
        if (normalized == PLAYBOOK_HOME_URL) {
            webViewPool.navigate(tabId, PLAYBOOK_HOME_URL)
            updateTab(tabId) {
                it.copy(
                    title = "PlayBook Start",
                    url = PLAYBOOK_HOME_URL,
                    displayUrl = PLAYBOOK_HOME_URL,
                    isLoading = false,
                    progress = 100,
                    errorMessage = null
                )
            }
        } else {
            updateTab(tabId) {
                it.copy(
                    title = extractHostLabel(normalized),
                    url = normalized,
                    displayUrl = normalized,
                    isLoading = true,
                    progress = 12,
                    errorMessage = null
                )
            }
            webViewPool.navigate(tabId, normalized)
        }
    }

    fun openNewTab(targetUrl: String = PLAYBOOK_HOME_URL) {
        val newId = "tab_${nextTabCounter++}"
        val normalized = normalizeBrowserInput(targetUrl)
        val newTab = if (normalized == PLAYBOOK_HOME_URL) {
            BrowserTab(
                id = newId,
                title = "PlayBook Start",
                url = PLAYBOOK_HOME_URL,
                displayUrl = PLAYBOOK_HOME_URL
            )
        } else {
            BrowserTab(
                id = newId,
                title = extractHostLabel(normalized),
                url = normalized,
                displayUrl = normalized,
                isLoading = true,
                progress = 15
            )
        }
        tabs = tabs + newTab
        activeTabId = newId
    }

    fun closeTab(tabId: String) {
        webViewPool.destroyTab(tabId)
        if (tabs.size <= 1) {
            val freshId = "tab_${nextTabCounter++}"
            tabs = listOf(
                BrowserTab(
                    id = freshId,
                    title = "PlayBook Start",
                    url = PLAYBOOK_HOME_URL,
                    displayUrl = PLAYBOOK_HOME_URL
                )
            )
            activeTabId = freshId
            return
        }
        val closingIdx = tabs.indexOfFirst { it.id == tabId }.coerceAtLeast(0)
        val remaining = tabs.filterNot { it.id == tabId }
        tabs = remaining
        if (activeTabId == tabId) {
            val nextIdx = closingIdx.coerceAtMost(remaining.lastIndex)
            activeTabId = remaining[nextIdx].id
        }
    }

    val isCurrentBookmarked = activeTab.url != PLAYBOOK_HOME_URL &&
        bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }

    fun toggleBookmarkForActiveTab() {
        if (activeTab.url == PLAYBOOK_HOME_URL) return
        if (isCurrentBookmarked) {
            bookmarks = bookmarks.filterNot { it.url.equals(activeTab.url, ignoreCase = true) }
        } else {
            val host = extractHostLabel(activeTab.url)
            val badge = host.take(2).uppercase()
            bookmarks = listOf(
                BrowserBookmark(
                    id = "bm_${System.currentTimeMillis()}",
                    title = activeTab.title.ifBlank { host },
                    subtitle = host,
                    url = activeTab.url,
                    badgeText = badge,
                    accentColor = PlayBookColors.PlayBookRoyalBlue
                )
            ) + bookmarks
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (activeTab.isLoading) (activeTab.progress / 100f).coerceIn(0.08f, 1f) else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "browserProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        // =================================================================
        // 1. TOP TAB STRIP (36.dp brushed silver/chrome metallic bar)
        // =================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFC8D0DA), Color(0xFFAEBAC7)))
                )
                .padding(start = 6.dp, end = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEach { tab ->
                    PlayBookBrowserTabItem(
                        tab = tab,
                        selected = tab.id == activeTab.id,
                        onSelect = { activeTabId = tab.id },
                        onClose = { closeTab(tab.id) }
                    )
                }

                // + New Tab brushed chrome button
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp, bottom = 4.dp)
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarBottom))
                        )
                        .border(1.dp, Color(0xFF8C99AA), RoundedCornerShape(4.dp))
                        .clickable { openNewTab() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "New Tab",
                        tint = PlayBookColors.InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Minimize browser brushed chrome button
            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .size(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarBottom))
                    )
                    .border(1.dp, Color(0xFF8C99AA), RoundedCornerShape(4.dp))
                    .clickable(onClick = onMinimize),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Minimize Browser",
                    tint = PlayBookColors.InkPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // =================================================================
        // 2. NAVIGATION TOOLBAR (Responsive brushed silver metallic chrome bar)
        // =================================================================
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compactPhone = maxWidth < 580.dp
            val submitUrl = {
                focusManager.clearFocus()
                navigateTab(activeTab.id, urlInput)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                PlayBookColors.ChromeToolbarTop,
                                Color(0xFFE0E6EE),
                                PlayBookColors.ChromeToolbarBottom
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = if (compactPhone) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BrowserNavButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        enabled = activeTab.canGoBack && activeTab.url != PLAYBOOK_HOME_URL,
                        onClick = { webViewPool.goBack(activeTab.id) }
                    )
                    if (!compactPhone) {
                        BrowserNavButton(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Forward",
                            enabled = activeTab.canGoForward && activeTab.url != PLAYBOOK_HOME_URL,
                            onClick = { webViewPool.goForward(activeTab.id) }
                        )
                    }
                    BrowserNavButton(
                        icon = if (activeTab.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                        contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                        enabled = activeTab.url != PLAYBOOK_HOME_URL,
                        onClick = {
                            if (activeTab.isLoading) {
                                webViewPool.stop(activeTab.id)
                                updateTab(activeTab.id) { it.copy(isLoading = false, progress = 100) }
                            } else {
                                updateTab(activeTab.id) { it.copy(errorMessage = null, isLoading = true, progress = 18) }
                                webViewPool.reload(activeTab.id)
                            }
                        }
                    )
                    BrowserNavButton(
                        icon = Icons.Filled.Home,
                        contentDescription = "PlayBook Start Portal",
                        enabled = true,
                        active = activeTab.url == PLAYBOOK_HOME_URL,
                        onClick = { navigateTab(activeTab.id, PLAYBOOK_HOME_URL) }
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(
                                width = 1.dp,
                                color = if (activeTab.isLoading) PlayBookColors.PlayBookRoyalBlue
                                else Color(0xFF9EAAB8),
                                shape = RoundedCornerShape(5.dp)
                            )
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (activeTab.url.startsWith("https://")) Icons.Filled.Lock else Icons.Filled.Language,
                            contentDescription = "Protocol",
                            tint = if (activeTab.url.startsWith("https://")) Color(0xFF1F8E50)
                            else PlayBookColors.PlayBookRoyalBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (urlInput.isEmpty()) {
                                Text(
                                    text = "URL o buscar...",
                                    fontSize = 12.sp,
                                    color = PlayBookColors.InkMuted,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                singleLine = true,
                                textStyle = PlayBookTypography.Body.copy(
                                    fontSize = 12.5.sp,
                                    color = PlayBookColors.InkPrimary
                                ),
                                cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { submitUrl() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (urlInput.isNotEmpty() && urlInput != activeTab.displayUrl) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear Address",
                                tint = PlayBookColors.InkMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { urlInput = "" }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "IR",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(PlayBookColors.PlayBookRoyalBlue)
                                .clickable { submitUrl() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (!compactPhone) {
                        BrowserNavButton(
                            icon = Icons.AutoMirrored.Filled.ChromeReaderMode,
                            contentDescription = "Reading Mode",
                            enabled = activeTab.url != PLAYBOOK_HOME_URL,
                            active = activeTab.isReadingMode,
                            onClick = {
                                val nextReader = !activeTab.isReadingMode
                                updateTab(activeTab.id) { it.copy(isReadingMode = nextReader) }
                                webViewPool.applyReadingMode(activeTab.id, nextReader)
                            }
                        )
                        BrowserNavButton(
                            icon = Icons.Filled.FindInPage,
                            contentDescription = "Find in Page",
                            enabled = activeTab.url != PLAYBOOK_HOME_URL,
                            active = showFindBar,
                            onClick = {
                                if (showFindBar) {
                                    webViewPool.clearFindMatches(activeTab.id)
                                    showFindBar = false
                                    findQuery = ""
                                    findActiveOrdinal = 0
                                    findTotalMatches = 0
                                } else {
                                    showFindBar = true
                                }
                            }
                        )
                        BrowserNavButton(
                            icon = if (activeTab.isDesktopMode) Icons.Filled.DesktopWindows else Icons.Filled.TabletMac,
                            contentDescription = "Desktop Mode",
                            enabled = true,
                            active = activeTab.isDesktopMode,
                            onClick = {
                                val nextDesktop = !activeTab.isDesktopMode
                                updateTab(activeTab.id) {
                                    it.copy(
                                        isDesktopMode = nextDesktop,
                                        isReadingMode = false,
                                        isLoading = it.url != PLAYBOOK_HOME_URL
                                    )
                                }
                                webViewPool.setDesktopUserAgent(activeTab.id, nextDesktop, reloadIfLoaded = true)
                            }
                        )
                        BrowserNavButton(
                            icon = if (isCurrentBookmarked) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Toggle Bookmark",
                            enabled = activeTab.url != PLAYBOOK_HOME_URL,
                            active = isCurrentBookmarked,
                            onClick = { toggleBookmarkForActiveTab() }
                        )
                    }
                    BrowserNavButton(
                        icon = Icons.Filled.Bookmarks,
                        contentDescription = "Bookmarks & History Drawer",
                        enabled = true,
                        active = showBookmarksDrawer,
                        onClick = { showBookmarksDrawer = !showBookmarksDrawer }
                    )
                }

                if (compactPhone) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrowserNavButton(
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                enabled = activeTab.canGoForward && activeTab.url != PLAYBOOK_HOME_URL,
                                onClick = { webViewPool.goForward(activeTab.id) }
                            )
                            BrowserNavButton(
                                icon = Icons.AutoMirrored.Filled.ChromeReaderMode,
                                contentDescription = "Reading Mode",
                                enabled = activeTab.url != PLAYBOOK_HOME_URL,
                                active = activeTab.isReadingMode,
                                onClick = {
                                    val nextReader = !activeTab.isReadingMode
                                    updateTab(activeTab.id) { it.copy(isReadingMode = nextReader) }
                                    webViewPool.applyReadingMode(activeTab.id, nextReader)
                                }
                            )
                            BrowserNavButton(
                                icon = Icons.Filled.FindInPage,
                                contentDescription = "Find in Page",
                                enabled = activeTab.url != PLAYBOOK_HOME_URL,
                                active = showFindBar,
                                onClick = {
                                    if (showFindBar) {
                                        webViewPool.clearFindMatches(activeTab.id)
                                        showFindBar = false
                                        findQuery = ""
                                        findActiveOrdinal = 0
                                        findTotalMatches = 0
                                    } else {
                                        showFindBar = true
                                    }
                                }
                            )
                            BrowserNavButton(
                                icon = if (activeTab.isDesktopMode) Icons.Filled.DesktopWindows else Icons.Filled.TabletMac,
                                contentDescription = "Desktop Mode",
                                enabled = true,
                                active = activeTab.isDesktopMode,
                                onClick = {
                                    val nextDesktop = !activeTab.isDesktopMode
                                    updateTab(activeTab.id) {
                                        it.copy(
                                            isDesktopMode = nextDesktop,
                                            isReadingMode = false,
                                            isLoading = it.url != PLAYBOOK_HOME_URL
                                        )
                                    }
                                    webViewPool.setDesktopUserAgent(activeTab.id, nextDesktop, reloadIfLoaded = true)
                                }
                            )
                            BrowserNavButton(
                                icon = if (isCurrentBookmarked) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Toggle Bookmark",
                                enabled = activeTab.url != PLAYBOOK_HOME_URL,
                                active = isCurrentBookmarked,
                                onClick = { toggleBookmarkForActiveTab() }
                            )
                        }
                        Text(
                            text = if (activeTab.isDesktopMode) "WEB ESCRITORIO" else "PLAYBOOK WEBKIT",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookRoyalBlue
                        )
                    }
                }
            }
        }

        // =================================================================
        // 2B. PLAYBOOK FIND-IN-PAGE BAR (TOGGLED)
        // =================================================================
        if (showFindBar && activeTab.url != PLAYBOOK_HOME_URL) {
            PlayBookDivider(color = PlayBookColors.LightBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(
                        Brush.verticalGradient(listOf(PlayBookColors.PaperOffWhite, PlayBookColors.SidebarSilver))
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Find in Page",
                    tint = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(16.dp)
                )
                Row(
                    modifier = Modifier
                        .width(260.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(PlayBookColors.PaperWhite)
                        .border(1.dp, PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (findQuery.isEmpty()) {
                            Text(
                                text = "Find on page...",
                                fontSize = 11.5.sp,
                                color = PlayBookColors.InkMuted,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = findQuery,
                            onValueChange = { q ->
                                findQuery = q
                                if (q.isBlank()) {
                                    findActiveOrdinal = 0
                                    findTotalMatches = 0
                                }
                                webViewPool.findInPage(activeTab.id, q)
                            },
                            singleLine = true,
                            textStyle = PlayBookTypography.Body.copy(
                                fontSize = 12.sp,
                                color = PlayBookColors.InkPrimary
                            ),
                            cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                webViewPool.findNext(activeTab.id, true)
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Text(
                    text = when {
                        findQuery.isBlank() -> "Type to find"
                        findTotalMatches == 0 -> "0 matches"
                        else -> "${findActiveOrdinal + 1} / $findTotalMatches"
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = if (findTotalMatches > 0) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary
                )
                BrowserNavButton(
                    icon = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Previous Match",
                    enabled = findTotalMatches > 0,
                    onClick = { webViewPool.findNext(activeTab.id, false) }
                )
                BrowserNavButton(
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Next Match",
                    enabled = findTotalMatches > 0,
                    onClick = { webViewPool.findNext(activeTab.id, true) }
                )
                Spacer(modifier = Modifier.weight(1f))
                if (activeTab.isReadingMode) {
                    Text(
                        text = "READING MODE",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlayBookColors.PlayBookRoyalBlue
                    )
                }
                BrowserNavButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close Find Bar",
                    enabled = true,
                    onClick = {
                        webViewPool.clearFindMatches(activeTab.id)
                        showFindBar = false
                        findQuery = ""
                        findActiveOrdinal = 0
                        findTotalMatches = 0
                    }
                )
            }
        }

        // =================================================================
        // 3. THIN 2.dp ROYAL-BLUE LOADING PROGRESS BAR
        // =================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(PlayBookColors.LightBorder)
        ) {
            if (activeTab.isLoading && animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF145E9C), PlayBookColors.PlayBookRoyalBlue, PlayBookColors.PlayBookCyan)
                            )
                        )
                )
            }
        }

        // =================================================================
        // 4. CONTENT VIEWPORT + SLIDE-OVER LIGHT BOOKMARKS DRAWER
        // =================================================================
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeTab.url == PLAYBOOK_HOME_URL) {
                PlayBookStartPortal(
                    bookmarks = bookmarks,
                    onNavigate = { url -> navigateTab(activeTab.id, url) },
                    onOpenInNewTab = { url -> openNewTab(url) }
                )
            } else {
                PlayBookWebViewViewport(
                    tab = activeTab,
                    pool = webViewPool,
                    onTabUpdate = { id, transform -> updateTab(id, transform) },
                    onPageVisited = { title, url -> recordHistory(title, url) },
                    onFindResult = { tabId, activeOrdinal, totalMatches ->
                        if (tabId == activeTab.id) {
                            findActiveOrdinal = activeOrdinal
                            findTotalMatches = totalMatches
                        }
                    },
                    onRetry = {
                        updateTab(activeTab.id) {
                            it.copy(errorMessage = null, isLoading = true, progress = 16, isReadingMode = false)
                        }
                        webViewPool.reload(activeTab.id)
                    },
                    onGoHome = { navigateTab(activeTab.id, PLAYBOOK_HOME_URL) }
                )
            }

            if (showBookmarksDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { showBookmarksDrawer = false }
                )
                BookmarksDrawerPanel(
                    selectedTab = drawerTab,
                    onSelectTab = { drawerTab = it },
                    bookmarks = bookmarks,
                    history = history,
                    canAddCurrent = activeTab.url != PLAYBOOK_HOME_URL && !isCurrentBookmarked,
                    onAddCurrent = { toggleBookmarkForActiveTab() },
                    onOpenUrl = { url ->
                        showBookmarksDrawer = false
                        navigateTab(activeTab.id, url)
                    },
                    onOpenInNewTab = { url ->
                        showBookmarksDrawer = false
                        openNewTab(url)
                    },
                    onDeleteBookmark = { id ->
                        bookmarks = bookmarks.filterNot { it.id == id }
                    },
                    onClearHistory = {
                        history = emptyList()
                    },
                    onClose = { showBookmarksDrawer = false },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.86f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

// =========================================================================
// PLAYBOOK BRUSHED CHROME TRAPEZOID TAB & SILVER CHROME BUTTONS
// =========================================================================

@Composable
private fun PlayBookBrowserTabItem(
    tab: BrowserTab,
    selected: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(188.dp)
            .height(if (selected) 32.dp else 29.dp)
            .clickable(onClick = onSelect)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val slant = 8.dp.toPx()
            val tabPath = Path().apply {
                moveTo(0f, h)
                lineTo(slant, 2.dp.toPx())
                lineTo(w - slant, 2.dp.toPx())
                lineTo(w, h)
                close()
            }
            drawPath(
                path = tabPath,
                brush = Brush.verticalGradient(
                    colors = if (selected) {
                        listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop)
                    } else {
                        listOf(Color(0xFFD5DCE4), Color(0xFFBFC9D5))
                    }
                )
            )
            drawPath(
                path = tabPath,
                color = if (selected) Color(0xFF8C99AA) else Color(0xFF9AA6B4),
                style = Stroke(width = 1.dp.toPx())
            )
            if (selected) {
                drawLine(
                    color = PlayBookColors.PlayBookRoyalBlue,
                    start = Offset(slant + 2f, 2.dp.toPx()),
                    end = Offset(w - slant - 2f, 2.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 10.dp, top = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        when {
                            tab.isLoading -> PlayBookColors.PlayBookOrange
                            selected -> PlayBookColors.PlayBookRoyalBlue
                            else -> PlayBookColors.InkMuted
                        }
                    )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tab.title,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PlayBookColors.InkPrimary else PlayBookColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close Tab",
                    tint = if (selected) PlayBookColors.InkSecondary else PlayBookColors.InkMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun BrowserNavButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(
                when {
                    !enabled -> Brush.verticalGradient(listOf(PlayBookColors.PaperOffWhite, PlayBookColors.SidebarSilver))
                    active -> Brush.verticalGradient(listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C)))
                    else -> Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFE4EAF1), PlayBookColors.ChromeToolbarBottom))
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    !enabled -> PlayBookColors.LightBorder
                    active -> Color(0xFF0E4578)
                    else -> Color(0xFF9AA7B6)
                },
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> PlayBookColors.InkMuted.copy(alpha = 0.55f)
                active -> Color.White
                else -> PlayBookColors.InkPrimary
            },
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun BookmarksDrawerPanel(
    selectedTab: BrowserDrawerTab,
    onSelectTab: (BrowserDrawerTab) -> Unit,
    bookmarks: List<BrowserBookmark>,
    history: List<BrowserHistoryEntry>,
    canAddCurrent: Boolean,
    onAddCurrent: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(PlayBookColors.LightBorder)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(PlayBookColors.SidebarSilver)
                .clickable(enabled = false, onClick = {})
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTab == BrowserDrawerTab.BOOKMARKS) "BOOKMARKS (${bookmarks.size})" else "HISTORY (${history.size})",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.weight(1f)
                )
                if (selectedTab == BrowserDrawerTab.BOOKMARKS && canAddCurrent) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PlayBookColors.PlayBookRoyalBlue)
                            .clickable(onClick = onAddCurrent)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+ Save Page",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (selectedTab == BrowserDrawerTab.HISTORY && history.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Clear",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookRed
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close Drawer",
                    tint = PlayBookColors.InkPrimary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onClose)
                )
            }
            PlayBookDivider(color = PlayBookColors.LightBorder)

            // Brushed Silver Segmented Switch: Bookmarks | History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(PlayBookColors.ChromeToolbarBottom)
            ) {
                BrowserDrawerTab.entries.forEachIndexed { idx, tabOption ->
                    val isSelected = selectedTab == tabOption
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFEAF2FA)))
                                } else {
                                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                                }
                            )
                            .clickable { onSelectTab(tabOption) }
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (tabOption == BrowserDrawerTab.BOOKMARKS) Icons.Filled.Bookmarks else Icons.Filled.History,
                                contentDescription = tabOption.label,
                                tint = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tabOption.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(if (isSelected) 2.5.dp else 1.dp)
                                .background(if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder)
                        )
                    }
                    if (idx == 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(PlayBookColors.LightBorder)
                        )
                    }
                }
            }

            if (selectedTab == BrowserDrawerTab.BOOKMARKS) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        val shape = RoundedCornerShape(5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(PlayBookColors.PaperWhite)
                                .border(1.dp, PlayBookColors.LightBorder, shape)
                                .clickable { onOpenUrl(bm.url) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(bm.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = bm.badgeText,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bm.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlayBookColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bm.subtitle,
                                    fontSize = 10.sp,
                                    color = PlayBookColors.InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open in New Tab",
                                tint = PlayBookColors.PlayBookRoyalBlue,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onOpenInNewTab(bm.url) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete Bookmark",
                                tint = PlayBookColors.InkMuted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteBookmark(bm.id) }
                            )
                        }
                    }
                }
            } else {
                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No browsing history recorded yet.",
                            style = PlayBookTypography.Caption,
                            color = PlayBookColors.InkSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(history, key = { it.id }) { item ->
                            val shape = RoundedCornerShape(5.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(PlayBookColors.PaperWhite)
                                    .border(1.dp, PlayBookColors.LightBorder, shape)
                                    .clickable { onOpenUrl(item.url) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = PlayBookColors.PlayBookRoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PlayBookColors.InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${extractHostLabel(item.url)} • ${item.visitedAt}",
                                        fontSize = 10.sp,
                                        color = PlayBookColors.InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open in New Tab",
                                    tint = PlayBookColors.PlayBookRoyalBlue,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onOpenInNewTab(item.url) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
