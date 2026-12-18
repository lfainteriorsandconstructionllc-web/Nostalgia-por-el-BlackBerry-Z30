package com.lfa.bbz30.designsystem

import android.graphics.Paint
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Complete 20-icon 3D BlackBerry PlayBook Native Icon Engine (19 PlayBook native icons +
 * 3D glossy emerald PlayBook-style Phone icon), pre-baked via LruCache<String, ImageBitmap>
 * so App Grid pages, Active Frame windows, Dock, and Folders render at 60 FPS!
 */
enum class PlayBookNativeIconId {
    BROWSER,
    MESSAGES,
    CALENDAR,
    CONTACTS,
    PHONE,
    CALCULATOR,
    CLOCK,
    NOTES,
    PICTURES,
    MUSIC,
    VIDEOS,
    VIDEO_CAMERA,
    BLACKBERRY_WORLD,
    DOCS_TO_GO,
    PRINT_TO_GO,
    VOICE_NOTES,
    WEATHER,
    BB_BRIDGE,
    FILES,
    SETTINGS
}

fun Z30AppId.toPlayBookIconId(): PlayBookNativeIconId = when (this) {
    Z30AppId.HUB -> PlayBookNativeIconId.MESSAGES
    Z30AppId.BROWSER -> PlayBookNativeIconId.BROWSER
    Z30AppId.CALENDAR -> PlayBookNativeIconId.CALENDAR
    Z30AppId.CONTACTS_PHONE -> PlayBookNativeIconId.CONTACTS
    Z30AppId.PHONE -> PlayBookNativeIconId.PHONE
    Z30AppId.CALCULATOR -> PlayBookNativeIconId.CALCULATOR
    Z30AppId.CLOCK -> PlayBookNativeIconId.CLOCK
    Z30AppId.REMEMBER -> PlayBookNativeIconId.NOTES
    Z30AppId.PICTURES -> PlayBookNativeIconId.PICTURES
    Z30AppId.MUSIC -> PlayBookNativeIconId.MUSIC
    Z30AppId.VIDEOS -> PlayBookNativeIconId.VIDEOS
    Z30AppId.VIDEO_CAMERA -> PlayBookNativeIconId.VIDEO_CAMERA
    Z30AppId.BLACKBERRY_WORLD -> PlayBookNativeIconId.BLACKBERRY_WORLD
    Z30AppId.DOCS_TO_GO -> PlayBookNativeIconId.DOCS_TO_GO
    Z30AppId.PRINT_TO_GO -> PlayBookNativeIconId.PRINT_TO_GO
    Z30AppId.VOICE_NOTES -> PlayBookNativeIconId.VOICE_NOTES
    Z30AppId.WEATHER -> PlayBookNativeIconId.WEATHER
    Z30AppId.BB_BRIDGE -> PlayBookNativeIconId.BB_BRIDGE
    Z30AppId.FILE_MANAGER -> PlayBookNativeIconId.FILES
    Z30AppId.SETTINGS -> PlayBookNativeIconId.SETTINGS
}

private val resolvedSkinMemo = java.util.concurrent.ConcurrentHashMap<String, String>(512)
private const val NO_SKIN_SENTINEL = "__NONE__"

fun resolveNativePlayBookSkin(packageName: String, label: String): PlayBookNativeIconId? {
    val memoKey = "$packageName|$label"
    resolvedSkinMemo[memoKey]?.let { cached ->
        return if (cached == NO_SKIN_SENTINEL) null else PlayBookNativeIconId.valueOf(cached)
    }
    val pkg = packageName.lowercase(Locale.ROOT)
    val lbl = label.lowercase(Locale.ROOT)
    val computed = when {
        pkg.contains("chrome") || pkg.contains("browser") || pkg.contains("firefox") ||
            lbl.contains("navegador") || lbl.contains("browser") -> PlayBookNativeIconId.BROWSER
        pkg.contains("gm") || pkg.contains("email") || pkg.contains("messaging") ||
            pkg.contains("mms") || lbl.contains("mensajes") || lbl.contains("gmail") -> PlayBookNativeIconId.MESSAGES
        pkg.contains("calendar") || lbl.contains("calendario") -> PlayBookNativeIconId.CALENDAR
        pkg.contains("dialer") || lbl.contains("teléfono") || lbl.contains("phone") -> PlayBookNativeIconId.PHONE
        pkg.contains("contacts") || lbl.contains("contactos") -> PlayBookNativeIconId.CONTACTS
        pkg.contains("calculator") || lbl.contains("calculadora") -> PlayBookNativeIconId.CALCULATOR
        pkg.contains("deskclock") || lbl.contains("reloj") || lbl.contains("clock") -> PlayBookNativeIconId.CLOCK
        pkg.contains("camera") || lbl.contains("cámara") || lbl.contains("camera") -> PlayBookNativeIconId.VIDEO_CAMERA
        pkg.contains("photos") || pkg.contains("gallery") || lbl.contains("fotos") ||
            lbl.contains("galería") -> PlayBookNativeIconId.PICTURES
        pkg.contains("music") || pkg.contains("youtube.music") || pkg.contains("spotify") ||
            lbl.contains("música") -> PlayBookNativeIconId.MUSIC
        pkg.contains("video") || pkg.contains("youtube") || lbl.contains("videos") -> PlayBookNativeIconId.VIDEOS
        pkg.contains("vending") || lbl.contains("play store") -> PlayBookNativeIconId.BLACKBERRY_WORLD
        pkg.contains("docs") || pkg.contains("office") || lbl.contains("documentos") -> PlayBookNativeIconId.DOCS_TO_GO
        pkg.contains("keep") || pkg.contains("notes") || lbl.contains("notas") -> PlayBookNativeIconId.NOTES
        pkg.contains("soundrecorder") || pkg.contains("recorder") || lbl.contains("grabadora") -> PlayBookNativeIconId.VOICE_NOTES
        pkg.contains("weather") || lbl.contains("clima") -> PlayBookNativeIconId.WEATHER
        pkg.contains("documentsui") || pkg.contains("files") || lbl.contains("archivos") -> PlayBookNativeIconId.FILES
        pkg.contains("settings") || lbl.contains("ajustes") || lbl.contains("configuración") -> PlayBookNativeIconId.SETTINGS
        else -> null
    }
    resolvedSkinMemo[memoKey] = computed?.name ?: NO_SKIN_SENTINEL
    return computed
}

@Composable
fun Z30BespokeIcon(
    appId: Z30AppId,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    PlayBookNativeIcon(
        iconId = appId.toPlayBookIconId(),
        size = size,
        modifier = modifier
    )
}

private val playBookIconBitmapCache = LruCache<String, ImageBitmap>(112)

