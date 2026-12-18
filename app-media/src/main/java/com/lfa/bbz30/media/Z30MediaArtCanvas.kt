package com.lfa.bbz30.media

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.lfa.bbz30.designsystem.BB10Colors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AlbumCoverArtwork(
    style: AlbumArtStyle,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "album_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "pulse"
    )
    val phase = if (isPlaying) pulse else 0.18f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (style) {
            AlbumArtStyle.SYNTH_HORIZON -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF050A14), Color(0xFF0A2440), Color(0xFF0B111C), Color(0xFF030508))
                    )
                )
                val sunR = min(w, h) * 0.24f
                drawCircle(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF53E0FF), Color(0xFF00A8DF), Color(0xFF004E7A)),
                        startY = cy * 0.85f - sunR,
                        endY = cy * 0.85f + sunR
                    ),
                    radius = sunR,
                    center = Offset(cx, cy * 0.86f)
                )
                // Horizontal horizon slice lines across sun
                for (i in 1..4) {
                    val y = cy * 0.86f + sunR * (0.15f + i * 0.19f)
                    drawLine(Color(0xFF06101C), Offset(cx - sunR, y), Offset(cx + sunR, y), strokeWidth = h * 0.018f)
                }
                // Perspective grid floor
                val horizonY = h * 0.56f
                drawRect(Color(0xFF05080F), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
                drawLine(Color(0xFF00A8DF), Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 1.5f)
                for (i in 1..6) {
                    val t = (i.toFloat() / 6f + (phase * 0.16f)) % 1f
                    val y = horizonY + (t * t) * (h - horizonY)
                    drawLine(
                        Color(0xFF00A8DF).copy(alpha = 0.22f + t * 0.55f),
                        Offset(0f, y),
                        Offset(w, y),
                        strokeWidth = 1f
                    )
                }
                for (i in -4..4) {
                    drawLine(
                        Color(0xFF00A8DF).copy(alpha = 0.35f),
                        Offset(cx + i * w * 0.06f, horizonY),
                        Offset(cx + i * w * 0.28f, h),
                        strokeWidth = 1f
                    )
                }
            }

            AlbumArtStyle.WATERLOO_NOCTURNE -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF0A1018), Color(0xFF152534), Color(0xFF070B10))
                    )
                )
                // Dark geometric towers
                val towers = listOf(0.08f to 0.58f, 0.24f to 0.36f, 0.44f to 0.24f, 0.65f to 0.42f, 0.80f to 0.50f)
                towers.forEachIndexed { idx, (xFrac, topFrac) ->
                    val tw = w * 0.16f
                    val left = w * xFrac
                    val top = h * topFrac
                    drawRect(
                        color = if (idx % 2 == 0) Color(0xFF0B1117) else Color(0xFF111B24),
                        topLeft = Offset(left, top),
                        size = Size(tw, h - top)
                    )
                    drawLine(
                        Color(0xFF00A8DF).copy(alpha = 0.4f),
                        Offset(left, top),
                        Offset(left + tw, top),
                        strokeWidth = 1.2f
                    )
                    // Crisp window dots
                    var wy = top + h * 0.06f
                    while (wy < h - h * 0.06f) {
                        drawRect(
                            color = Color(0xFF7ADFFF).copy(alpha = 0.45f),
                            topLeft = Offset(left + tw * 0.22f, wy),
                            size = Size(tw * 0.56f, h * 0.015f)
                        )
                        wy += h * 0.07f
                    }
                }
                // Diagonal rain streaks
                for (i in 0..14) {
                    val rx = ((i * 0.19f + phase * 0.4f) % 1f) * w
                    val ry = ((i * 0.31f + phase) % 1f) * h
                    drawLine(
                        Color(0xFF8BE2FF).copy(alpha = 0.28f),
                        Offset(rx, ry),
                        Offset(rx - w * 0.04f, ry + h * 0.12f),
                        strokeWidth = 1f
                    )
                }
            }

            AlbumArtStyle.AMOLED_PRISM -> {
                drawRect(Color(0xFF040507))
                // Incoming white light beam
                drawLine(
                    color = Color(0xFFE8F4FA).copy(alpha = 0.85f),
                    start = Offset(0f, h * 0.58f),
                    end = Offset(cx * 0.78f, cy * 0.96f),
                    strokeWidth = h * 0.025f
                )
                // Refracted fan
                val fanColors = listOf(
                    Color(0xFF00E5FF),
                    Color(0xFF00A8DF),
                    Color(0xFF2979FF),
                    Color(0xFF4CE0B3),
                    Color(0xFFF39C12)
                )
                fanColors.forEachIndexed { idx, col ->
                    val endY = h * (0.34f + idx * 0.095f)
                    val path = Path().apply {
                        moveTo(cx * 1.18f, cy * 0.96f)
                        lineTo(w, endY - h * 0.02f)
                        lineTo(w, endY + h * 0.035f)
                        close()
                    }
                    drawPath(path, col.copy(alpha = 0.68f))
                }
                // Sharp equilateral prism
                val tri = Path().apply {
                    moveTo(cx, h * 0.20f)
                    lineTo(w * 0.76f, h * 0.78f)
                    lineTo(w * 0.24f, h * 0.78f)
                    close()
                }
                drawPath(
                    tri,
                    Brush.linearGradient(
                        listOf(Color(0xFF1F2B38), Color(0xFF0C1218), Color(0xFF182734))
                    )
                )
                drawPath(tri, Color(0xFF9BE7FF).copy(alpha = 0.75f), style = Stroke(width = 2f))
            }

            AlbumArtStyle.COBALT_VINYL -> {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0xFF182230), Color(0xFF080A0E)),
                        center = Offset(cx, cy),
                        radius = maxOf(w, h) * 0.75f
                    )
                )
                val maxR = min(w, h) * 0.44f
                drawCircle(Color(0xFF0B0D12), radius = maxR, center = Offset(cx, cy))
                // Fine grooves
                for (i in 2..9) {
                    val r = maxR * (i / 10f)
                    drawCircle(
                        color = if (i % 3 == 0) Color(0xFF00A8DF).copy(alpha = 0.35f) else Color(0xFF2A313C),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2f)
                    )
                }
                // Rotating specular sheen
                val angle = (phase * 2f * PI).toFloat()
                val sx = cx + cos(angle) * maxR * 0.85f
                val sy = cy + sin(angle) * maxR * 0.85f
                drawLine(
                    Color(0xFF66DBFF).copy(alpha = 0.25f),
                    Offset(cx - (sx - cx), cy - (sy - cy)),
                    Offset(sx, sy),
                    strokeWidth = maxR * 0.24f
                )
                // Center label
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF00A8DF), Color(0xFF005C85))),
                    radius = maxR * 0.30f,
                    center = Offset(cx, cy)
                )
                drawCircle(Color(0xFF06070A), radius = maxR * 0.08f, center = Offset(cx, cy))
            }

            AlbumArtStyle.INDUSTRIAL_GRID -> {
                drawRect(Color(0xFF0B0D10))
                val step = min(w, h) / 6f
                var x = 0f
                while (x <= w) {
                    drawLine(Color(0xFF1D2229), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y <= h) {
                    drawLine(Color(0xFF1D2229), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
                // Highlighted geometric blocks
                val cells = listOf(
                    Triple(1, 1, Color(0xFF00A8DF)),
                    Triple(2, 1, Color(0xFF183647)),
                    Triple(2, 2, Color(0xFF00A8DF).copy(alpha = 0.7f)),
                    Triple(3, 2, Color(0xFF232933)),
                    Triple(3, 3, Color(0xFFF39C12).copy(alpha = 0.85f)),
                    Triple(4, 3, Color(0xFF00A8DF).copy(alpha = 0.45f)),
                    Triple(1, 4, Color(0xFF1D3A4C)),
                    Triple(4, 1, Color(0xFF28313D))
                )
                cells.forEach { (gx, gy, col) ->
                    drawRect(
                        color = col,
                        topLeft = Offset(gx * step + 2f, gy * step + 2f),
                        size = Size(step - 4f, step - 4f)
                    )
                }
            }

            AlbumArtStyle.SOLAR_ECLIPSE -> {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0xFF2B1C0E), Color(0xFF090B10), Color(0xFF030406)),
                        center = Offset(cx, cy),
                        radius = min(w, h) * 0.65f
                    )
                )
                val ringR = min(w, h) * 0.28f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFB74D), Color(0xFFF39C12), Color(0x00F39C12)),
                        center = Offset(cx, cy),
                        radius = ringR * (1.42f + 0.08f * sin(phase * 2f * PI).toFloat())
                    ),
                    radius = ringR * 1.48f,
                    center = Offset(cx, cy)
                )
                drawCircle(Color(0xFF040507), radius = ringR, center = Offset(cx, cy))
                drawCircle(
                    Color(0xFFFFD89B).copy(alpha = 0.8f),
                    radius = ringR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f)
                )
            }

            AlbumArtStyle.CYAN_WAVEFORM -> {
                drawRect(Color(0xFF06090F))
                drawLine(Color(0xFF1A2530), Offset(0f, cy), Offset(w, cy), strokeWidth = 1f)
                for (layer in 0..2) {
                    val path = Path()
                    val amp = h * (0.22f - layer * 0.05f)
                    val freq = 2.5f + layer * 1.3f
                    val samples = 40
                    for (i in 0..samples) {
                        val t = i.toFloat() / samples
                        val px = t * w
                        val env = sin(t * PI).toFloat()
                        val py = cy + sin((t * freq + phase * (1 + layer)) * 2f * PI).toFloat() * amp * env
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    val col = when (layer) {
                        0 -> Color(0xFF00A8DF)
                        1 -> Color(0xFF7BE8FF).copy(alpha = 0.7f)
                        else -> Color(0xFF2ECC71).copy(alpha = 0.55f)
                    }
                    drawPath(path, col, style = Stroke(width = (2.4f - layer * 0.5f), cap = StrokeCap.Square))
                }
            }

            AlbumArtStyle.MONO_ARCHITECTURE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1F232A), Color(0xFF0B0C0F))))
                // Angled brutalist concrete planes
                val leftSlab = Path().apply {
                    moveTo(0f, h * 0.14f)
                    lineTo(w * 0.64f, h * 0.38f)
                    lineTo(w * 0.64f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(leftSlab, Color(0xFF14171D))
                val rightSlab = Path().apply {
                    moveTo(w * 0.42f, h * 0.08f)
                    lineTo(w, h * 0.28f)
                    lineTo(w, h)
                    lineTo(w * 0.42f, h)
                    close()
                }
                drawPath(rightSlab, Color(0xFF262B34))
                // Crisp ribbed louvers
                for (i in 0..7) {
                    val y = h * (0.30f + i * 0.085f)
                    drawLine(Color(0xFF090B0E), Offset(w * 0.44f, y), Offset(w, y + h * 0.06f), strokeWidth = 2f)
                }
                // Electric blue architectural accent line
                drawLine(
                    BB10Colors.ElectricBlue,
                    Offset(w * 0.42f, h * 0.08f),
                    Offset(w * 0.42f, h),
                    strokeWidth = 2f
                )
            }
        }

        // Crisp metallic inner bevel frame
        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, 1f), Offset(w, 1f), strokeWidth = 1.5f)
        drawRect(Color.White.copy(alpha = 0.10f), style = Stroke(width = 1f))
    }
}

