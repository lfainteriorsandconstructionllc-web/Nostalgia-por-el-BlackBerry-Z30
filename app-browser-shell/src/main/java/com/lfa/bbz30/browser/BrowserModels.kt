package com.lfa.bbz30.browser

import androidx.compose.ui.graphics.Color
import java.net.URLEncoder

const val PLAYBOOK_HOME_URL = "playbook://home"

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val displayUrl: String,
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val errorMessage: String? = null,
    val isReadingMode: Boolean = false,
    val isDesktopMode: Boolean = false
)

data class BrowserBookmark(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val badgeText: String,
    val accentColor: Color
)

data class BrowserHistoryEntry(
    val id: String,
    val title: String,
    val url: String,
    val visitedAt: String
)

object BrowserDefaults {
    val speedDialBookmarks: List<BrowserBookmark> = listOf(
        BrowserBookmark(
            id = "bm_wiki",
            title = "Wikipedia",
            subtitle = "en.wikipedia.org",
            url = "https://en.wikipedia.org",
            badgeText = "W",
            accentColor = Color(0xFF4A90D9)
        ),
        BrowserBookmark(
            id = "bm_hn",
            title = "Hacker News",
            subtitle = "news.ycombinator.com",
            url = "https://news.ycombinator.com",
            badgeText = "Y",
            accentColor = Color(0xFFE88B28)
        ),
        BrowserBookmark(
            id = "bm_android",
            title = "Android Developers",
            subtitle = "developer.android.com",
            url = "https://developer.android.com",
            badgeText = "AD",
            accentColor = Color(0xFF2ECC71)
        ),
        BrowserBookmark(
            id = "bm_github",
            title = "GitHub",
            subtitle = "github.com",
            url = "https://github.com",
            badgeText = "GH",
            accentColor = Color(0xFF8B949E)
        ),
        BrowserBookmark(
            id = "bm_weather",
            title = "Weather",
            subtitle = "wttr.in",
            url = "https://wttr.in",
            badgeText = "WX",
            accentColor = Color(0xFF00A8E8)
        ),
        BrowserBookmark(
            id = "bm_news",
            title = "BBC News",
            subtitle = "bbc.com/news",
            url = "https://www.bbc.com/news",
            badgeText = "NW",
            accentColor = Color(0xFFD93B3E)
        )
    )

    fun initialTabs(): List<BrowserTab> = listOf(
        BrowserTab(
            id = "tab_home",
            title = "PlayBook Start",
            url = PLAYBOOK_HOME_URL,
            displayUrl = PLAYBOOK_HOME_URL
        ),
        BrowserTab(
            id = "tab_web_1",
            title = "BlackBerry PlayBook — Wikipedia",
            url = "https://en.wikipedia.org/wiki/BlackBerry_PlayBook",
            displayUrl = "https://en.wikipedia.org/wiki/BlackBerry_PlayBook",
            progress = 15,
            isLoading = true
        )
    )
}

fun normalizeBrowserInput(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty() || trimmed.equals(PLAYBOOK_HOME_URL, ignoreCase = true)) {
        return PLAYBOOK_HOME_URL
    }
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        return trimmed
    }
    val hasSpace = trimmed.any { it.isWhitespace() }
    val looksLikeDomain = !hasSpace && (
        trimmed.contains('.') ||
            trimmed.startsWith("localhost", ignoreCase = true)
        )
    return if (looksLikeDomain) {
        "https://$trimmed"
    } else {
        val encoded = try {
            URLEncoder.encode(trimmed, "UTF-8")
        } catch (_: Exception) {
            trimmed.replace(" ", "+")
        }
        "https://duckduckgo.com/?q=$encoded"
    }
}

fun extractHostLabel(url: String): String {
    if (url == PLAYBOOK_HOME_URL) return "PlayBook Start"
    return url
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .substringBefore('/')
        .ifBlank { url }
}