private fun getOrBakePlayBookIconBitmap(
    iconId: PlayBookNativeIconId,
    pxSize: Int,
    dayOfMonth: Int,
    density: Density
): ImageBitmap {
    val safePx = pxSize.coerceIn(24, 384)
    val dayKey = if (iconId == PlayBookNativeIconId.CALENDAR) dayOfMonth else 0
    val cacheKey = "${iconId.name}_${safePx}_$dayKey"
    synchronized(playBookIconBitmapCache) {
        playBookIconBitmapCache.get(cacheKey)?.let { return it }
    }

    val bitmap = ImageBitmap(safePx, safePx)
    val composeCanvas = ComposeCanvas(bitmap)
    val drawScope = CanvasDrawScope()
    drawScope.draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = composeCanvas,
        size = Size(safePx.toFloat(), safePx.toFloat())
    ) {
        renderPlayBookNativeIconToScope(iconId = iconId, dayOfMonth = dayOfMonth)
    }

    synchronized(playBookIconBitmapCache) {
        playBookIconBitmapCache.put(cacheKey, bitmap)
    }
    return bitmap
}

/**
 * Smoked-glass PlayBook Folder Tile (`OFFICES` folder with 2×2 mini 3D PlayBook icons inside!),
 * matching `01_escritorio_y_menu_apps.jpg` on real BlackBerry PlayBook hardware.
 */
@Composable
fun PlayBookSmokedGlassFolderIcon(
    apps: List<Z30AppId>,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val shapeRadiusFactor = 0.22f
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cr = CornerRadius(w * shapeRadiusFactor, h * shapeRadiusFactor)
            // Outer drop shadow
            drawRoundRect(
                color = Color(0x66000000),
                topLeft = Offset(0f, h * 0.04f),
                size = Size(w, h * 0.96f),
                cornerRadius = cr
            )
            // Translucent smoked-glass PlayBook folder container
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xA8384354), Color(0xBD1B212B), Color(0xCC0E1218))
                ),
                topLeft = Offset(w * 0.03f, h * 0.03f),
                size = Size(w * 0.94f, h * 0.94f),
                cornerRadius = cr
            )
            // Top diagonal glass reflection
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                    startY = h * 0.03f,
                    endY = h * 0.45f
                ),
                topLeft = Offset(w * 0.05f, h * 0.04f),
                size = Size(w * 0.90f, h * 0.40f),
                cornerRadius = cr
            )
            // Crisp glass rim
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.03f, h * 0.03f),
                size = Size(w * 0.94f, h * 0.94f),
                cornerRadius = cr,
                style = Stroke(width = w * 0.025f)
            )
        }

        // 2×2 miniature 3D PlayBook icons inside the smoked-glass folder!
        val previewApps = apps.take(4)
        val miniSize = size * 0.34f
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.size(size * 0.74f),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxSize().weight(1f),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewApps.getOrNull(0)?.let { PlayBookNativeIcon(it.toPlayBookIconId(), size = miniSize) }
                previewApps.getOrNull(1)?.let { PlayBookNativeIcon(it.toPlayBookIconId(), size = miniSize) }
            }
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxSize().weight(1f),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewApps.getOrNull(2)?.let { PlayBookNativeIcon(it.toPlayBookIconId(), size = miniSize) }
                previewApps.getOrNull(3)?.let { PlayBookNativeIcon(it.toPlayBookIconId(), size = miniSize) }
            }
        }
    }
}

@Composable
fun PlayBookNativeIcon(
    iconId: PlayBookNativeIconId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val dayOfMonth = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }
    val pxSize = remember(size, density.density) {
        with(density) { size.roundToPx().coerceAtLeast(24) }
    }
    val cachedBitmap = remember(iconId, pxSize, dayOfMonth, density.density) {
        getOrBakePlayBookIconBitmap(
            iconId = iconId,
            pxSize = pxSize,
            dayOfMonth = dayOfMonth,
            density = density
        )
    }

    Canvas(modifier = modifier.size(size)) {
        drawImage(
            image = cachedBitmap,
            dstSize = IntSize(this.size.width.toInt().coerceAtLeast(1), this.size.height.toInt().coerceAtLeast(1))
        )
    }
}

private fun DrawScope.renderPlayBookNativeIconToScope(
    iconId: PlayBookNativeIconId,
    dayOfMonth: Int
) {
    val w = this.size.width
    val h = this.size.height

    when (iconId) {
        PlayBookNativeIconId.BROWSER -> drawPlayBookBrowser3D(w, h)
        PlayBookNativeIconId.MESSAGES -> drawPlayBookMessages3D(w, h)
        PlayBookNativeIconId.CALENDAR -> drawPlayBookCalendar3D(w, h, dayOfMonth)
        PlayBookNativeIconId.CONTACTS -> drawPlayBookContacts3D(w, h)
        PlayBookNativeIconId.PHONE -> drawPlayBookPhone3D(w, h)
        PlayBookNativeIconId.CALCULATOR -> drawPlayBookCalculator3D(w, h)
        PlayBookNativeIconId.CLOCK -> drawPlayBookClock3D(w, h)
        PlayBookNativeIconId.NOTES -> drawPlayBookGroovyNotes3D(w, h)
        PlayBookNativeIconId.PICTURES -> drawPlayBookPictures3D(w, h)
        PlayBookNativeIconId.MUSIC -> drawPlayBookMusicSpeaker3D(w, h)
        PlayBookNativeIconId.VIDEOS -> drawPlayBookVideosClapper3D(w, h)
        PlayBookNativeIconId.VIDEO_CAMERA -> drawPlayBookCamcorder3D(w, h)
        PlayBookNativeIconId.BLACKBERRY_WORLD -> drawPlayBookWorld3D(w, h)
        PlayBookNativeIconId.DOCS_TO_GO -> drawPlayBookDocsToGo3D(w, h)
        PlayBookNativeIconId.PRINT_TO_GO -> drawPlayBookPrintToGo3D(w, h)
        PlayBookNativeIconId.VOICE_NOTES -> drawPlayBookStudioMic3D(w, h)
        PlayBookNativeIconId.WEATHER -> drawPlayBookWeather3D(w, h)
        PlayBookNativeIconId.BB_BRIDGE -> drawPlayBookBridge3D(w, h)
        PlayBookNativeIconId.FILES -> drawPlayBookFilesFolder3D(w, h)
        PlayBookNativeIconId.SETTINGS -> drawPlayBookSettingsGear3D(w, h)
    }
}