@Composable
fun PhotoArtwork(
    photo: PhotoItem,
    modifier: Modifier = Modifier,
    highDetail: Boolean = false
) {
    val context = LocalContext.current
    var loadedBitmap by remember(photo.id, photo.contentUri, highDetail) {
        mutableStateOf<ImageBitmap?>(null)
    }

    LaunchedEffect(photo.contentUri, highDetail) {
        val uri = photo.contentUri
        if (uri != null) {
            loadedBitmap = Z30MediaRepository.loadSafeImageBitmap(
                context = context,
                uri = uri,
                targetSizePx = if (highDetail) 1200 else 360
            )
        }
    }

    val bmp = loadedBitmap
    if (bmp != null) {
        Box(modifier = modifier.background(BB10Colors.CanvasBlack)) {
            Image(
                bitmap = bmp,
                contentDescription = photo.title,
                contentScale = if (highDetail) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Canvas(modifier = modifier) {
            drawProceduralPhotoScene(photo.sceneStyle)
        }
    }
}

private fun DrawScope.drawProceduralPhotoScene(style: PhotoSceneStyle) {
    val w = size.width
    val h = size.height

    when (style) {
        PhotoSceneStyle.GLASS_TOWER_DUSK -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1628), Color(0xFF1F4060), Color(0xFF91573E))))
            val tower = Path().apply {
                moveTo(w * 0.22f, h)
                lineTo(w * 0.34f, h * 0.08f)
                lineTo(w * 0.84f, h * 0.20f)
                lineTo(w * 0.90f, h)
                close()
            }
            drawPath(
                tower,
                Brush.linearGradient(listOf(Color(0xFF172B3F), Color(0xFF396D94), Color(0xFF0D1724)))
            )
            // Curtain wall mullions
            for (i in 1..9) {
                val frac = i / 10f
                val y = h * (0.14f + frac * 0.86f)
                drawLine(Color(0xFF09111B).copy(alpha = 0.65f), Offset(w * 0.24f, y), Offset(w * 0.89f, y + h * 0.05f), strokeWidth = 1.4f)
            }
            for (i in 1..5) {
                val x = w * (0.32f + i * 0.095f)
                drawLine(Color(0xFF8BE2FF).copy(alpha = 0.25f), Offset(x, h * 0.12f), Offset(x - w * 0.04f, h), strokeWidth = 1.2f)
            }
        }

        PhotoSceneStyle.SUSPENSION_BRIDGE_FOG -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1E2934), Color(0xFF3A4958), Color(0xFF151C24))))
            // Water reflection
            drawRect(Color(0xFF0C1219), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))
            // Bridge deck
            drawLine(Color(0xFF0B0F14), Offset(0f, h * 0.62f), Offset(w, h * 0.56f), strokeWidth = h * 0.03f)
            // Twin towers
            listOf(0.28f, 0.72f).forEach { tx ->
                val x = w * tx
                drawRect(Color(0xFF161D24), topLeft = Offset(x - w * 0.025f, h * 0.18f), size = Size(w * 0.05f, h * 0.56f))
                drawCircle(Color(0xFFE03A3E), radius = w * 0.015f, center = Offset(x, h * 0.17f))
            }
            // Catenary cable
            val cable = Path().apply {
                moveTo(0f, h * 0.52f)
                quadraticTo(w * 0.14f, h * 0.45f, w * 0.28f, h * 0.20f)
                quadraticTo(w * 0.50f, h * 0.58f, w * 0.72f, h * 0.20f)
                quadraticTo(w * 0.86f, h * 0.44f, w, h * 0.50f)
            }
            drawPath(cable, Color(0xFF0D131A), style = Stroke(width = 2.2f))
            // Fog band
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0x55DCE8F2), Color.Transparent)),
                topLeft = Offset(0f, h * 0.46f),
                size = Size(w, h * 0.24f)
            )
        }

        PhotoSceneStyle.MOUNTAIN_RIDGE_BLUE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1A30), Color(0xFF1E4C73), Color(0xFF69A8C7))))
            val farRidge = Path().apply {
                moveTo(0f, h * 0.62f)
                lineTo(w * 0.22f, h * 0.36f)
                lineTo(w * 0.45f, h * 0.52f)
                lineTo(w * 0.74f, h * 0.28f)
                lineTo(w, h * 0.48f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(farRidge, Color(0xFF1B354D))
            val nearRidge = Path().apply {
                moveTo(0f, h * 0.74f)
                lineTo(w * 0.30f, h * 0.48f)
                lineTo(w * 0.56f, h * 0.66f)
                lineTo(w * 0.85f, h * 0.44f)
                lineTo(w, h * 0.58f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(nearRidge, Color(0xFF0B141E))
            // Snow highlight on far peak
            val snow = Path().apply {
                moveTo(w * 0.74f, h * 0.28f)
                lineTo(w * 0.66f, h * 0.38f)
                lineTo(w * 0.73f, h * 0.36f)
                lineTo(w * 0.81f, h * 0.40f)
                close()
            }
            drawPath(snow, Color(0xFFD6EEF8).copy(alpha = 0.78f))
        }

        PhotoSceneStyle.BRUTALIST_ATRIUM -> {
            drawRect(Color(0xFF121418))
            // Ribbed concrete ceiling beams
            for (i in 0..6) {
                val x = w * (i / 6f)
                drawLine(Color(0xFF2B3038), Offset(x, 0f), Offset(w * 0.5f, h * 0.48f), strokeWidth = 3f)
            }
            // Volumetric skylight shaft
            val shaft = Path().apply {
                moveTo(w * 0.32f, 0f)
                lineTo(w * 0.64f, 0f)
                lineTo(w * 0.88f, h)
                lineTo(w * 0.16f, h)
                close()
            }
            drawPath(
                shaft,
                Brush.verticalGradient(listOf(Color(0x66D6F4FF), Color(0x2200A8DF), Color(0x0500A8DF)))
            )
            // Floor monoliths
            drawRect(Color(0xFF0A0B0E), topLeft = Offset(0f, h * 0.68f), size = Size(w * 0.32f, h * 0.32f))
            drawRect(Color(0xFF1A1E24), topLeft = Offset(w * 0.68f, h * 0.60f), size = Size(w * 0.32f, h * 0.40f))
        }

        PhotoSceneStyle.NEON_RAIN_STREET -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF06070B), Color(0xFF101520), Color(0xFF090B10))))
            // Side buildings
            drawRect(Color(0xFF0C1018), topLeft = Offset(0f, 0f), size = Size(w * 0.28f, h * 0.72f))
            drawRect(Color(0xFF0D1119), topLeft = Offset(w * 0.72f, 0f), size = Size(w * 0.28f, h * 0.72f))
            // Vertical glowing signs
            drawRect(Color(0xFF00A8DF), topLeft = Offset(w * 0.18f, h * 0.16f), size = Size(w * 0.06f, h * 0.30f))
            drawRect(Color(0xFFE03A3E), topLeft = Offset(w * 0.76f, h * 0.22f), size = Size(w * 0.06f, h * 0.26f))
            drawRect(Color(0xFFF39C12), topLeft = Offset(w * 0.10f, h * 0.38f), size = Size(w * 0.05f, h * 0.18f))
            // Wet street reflections
            drawRect(
                Brush.verticalGradient(listOf(Color(0x5500A8DF), Color.Transparent)),
                topLeft = Offset(w * 0.20f, h * 0.68f),
                size = Size(w * 0.16f, h * 0.32f)
            )
            drawRect(
                Brush.verticalGradient(listOf(Color(0x55E03A3E), Color.Transparent)),
                topLeft = Offset(w * 0.64f, h * 0.68f),
                size = Size(w * 0.16f, h * 0.32f)
            )
            // Center road dashes
            for (i in 0..3) {
                val y = h * (0.70f + i * 0.08f)
                drawLine(Color(0xFF636B73), Offset(w * 0.5f, y), Offset(w * 0.5f, y + h * 0.04f), strokeWidth = 2f)
            }
        }

        PhotoSceneStyle.DESERT_DUNES_TWILIGHT -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B162C), Color(0xFF3E344A), Color(0xFFC27245))))
            val backDune = Path().apply {
                moveTo(0f, h * 0.56f)
                quadraticTo(w * 0.36f, h * 0.38f, w * 0.70f, h * 0.54f)
                quadraticTo(w * 0.88f, h * 0.60f, w, h * 0.52f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(backDune, Color(0xFF6B3D28))
            val frontDune = Path().apply {
                moveTo(0f, h * 0.72f)
                quadraticTo(w * 0.42f, h * 0.50f, w, h * 0.76f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(frontDune, Brush.horizontalGradient(listOf(Color(0xFFB56A3C), Color(0xFF1E1A28))))
        }

        PhotoSceneStyle.COASTAL_LIGHTHOUSE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF08121E), Color(0xFF173046), Color(0xFF0B1722))))
            // Light beam
            val beam = Path().apply {
                moveTo(w * 0.34f, h * 0.34f)
                lineTo(w, h * 0.18f)
                lineTo(w, h * 0.46f)
                close()
            }
            drawPath(beam, Brush.horizontalGradient(listOf(Color(0x99FFF2C2), Color(0x00FFF2C2))))
            // Rocky cliff
            val cliff = Path().apply {
                moveTo(0f, h * 0.64f)
                lineTo(w * 0.48f, h * 0.68f)
                lineTo(w * 0.58f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(cliff, Color(0xFF0E1318))
            // Lighthouse tower
            drawRect(Color(0xFFDDE6EE), topLeft = Offset(w * 0.28f, h * 0.32f), size = Size(w * 0.10f, h * 0.36f))
            drawRect(Color(0xFFE03A3E), topLeft = Offset(w * 0.28f, h * 0.42f), size = Size(w * 0.10f, h * 0.08f))
            drawCircle(Color(0xFFFFF4C8), radius = w * 0.03f, center = Offset(w * 0.33f, h * 0.34f))
            // Ocean glints
            for (i in 0..4) {
                val y = h * (0.76f + i * 0.05f)
                drawLine(Color(0xFF4CA8C8).copy(alpha = 0.4f), Offset(w * 0.58f, y), Offset(w * 0.94f, y), strokeWidth = 1.5f)
            }
        }

        PhotoSceneStyle.SUBWAY_SYMMETRY -> {
            drawRect(Color(0xFF080A0D))
            val cx = w * 0.5f
            val cy = h * 0.5f
            for (i in 1..7) {
                val r = min(w, h) * (i * 0.10f)
                drawCircle(
                    color = Color(0xFF242B34).copy(alpha = 0.9f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )
            }
            // Vanishing rails & ceiling lights
            drawLine(Color(0xFF00A8DF), Offset(cx, 0f), Offset(cx, cy * 0.85f), strokeWidth = 3f)
            drawLine(Color(0xFF636B73), Offset(w * 0.15f, h), Offset(cx - w * 0.04f, cy), strokeWidth = 2f)
            drawLine(Color(0xFF636B73), Offset(w * 0.85f, h), Offset(cx + w * 0.04f, cy), strokeWidth = 2f)
            drawCircle(Color(0xFF00A8DF), radius = min(w, h) * 0.06f, center = Offset(cx, cy))
        }

        PhotoSceneStyle.AURORA_FJORD -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF040911), Color(0xFF0A1D29), Color(0xFF040A10))))
            // Aurora ribbon
            val aurora = Path().apply {
                moveTo(0f, h * 0.38f)
                cubicTo(w * 0.28f, h * 0.12f, w * 0.62f, h * 0.44f, w, h * 0.16f)
                lineTo(w, h * 0.42f)
                cubicTo(w * 0.62f, h * 0.64f, w * 0.28f, h * 0.34f, 0f, h * 0.56f)
                close()
            }
            drawPath(
                aurora,
                Brush.horizontalGradient(listOf(Color(0x662ECC71), Color(0x8800E5FF), Color(0x552ECC71)))
            )
            // Fjord mountains
            val peaks = Path().apply {
                moveTo(0f, h * 0.70f)
                lineTo(w * 0.24f, h * 0.50f)
                lineTo(w * 0.48f, h * 0.72f)
                lineTo(w * 0.78f, h * 0.48f)
                lineTo(w, h * 0.68f)
                lineTo(w, h * 0.74f)
                lineTo(0f, h * 0.74f)
                close()
            }
            drawPath(peaks, Color(0xFF06090D))
            // Mirror reflection
            drawRect(
                Brush.verticalGradient(listOf(Color(0x4400D4FF), Color(0xFF030508))),
                topLeft = Offset(0f, h * 0.74f),
                size = Size(w, h * 0.26f)
            )
        }

        PhotoSceneStyle.SPIRAL_STAIRCASE -> {
            drawRect(Color(0xFF0D1014))
            val cx = w * 0.52f
            val cy = h * 0.52f
            val maxR = min(w, h) * 0.48f
            for (i in 0..17) {
                val a1 = (i * 20.0) * PI / 180.0
                val r = maxR * (1f - i * 0.042f)
                val x = cx + (cos(a1) * r).toFloat()
                val y = cy + (sin(a1) * r).toFloat()
                drawLine(
                    color = if (i % 2 == 0) Color(0xFF28303A) else Color(0xFF1A2027),
                    start = Offset(cx, cy),
                    end = Offset(x, y),
                    strokeWidth = (maxR * 0.12f) * (1f - i * 0.03f)
                )
            }
            // Illuminated spiral rail
            val spiral = Path()
            for (step in 0..48) {
                val frac = step / 48f
                val angle = frac * 3.1f * PI
                val r = maxR * (1f - frac * 0.84f)
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (step == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
            }
            drawPath(spiral, BB10Colors.ElectricBlue, style = Stroke(width = 2.6f))
            drawCircle(Color(0xFF060709), radius = maxR * 0.14f, center = Offset(cx, cy))
        }

        PhotoSceneStyle.CITY_SKYLINE_NIGHT -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF05080F), Color(0xFF0F1B2B), Color(0xFF06090F))))
            val horizon = h * 0.64f
            val heights = listOf(0.28f, 0.44f, 0.20f, 0.50f, 0.34f, 0.42f, 0.26f)
            val bw = w / heights.size
            heights.forEachIndexed { idx, hf ->
                val left = idx * bw
                val top = horizon - h * hf
                drawRect(Color(0xFF0A0E14), topLeft = Offset(left + 1f, top), size = Size(bw - 2f, h * hf))
                // Lit skyline clusters
                var wy = top + h * 0.04f
                while (wy < horizon - h * 0.04f) {
                    drawRect(
                        color = if ((idx + wy.toInt()) % 3 == 0) Color(0xFF00A8DF).copy(alpha = 0.7f) else Color(0xFFFFD699).copy(alpha = 0.55f),
                        topLeft = Offset(left + bw * 0.24f, wy),
                        size = Size(bw * 0.50f, 2.5f)
                    )
                    wy += h * 0.055f
                }
                // Reflection streak
                drawRect(
                    Brush.verticalGradient(listOf(Color(0x4400A8DF), Color.Transparent)),
                    topLeft = Offset(left + bw * 0.3f, horizon + 2f),
                    size = Size(bw * 0.4f, h * 0.28f)
                )
            }
            drawLine(Color(0xFF283A4E), Offset(0f, horizon), Offset(w, horizon), strokeWidth = 1f)
        }

        PhotoSceneStyle.SOLAR_OBSERVATORY -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF050914), Color(0xFF10203A), Color(0xFF1C293B))))
            // Stars
            val starPts = listOf(
                0.12f to 0.14f, 0.26f to 0.22f, 0.42f to 0.10f, 0.62f to 0.18f,
                0.78f to 0.12f, 0.88f to 0.28f, 0.18f to 0.34f, 0.54f to 0.28f
            )
            starPts.forEach { (sx, sy) ->
                drawCircle(Color.White.copy(alpha = 0.75f), radius = 1.6f, center = Offset(w * sx, h * sy))
            }
            // Ridge silhouette
            drawRect(Color(0xFF090D12), topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))
            // Geodesic observatory dome
            val domeR = min(w, h) * 0.30f
            val domeCenter = Offset(w * 0.5f, h * 0.74f)
            drawArc(
                brush = Brush.verticalGradient(listOf(Color(0xFF435970), Color(0xFF18222E))),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(domeCenter.x - domeR, domeCenter.y - domeR),
                size = Size(domeR * 2f, domeR * 2f)
            )
            // Slit opening
            drawLine(
                BB10Colors.ElectricBlue,
                Offset(domeCenter.x, domeCenter.y - domeR),
                Offset(domeCenter.x, domeCenter.y),
                strokeWidth = 3f
            )
        }
    }
}

