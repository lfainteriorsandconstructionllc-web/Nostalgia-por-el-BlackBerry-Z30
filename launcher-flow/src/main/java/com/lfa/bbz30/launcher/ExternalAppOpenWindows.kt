package com.lfa.bbz30.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.Z30ActiveFrame
import java.util.Locale

private enum class ExternalWindowArchetype {
    CHAT_MESSAGING,
    SAMSUNG_ONE_UI_SYSTEM,
    VIDEO_STREAMING,
    WEB_BROWSER,
    EMAIL_INBOX,
    MAPS_NAVIGATION,
    CAMERA_VIEWFINDER,
    PHOTO_GALLERY,
    MUSIC_AUDIO,
    FINANCE_WALLET,
    STORE_SHOPPING,
    DOCS_NOTES_FILES,
    UNIVERSAL_APP_WINDOW
}

private fun classifyExternalWindowArchetype(
    pkgRaw: String,
    titleRaw: String,
    isSamsung: Boolean
): ExternalWindowArchetype {
    val pkg = pkgRaw.lowercase(Locale.ROOT)
    val lbl = titleRaw.lowercase(Locale.ROOT)

    return when {
        pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("messenger") ||
            pkg.contains("discord") || pkg.contains("signal") || pkg.contains("viber") ||
            pkg.contains("slack") || pkg.contains("teams") || pkg.contains("messaging") ||
            pkg.contains("mms") || lbl.contains("whatsapp") || lbl.contains("telegram") ||
            lbl.contains("mensajes") || lbl.contains("messages") || lbl.contains("chat") ->
            ExternalWindowArchetype.CHAT_MESSAGING

        pkg.contains("camera") || pkg.contains("scanner") ||
            lbl.contains("cámara") || lbl.contains("camera") ->
            ExternalWindowArchetype.CAMERA_VIEWFINDER

        pkg.contains("gallery") || pkg.contains("photos") ||
            lbl.contains("galería") || lbl.contains("fotos") || lbl.contains("photos") ->
            ExternalWindowArchetype.PHOTO_GALLERY

        pkg.contains("youtube") && !pkg.contains("music") ||
            pkg.contains("netflix") || pkg.contains("primevideo") || pkg.contains("disney") ||
            pkg.contains("vlc") || lbl.contains("youtube") && !lbl.contains("music") ||
            lbl.contains("netflix") || lbl.contains("video") ->
            ExternalWindowArchetype.VIDEO_STREAMING

        pkg.contains("spotify") || pkg.contains("music") || pkg.contains("podcast") ||
            lbl.contains("música") || lbl.contains("music") || lbl.contains("spotify") ->
            ExternalWindowArchetype.MUSIC_AUDIO

        pkg.contains("chrome") || pkg.contains("sbrowser") || pkg.contains("brave") ||
            pkg.contains("firefox") || pkg.contains("opera") || pkg.contains("duckduckgo") ||
            lbl.contains("internet") || lbl.contains("chrome") ||
            lbl.contains("browser") || lbl.contains("navegador") ->
            ExternalWindowArchetype.WEB_BROWSER

        pkg.contains(".gm") || pkg.contains("gmail") || pkg.contains("email") ||
            pkg.contains("outlook") || pkg.contains("protonmail") ||
            lbl.contains("gmail") || lbl.contains("correo") ||
            lbl.contains("email") || lbl.contains("outlook") ->
            ExternalWindowArchetype.EMAIL_INBOX

        pkg.contains("apps.maps") || pkg.contains("waze") || pkg.contains("earth") ||
            pkg.contains("compass") || lbl.contains("maps") || lbl.contains("waze") ||
            lbl.contains("brújula") ->
            ExternalWindowArchetype.MAPS_NAVIGATION

        pkg.contains("wallet") || pkg.contains("spay") || pkg.contains("paypal") ||
            pkg.contains("bank") || lbl.contains("billetera") || lbl.contains("wallet") ||
            lbl.contains("pay") ->
            ExternalWindowArchetype.FINANCE_WALLET

        pkg.contains("vending") || pkg.contains("galaxyapps") ||
            lbl.contains("play store") || lbl.contains("galaxy store") ||
            lbl.contains("tienda") || lbl.contains("store") ->
            ExternalWindowArchetype.STORE_SHOPPING

        pkg.contains("docs") || pkg.contains("office") || pkg.contains("reader") ||
            pkg.contains("notes") || pkg.contains("keep") ||
            pkg.contains("myfiles") || pkg.contains("documentsui") || pkg.contains("drive") ||
            lbl.contains("notas") || lbl.contains("notes") || lbl.contains("archivos") ||
            lbl.contains("files") || lbl.contains("docs") || lbl.contains("pdf") ->
            ExternalWindowArchetype.DOCS_NOTES_FILES

        pkg.contains("settings") || lbl.contains("ajustes") || lbl.contains("settings") ||
            (isSamsung && (pkg.contains("device") || pkg.contains("care") || pkg.contains("oneui"))) ->
            ExternalWindowArchetype.SAMSUNG_ONE_UI_SYSTEM

        else -> ExternalWindowArchetype.UNIVERSAL_APP_WINDOW
    }
}

