package com.lfa.bbz30.designsystem

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min

/**
 * PlayBook OS 2.1 + Z30 Wallpapers, defaulting to PlayBook's signature
 * BBOS Medallion (2×2 woven carbon-fiber + gleaming 3D chrome ring) so the
 * translucent smoked-glass (`acristalado`) windows and UI shine over it!
 */
enum class Z30WallpaperStyle(val label: String) {
    PLAYBOOK_MEDALLION("PlayBook Medallion"),
    PLAYBOOK_CLASSIC_BLUE("PlayBook Azul"),
    PLAYBOOK_CARBON("PlayBook Carbon"),
    PLAYBOOK_AURORA("PlayBook Aurora"),
    PLAYBOOK_COBALT("PlayBook Cobalto"),
    Z30_BLUE_SILK("Z30 Silk"),
    Z30_PASTORAL_SKY("Z30 Prado")
}

object Z30WallpaperState {
    private const val PREFS_NAME = "z30_wallpaper_prefs"
    private const val KEY_STYLE = "playbook_unified_wallpaper_v3"

    var activeStyle by mutableStateOf(Z30WallpaperStyle.PLAYBOOK_MEDALLION)

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = sp.getString(KEY_STYLE, Z30WallpaperStyle.PLAYBOOK_MEDALLION.name)
                ?: Z30WallpaperStyle.PLAYBOOK_MEDALLION.name
            activeStyle = runCatching { Z30WallpaperStyle.valueOf(raw) }
                .getOrDefault(Z30WallpaperStyle.PLAYBOOK_MEDALLION)
        }
    }

    fun selectStyle(context: Context, style: Z30WallpaperStyle) {
        activeStyle = style
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STYLE, style.name)
                .apply()
        }
    }
}

private val wallpaperBitmapCache = LruCache<String, ImageBitmap>(4)

private fun getOrBakeWallpaperBitmap(
    style: Z30WallpaperStyle,
    targetW: Int,
    targetH: Int,
    density: Density
): ImageBitmap {
    val safeW = targetW.coerceIn(64, 4096)
    val safeH = targetH.coerceIn(64, 4096)
    val key = "${style.name}_${safeW}_$safeH"
    synchronized(wallpaperBitmapCache) {
        wallpaperBitmapCache.get(key)?.let { return it }
    }
    val bitmap = ImageBitmap(safeW, safeH)
    val bitmapCanvas = Canvas(bitmap)
    val bakeScope = CanvasDrawScope()
    bakeScope.draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = bitmapCanvas,
        size = Size(safeW.toFloat(), safeH.toFloat())
    ) {
        renderUnifiedWallpaper(style)
    }
    synchronized(wallpaperBitmapCache) {
        wallpaperBitmapCache.put(key, bitmap)
    }
    return bitmap
}

@Composable
fun Z30StockWallpaper(
    parallaxFraction: Float = 0.5f,
    parallaxProvider: (() -> Float)? = null,
    style: Z30WallpaperStyle = Z30WallpaperState.activeStyle,
    modifier: Modifier = Modifier
) {
    // Baked ONCE per (style, screen dimensions) in LruCache and shifted purely on GPU via graphicsLayer:
    // ZERO recompositions and ZERO bitmap allocations during 120Hz horizontal page swipes!
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = (parallaxProvider?.invoke() ?: parallaxFraction).coerceIn(0f, 1f)
                val extraW = (size.width * 0.14f).coerceAtLeast(32f)
                translationX = ((0.5f - p) * extraW)
            }
            .drawBehind {
                val extraW = (size.width * 0.14f).toInt().coerceAtLeast(32)
                val targetW = (size.width.toInt() + extraW).coerceAtLeast(64)
                val targetH = size.height.toInt().coerceAtLeast(64)
                val bmp = getOrBakeWallpaperBitmap(
                    style = style,
                    targetW = targetW,
                    targetH = targetH,
                    density = this
                )
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(-(extraW / 2), 0),
                    dstSize = IntSize(targetW, targetH)
                )
            }
    )
}

