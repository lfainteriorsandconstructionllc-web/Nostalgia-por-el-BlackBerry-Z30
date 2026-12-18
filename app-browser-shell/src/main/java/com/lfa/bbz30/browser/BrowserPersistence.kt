package com.lfa.bbz30.browser

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

internal data class PersistedBrowserData(
    val bookmarks: List<BrowserBookmark>,
    val history: List<BrowserHistoryEntry>
)

internal object BrowserPersistence {
    private const val PREFS_NAME = "pb_browser_prefs"
    private const val KEY_BOOKMARKS_JSON = "bookmarks_json"
    private const val KEY_HISTORY_JSON = "history_json"

    fun load(context: Context): PersistedBrowserData {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val bmRaw = prefs.getString(KEY_BOOKMARKS_JSON, null)
            val bookmarks = if (bmRaw.isNullOrBlank()) {
                BrowserDefaults.speedDialBookmarks
            } else {
                parseBookmarks(bmRaw)
            }
            val histRaw = prefs.getString(KEY_HISTORY_JSON, null)
            val history = if (histRaw.isNullOrBlank()) {
                emptyList()
            } else {
                parseHistory(histRaw)
            }
            PersistedBrowserData(bookmarks = bookmarks, history = history)
        }.getOrElse {
            PersistedBrowserData(
                bookmarks = BrowserDefaults.speedDialBookmarks,
                history = emptyList()
            )
        }
    }

    fun saveBookmarks(context: Context, bookmarks: List<BrowserBookmark>) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_BOOKMARKS_JSON, serializeBookmarks(bookmarks))
                .apply()
        }
    }

    fun saveHistory(context: Context, history: List<BrowserHistoryEntry>) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_HISTORY_JSON, serializeHistory(history))
                .apply()
        }
    }

    private fun serializeBookmarks(bookmarks: List<BrowserBookmark>): String {
        val arr = JSONArray()
        bookmarks.forEach { bm ->
            arr.put(
                JSONObject().apply {
                    put("id", bm.id)
                    put("title", bm.title)
                    put("subtitle", bm.subtitle)
                    put("url", bm.url)
                    put("badgeText", bm.badgeText)
                    put("accentColor", bm.accentColor.toArgb())
                }
            )
        }
        return arr.toString()
    }

    private fun parseBookmarks(raw: String): List<BrowserBookmark> {
        val arr = JSONArray(raw)
        val result = ArrayList<BrowserBookmark>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                BrowserBookmark(
                    id = obj.optString("id", "bm_$i"),
                    title = obj.optString("title", "Bookmark"),
                    subtitle = obj.optString("subtitle", ""),
                    url = obj.optString("url", PLAYBOOK_HOME_URL),
                    badgeText = obj.optString("badgeText", "WB"),
                    accentColor = Color(obj.optInt("accentColor", Color(0xFF1E7CC8).toArgb()))
                )
            )
        }
        return result
    }

    private fun serializeHistory(history: List<BrowserHistoryEntry>): String {
        val arr = JSONArray()
        history.take(80).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("url", entry.url)
                    put("visitedAt", entry.visitedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun parseHistory(raw: String): List<BrowserHistoryEntry> {
        val arr = JSONArray(raw)
        val result = ArrayList<BrowserHistoryEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                BrowserHistoryEntry(
                    id = obj.optString("id", "hist_$i"),
                    title = obj.optString("title", "Web Page"),
                    url = obj.optString("url", ""),
                    visitedAt = obj.optString("visitedAt", "")
                )
            )
        }
        return result
    }
}