private fun Color.darken(factor: Float = 0.68f): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = 1f
)

private fun Color.ensureReadableHeader(): Color {
    return if (luminance() > 0.72f) darken(0.62f) else this
}

/**
 * Renders every Samsung, Google, and Android application inside `Ventanas Activas` (`Active Frames`)
 * as a rich, authentic miniature OPEN APPLICATION WINDOW (never just an icon placeholder!),
 * incorporating the app's true brand palette and any live device notification from `BB10HubRepository`.
 */
@Composable
internal fun ExternalAppOpenWindowPreview(
    frame: Z30ActiveFrame,
    icon: ImageBitmap?,
    brandColor: Color,
    isSamsungApp: Boolean,
    liveSnippet: Pair<String, String>?,
    clock: Z30ClockReadout,
    modifier: Modifier = Modifier
) {
    val pkg = frame.externalPackageName.orEmpty()
    val archetype = remember(pkg, frame.displayTitle, isSamsungApp) {
        classifyExternalWindowArchetype(pkg, frame.displayTitle, isSamsungApp)
    }
    val headerAccent = remember(brandColor, archetype, pkg) {
        when {
            pkg.contains("whatsapp", ignoreCase = true) -> Color(0xFF075E54)
            pkg.contains("telegram", ignoreCase = true) -> Color(0xFF2481CC)
            archetype == ExternalWindowArchetype.SAMSUNG_ONE_UI_SYSTEM -> Color(0xFF1F5BF0)
            else -> brandColor.ensureReadableHeader()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (archetype) {
            ExternalWindowArchetype.CHAT_MESSAGING -> ChatOpenWindowPreview(
                title = frame.displayTitle,
                pkg = pkg,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet,
                clock = clock
            )
            ExternalWindowArchetype.SAMSUNG_ONE_UI_SYSTEM -> SamsungOneUiOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.VIDEO_STREAMING -> VideoStreamingOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.WEB_BROWSER -> WebBrowserOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent
            )
            ExternalWindowArchetype.EMAIL_INBOX -> EmailInboxOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.MAPS_NAVIGATION -> MapsNavigationOpenWindowPreview(
                title = frame.displayTitle,
                accent = headerAccent
            )
            ExternalWindowArchetype.CAMERA_VIEWFINDER -> CameraViewfinderOpenWindowPreview(
                title = frame.displayTitle
            )
            ExternalWindowArchetype.PHOTO_GALLERY -> PhotoGalleryOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent
            )
            ExternalWindowArchetype.MUSIC_AUDIO -> MusicAudioOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.FINANCE_WALLET -> FinanceWalletOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.STORE_SHOPPING -> StoreShoppingOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent
            )
            ExternalWindowArchetype.DOCS_NOTES_FILES -> DocsNotesFilesOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                liveSnippet = liveSnippet
            )
            ExternalWindowArchetype.UNIVERSAL_APP_WINDOW -> UniversalBrandOpenWindowPreview(
                title = frame.displayTitle,
                icon = icon,
                accent = headerAccent,
                isSamsungApp = isSamsungApp,
                liveSnippet = liveSnippet,
                clock = clock
            )
        }
    }
}