// ============================================================================
// 1. BROWSER — 3D Glossy Ocean Globe + Swooshing Silver/Cyan PlayBook Arrow
// ============================================================================
private fun DrawScope.drawPlayBookBrowser3D(w: Float, h: Float) {
    val cx = w * 0.50f
    val cy = h * 0.50f
    val r = w * 0.43f

    drawCircle(Color(0x66000000), radius = r * 1.02f, center = Offset(cx, cy + h * 0.05f))
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF6FAFF), Color(0xFF9FB0C4), Color(0xFF47566B), Color(0xFFD6E2F0)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    val ir = r * 0.90f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4CD3FF), Color(0xFF1482D6), Color(0xFF0A3E7A), Color(0xFF052044)),
            center = Offset(cx - ir * 0.26f, cy - ir * 0.30f),
            radius = ir * 1.38f
        ),
        radius = ir,
        center = Offset(cx, cy)
    )
    val continent1 = Path().apply {
        moveTo(cx - ir * 0.52f, cy - ir * 0.28f)
        cubicTo(cx - ir * 0.20f, cy - ir * 0.52f, cx + ir * 0.05f, cy - ir * 0.25f, cx - ir * 0.08f, cy + ir * 0.05f)
        cubicTo(cx - ir * 0.22f, cy + ir * 0.32f, cx - ir * 0.48f, cy + ir * 0.16f, cx - ir * 0.52f, cy - ir * 0.28f)
        close()
    }
    drawPath(continent1, color = Color(0x557CF29C))
    val continent2 = Path().apply {
        moveTo(cx + ir * 0.18f, cy - ir * 0.38f)
        cubicTo(cx + ir * 0.55f, cy - ir * 0.34f, cx + ir * 0.62f, cy + ir * 0.15f, cx + ir * 0.26f, cy + ir * 0.44f)
        cubicTo(cx + ir * 0.10f, cy + ir * 0.20f, cx + ir * 0.08f, cy - ir * 0.12f, cx + ir * 0.18f, cy - ir * 0.38f)
        close()
    }
    drawPath(continent2, color = Color(0x4D7CF29C))
    drawCircle(Color(0x40FFFFFF), radius = ir * 0.76f, center = Offset(cx, cy), style = Stroke(width = w * 0.014f))
    drawLine(Color(0x40FFFFFF), Offset(cx - ir * 0.88f, cy), Offset(cx + ir * 0.88f, cy), strokeWidth = w * 0.014f)

    val arrow = Path().apply {
        moveTo(w * 0.14f, h * 0.72f)
        cubicTo(w * 0.26f, h * 0.84f, w * 0.58f, h * 0.74f, w * 0.74f, h * 0.38f)
        lineTo(w * 0.65f, h * 0.34f)
        lineTo(w * 0.88f, h * 0.20f)
        lineTo(w * 0.87f, h * 0.47f)
        lineTo(w * 0.79f, h * 0.42f)
        cubicTo(w * 0.62f, h * 0.82f, w * 0.28f, h * 0.90f, w * 0.14f, h * 0.72f)
        close()
    }
    drawPath(Path().apply { addPath(arrow, Offset(0f, h * 0.03f)) }, color = Color(0x66000000))
    drawPath(
        path = arrow,
        brush = Brush.linearGradient(
            colors = listOf(Color.White, Color(0xFFD6F4FF), Color(0xFF4AC7FF)),
            start = Offset(w * 0.20f, h * 0.80f),
            end = Offset(w * 0.88f, h * 0.20f)
        )
    )
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x70FFFFFF), Color.Transparent),
            startY = cy - ir * 0.92f,
            endY = cy - ir * 0.05f
        ),
        radius = ir * 0.78f,
        center = Offset(cx, cy - ir * 0.14f)
    )
}

// ============================================================================
// 2. MESSAGES / HUB — Fanned 3D White Envelopes + Cyan @ + Red BB Splatter
// ============================================================================
private fun DrawScope.drawPlayBookMessages3D(w: Float, h: Float) {
    rotate(degrees = -9f, pivot = Offset(w * 0.46f, h * 0.54f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF5FC6FF), Color(0xFF1A7AC9))),
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.74f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
    }
    val left = w * 0.12f
    val top = h * 0.30f
    val ew = w * 0.78f
    val eh = h * 0.52f
    drawRoundRect(
        color = Color(0x55000000),
        topLeft = Offset(left, top + h * 0.04f),
        size = Size(ew, eh),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6ECF5), Color(0xFFC9D5E4))),
        topLeft = Offset(left, top),
        size = Size(ew, eh),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF8C9BAE),
        topLeft = Offset(left, top),
        size = Size(ew, eh),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = w * 0.02f)
    )
    val flap = Path().apply {
        moveTo(left + w * 0.03f, top + h * 0.03f)
        lineTo(left + ew * 0.50f, top + eh * 0.56f)
        lineTo(left + ew - w * 0.03f, top + h * 0.03f)
    }
    drawPath(flap, color = Color(0xFF9AA8BA), style = Stroke(width = w * 0.028f, join = StrokeJoin.Round))

    // Glowing Cyan '@' & Red BlackBerry Asterisk Splatter Badge
    val badgeCenter = Offset(w * 0.77f, h * 0.28f)
    drawCircle(Color(0x55000000), radius = w * 0.16f, center = Offset(badgeCenter.x, badgeCenter.y + h * 0.02f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF5E62), Color(0xFFD9252A)),
            center = Offset(badgeCenter.x - w * 0.04f, badgeCenter.y - w * 0.04f),
            radius = w * 0.22f
        ),
        radius = w * 0.155f,
        center = badgeCenter
    )
    drawCircle(Color.White, radius = w * 0.155f, center = badgeCenter, style = Stroke(width = w * 0.02f))
    for (i in 0 until 6) {
        val a = (i * 60.0 - 90.0) * PI / 180.0
        drawLine(
            color = Color.White,
            start = badgeCenter,
            end = Offset(
                badgeCenter.x + (cos(a) * w * 0.085f).toFloat(),
                badgeCenter.y + (sin(a) * w * 0.085f).toFloat()
            ),
            strokeWidth = w * 0.026f,
            cap = StrokeCap.Round
        )
    }
}

