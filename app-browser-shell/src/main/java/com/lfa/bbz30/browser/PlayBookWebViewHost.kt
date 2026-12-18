package com.lfa.bbz30.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookTypography

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

private const val PLAYBOOK_READER_CSS_JS = """
(function() {
  try {
    var existing = document.getElementById('pb-reading-mode-style');
    if (existing) existing.remove();
    var style = document.createElement('style');
    style.id = 'pb-reading-mode-style';
    style.textContent = `
      nav, header, footer, aside, [role="banner"], [role="navigation"], [role="complementary"],
      .sidebar, .nav, .navbar, .menu, .ad, .ads, .advertisement, .promo, .cookie, .banner,
      .related, .comments, #comments, iframe, form[role="search"] {
        display: none !important;
      }
      html, body {
        background: #FAFBFD !important;
        color: #161B22 !important;
        font-family: Georgia, "Times New Roman", serif !important;
        font-size: 19px !important;
        line-height: 1.7 !important;
        max-width: 760px !important;
        margin: 0 auto !important;
        padding: 24px 28px 64px 28px !important;
        box-shadow: none !important;
      }
      main, article, [role="main"], .content, #content, #mw-content-text {
        width: 100% !important;
        max-width: 760px !important;
        margin: 0 auto !important;
        padding: 0 !important;
        background: transparent !important;
        color: #161B22 !important;
        float: none !important;
      }
      h1, h2, h3, h4 {
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif !important;
        color: #0E1722 !important;
        line-height: 1.3 !important;
        margin-top: 1.4em !important;
      }
      p, li, blockquote {
        font-size: 19px !important;
        line-height: 1.72 !important;
        color: #1D2530 !important;
      }
      a { color: #1E7CC8 !important; text-decoration: underline !important; }
      img, figure { max-width: 100% !important; height: auto !important; border-radius: 4px !important; }
      pre, code { background: #EEF2F6 !important; color: #161B22 !important; padding: 2px 5px !important; border-radius: 3px !important; }
    `;
    document.head.appendChild(style);
    document.documentElement.dataset.pbReader = '1';
  } catch (e) {}
})();
"""