@Composable
private fun MiniWindowHeaderBar(
    title: String,
    subtitle: String? = null,
    icon: ImageBitmap?,
    accentTop: Color,
    accentBottom: Color = accentTop.darken(0.78f),
    rightBadge: String = "●"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(Brush.horizontalGradient(listOf(accentTop, accentBottom)))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(13.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Text(title.take(1).uppercase(), fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 7.2.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 8.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 5.4.sp,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 6.sp
                )
            }
        }

        Text(
            text = rightBadge,
            fontSize = 6.2.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

@Composable
private fun ChatOpenWindowPreview(
    title: String,
    pkg: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?,
    clock: Z30ClockReadout
) {
    val isWhatsApp = pkg.contains("whatsapp", ignoreCase = true) || title.contains("whatsapp", ignoreCase = true)
    val canvasBg = if (isWhatsApp) Color(0xFFE7DFD3) else Color(0xFFEEF3F9)
    val outgoingBg = if (isWhatsApp) Color(0xFFD9FDD3) else accent.copy(alpha = 0.18f)
    val senderName = liveSnippet?.first?.takeIf { it.isNotBlank() } ?: "Equipo BB10"
    val incomingMsg = liveSnippet?.second?.takeIf { it.isNotBlank() } ?: "¿Ya quedó abierta en modo ventana?"

    Column(modifier = Modifier.fillMaxSize().background(canvasBg)) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "$senderName • en línea",
            icon = icon,
            accentTop = accent,
            rightBadge = "📹  📞"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            // Incoming chat bubble
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 6.dp))
                    .background(Color.White)
                    .border(0.5.dp, Color(0x22000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = senderName,
                    fontSize = 5.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = incomingMsg,
                    fontSize = 6.4.sp,
                    color = Color(0xFF182026),
                    maxLines = 2,
                    lineHeight = 7.5.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Outgoing chat bubble aligned right
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 2.dp, bottomEnd = 6.dp, bottomStart = 6.dp))
                        .background(outgoingBg)
                        .border(0.5.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Sí, activa al 100% en Galaxy Fold",
                        fontSize = 6.3.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF142118),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${clock.hourText}:${clock.minuteText} ✓✓",
                        fontSize = 5.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C88C7),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            // Voice note / attachment chip
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White)
                    .padding(horizontal = 5.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", fontSize = 5.sp, color = Color.White)
                }
                Text("Nota de voz • 0:19", fontSize = 5.8.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF28323C))
            }
        }

        // Bottom message input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFDAD3C8).copy(alpha = 0.55f))
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text("😊 Mensaje...", fontSize = 5.8.sp, color = Color(0xFF707B84), maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text("🎤", fontSize = 6.sp)
            }
        }
    }
}