private fun DrawScope.renderUnifiedWallpaper(style: Z30WallpaperStyle) {
    val w = size.width
    val h = size.height

    when (style) {
        Z30WallpaperStyle.PLAYBOOK_MEDALLION -> {
            // Exact PlayBook 01_escritorio_y_menu_apps.jpg wallpaper:
            // Illuminated 2×2 diagonal twill carbon-fiber weave + central 3D chrome medallion & BB emblem
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4C525C),
                        Color(0xFF33373E),
                        Color(0xFF1F2227),
                        Color(0xFF111317)
                    ),
                    center = Offset(w * 0.50f, h * 0.45f),
                    radius = min(w, h) * 0.92f
                )
            )
            val cellW = 14f
            val cellH = 8f
            var y = 0f
            var row = 0
            while (y < h) {
                var x = if (row % 2 == 0) 0f else -cellW * 0.5f
                var col = 0
                while (x < w) {
                    val isLightFiber = (row + col) % 2 == 0
                    drawRect(
                        color = if (isLightFiber) Color(0x28FFFFFF) else Color(0x3D000000),
                        topLeft = Offset(x, y),
                        size = Size(cellW * 0.88f, cellH * 0.82f)
                    )
                    if (isLightFiber) {
                        drawLine(
                            color = Color(0x1EFFFFFF),
                            start = Offset(x, y + 1f),
                            end = Offset(x + cellW * 0.82f, y + 1f),
                            strokeWidth = 1f
                        )
                    }
                    x += cellW
                    col++
                }
                y += cellH
                row++
            }
            // Top-center studio spotlight for smoked-glass refraction
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3A8CE0FF), Color(0x1CE8F6FF), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.34f),
                    radius = min(w, h) * 0.65f
                ),
                radius = min(w, h) * 0.65f,
                center = Offset(w * 0.50f, h * 0.34f)
            )

            // Central 3D Machined Chrome Ring & Domed Glossy BlackBerry Medallion
            val center = Offset(w * 0.50f, h * 0.46f)
            val outerR = min(w, h) * 0.25f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAA000000), Color(0x45000000), Color.Transparent),
                    center = Offset(center.x, center.y + outerR * 0.14f),
                    radius = outerR * 1.30f
                ),
                radius = outerR * 1.30f,
                center = Offset(center.x, center.y + outerR * 0.14f)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF6F9FC),
                        Color(0xFFC5CDD7),
                        Color(0xFF5D646E),
                        Color(0xFFDDE3EC),
                        Color(0xFF7B838E)
                    ),
                    start = Offset(center.x - outerR, center.y - outerR),
                    end = Offset(center.x + outerR, center.y + outerR)
                ),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = Color(0xFF20242A),
                radius = outerR * 0.855f,
                center = center,
                style = Stroke(width = outerR * 0.045f)
            )
            val innerR = outerR * 0.83f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF343A42), Color(0xFF16191E), Color(0xFF090B0E)),
                    center = Offset(center.x - innerR * 0.20f, center.y - innerR * 0.28f),
                    radius = innerR * 1.25f
                ),
                radius = innerR,
                center = center
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x48FFFFFF), Color(0x10FFFFFF), Color.Transparent),
                    startY = center.y - innerR * 0.96f,
                    endY = center.y + innerR * 0.08f
                ),
                radius = innerR * 0.92f,
                center = Offset(center.x, center.y - innerR * 0.04f)
            )
            drawBlackBerrySevenPipsLogo(center = center, radius = innerR * 0.56f)

            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0x52000000),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1f to Color(0x78000000)
                )
            )
        }

        Z30WallpaperStyle.PLAYBOOK_CLASSIC_BLUE,
        Z30WallpaperStyle.PLAYBOOK_AURORA,
        Z30WallpaperStyle.PLAYBOOK_COBALT -> {
            val baseGradient = when (style) {
                Z30WallpaperStyle.PLAYBOOK_AURORA -> listOf(
                    Color(0xFF072B3A), Color(0xFF0E687B), Color(0xFF1CB0B8), Color(0xFF0A475C), Color(0xFF051C28)
                )
                Z30WallpaperStyle.PLAYBOOK_COBALT -> listOf(
                    Color(0xFF0A1736), Color(0xFF173A7A), Color(0xFF2A62BD), Color(0xFF14316B), Color(0xFF071026)
                )
                else -> listOf(
                    Color(0xFF08244B), Color(0xFF115293), Color(0xFF1E87CE), Color(0xFF145FA6), Color(0xFF092852)
                )
            }
            val bloom = when (style) {
                Z30WallpaperStyle.PLAYBOOK_AURORA -> Color(0xAA4DF8E8)
                Z30WallpaperStyle.PLAYBOOK_COBALT -> Color(0xAA6BA6FF)
                else -> Color(0xAA56D6FF)
            }
            drawRect(brush = Brush.linearGradient(colors = baseGradient, start = Offset.Zero, end = Offset(w, h)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bloom, bloom.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * 0.56f, h * 0.36f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.56f, h * 0.36f)
            )
            val primarySilk = Path().apply {
                moveTo(-w * 0.08f, h * 0.74f)
                cubicTo(w * 0.24f, h * 0.36f, w * 0.56f, h * 0.64f, w * 1.08f, h * 0.16f)
                lineTo(w * 1.08f, h * 0.44f)
                cubicTo(w * 0.64f, h * 0.86f, w * 0.28f, h * 0.58f, -w * 0.08f, h * 0.94f)
                close()
            }
            drawPath(
                path = primarySilk,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x24FFFFFF), Color(0x66A8EEFF), Color(0x382EC8FF), Color(0x14FFFFFF)),
                    start = Offset(0f, h * 0.82f),
                    end = Offset(w, h * 0.20f)
                ),
                style = Fill
            )
            val secondaryRibbon = Path().apply {
                moveTo(-w * 0.05f, h * 0.42f)
                cubicTo(w * 0.30f, h * 0.14f, w * 0.66f, h * 0.48f, w * 1.05f, h * 0.24f)
                lineTo(w * 1.05f, h * 0.33f)
                cubicTo(w * 0.64f, h * 0.58f, w * 0.28f, h * 0.25f, -w * 0.05f, h * 0.52f)
                close()
            }
            drawPath(
                path = secondaryRibbon,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x16FFFFFF), Color(0x52FFFFFF), Color(0x1E80E5FF)),
                    start = Offset(0f, h * 0.44f),
                    end = Offset(w, h * 0.26f)
                ),
                style = Fill
            )
        }

        Z30WallpaperStyle.PLAYBOOK_CARBON -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1F242D), Color(0xFF14181F), Color(0xFF0D1015))
                )
            )
            val step = 18f
            var y = 0f
            while (y < h + step) {
                drawLine(Color(0x12FFFFFF), Offset(0f, y), Offset(w, y + w * 0.20f), strokeWidth = 1.4f)
                y += step
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4800A8E8), Color(0x161E7CC8), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.42f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.50f, h * 0.42f)
            )
        }

        Z30WallpaperStyle.Z30_PASTORAL_SKY -> {
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFF1458B8),
                    0.34f to Color(0xFF2E7FE0),
                    0.66f to Color(0xFF72B6F7),
                    0.79f to Color(0xFFBDE0FF),
                    1.00f to Color(0xFF2B6F23)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FFFFFF), Color(0x28D6EEFF), Color.Transparent),
                    center = Offset(w * 0.66f, h * 0.30f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.66f, h * 0.30f)
            )
            val frontHill = Path().apply {
                moveTo(-w * 0.15f, h * 0.82f)
                cubicTo(w * 0.32f, h * 0.76f, w * 0.74f, h * 0.84f, w * 1.15f, h * 0.78f)
                lineTo(w * 1.15f, h)
                lineTo(-w * 0.15f, h)
                close()
            }
            drawPath(
                path = frontHill,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF559630), Color(0xFF234D18), Color(0xFF10260B)),
                    startY = h * 0.76f,
                    endY = h
                )
            )
        }

        Z30WallpaperStyle.Z30_BLUE_SILK -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF041124), Color(0xFF07254B), Color(0xFF0A396F), Color(0xFF061E3D), Color(0xFF030B18))
                )
            )
            val glowColor = Color(0x9900A8E8)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, glowColor.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.60f, h * 0.34f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.60f, h * 0.34f)
            )
            val silk = Path().apply {
                moveTo(-w * 0.1f, h * 0.64f)
                cubicTo(w * 0.25f, h * 0.36f, w * 0.68f, h * 0.54f, w * 1.1f, h * 0.14f)
                lineTo(w * 1.1f, h * 0.36f)
                cubicTo(w * 0.72f, h * 0.72f, w * 0.30f, h * 0.56f, -w * 0.1f, h * 0.82f)
                close()
            }
            drawPath(
                path = silk,
                brush = Brush.linearGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.22f),
                        glowColor.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.32f),
                        glowColor.copy(alpha = 0.16f)
                    ),
                    start = Offset(0f, h * 0.72f),
                    end = Offset(w, h * 0.16f)
                ),
                style = Fill
            )
        }
    }
}