// ============================================================================
// 3. CALENDAR — Glossy PlayBook Emerald-Lime Header + Crisp Paper + Live Day
// ============================================================================
private fun DrawScope.drawPlayBookCalendar3D(w: Float, h: Float, dayNumber: Int) {
    val pad = w * 0.08f
    val cw = w - pad * 2f
    val ch = h - pad * 2f
    val cr = CornerRadius(w * 0.12f, w * 0.12f)

    drawRoundRect(
        color = Color(0x58000000),
        topLeft = Offset(pad, pad + h * 0.05f),
        size = Size(cw, ch),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(0xFFB5C0CE),
        topLeft = Offset(pad, pad + h * 0.025f),
        size = Size(cw, ch),
        cornerRadius = cr
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDF2F7))),
        topLeft = Offset(pad, pad),
        size = Size(cw, ch * 0.96f),
        cornerRadius = cr
    )
    val headerH = ch * 0.30f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF9BE142), Color(0xFF66B821), Color(0xFF458E11))
        ),
        topLeft = Offset(pad, pad),
        size = Size(cw, headerH),
        cornerRadius = cr
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF66B821), Color(0xFF458E11))),
        topLeft = Offset(pad, pad + headerH * 0.55f),
        size = Size(cw, headerH * 0.45f)
    )
    listOf(0.28f, 0.72f).forEach { rx ->
        val x = w * rx
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF6FAFF), Color(0xFF828E9E))),
            topLeft = Offset(x - w * 0.035f, pad - h * 0.04f),
            size = Size(w * 0.07f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
    }
    drawRoundRect(
        color = Color(0xFF8E9BAB),
        topLeft = Offset(pad, pad),
        size = Size(cw, ch * 0.96f),
        cornerRadius = cr,
        style = Stroke(width = w * 0.018f)
    )
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(32, 42, 54)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = w * 0.40f
        }
        drawText(dayNumber.toString(), w * 0.50f, h * 0.77f, paint)
    }
}

// ============================================================================
// 4. CONTACTS — 3D Leather Hardcover Address Book + White Pages + Cyan Avatar
// ============================================================================
private fun DrawScope.drawPlayBookContacts3D(w: Float, h: Float) {
    drawRoundRect(
        color = Color(0x58000000),
        topLeft = Offset(w * 0.14f, h * 0.12f),
        size = Size(w * 0.74f, h * 0.82f),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
    )
    val tabs = listOf(Color(0xFF3CC2FF), Color(0xFF6CD94C), Color(0xFFFFA52E))
    tabs.forEachIndexed { idx, c ->
        drawRoundRect(
            color = c,
            topLeft = Offset(w * 0.80f, h * (0.20f + idx * 0.20f)),
            size = Size(w * 0.10f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
    }
    drawRoundRect(
        color = Color(0xFFF3F6FA),
        topLeft = Offset(w * 0.16f, h * 0.10f),
        size = Size(w * 0.69f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF4E5968), Color(0xFF2B333E), Color(0xFF1A2028)),
            start = Offset(w * 0.14f, h * 0.08f),
            end = Offset(w * 0.80f, h * 0.88f)
        ),
        topLeft = Offset(w * 0.14f, h * 0.08f),
        size = Size(w * 0.68f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF13171D), Color(0xFF39424F), Color(0xFF1C2129))),
        topLeft = Offset(w * 0.14f, h * 0.08f),
        size = Size(w * 0.11f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )
    val ax = w * 0.51f
    drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFF8BE2FF), Color(0xFF1E90E8))),
        radius = w * 0.11f,
        center = Offset(ax, h * 0.38f)
    )
    val shoulders = Path().apply {
        moveTo(ax - w * 0.18f, h * 0.68f)
        cubicTo(ax - w * 0.18f, h * 0.52f, ax + w * 0.18f, h * 0.52f, ax + w * 0.18f, h * 0.68f)
        close()
    }
    drawPath(
        path = shoulders,
        brush = Brush.verticalGradient(listOf(Color(0xFF8BE2FF), Color(0xFF1E90E8)))
    )
    drawRoundRect(
        color = Color(0x55FFFFFF),
        topLeft = Offset(w * 0.14f, h * 0.08f),
        size = Size(w * 0.68f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = w * 0.016f)
    )
}

// ============================================================================
// 5. PHONE — 3D Glossy PlayBook Emerald-Chrome Squircle + Sculpted Silver Handset
// ============================================================================
private fun DrawScope.drawPlayBookPhone3D(w: Float, h: Float) {
    val pad = w * 0.08f
    val s = w - pad * 2f
    val cr = CornerRadius(w * 0.18f, w * 0.18f)

    drawRoundRect(Color(0x5A000000), topLeft = Offset(pad, pad + h * 0.04f), size = Size(s, s), cornerRadius = cr)
    // Chrome outer bevel
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFF4F8FC), Color(0xFF9BA8B8), Color(0xFF536070), Color(0xFFDCE6F0))
        ),
        topLeft = Offset(pad, pad),
        size = Size(s, s),
        cornerRadius = cr
    )
    val inPad = pad + w * 0.035f
    val inS = w - inPad * 2f
    val inCr = CornerRadius(w * 0.15f, w * 0.15f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF47E884), Color(0xFF1CA852), Color(0xFF0E6831))
        ),
        topLeft = Offset(inPad, inPad),
        size = Size(inS, inS),
        cornerRadius = inCr
    )
    // Upper glossy dome reflection
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
            startY = inPad,
            endY = h * 0.48f
        ),
        topLeft = Offset(inPad + w * 0.02f, inPad + h * 0.015f),
        size = Size(inS - w * 0.04f, inS * 0.45f),
        cornerRadius = inCr
    )
    // 3D sculpted white handset with soft drop shadow
    val handset = Path().apply {
        moveTo(w * 0.30f, h * 0.27f)
        cubicTo(w * 0.21f, h * 0.48f, w * 0.52f, h * 0.79f, w * 0.73f, h * 0.70f)
    }
    drawPath(handset, Color(0x45000000), style = Stroke(w * 0.15f, cap = StrokeCap.Round))
    drawPath(handset, Color.White, style = Stroke(w * 0.135f, cap = StrokeCap.Round))
    drawCircle(Color.White, w * 0.088f, Offset(w * 0.32f, h * 0.28f))
    drawCircle(Color.White, w * 0.088f, Offset(w * 0.71f, h * 0.68f))
}