@Composable
fun VideoFrameArtwork(
    style: VideoSceneStyle,
    progressFraction: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "video_anim")
    val continuous by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "video_phase"
    )
    val phase = if (isPlaying) (continuous + progressFraction * 4f) % 1f else (progressFraction * 3f) % 1f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (style) {
            VideoSceneStyle.NIGHT_DRIVE_EXPRESSWAY -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050811), Color(0xFF0E1B2C), Color(0xFF090B0E))))
                val horizonY = h * 0.46f
                // Distant city skyline
                for (i in 0..11) {
                    val bh = h * (0.08f + ((i * 37) % 15) * 0.012f)
                    drawRect(Color(0xFF111A26), Offset(i * (w / 12f), horizonY - bh), Size(w / 12f - 2f, bh))
                }
                // Asphalt highway
                val road = Path().apply {
                    moveTo(cx - w * 0.06f, horizonY)
                    lineTo(cx + w * 0.06f, horizonY)
                    lineTo(w * 0.96f, h)
                    lineTo(w * 0.04f, h)
                    close()
                }
                drawPath(road, Color(0xFF12151C))
                // Moving highway center dashes
                for (i in 0..5) {
                    val t = ((i / 6f) + phase) % 1f
                    val y1 = horizonY + t * t * (h - horizonY)
                    val y2 = horizonY + ((t + 0.07f).coerceAtMost(1f)).let { it * it } * (h - horizonY)
                    drawLine(Color(0xFF00A8DF), Offset(cx, y1), Offset(cx, y2), strokeWidth = 2f + t * 3f)
                    // Overhead cyan gantries receding
                    val spread = 0.08f + t * t * 0.44f
                    drawLine(
                        Color(0xFF00A8DF).copy(alpha = 0.25f + t * 0.5f),
                        Offset(cx - w * spread, y1 - h * (0.04f + t * 0.24f)),
                        Offset(cx + w * spread, y1 - h * (0.04f + t * 0.24f)),
                        strokeWidth = 1.5f
                    )
                }
                // Red taillight streaks
                drawLine(Color(0xFFE03A3E), Offset(cx - w * 0.03f, horizonY + h * 0.04f), Offset(w * 0.24f, h), strokeWidth = 2.6f)
                drawLine(Color(0xFFFFA726), Offset(cx + w * 0.03f, horizonY + h * 0.04f), Offset(w * 0.78f, h), strokeWidth = 2.2f)
            }

            VideoSceneStyle.ARCHITECTURAL_WALKTHROUGH -> {
                drawRect(Brush.linearGradient(listOf(Color(0xFF12161D), Color(0xFF202A36), Color(0xFF0B0D11))))
                val shift = (phase - 0.5f) * w * 0.16f
                for (i in -2..7) {
                    val x = i * (w * 0.16f) + shift
                    drawRect(Color(0xFF0C0F14), Offset(x, 0f), Size(w * 0.04f, h))
                    drawLine(Color(0xFF66DBFF).copy(alpha = 0.3f), Offset(x + w * 0.04f, 0f), Offset(x + w * 0.04f, h), strokeWidth = 1.5f)
                }
                val lightBeam = Path().apply {
                    moveTo(w * 0.25f + shift * 0.6f, 0f)
                    lineTo(w * 0.52f + shift * 0.6f, 0f)
                    lineTo(w * 0.75f + shift * 0.6f, h)
                    lineTo(w * 0.35f + shift * 0.6f, h)
                    close()
                }
                drawPath(lightBeam, Brush.verticalGradient(listOf(Color(0x44B5EEFF), Color(0x0600A8DF))))
            }

            VideoSceneStyle.ALPINE_DRONE_SWEEP -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF071424), Color(0xFF194163), Color(0xFF5A92B4))))
                val drift = sin(phase * 2f * PI).toFloat() * w * 0.06f
                val farPeaks = Path().apply {
                    moveTo(-w * 0.1f + drift * 0.5f, h * 0.68f)
                    lineTo(w * 0.18f + drift * 0.5f, h * 0.34f)
                    lineTo(w * 0.44f + drift * 0.5f, h * 0.56f)
                    lineTo(w * 0.72f + drift * 0.5f, h * 0.26f)
                    lineTo(w * 1.1f + drift * 0.5f, h * 0.60f)
                    lineTo(w * 1.1f, h)
                    lineTo(-w * 0.1f, h)
                    close()
                }
                drawPath(farPeaks, Color(0xFF152A3F))
                val nearPeaks = Path().apply {
                    moveTo(-w * 0.1f + drift, h * 0.80f)
                    lineTo(w * 0.28f + drift, h * 0.52f)
                    lineTo(w * 0.58f + drift, h * 0.74f)
                    lineTo(w * 0.88f + drift, h * 0.48f)
                    lineTo(w * 1.15f + drift, h * 0.72f)
                    lineTo(w * 1.15f, h)
                    lineTo(-w * 0.1f, h)
                    close()
                }
                drawPath(nearPeaks, Color(0xFF0A111A))
                // Drone reticle crosshair
                drawLine(Color(0x8800A8DF), Offset(cx - 18f, cy), Offset(cx - 6f, cy), strokeWidth = 1.4f)
                drawLine(Color(0x8800A8DF), Offset(cx + 6f, cy), Offset(cx + 18f, cy), strokeWidth = 1.4f)
                drawLine(Color(0x8800A8DF), Offset(cx, cy - 12f), Offset(cx, cy - 4f), strokeWidth = 1.4f)
                drawLine(Color(0x8800A8DF), Offset(cx, cy + 4f), Offset(cx, cy + 12f), strokeWidth = 1.4f)
            }

            VideoSceneStyle.STUDIO_SYNTH_SESSION -> {
                drawRect(Color(0xFF070A0F))
                // Scope grid
                for (i in 1..7) {
                    drawLine(Color(0xFF15202B), Offset(w * (i / 8f), 0f), Offset(w * (i / 8f), h), strokeWidth = 1f)
                }
                for (i in 1..3) {
                    drawLine(Color(0xFF15202B), Offset(0f, h * (i / 4f)), Offset(w, h * (i / 4f)), strokeWidth = 1f)
                }
                val wave1 = Path()
                val wave2 = Path()
                val pts = 48
                for (i in 0..pts) {
                    val t = i / pts.toFloat()
                    val x = t * w
                    val y1 = cy + sin((t * 4f + phase * 2f) * 2f * PI).toFloat() * h * 0.24f * sin(t * PI).toFloat()
                    val y2 = cy + cos((t * 6f - phase * 3f) * 2f * PI).toFloat() * h * 0.16f * sin(t * PI).toFloat()
                    if (i == 0) {
                        wave1.moveTo(x, y1)
                        wave2.moveTo(x, y2)
                    } else {
                        wave1.lineTo(x, y1)
                        wave2.lineTo(x, y2)
                    }
                }
                drawPath(wave1, BB10Colors.ElectricBlue, style = Stroke(width = 2.6f))
                drawPath(wave2, Color(0xFF2ECC71).copy(alpha = 0.78f), style = Stroke(width = 1.8f))
            }

            VideoSceneStyle.HARBOR_TIMELAPSE -> {
                val skyShift = abs(sin(phase * PI)).toFloat()
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B1424),
                            Color(0xFF233952),
                            Color(0xFF7B4C38).copy(alpha = 0.65f + skyShift * 0.35f)
                        )
                    )
                )
                val waterY = h * 0.68f
                drawRect(Color(0xFF08101A), Offset(0f, waterY), Size(w, h - waterY))
                // Silhouetted port gantry cranes
                listOf(0.22f, 0.50f, 0.76f).forEachIndexed { idx, cxFrac ->
                    val x = w * cxFrac
                    drawLine(Color(0xFF090C11), Offset(x, waterY), Offset(x, h * 0.30f), strokeWidth = 4f)
                    drawLine(Color(0xFF090C11), Offset(x - w * 0.08f, h * 0.36f), Offset(x + w * 0.13f, h * 0.28f), strokeWidth = 3f)
                    drawCircle(
                        if ((idx + (phase * 4).toInt()) % 2 == 0) Color(0xFFE03A3E) else Color(0xFFF39C12),
                        radius = 3f,
                        center = Offset(x, h * 0.29f)
                    )
                }
                // Rippling water glints
                for (i in 0..8) {
                    val rx = ((i * 0.13f + phase * 0.25f) % 1f) * w
                    val ry = waterY + h * (0.06f + (i % 4) * 0.06f)
                    drawLine(Color(0x88FFBE76), Offset(rx, ry), Offset(rx + w * 0.07f, ry), strokeWidth = 1.5f)
                }
            }

            VideoSceneStyle.TECH_KEYNOTE_STAGE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF05070B), Color(0xFF0D1420), Color(0xFF06070A))))
                val sweep = sin(phase * 2f * PI).toFloat() * w * 0.18f
                val beamLeft = Path().apply {
                    moveTo(w * 0.12f, 0f)
                    lineTo(cx + sweep - w * 0.10f, h)
                    lineTo(cx + sweep + w * 0.08f, h)
                    close()
                }
                val beamRight = Path().apply {
                    moveTo(w * 0.88f, 0f)
                    lineTo(cx - sweep - w * 0.08f, h)
                    lineTo(cx - sweep + w * 0.10f, h)
                    close()
                }
                drawPath(beamLeft, Brush.verticalGradient(listOf(Color(0x5500A8DF), Color(0x0600A8DF))))
                drawPath(beamRight, Brush.verticalGradient(listOf(Color(0x448BE2FF), Color(0x0500A8DF))))
                // Stage plinth
                drawRect(Color(0xFF151922), Offset(w * 0.24f, h * 0.78f), Size(w * 0.52f, h * 0.10f))
                drawLine(BB10Colors.ElectricBlue, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.76f, h * 0.78f), strokeWidth = 2f)
                // Rotating geometric hologram frame
                val boxSize = min(w, h) * 0.26f
                val offsetX = sin(phase * 2f * PI).toFloat() * boxSize * 0.22f
                drawRect(
                    color = BB10Colors.ElectricBlue.copy(alpha = 0.85f),
                    topLeft = Offset(cx - boxSize / 2f + offsetX, cy - boxSize / 2f - h * 0.05f),
                    size = Size(boxSize, boxSize),
                    style = Stroke(width = 2f)
                )
                drawRect(
                    color = Color(0xFF8BE2FF).copy(alpha = 0.45f),
                    topLeft = Offset(cx - boxSize / 2f - offsetX, cy - boxSize / 2f + h * 0.02f),
                    size = Size(boxSize, boxSize),
                    style = Stroke(width = 1.4f)
                )
            }
        }
    }
}