@Composable
private fun SamsungOneUiOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F4F8))
    ) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Samsung One UI • Z Fold",
            icon = icon,
            accentTop = accent,
            rightBadge = "🔍"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            val rows = listOf(
                Triple(Color(0xFF1F7AE0), liveSnippet?.first ?: "Conexiones", liveSnippet?.second ?: "Wi-Fi 6E • 5G Activo"),
                Triple(Color(0xFF18A96B), "Pantalla Fold", "Fluida 120 Hz • Interior"),
                Triple(Color(0xFFF08C1D), "Batería y Cuidado", "Protección óptima activa")
            )
            rows.forEachIndexed { idx, (dotColor, rowTitle, rowSub) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(0.5.dp, Color(0xFFE0E5EE), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rowTitle, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF151B24), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(rowSub, fontSize = 5.5.sp, color = Color(0xFF5D6878), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    // One UI pill switch
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (idx < 2) accent else Color(0xFFBFC8D6))
                            .padding(1.2.dp),
                        contentAlignment = if (idx < 2) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(modifier = Modifier.size(6.5.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoStreamingOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1117))
    ) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "HD 60fps • En reproducción",
            icon = icon,
            accentTop = Color(0xFF1D222D),
            accentBottom = Color(0xFF10131A),
            rightBadge = "CAST"
        )

        // 16:9 Video Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 5.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.darken(0.85f), Color(0xFF182A46), Color(0xFF090D14))
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }

            // Scrubber bar at bottom of video frame
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x88000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(Color(0x55FFFFFF))) {
                    Box(modifier = Modifier.fillMaxWidth(0.62f).fillMaxHeight().background(Color(0xFFFF1E2D)))
                }
            }
        }

        // Video metadata & Up Next pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = liveSnippet?.second ?: "$title • Directo en Pantalla Completa",
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("1080p60 • Estéreo", fontSize = 5.5.sp, color = PlayBookColors.TextSilver)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text("SUSCRITO", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun WebBrowserOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // Tab bar + Omnibox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .background(Color(0xFFDEE4EC))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(Color.White)
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (icon != null) {
                    Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(9.dp))
                }
                Text(title, fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F2833), maxLines = 1)
            }
            Text("+", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF526071))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF1F4F8))
                .padding(horizontal = 5.dp, vertical = 2.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White)
                    .border(0.6.dp, Color(0xFFD0D8E4), RoundedCornerShape(7.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "🔒 https://inicio.${title.lowercase(Locale.ROOT).replace(" ", "")}.com",
                    fontSize = 5.6.sp,
                    color = Color(0xFF2D3A4A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(accent, accent.darken(0.65f))))
                    .padding(6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text("$title Web", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                    Text("Pestaña activa sincronizada", fontSize = 5.8.sp, color = Color.White.copy(alpha = 0.88f), maxLines = 1)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(2) { col ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFF3F6FA))
                            .border(0.5.dp, Color(0xFFDCE3EE), RoundedCornerShape(4.dp))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (col == 0) accent.copy(alpha = 0.25f) else Color(0xFF00A8E8).copy(alpha = 0.25f))
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (col == 0) "Noticias Hoy" else "Marcadores",
                            fontSize = 5.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF222B36),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmailInboxOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF7F9FC))) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Bandeja Principal",
            icon = icon,
            accentTop = accent,
            rightBadge = "✎"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            val emails = listOf(
                Triple(liveSnippet?.first ?: "Equipo Ejecutivo", liveSnippet?.second ?: "Resumen de arquitectura y entrega", true),
                Triple("Seguridad Cloud", "Sincronización verificada en Galaxy Fold", true),
                Triple("Facturación", "Estado mensual disponible en PDF", false)
            )
            emails.forEach { (sender, subj, unread) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (unread) Color.White else Color(0xFFEDF1F7))
                        .border(0.5.dp, Color(0xFFDCE3EE), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (unread) accent else Color(0xFF9AA6B8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sender.take(1).uppercase(), fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sender, fontSize = 6.3.sp, fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium, color = Color(0xFF17202A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subj, fontSize = 5.5.sp, color = Color(0xFF566373), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MapsNavigationOpenWindowPreview(
    title: String,
    accent: Color
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE9E5DC))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Park & water blocks
            drawRect(color = Color(0xFFC8E6C9), topLeft = Offset(0f, size.height * 0.25f), size = Size(size.width * 0.42f, size.height * 0.45f))
            drawRect(color = Color(0xFFA7D8F5), topLeft = Offset(size.width * 0.68f, 0f), size = Size(size.width * 0.32f, size.height))

            // Street grid
            val roadColor = Color.White
            for (i in 1..3) {
                val y = size.height * (i * 0.24f)
                drawLine(roadColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 4.dp.toPx())
                val x = size.width * (i * 0.23f)
                drawLine(roadColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3.5.dp.toPx())
            }

            // Active navigation route polyline
            val route = Path().apply {
                moveTo(size.width * 0.16f, size.height * 0.84f)
                lineTo(size.width * 0.46f, size.height * 0.84f)
                lineTo(size.width * 0.46f, size.height * 0.42f)
                lineTo(size.width * 0.74f, size.height * 0.32f)
            }
            drawPath(route, color = Color(0xFF1A73E8), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(color = Color(0xFFE53935), radius = 5.dp.toPx(), center = Offset(size.width * 0.74f, size.height * 0.32f))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(size.width * 0.74f, size.height * 0.32f))
        }

        // Top green turn-by-turn navigation banner
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF0F8A5F))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("↱ 280 m • $title", fontSize = 6.6.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Text("11 min", fontSize = 6.2.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB9F6CA))
        }

        // Bottom ETA pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.94f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tráfico fluido • GPS Activo", fontSize = 5.8.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1D2733))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text("IR", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun CameraViewfinderOpenWindowPreview(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF172334), Color(0xFF233845), Color(0xFF0F141C))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val g = Color.White.copy(alpha = 0.18f)
            drawLine(g, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
            drawLine(g, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
            drawLine(g, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
            drawLine(g, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)

            // Golden AF center focus box
            val boxW = size.minDimension * 0.30f
            drawRect(
                color = Color(0xFFFFD54F),
                topLeft = Offset((size.width - boxW) / 2f, (size.height - boxW) / 2f),
                size = Size(boxW, boxW),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color(0x66000000))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title.uppercase(), fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Text("UHD 60 • HDR", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0x88000000))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("0.6x  1x  3x", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0xFFCCCCCC), CircleShape)
            )
            Text("FOTO • VIDEO", fontSize = 5.5.sp, color = Color.White)
        }
    }
}