// ============================================================================
// 6. CALCULATOR — Brushed Aluminum 3D PlayBook Body + Dark LCD + Cyan/Orange Keys
// ============================================================================
private fun DrawScope.drawPlayBookCalculator3D(w: Float, h: Float) {
    val left = w * 0.13f
    val top = h * 0.07f
    val cw = w * 0.74f
    val ch = h * 0.86f
    val cr = CornerRadius(w * 0.11f, w * 0.11f)

    drawRoundRect(Color(0x58000000), topLeft = Offset(left, top + h * 0.04f), size = Size(cw, ch), cornerRadius = cr)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF3F6FA), Color(0xFFC5CED9), Color(0xFF8C97A6))),
        topLeft = Offset(left, top),
        size = Size(cw, ch),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(0xFF5D6775),
        topLeft = Offset(left, top),
        size = Size(cw, ch),
        cornerRadius = cr,
        style = Stroke(width = w * 0.02f)
    )
    // Recessed Espresso/Petrol PlayBook LCD screen
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3B322E), Color(0xFF231D1A))),
        topLeft = Offset(left + cw * 0.11f, top + ch * 0.09f),
        size = Size(cw * 0.78f, ch * 0.23f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(245, 250, 255)
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = w * 0.145f
        }
        drawText("130", left + cw * 0.83f, top + ch * 0.26f, paint)
    }
    // 3x3 3D button matrix (Petrol-Cyan M+, Orange C, White digits, Tall Cyan =)
    val startX = left + cw * 0.11f
    val startY = top + ch * 0.39f
    val btnW = cw * 0.23f
    val btnH = ch * 0.15f
    val gapX = cw * 0.045f
    val gapY = ch * 0.045f
    for (r in 0..2) {
        for (c in 0..2) {
            val bx = startX + c * (btnW + gapX)
            val by = startY + r * (btnH + gapY)
            val brush = when {
                r == 0 && c == 0 -> Brush.verticalGradient(listOf(Color(0xFF3EC4F7), Color(0xFF0A85BA)))
                r == 0 && c == 2 -> Brush.verticalGradient(listOf(Color(0xFFFF704D), Color(0xFFD93B18)))
                r == 2 && c == 2 -> Brush.verticalGradient(listOf(Color(0xFF36C2F5), Color(0xFF0A84B8)))
                c == 2 -> Brush.verticalGradient(listOf(Color(0xFF6C7683), Color(0xFF4A525D)))
                else -> Brush.verticalGradient(listOf(Color(0xFFFAFCFF), Color(0xFFD5DCE6)))
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(bx, by),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }
    }
}

// ============================================================================
// 7. CLOCK — 3D Machined Chrome Ring + Dark Dial + Crisp Hands & Cyan Sweep
// ============================================================================
private fun DrawScope.drawPlayBookClock3D(w: Float, h: Float) {
    val cx = w * 0.50f
    val cy = h * 0.50f
    val r = w * 0.43f

    drawCircle(Color(0x60000000), radius = r * 1.02f, center = Offset(cx, cy + h * 0.05f))
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFB5C0CE), Color(0xFF5A6574), Color(0xFFE6EEF8)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    val ir = r * 0.84f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF283240), Color(0xFF12171F), Color(0xFF090C10)),
            center = Offset(cx, cy - ir * 0.2f),
            radius = ir * 1.2f
        ),
        radius = ir,
        center = Offset(cx, cy)
    )
    for (i in 0 until 12) {
        val angle = (i * 30.0 - 90.0) * PI / 180.0
        val major = i % 3 == 0
        val r1 = ir * (if (major) 0.72f else 0.80f)
        val r2 = ir * 0.92f
        drawLine(
            color = if (major) Color.White else Color(0xFFAAB6C6),
            start = Offset(cx + (cos(angle) * r1).toFloat(), cy + (sin(angle) * r1).toFloat()),
            end = Offset(cx + (cos(angle) * r2).toFloat(), cy + (sin(angle) * r2).toFloat()),
            strokeWidth = if (major) w * 0.032f else w * 0.018f,
            cap = StrokeCap.Round
        )
    }
    drawLine(Color.White, Offset(cx, cy), Offset(cx - ir * 0.36f, cy - ir * 0.26f), strokeWidth = w * 0.044f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(cx, cy), Offset(cx + ir * 0.44f, cy - ir * 0.36f), strokeWidth = w * 0.034f, cap = StrokeCap.Round)
    drawLine(Color(0xFF29C4FF), Offset(cx, cy + ir * 0.14f), Offset(cx + ir * 0.12f, cy + ir * 0.62f), strokeWidth = w * 0.020f, cap = StrokeCap.Round)
    drawCircle(Color.White, radius = w * 0.038f, center = Offset(cx, cy))
}

// ============================================================================
// 8. GROOVYNOTES — Spiral-Bound Ruled Cream Notebook + 4 Colored Side Tabs
// ============================================================================
private fun DrawScope.drawPlayBookGroovyNotes3D(w: Float, h: Float) {
    drawRoundRect(
        color = Color(0x58000000),
        topLeft = Offset(w * 0.13f, h * 0.12f),
        size = Size(w * 0.72f, h * 0.82f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    val tabColors = listOf(Color(0xFFFF6D2E), Color(0xFF9E7BFF), Color(0xFFFF4F9A), Color(0xFF4CD964))
    tabColors.forEachIndexed { i, col ->
        drawRoundRect(
            color = col,
            topLeft = Offset(w * 0.79f, h * (0.18f + i * 0.17f)),
            size = Size(w * 0.11f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFF8E3), Color(0xFFF3E2B8))),
        topLeft = Offset(w * 0.15f, h * 0.10f),
        size = Size(w * 0.68f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFD99A4E), Color(0xFFB0722B))),
        topLeft = Offset(w * 0.15f, h * 0.10f),
        size = Size(w * 0.68f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    for (row in 1..4) {
        val y = h * (0.30f + row * 0.12f)
        drawLine(Color(0xFF9AC5E8), Offset(w * 0.24f, y), Offset(w * 0.77f, y), strokeWidth = w * 0.016f)
    }
    drawLine(Color(0xFFE57373), Offset(w * 0.30f, h * 0.26f), Offset(w * 0.30f, h * 0.88f), strokeWidth = w * 0.015f)
    for (i in 0..5) {
        val ry = h * (0.18f + i * 0.12f)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF6B7480), Color.White, Color(0xFF7D8794))),
            topLeft = Offset(w * 0.10f, ry),
            size = Size(w * 0.11f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
    }
    drawRoundRect(
        color = Color(0xFFBDA87A),
        topLeft = Offset(w * 0.15f, h * 0.10f),
        size = Size(w * 0.68f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
        style = Stroke(width = w * 0.016f)
    )
}

