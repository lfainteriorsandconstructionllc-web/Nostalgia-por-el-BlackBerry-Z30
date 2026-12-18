package com.lfa.bbz30.designsystem

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class InstalledDeviceApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isGoogle: Boolean,
    val isSamsung: Boolean,
    val brandColorArgb: Int = 0xFF009CEB.toInt()
)

object InstalledAppsStore {
    private val _apps = MutableStateFlow<List<InstalledDeviceApp>>(emptyList())
    val apps: StateFlow<List<InstalledDeviceApp>> = _apps.asStateFlow()

    @Volatile
    private var loadedOnce = false

    suspend fun loadIfNeeded(context: Context, forceRefresh: Boolean = false) {
        if (loadedOnce && !forceRefresh && _apps.value.isNotEmpty()) return
        val appContext = context.applicationContext
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pm = appContext.packageManager
                val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolveInfos = pm.queryIntentActivities(queryIntent, 0)
                val seen = HashSet<String>()
                val list = ArrayList<InstalledDeviceApp>(resolveInfos.size)

                for (ri in resolveInfos) {
                    val ai = ri.activityInfo ?: continue
                    val pkg = ai.packageName ?: continue
                    val act = ai.name ?: continue
                    if (pkg == appContext.packageName) continue
                    val key = "$pkg/$act"
                    if (!seen.add(key)) continue

                    val label = runCatching { ri.loadLabel(pm)?.toString() }.getOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: pkg.substringAfterLast('.')

                    val baked = runCatching {
                        ri.loadIcon(pm)?.toTrimmedImageBitmapAndBrandColor(192)
                    }.getOrNull()

                    val lowerPkg = pkg.lowercase()
                    val isGoogle = lowerPkg.startsWith("com.google.") ||
                        lowerPkg == "com.android.vending" ||
                        lowerPkg == "com.android.chrome"
                    val isSamsung = lowerPkg.startsWith("com.samsung.") ||
                        lowerPkg.startsWith("com.sec.") ||
                        lowerPkg.startsWith("com.osp.app.")

                    list.add(
                        InstalledDeviceApp(
                            packageName = pkg,
                            activityName = act,
                            label = label,
                            icon = baked?.first,
                            isGoogle = isGoogle,
                            isSamsung = isSamsung,
                            brandColorArgb = baked?.second ?: 0xFF009CEB.toInt()
                        )
                    )
                }

                list.sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
        }
        _apps.value = result
        loadedOnce = true
    }

    /**
     * Rasterizes any Android/Samsung icon at crisp 192×192 resolution, trims excess transparent
     * adaptive-icon outer margins so every icon fills ~94% of its tile (matching Samsung One UI
     * & 3D PlayBook icons at full visual scale), and extracts the icon's dominant vibrant brand color.
     */
    private fun Drawable.toTrimmedImageBitmapAndBrandColor(targetSizePx: Int): Pair<ImageBitmap, Int> {
        val raw = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        setBounds(0, 0, targetSizePx, targetSizePx)
        draw(rawCanvas)

        val pixels = IntArray(targetSizePx * targetSizePx)
        raw.getPixels(pixels, 0, targetSizePx, 0, 0, targetSizePx, targetSizePx)

        var minX = targetSizePx
        var minY = targetSizePx
        var maxX = -1
        var maxY = -1

        var bestScore = -1f
        var bestArgb = 0xFF009CEB.toInt()
        var fallbackR = 0L
        var fallbackG = 0L
        var fallbackB = 0L
        var fallbackCount = 0L

        for (y in 0 until targetSizePx step 2) {
            val rowOffset = y * targetSizePx
            for (x in 0 until targetSizePx step 2) {
                val c = pixels[rowOffset + x]
                val a = (c ushr 24) and 0xFF
                if (a > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y

                    if (a > 160 && (x % 6 == 0) && (y % 6 == 0)) {
                        val r = (c ushr 16) and 0xFF
                        val g = (c ushr 8) and 0xFF
                        val b = c and 0xFF
                        val maxCh = maxOf(r, g, b)
                        val minCh = minOf(r, g, b)
                        val delta = maxCh - minCh
                        val lum = (r * 299 + g * 587 + b * 114) / 1000
                        if (lum in 24..238) {
                            fallbackR += r
                            fallbackG += g
                            fallbackB += b
                            fallbackCount++
                        }
                        if (maxCh > 36 && delta > 22 && lum in 28..232) {
                            val sat = delta.toFloat() / maxCh.toFloat()
                            val midBias = 1f - (kotlin.math.abs(lum - 128) / 160f).coerceIn(0f, 0.7f)
                            val score = sat * 1.4f + midBias * 0.45f
                            if (score > bestScore) {
                                bestScore = score
                                bestArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                            }
                        }
                    }
                }
            }
        }

        if (bestScore < 0f && fallbackCount > 0L) {
            val ar = (fallbackR / fallbackCount).toInt().coerceIn(32, 220)
            val ag = (fallbackG / fallbackCount).toInt().coerceIn(32, 220)
            val ab = (fallbackB / fallbackCount).toInt().coerceIn(32, 220)
            bestArgb = (0xFF shl 24) or (ar shl 16) or (ag shl 8) or ab
        }

        val finalBitmap = if (maxX > minX + 16 && maxY > minY + 16) {
            val contentW = (maxX - minX + 2).coerceAtMost(targetSizePx)
            val contentH = (maxY - minY + 2).coerceAtMost(targetSizePx)
            val maxContentDim = maxOf(contentW, contentH)
            // If transparent padding shrinks the icon below 88% of targetSizePx, scale up cleanly to 94%!
            if (maxContentDim < (targetSizePx * 0.88f).toInt()) {
                val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
                val outCanvas = Canvas(out)
                val desiredSpan = targetSizePx * 0.94f
                val scale = desiredSpan / maxContentDim.toFloat()
                val dstW = contentW * scale
                val dstH = contentH * scale
                val dstLeft = (targetSizePx - dstW) * 0.5f
                val dstTop = (targetSizePx - dstH) * 0.5f
                val srcRect = android.graphics.Rect(
                    minX.coerceAtLeast(0),
                    minY.coerceAtLeast(0),
                    (minX + contentW).coerceAtMost(targetSizePx),
                    (minY + contentH).coerceAtMost(targetSizePx)
                )
                val dstRect = android.graphics.RectF(dstLeft, dstTop, dstLeft + dstW, dstTop + dstH)
                val paint = android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
                )
                outCanvas.drawBitmap(raw, srcRect, dstRect, paint)
                raw.recycle()
                out
            } else {
                raw
            }
        } else {
            raw
        }

        return finalBitmap.asImageBitmap() to bestArgb
    }
}