@Composable
fun StereoEqualizerVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 14
        val segments = 7
        val gapX = 3f
        val gapY = 2f
        val barWidth = (size.width - gapX * (barCount - 1)) / barCount
        val segHeight = (size.height - gapY * (segments - 1)) / segments

        for (i in 0 until barCount) {
            val stereoDistance = abs(i - (barCount - 1) / 2f) / (barCount / 2f)
            val level = if (isPlaying) {
                val wave1 = sin(phase * (1.2f + (i % 4) * 0.35f) + i * 0.85f)
                val wave2 = cos(phase * 2.1f - i * 0.55f)
                val raw = ((wave1 * 0.55f + wave2 * 0.45f) + 1f) * 0.5f
                (0.22f + raw * (0.78f - stereoDistance * 0.18f)).coerceIn(0.15f, 1f)
            } else {
                0.16f + (1f - stereoDistance) * 0.12f
            }

            val litSegments = (level * segments).toInt().coerceIn(1, segments)
            val left = i * (barWidth + gapX)

            for (s in 0 until segments) {
                val top = size.height - (s + 1) * segHeight - s * gapY
                val isLit = s < litSegments
                val segColor = when {
                    !isLit -> Color(0xFF1A1E24)
                    s >= segments - 1 -> BB10Colors.AlertRed
                    s >= segments - 2 -> BB10Colors.AmberAccent
                    else -> BB10Colors.ElectricBlue
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth.coerceAtLeast(1f), segHeight.coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(1f, 1f)
                )
            }
        }
    }
}