// ============================================================================
// 9. PICTURES — Stacked Tilted Glossy White-Bordered Landscape Photographs
// ============================================================================
private fun DrawScope.drawPlayBookPictures3D(w: Float, h: Float) {
    rotate(degrees = -10f, pivot = Offset(w * 0.50f, h * 0.50f)) {
        drawRoundRect(
            color = Color(0x45000000),
            topLeft = Offset(w * 0.12f, h * 0.20f),
            size = Size(w * 0.72f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = Color(0xFFE8EEF5),
            topLeft = Offset(w * 0.12f, h * 0.17f),
            size = Size(w * 0.72f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
    }
    rotate(degrees = 5f, pivot = Offset(w * 0.52f, h * 0.54f)) {
        val fx = w * 0.14f
        val fy = h * 0.22f
        val fw = w * 0.74f
        val fh = h * 0.58f
        drawRoundRect(Color(0x58000000), topLeft = Offset(fx, fy + h * 0.04f), size = Size(fw, fh), cornerRadius = CornerRadius(w * 0.05f, w * 0.05f))
        drawRoundRect(Color.White, topLeft = Offset(fx, fy), size = Size(fw, fh), cornerRadius = CornerRadius(w * 0.05f, w * 0.05f))
        val ix = fx + w * 0.055f
        val iy = fy + h * 0.055f
        val iw = fw - w * 0.11f
        val ih = fh - h * 0.11f
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF28B5F5), Color(0xFF7CE0FF), Color(0xFFFFE082)),
                startY = iy,
                endY = iy + ih
            ),
            topLeft = Offset(ix, iy),
            size = Size(iw, ih)
        )
        drawCircle(Color(0xFFFFD54F), radius = w * 0.075f, center = Offset(ix + iw * 0.75f, iy + ih * 0.30f))
        val hills = Path().apply {
            moveTo(ix, iy + ih)
            lineTo(ix, iy + ih * 0.68f)
            lineTo(ix + iw * 0.36f, iy + ih * 0.42f)
            lineTo(ix + iw * 0.66f, iy + ih * 0.70f)
            lineTo(ix + iw * 0.84f, iy + ih * 0.52f)
            lineTo(ix + iw, iy + ih * 0.66f)
            lineTo(ix + iw, iy + ih)
            close()
        }
        drawPath(
            hills,
            brush = Brush.verticalGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20)), startY = iy + ih * 0.4f, endY = iy + ih)
        )
    }
}

// ============================================================================
// 10. MUSIC — 3D Brushed Titanium Speaker Cone + Glowing Cyan Musical Note
// ============================================================================
private fun DrawScope.drawPlayBookMusicSpeaker3D(w: Float, h: Float) {
    val pad = w * 0.10f
    val s = w - pad * 2f
    val cr = CornerRadius(w * 0.16f, w * 0.16f)

    drawRoundRect(Color(0x58000000), topLeft = Offset(pad, pad + h * 0.05f), size = Size(s, s), cornerRadius = cr)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF535D6C), Color(0xFF2B323C), Color(0xFF1A1F26))),
        topLeft = Offset(pad, pad),
        size = Size(s, s),
        cornerRadius = cr
    )
    drawRoundRect(Color(0xFF8E9AA8), topLeft = Offset(pad, pad), size = Size(s, s), cornerRadius = cr, style = Stroke(width = w * 0.02f))
    val cx = w * 0.50f
    val cy = h * 0.50f
    drawCircle(
        brush = Brush.linearGradient(listOf(Color(0xFFE9F0F8), Color(0xFF7D8896), Color(0xFFD0DAE6))),
        radius = w * 0.32f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF39424E), Color(0xFF14181F))),
        radius = w * 0.26f,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFF28C4FF), radius = w * 0.085f, center = Offset(cx - w * 0.08f, cy + h * 0.09f))
    drawCircle(Color(0xFF28C4FF), radius = w * 0.085f, center = Offset(cx + w * 0.11f, cy + h * 0.05f))
    drawLine(Color(0xFF7BE3FF), Offset(cx - w * 0.01f, cy + h * 0.08f), Offset(cx - w * 0.01f, cy - h * 0.17f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawLine(Color(0xFF7BE3FF), Offset(cx + w * 0.18f, cy + h * 0.04f), Offset(cx + w * 0.18f, cy - h * 0.21f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawLine(Color(0xFF7BE3FF), Offset(cx - w * 0.01f, cy - h * 0.17f), Offset(cx + w * 0.18f, cy - h * 0.21f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
}

// ============================================================================
// 11. VIDEOS — Hollywood Cinema Clapperboard + Glowing Cyan Play Triangle
// ============================================================================
private fun DrawScope.drawPlayBookVideosClapper3D(w: Float, h: Float) {
    val left = w * 0.10f
    val top = h * 0.28f
    val bw = w * 0.80f
    val bh = h * 0.58f
    val cr = CornerRadius(w * 0.08f, w * 0.08f)

    drawRoundRect(Color(0x58000000), topLeft = Offset(left, top + h * 0.05f), size = Size(bw, bh), cornerRadius = cr)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3A424E), Color(0xFF1F252E), Color(0xFF14181F))),
        topLeft = Offset(left, top),
        size = Size(bw, bh),
        cornerRadius = cr
    )
    drawRoundRect(Color(0xFF7A8797), topLeft = Offset(left, top), size = Size(bw, bh), cornerRadius = cr, style = Stroke(width = w * 0.02f))

    rotate(degrees = -7f, pivot = Offset(left + w * 0.05f, top)) {
        val barTop = top - h * 0.14f
        val barH = h * 0.16f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF353D48), Color(0xFF1A1F26))),
            topLeft = Offset(left, barTop),
            size = Size(bw, barH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        for (i in 0..3) {
            val sx = left + w * (0.10f + i * 0.20f)
            val stripe = Path().apply {
                moveTo(sx, barTop + barH)
                lineTo(sx + w * 0.08f, barTop)
                lineTo(sx + w * 0.17f, barTop)
                lineTo(sx + w * 0.09f, barTop + barH)
                close()
            }
            drawPath(stripe, color = Color(0xFFF0F4FA))
        }
    }
    val play = Path().apply {
        moveTo(w * 0.42f, h * 0.44f)
        lineTo(w * 0.65f, h * 0.57f)
        lineTo(w * 0.42f, h * 0.70f)
        close()
    }
    drawPath(play, brush = Brush.verticalGradient(listOf(Color(0xFF6BE0FF), Color(0xFF0E90D8))))
}

// ============================================================================
// 12. VIDEO CAMERA — 3D Brushed Silver Camcorder Lens + Emerald Record LED
// ============================================================================
private fun DrawScope.drawPlayBookCamcorder3D(w: Float, h: Float) {
    drawRoundRect(
        color = Color(0x55000000),
        topLeft = Offset(w * 0.08f, h * 0.28f),
        size = Size(w * 0.62f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    val hood = Path().apply {
        moveTo(w * 0.66f, h * 0.37f)
        lineTo(w * 0.91f, h * 0.25f)
        lineTo(w * 0.91f, h * 0.75f)
        lineTo(w * 0.66f, h * 0.63f)
        close()
    }
    drawPath(hood, brush = Brush.verticalGradient(listOf(Color(0xFFDDE5EF), Color(0xFF7B8796), Color(0xFF4F5966))))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF5F8FC), Color(0xFFC1CBD7), Color(0xFF7D8896))),
        topLeft = Offset(w * 0.08f, h * 0.24f),
        size = Size(w * 0.60f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    drawRoundRect(
        color = Color(0xFF5A6472),
        topLeft = Offset(w * 0.08f, h * 0.24f),
        size = Size(w * 0.60f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = Stroke(width = w * 0.02f)
    )
    val lx = w * 0.36f
    val ly = h * 0.50f
    drawCircle(Color(0xFF28303B), radius = w * 0.17f, center = Offset(lx, ly))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6AE0FF), Color(0xFF1565C0), Color(0xFF0A192F)),
            center = Offset(lx - w * 0.04f, ly - w * 0.04f),
            radius = w * 0.18f
        ),
        radius = w * 0.13f,
        center = Offset(lx, ly)
    )
    drawCircle(Color(0x99FFFFFF), radius = w * 0.04f, center = Offset(lx - w * 0.045f, ly - w * 0.045f))
    drawCircle(Color(0xFF2ECC71), radius = w * 0.036f, center = Offset(w * 0.58f, h * 0.34f))
}