private fun DrawScope.drawBlackBerrySevenPipsLogo(center: Offset, radius: Float) {
    val pipW = radius * 0.42f
    val pipH = radius * 0.26f
    val colX = floatArrayOf(-radius * 0.60f, -radius * 0.04f, radius * 0.52f)
    val colRows = arrayOf(
        floatArrayOf(-radius * 0.22f, radius * 0.24f),
        floatArrayOf(-radius * 0.42f, 0.04f * radius, radius * 0.50f),
        floatArrayOf(-radius * 0.18f, radius * 0.28f)
    )

    rotate(degrees = -7f, pivot = center) {
        for (c in colX.indices) {
            for (ry in colRows[c]) {
                val px = center.x + colX[c] - pipW * 0.5f
                val py = center.y + ry - pipH * 0.5f
                val pipPath = Path().apply {
                    moveTo(px + pipW * 0.18f, py)
                    lineTo(px + pipW * 0.78f, py)
                    cubicTo(px + pipW * 1.04f, py, px + pipW * 1.02f, py + pipH, px + pipW * 0.68f, py + pipH)
                    lineTo(px, py + pipH)
                    close()
                }
                drawPath(
                    path = Path().apply {
                        addPath(pipPath, Offset(0f, pipH * 0.15f))
                    },
                    color = Color(0x88000000)
                )
                drawPath(
                    path = pipPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFD6DDE6), Color(0xFF9AA3AE)),
                        startY = py,
                        endY = py + pipH
                    )
                )
            }
        }
    }
}