class PlayBookWebViewPool {
    private val instances = mutableMapOf<String, WebView>()
    private val lastRequestedUrl = mutableMapOf<String, String>()
    private val defaultUserAgents = mutableMapOf<String, String>()

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        context: Context,
        tabId: String,
        onTabUpdate: (tabId: String, transform: (BrowserTab) -> BrowserTab) -> Unit,
        onPageVisited: (title: String, url: String) -> Unit = { _, _ -> },
        onFindResult: (tabId: String, activeOrdinal: Int, totalMatches: Int) -> Unit = { _, _, _ -> }
    ): WebView {
        instances[tabId]?.let { return it }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        val webView = object : WebView(context) {
            private var startX = 0f
            private var startY = 0f

            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = event.x
                        startY = event.y
                        if (scrollY > 0) {
                            parent?.requestDisallowInterceptTouchEvent(true)
                        }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dy = event.y - startY
                        val dx = event.x - startX
                        if (scrollY <= 0 && dy > touchSlop && dy > kotlin.math.abs(dx)) {
                            parent?.requestDisallowInterceptTouchEvent(false)
                            return false
                        }
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.WHITE)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportZoom(true)
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            defaultUserAgents[tabId] = runCatching { settings.userAgentString }.getOrDefault("")

            runCatching {
                setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                    onFindResult(tabId, activeMatchOrdinal, numberOfMatches)
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    // Keep standard web navigation inside our WebView; ignore non-web custom schemes safely
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val resolved = url ?: return
                    lastRequestedUrl[tabId] = resolved
                    onTabUpdate(tabId) { tab ->
                        tab.copy(
                            url = resolved,
                            displayUrl = resolved,
                            isLoading = true,
                            progress = 15,
                            errorMessage = null,
                            isReadingMode = false,
                            canGoBack = view?.canGoBack() == true,
                            canGoForward = view?.canGoForward() == true
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val resolved = url ?: view?.url
                    if (resolved != null) {
                        lastRequestedUrl[tabId] = resolved
                    }
                    val pageTitle = view?.title?.takeIf {
                        it.isNotBlank() && !it.startsWith("about:", ignoreCase = true)
                    }
                    onTabUpdate(tabId) { tab ->
                        val nextUrl = resolved ?: tab.url
                        tab.copy(
                            url = nextUrl,
                            displayUrl = nextUrl,
                            title = pageTitle ?: extractHostLabel(nextUrl),
                            isLoading = false,
                            progress = 100,
                            canGoBack = view?.canGoBack() == true,
                            canGoForward = view?.canGoForward() == true
                        )
                    }
                    if (!resolved.isNullOrBlank() &&
                        resolved != PLAYBOOK_HOME_URL &&
                        (resolved.startsWith("http://", ignoreCase = true) ||
                            resolved.startsWith("https://", ignoreCase = true))
                    ) {
                        onPageVisited(pageTitle ?: extractHostLabel(resolved), resolved)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Unable to reach host. Check your network connection."
                        onTabUpdate(tabId) { tab ->
                            tab.copy(
                                isLoading = false,
                                progress = 100,
                                errorMessage = desc,
                                canGoBack = view?.canGoBack() == true,
                                canGoForward = view?.canGoForward() == true
                            )
                        }
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onTabUpdate(tabId) { tab ->
                        tab.copy(
                            progress = newProgress.coerceIn(0, 100),
                            isLoading = newProgress < 100
                        )
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    val clean = title?.takeIf { it.isNotBlank() } ?: return
                    onTabUpdate(tabId) { tab -> tab.copy(title = clean) }
                }
            }
        }

        instances[tabId] = webView
        return webView
    }

    fun ensureLoaded(tabId: String, url: String, webView: WebView) {
        if (url == PLAYBOOK_HOME_URL) return
        if (lastRequestedUrl[tabId] != url) {
            lastRequestedUrl[tabId] = url
            try {
                webView.loadUrl(url)
            } catch (_: Exception) {
                // Prevent crashes on malformed URLs
            }
        }
    }

    fun navigate(tabId: String, url: String) {
        if (url == PLAYBOOK_HOME_URL) {
            lastRequestedUrl.remove(tabId)
            instances[tabId]?.stopLoading()
            return
        }
        lastRequestedUrl[tabId] = url
        instances[tabId]?.let { wv ->
            try {
                wv.loadUrl(url)
            } catch (_: Exception) {
            }
        }
    }

    fun goBack(tabId: String): Boolean {
        val wv = instances[tabId] ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(tabId: String): Boolean {
        val wv = instances[tabId] ?: return false
        return if (wv.canGoForward()) {
            wv.goForward()
            true
        } else {
            false
        }
    }

    fun reload(tabId: String) {
        runCatching { instances[tabId]?.reload() }
    }

    fun stop(tabId: String) {
        runCatching { instances[tabId]?.stopLoading() }
    }

    fun applyReadingMode(tabId: String, enabled: Boolean) {
        val wv = instances[tabId] ?: return
        runCatching {
            if (enabled) {
                wv.evaluateJavascript(PLAYBOOK_READER_CSS_JS, null)
            } else {
                wv.reload()
            }
        }
    }

    fun setDesktopUserAgent(tabId: String, desktop: Boolean, reloadIfLoaded: Boolean = true) {
        val wv = instances[tabId] ?: return
        runCatching {
            val defaultUa = defaultUserAgents[tabId].orEmpty()
            wv.settings.userAgentString = if (desktop) DESKTOP_USER_AGENT else defaultUa
            wv.settings.useWideViewPort = true
            wv.settings.loadWithOverviewMode = true
            if (reloadIfLoaded && !wv.url.isNullOrBlank() && wv.url != PLAYBOOK_HOME_URL) {
                wv.reload()
            }
        }
    }

    fun findInPage(tabId: String, query: String) {
        val wv = instances[tabId] ?: return
        runCatching {
            if (query.isBlank()) {
                wv.clearMatches()
            } else {
                wv.findAllAsync(query)
            }
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        runCatching { instances[tabId]?.findNext(forward) }
    }

    fun clearFindMatches(tabId: String) {
        runCatching { instances[tabId]?.clearMatches() }
    }

    fun destroyTab(tabId: String) {
        lastRequestedUrl.remove(tabId)
        defaultUserAgents.remove(tabId)
        instances.remove(tabId)?.let { wv ->
            runCatching {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.webChromeClient = null
                wv.clearHistory()
                wv.removeAllViews()
                wv.destroy()
            }
        }
    }

    fun destroyAll() {
        val ids = instances.keys.toList()
        ids.forEach { destroyTab(it) }
    }
}

@Composable
fun rememberPlayBookWebViewPool(): PlayBookWebViewPool {
    val pool = remember { PlayBookWebViewPool() }
    DisposableEffect(pool) {
        onDispose { pool.destroyAll() }
    }
    return pool
}

@Composable
fun PlayBookWebViewViewport(
    tab: BrowserTab,
    pool: PlayBookWebViewPool,
    onTabUpdate: (tabId: String, transform: (BrowserTab) -> BrowserTab) -> Unit,
    onPageVisited: (title: String, url: String) -> Unit = { _, _ -> },
    onFindResult: (tabId: String, activeOrdinal: Int, totalMatches: Int) -> Unit = { _, _, _ -> },
    onRetry: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestUpdate = rememberUpdatedState(onTabUpdate)
    val latestVisited = rememberUpdatedState(onPageVisited)
    val latestFindResult = rememberUpdatedState(onFindResult)

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                FrameLayout(context).apply {
                    setBackgroundColor(android.graphics.Color.WHITE)
                }
            },
            update = { container ->
                val webView = pool.getOrCreate(
                    context = container.context,
                    tabId = tab.id,
                    onTabUpdate = { id, transform -> latestUpdate.value(id, transform) },
                    onPageVisited = { title, url -> latestVisited.value(title, url) },
                    onFindResult = { id, ord, total -> latestFindResult.value(id, ord, total) }
                )
                pool.setDesktopUserAgent(tab.id, tab.isDesktopMode, reloadIfLoaded = false)
                val currentChild = if (container.childCount > 0) container.getChildAt(0) else null
                if (currentChild !== webView) {
                    container.removeAllViews()
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    container.addView(
                        webView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
                pool.ensureLoaded(tab.id, tab.url, webView)
            }
        )

        // Graceful PlayBook Light Silver Offline / Error Recovery Overlay
        if (tab.errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.PaperOffWhite.copy(alpha = 0.96f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PlayBookColors.PaperWhite)
                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(8.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "Connection Issue",
                        tint = PlayBookColors.PlayBookRoyalBlue,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Page Could Not Be Loaded",
                        style = PlayBookTypography.PanelTitle,
                        color = PlayBookColors.InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tab.displayUrl,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tab.errorMessage,
                        style = PlayBookTypography.Caption,
                        color = PlayBookColors.InkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowserOverlayActionButton(
                            label = "Retry",
                            icon = Icons.Filled.Refresh,
                            accent = true,
                            onClick = onRetry
                        )
                        BrowserOverlayActionButton(
                            label = "Start Portal",
                            icon = Icons.Filled.Home,
                            accent = false,
                            onClick = onGoHome
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserOverlayActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    val contentTint = if (accent) Color.White else PlayBookColors.InkPrimary
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(shape)
            .background(
                if (accent) {
                    Brush.verticalGradient(listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C)))
                } else {
                    Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarBottom))
                }
            )
            .border(1.dp, if (accent) Color(0xFF0E4578) else Color(0xFF9AA7B6), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentTint
        )
    }
}