// ============================================================================
// 13. BLACKBERRY WORLD — 3D Chrome Ring + Luminous Cyan Globe + 7 White BB Pips
// ============================================================================
private fun DrawScope.drawPlayBookWorld3D(w: Float, h: Float) {
    val cx = w * 0.50f
    val cy = h * 0.50f
    val r = w * 0.43f

    drawCircle(Color(0x60000000), radius = r * 1.02f, center = Offset(cx, cy + h * 0.05f))
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFAAB6C6), Color(0xFF4F5A69), Color(0xFFE3ECF6)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    val ir = r * 0.87f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF33C7FF), Color(0xFF007ACC), Color(0xFF063266)),
            center = Offset(cx - ir * 0.22f, cy - ir * 0.25f),
            radius = ir * 1.3f
        ),
        radius = ir,
        center = Offset(cx, cy)
    )
    val pipW = ir * 0.32f
    val pipH = ir * 0.20f
    val cols = floatArrayOf(-ir * 0.44f, -ir * 0.02f, ir * 0.38f)
    val rows = arrayOf(
        floatArrayOf(-ir * 0.16f, ir * 0.18f),
        floatArrayOf(-ir * 0.32f, ir * 0.02f, ir * 0.36f),
        floatArrayOf(-ir * 0.14f, ir * 0.20f)
    )
    for (c in cols.indices) {
        for (ry in rows[c]) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx + cols[c] - pipW * 0.5f, cy + ry - pipH * 0.5f),
                size = Size(pipW, pipH),
                cornerRadius = CornerRadius(pipH * 0.45f, pipH * 0.45f)
            )
        }
    }
}

// ============================================================================
// 14. DOCS TO GO — 3 Overlapping 3D Glossy Tiles (Orange, Emerald, Cyan)
// ============================================================================
private fun DrawScope.drawPlayBookDocsToGo3D(w: Float, h: Float) {
    fun tile(x: Float, y: Float, topCol: Color, botCol: Color) {
        val tw = w * 0.50f
        val th = h * 0.52f
        val cr = CornerRadius(w * 0.08f, w * 0.08f)
        drawRoundRect(Color(0x45000000), topLeft = Offset(x, y + h * 0.03f), size = Size(tw, th), cornerRadius = cr)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(topCol, botCol), startY = y, endY = y + th),
            topLeft = Offset(x, y),
            size = Size(tw, th),
            cornerRadius = cr
        )
        drawRoundRect(Color(0x99FFFFFF), topLeft = Offset(x, y), size = Size(tw, th), cornerRadius = cr, style = Stroke(width = w * 0.018f))
        for (i in 0..2) {
            val ly = y + th * (0.30f + i * 0.20f)
            drawLine(Color(0xCCFFFFFF), Offset(x + tw * 0.18f, ly), Offset(x + tw * 0.82f, ly), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
        }
    }
    tile(w * 0.10f, h * 0.10f, Color(0xFFFFA93A), Color(0xFFE0640E))
    tile(w * 0.38f, h * 0.22f, Color(0xFF7CE84F), Color(0xFF2B9E28))
    tile(w * 0.22f, h * 0.40f, Color(0xFF4FD3FF), Color(0xFF0E78C9))
}

// ============================================================================
// 15. PRINT TO GO — White Printed Document + Mini PlayBook + Cyan Transfer Arrow
// ============================================================================
private fun DrawScope.drawPlayBookPrintToGo3D(w: Float, h: Float) {
    drawRoundRect(
        color = Color(0x48000000),
        topLeft = Offset(w * 0.12f, h * 0.12f),
        size = Size(w * 0.54f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE3EAF2))),
        topLeft = Offset(w * 0.12f, h * 0.09f),
        size = Size(w * 0.54f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )
    for (i in 0..3) {
        val ly = h * (0.22f + i * 0.11f)
        drawLine(Color(0xFF90A0B2), Offset(w * 0.20f, ly), Offset(w * 0.56f, ly), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
    }
    drawRoundRect(
        color = Color(0xFF1A1F26),
        topLeft = Offset(w * 0.36f, h * 0.46f),
        size = Size(w * 0.54f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3CC5FF), Color(0xFF0E6BB8))),
        topLeft = Offset(w * 0.42f, h * 0.52f),
        size = Size(w * 0.42f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
    )
    val arrow = Path().apply {
        moveTo(w * 0.28f, h * 0.54f)
        lineTo(w * 0.50f, h * 0.54f)
        lineTo(w * 0.50f, h * 0.46f)
        lineTo(w * 0.66f, h * 0.62f)
        lineTo(w * 0.50f, h * 0.78f)
        lineTo(w * 0.50f, h * 0.70f)
        lineTo(w * 0.28f, h * 0.70f)
        close()
    }
    drawPath(arrow, brush = Brush.horizontalGradient(listOf(Color.White, Color(0xFF4CD2FF))))
}

// ============================================================================
// 16. VOICE NOTES — 3D Studio Chrome Condenser Microphone
// ============================================================================
private fun DrawScope.drawPlayBookStudioMic3D(w: Float, h: Float) {
    val cx = w * 0.50f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3C4552), Color(0xFF191E26))),
        topLeft = Offset(w * 0.14f, h * 0.10f),
        size = Size(w * 0.72f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
    )
    drawRoundRect(
        color = Color(0xFF7D8896),
        topLeft = Offset(w * 0.14f, h * 0.10f),
        size = Size(w * 0.72f, h * 0.80f),
        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
        style = Stroke(width = w * 0.02f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF8A95A4), Color.White, Color(0xFF7A8594))),
        topLeft = Offset(cx - w * 0.13f, h * 0.19f),
        size = Size(w * 0.26f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
    )
    for (i in 0..3) {
        val gy = h * (0.26f + i * 0.065f)
        drawLine(Color(0xFF4B5563), Offset(cx - w * 0.10f, gy), Offset(cx + w * 0.10f, gy), strokeWidth = w * 0.016f)
    }
    drawArc(
        color = Color(0xFFD6E0EC),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.20f, h * 0.32f),
        size = Size(w * 0.40f, h * 0.34f),
        style = Stroke(width = w * 0.035f, cap = StrokeCap.Round)
    )
    drawLine(Color(0xFFD6E0EC), Offset(cx, h * 0.66f), Offset(cx, h * 0.79f), strokeWidth = w * 0.038f)
    drawLine(Color(0xFFD6E0EC), Offset(cx - w * 0.13f, h * 0.79f), Offset(cx + w * 0.13f, h * 0.79f), strokeWidth = w * 0.042f, cap = StrokeCap.Round)
}