@Composable
private fun PhotoGalleryOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color
) {
    val swatches = listOf(
        listOf(Color(0xFFFF8A65), Color(0xFFD84315)),
        listOf(Color(0xFF4FC3F7), Color(0xFF0277BD)),
        listOf(Color(0xFF81C784), Color(0xFF2E7D32)),
        listOf(Color(0xFFBA68C8), Color(0xFF6A1B9A)),
        listOf(Color(0xFFFFD54F), Color(0xFFF57F17)),
        listOf(Color(0xFF4DD0E1), Color(0xFF00695C))
    )
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF12161E))) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Álbumes HD • Recientes",
            icon = icon,
            accentTop = accent,
            rightBadge = "⊞"
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (r in 0..1) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (c in 0..2) {
                        val grad = swatches[r * 3 + c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Brush.linearGradient(grad))
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1B212D))
                .padding(vertical = 2.5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("Fotos", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Álbumes", fontSize = 5.8.sp, color = PlayBookColors.TextSilver)
            Text("Historias", fontSize = 5.8.sp, color = PlayBookColors.TextSilver)
        }
    }
}

@Composable
private fun MusicAudioOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.darken(0.55f), Color(0xFF0D1017))))
    ) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Hi-Fi Audio • Activo",
            icon = icon,
            accentTop = accent,
            rightBadge = "♫"
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Brush.linearGradient(listOf(accent, Color(0xFF192231))))
                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) {
                    Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(26.dp))
                } else {
                    Text("♫", fontSize = 16.sp, color = Color.White)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = liveSnippet?.first ?: title,
                    fontSize = 7.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = liveSnippet?.second ?: "Mezcla Estéreo • En reproducción",
                    fontSize = 5.8.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Spectrum equalizer bars
                Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                    val heights = floatArrayOf(0.45f, 0.85f, 0.60f, 0.95f, 0.50f, 0.78f, 0.90f, 0.40f, 0.72f, 0.58f)
                    val barW = size.width / (heights.size * 1.45f)
                    heights.forEachIndexed { i, h ->
                        val bh = size.height * h
                        drawRect(
                            color = Color.White.copy(alpha = 0.88f),
                            topLeft = Offset(i * barW * 1.42f, size.height - bh),
                            size = Size(barW, bh)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x55000000))
                .padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("⏮", fontSize = 8.sp, color = Color.White)
            Text("⏸", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("⏭", fontSize = 8.sp, color = Color.White)
        }
    }
}

@Composable
private fun FinanceWalletOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1622))
    ) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Panel Protegido",
            icon = icon,
            accentTop = accent,
            rightBadge = "🔒"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(liveSnippet?.first ?: "RESUMEN EN VIVO", fontSize = 5.6.sp, color = PlayBookColors.TextSilver, fontWeight = FontWeight.Bold)
                    Text(liveSnippet?.second ?: "Activo • Verificado", fontSize = 7.5.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x332ECC71))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("+2.48% ▲", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF47E884))
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF162030))
                    .padding(4.dp)
            ) {
                val pts = floatArrayOf(0.75f, 0.68f, 0.72f, 0.52f, 0.56f, 0.36f, 0.40f, 0.18f)
                val p = Path()
                pts.forEachIndexed { idx, ny ->
                    val x = size.width * (idx.toFloat() / (pts.size - 1))
                    val y = size.height * ny
                    if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, color = Color(0xFF2ECC71), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1A2536))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("NFC / Sincronización", fontSize = 5.8.sp, color = PlayBookColors.TextSilver)
                Text("LISTO", fontSize = 5.8.sp, fontWeight = FontWeight.Bold, color = BB10Colors.StatusGreen)
            }
        }
    }
}

@Composable
private fun StoreShoppingOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF5F7FA))) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Catálogo & Descargas",
            icon = icon,
            accentTop = accent,
            rightBadge = "★ 4.9"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(accent, accent.darken(0.68f))))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text("Destacados en $title", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                    Text("Catálogo verificado • Android", fontSize = 5.5.sp, color = Color.White.copy(alpha = 0.88f), maxLines = 1)
                }
            }

            listOf("Recomendado Pro" to "★ 4.9", "Actualizaciones Listas" to "★ 4.8").forEach { (itemName, stars) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White)
                        .border(0.5.dp, Color(0xFFDCE3EE), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(itemName, fontSize = 6.3.sp, fontWeight = FontWeight.Bold, color = Color(0xFF19222D), maxLines = 1)
                        Text(stars, fontSize = 5.4.sp, color = Color(0xFFE67E22), fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("ABRIR", fontSize = 5.4.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DocsNotesFilesOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    liveSnippet: Pair<String, String>?
) {
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = "Espacio de trabajo",
            icon = icon,
            accentTop = accent,
            rightBadge = "DOC"
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = liveSnippet?.first ?: "$title • Documento Activo",
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B2430),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.4f)))
            listOf(
                "PDF" to (liveSnippet?.second ?: "Informe_Trimestral_Q4.pdf"),
                "DOC" to "Resumen_Arquitectura.docx",
                "XLS" to "Metricas_Sistema.xlsx"
            ).forEach { (ext, name) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF3F6FA))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(ext, fontSize = 5.2.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(name, fontSize = 6.sp, fontWeight = FontWeight.Medium, color = Color(0xFF222D3A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun UniversalBrandOpenWindowPreview(
    title: String,
    icon: ImageBitmap?,
    accent: Color,
    isSamsungApp: Boolean,
    liveSnippet: Pair<String, String>?,
    clock: Z30ClockReadout
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F6FA))
    ) {
        MiniWindowHeaderBar(
            title = title,
            subtitle = if (isSamsungApp) "Samsung Galaxy • Activa" else "Android • En ventana",
            icon = icon,
            accentTop = accent,
            rightBadge = "${clock.hourText}:${clock.minuteText}"
        )

        // Active Window Navigation Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("Inicio", "Panel", "Actividad").forEachIndexed { idx, tab ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (idx == 0) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = tab,
                        fontSize = 5.8.sp,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == 0) accent else Color(0xFF5D6A7A)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Primary open window hero workspace card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White)
                    .border(0.6.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = liveSnippet?.first ?: title,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF151E29),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = liveSnippet?.second ?: "Sesión abierta y lista en multitarea",
                        fontSize = 5.8.sp,
                        color = Color(0xFF4F5D6E),
                        maxLines = 2,
                        lineHeight = 7.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary interactive status & progress card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White)
                    .border(0.5.dp, Color(0xFFDCE3EE), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Estado de ventana", fontSize = 5.8.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF232F3E))
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE3E8F0))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(0.76f).fillMaxHeight().background(accent))
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("ACTIVA", fontSize = 5.4.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