// ============================================================================
// 17. WEATHER — Warm Golden 3D Sun + Sculpted Glossy White Cloud
// ============================================================================
private fun DrawScope.drawPlayBookWeather3D(w: Float, h: Float) {
    val sx = w * 0.38f
    val sy = h * 0.36f
    val sr = w * 0.22f

    for (i in 0 until 8) {
        val ang = (i * 45.0) * PI / 180.0
        drawLine(
            color = Color(0xFFFFB72B),
            start = Offset(sx + (cos(ang) * sr * 1.15f).toFloat(), sy + (sin(ang) * sr * 1.15f).toFloat()),
            end = Offset(sx + (cos(ang) * sr * 1.42f).toFloat(), sy + (sin(ang) * sr * 1.42f).toFloat()),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF394), Color(0xFFFFB81C), Color(0xFFE87A00)),
            center = Offset(sx - sr * 0.25f, sy - sr * 0.25f),
            radius = sr * 1.3f
        ),
        radius = sr,
        center = Offset(sx, sy)
    )
    drawRoundRect(
        color = Color(0x45000000),
        topLeft = Offset(w * 0.20f, h * 0.50f),
        size = Size(w * 0.68f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.15f, w * 0.15f)
    )
    val cloudBrush = Brush.verticalGradient(
        listOf(Color.White, Color(0xFFE6EFF8), Color(0xFFC5D5E6)),
        startY = h * 0.34f,
        endY = h * 0.78f
    )
    drawCircle(cloudBrush, radius = w * 0.16f, center = Offset(w * 0.42f, h * 0.56f))
    drawCircle(cloudBrush, radius = w * 0.20f, center = Offset(w * 0.58f, h * 0.50f))
    drawCircle(cloudBrush, radius = w * 0.14f, center = Offset(w * 0.74f, h * 0.60f))
    drawRoundRect(
        brush = cloudBrush,
        topLeft = Offset(w * 0.26f, h * 0.52f),
        size = Size(w * 0.62f, h * 0.25f),
        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
    )
}

// ============================================================================
// 18. BLACKBERRY BRIDGE — Glossy Royal-Blue Squircle + PlayBook & Z30 Link
// ============================================================================
private fun DrawScope.drawPlayBookBridge3D(w: Float, h: Float) {
    val pad = w * 0.09f
    val s = w - pad * 2f
    val cr = CornerRadius(w * 0.18f, w * 0.18f)

    drawRoundRect(Color(0x58000000), topLeft = Offset(pad, pad + h * 0.05f), size = Size(s, s), cornerRadius = cr)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3FC2FF), Color(0xFF0E6CC4), Color(0xFF073B75))),
        topLeft = Offset(pad, pad),
        size = Size(s, s),
        cornerRadius = cr
    )
    drawRoundRect(Color(0x99FFFFFF), topLeft = Offset(pad, pad), size = Size(s, s), cornerRadius = cr, style = Stroke(width = w * 0.02f))
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.20f, h * 0.25f),
        size = Size(w * 0.46f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = w * 0.032f)
    )
    drawRoundRect(
        color = Color(0xFF0A3D78),
        topLeft = Offset(w * 0.54f, h * 0.42f),
        size = Size(w * 0.24f, h * 0.36f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.54f, h * 0.42f),
        size = Size(w * 0.24f, h * 0.36f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = w * 0.030f)
    )
    drawArc(
        color = Color(0xFF8CE8FF),
        startAngle = 195f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.30f),
        size = Size(w * 0.38f, h * 0.38f),
        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
    )
}

// ============================================================================
// 19. FILES — 3D Glossy PlayBook Blue Folder + Crisp White Paper Sheet
// ============================================================================
private fun DrawScope.drawPlayBookFilesFolder3D(w: Float, h: Float) {
    val back = Path().apply {
        moveTo(w * 0.10f, h * 0.22f)
        lineTo(w * 0.38f, h * 0.22f)
        lineTo(w * 0.45f, h * 0.30f)
        lineTo(w * 0.88f, h * 0.30f)
        lineTo(w * 0.88f, h * 0.82f)
        lineTo(w * 0.10f, h * 0.82f)
        close()
    }
    drawPath(Path().apply { addPath(back, Offset(0f, h * 0.04f)) }, color = Color(0x55000000))
    drawPath(back, brush = Brush.verticalGradient(listOf(Color(0xFF2889D9), Color(0xFF10508E))))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDCE5F0))),
        topLeft = Offset(w * 0.18f, h * 0.26f),
        size = Size(w * 0.64f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF6CD6FF), Color(0xFF2497E3), Color(0xFF0E5EA8)),
            startY = h * 0.38f,
            endY = h * 0.84f
        ),
        topLeft = Offset(w * 0.08f, h * 0.38f),
        size = Size(w * 0.84f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    drawRoundRect(
        color = Color(0x99FFFFFF),
        topLeft = Offset(w * 0.08f, h * 0.38f),
        size = Size(w * 0.84f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
        style = Stroke(width = w * 0.018f)
    )
}

// ============================================================================
// 20. SETTINGS — 3D Brushed Steel Precision 8-Tooth Gear
// ============================================================================
private fun DrawScope.drawPlayBookSettingsGear3D(w: Float, h: Float) {
    val cx = w * 0.50f
    val cy = h * 0.50f
    val outerR = w * 0.42f
    val bodyR = w * 0.31f

    drawCircle(Color(0x55000000), radius = outerR * 0.96f, center = Offset(cx, cy + h * 0.05f))

    val gearBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFFFFF), Color(0xFFB5C0CE), Color(0xFF5D6878), Color(0xFFDCE5F0)),
        start = Offset(cx - outerR, cy - outerR),
        end = Offset(cx + outerR, cy + outerR)
    )
    for (i in 0 until 8) {
        rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                brush = gearBrush,
                topLeft = Offset(cx - w * 0.085f, cy - outerR),
                size = Size(w * 0.17f, outerR * 2f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
        }
    }
    drawCircle(brush = gearBrush, radius = bodyR, center = Offset(cx, cy))
    drawCircle(Color(0xFF4B5563), radius = bodyR, center = Offset(cx, cy), style = Stroke(width = w * 0.018f))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF2B3442), Color(0xFF12161D))),
        radius = w * 0.16f,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFF8E9BAB), radius = w * 0.16f, center = Offset(cx, cy), style = Stroke(width = w * 0.022f))
}
