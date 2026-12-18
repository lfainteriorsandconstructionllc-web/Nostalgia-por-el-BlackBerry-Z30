package com.lfa.bbz30.hub

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledDeviceApp

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleBlueDeep = Color(0xFF1A73E8)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

private val SamsungCobalt = Color(0xFF1428A0)
private val SamsungCobaltBright = Color(0xFF2B6CF6)
private val SamsungCobaltDark = Color(0xFF0B175E)

@Composable
fun HubEcosystemTopBar(
    selected: HubEcosystem,
    unreadCount: Int,
    onSelect: (HubEcosystem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.headerStart, palette.headerEnd)
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HubEcosystem.entries.forEachIndexed { index, ecosystem ->
                val isSelected = ecosystem == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (isSelected) palette.selectedRowBg else Color.Transparent
                        )
                        .clickable { onSelect(ecosystem) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (isSelected) ecosystem.accentColor else Color.Transparent)
                    )

                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        when (ecosystem) {
                            HubEcosystem.BLACKBERRY -> BlackBerry7PipEmblem(
                                size = 15.dp,
                                pipColor = if (isSelected) palette.inkPrimary else palette.inkSecondary
                            )
                            HubEcosystem.GOOGLE -> GoogleGEmblem(size = 16.dp)
                            HubEcosystem.SAMSUNG -> SamsungSEmblem(size = 16.dp)
                        }

                        Spacer(modifier = Modifier.width(5.dp))

                        Text(
                            text = ecosystem.label,
                            color = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (ecosystem == HubEcosystem.BLACKBERRY && unreadCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(BB10Colors.AlertRed)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(if (isSelected) ecosystem.accentColor else Color.Transparent)
                    )
                }

                if (index < HubEcosystem.entries.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.divider)
                    )
                }
            }
        }
        BB10Divider(color = palette.divider)
    }
}

@Composable
fun BlackBerry7PipEmblem(
    size: Dp = 16.dp,
    pipColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pipW = w * 0.27f
        val pipH = h * 0.19f
        val r = CornerRadius(pipH * 0.48f, pipH * 0.48f)
        val centers = listOf(
            Offset(w * 0.19f, h * 0.23f),
            Offset(w * 0.17f, h * 0.50f),
            Offset(w * 0.51f, h * 0.20f),
            Offset(w * 0.49f, h * 0.48f),
            Offset(w * 0.47f, h * 0.76f),
            Offset(w * 0.82f, h * 0.36f),
            Offset(w * 0.80f, h * 0.64f)
        )
        centers.forEach { center ->
            rotate(degrees = -12f, pivot = center) {
                drawRoundRect(
                    color = pipColor,
                    topLeft = Offset(center.x - pipW / 2f, center.y - pipH / 2f),
                    size = Size(pipW, pipH),
                    cornerRadius = r
                )
            }
        }
    }
}

@Composable
fun GoogleGEmblem(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawCircle(color = Color.White, radius = d * 0.49f, center = Offset(cx, cy))
        val strokeW = d * 0.165f
        val inset = strokeW * 1.15f
        val arcSize = Size(d - inset * 2f, d - inset * 2f)
        val topLeft = Offset((this.size.width - arcSize.width) / 2f, (this.size.height - arcSize.height) / 2f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Butt)

        drawArc(GoogleRed, 215f, 100f, false, topLeft, arcSize, style = stroke)
        drawArc(GoogleYellow, 145f, 72f, false, topLeft, arcSize, style = stroke)
        drawArc(GoogleGreen, 42f, 105f, false, topLeft, arcSize, style = stroke)
        drawArc(GoogleBlue, -5f, 52f, false, topLeft, arcSize, style = stroke)
        drawLine(
            color = GoogleBlue,
            start = Offset(cx, cy),
            end = Offset(topLeft.x + arcSize.width + strokeW * 0.42f, cy),
            strokeWidth = strokeW * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun SamsungSEmblem(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors = listOf(SamsungCobaltBright, SamsungCobalt)))
            .border(0.9.dp, Color(0xFF7CA7FF).copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "S",
            color = Color.White,
            fontSize = (size.value * 0.62f).sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (size.value * 0.68f).sp
        )
    }
}

@Composable
fun GoogleHubPanel(
    deviceApps: List<InstalledDeviceApp>,
    allMessages: List<HubMessage>,
    isLiveActive: Boolean,
    onSelectMessage: (HubMessage) -> Unit,
    onRefreshApps: () -> Unit,
    onEnableNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette
    val keyboardController = LocalSoftwareKeyboardController.current
    var searchQuery by remember { mutableStateOf("") }

    val googleApps = remember(deviceApps) { deviceApps.filter { it.isGoogle } }
    val googleAppRows = remember(googleApps) { googleApps.chunked(4) }
    val googleNotifications = remember(allMessages) {
        allMessages.filter { msg -> !msg.isArchived && isGoogleHubMessage(msg) }
    }

    val discoverTopics = remember {
        listOf(
            DiscoverTopic("Noticias", Icons.Filled.Newspaper, GoogleBlue, "https://news.google.com"),
            DiscoverTopic("Clima", Icons.Filled.WbSunny, GoogleYellow, "https://www.google.com/search?q=clima+hoy"),
            DiscoverTopic("Finanzas", Icons.Filled.AccountBalance, GoogleGreen, "https://www.google.com/finance"),
            DiscoverTopic("Deportes", Icons.Filled.SportsSoccer, GoogleRed, "https://www.google.com/search?q=deportes+hoy")
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "google_search_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(GoogleBlue))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(GoogleRed))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(GoogleYellow))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(GoogleGreen))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoogleGEmblem(size = 24.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Hub & Discover",
                                color = palette.inkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "Búsqueda rápida, apps instaladas y alertas en vivo",
                                color = palette.inkSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.inputBg)
                            .border(1.dp, palette.inputBorder, RoundedCornerShape(3.dp))
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Buscar",
                            tint = GoogleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar en Google...",
                                    color = palette.inkMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = palette.inkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(GoogleBlue),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        keyboardController?.hide()
                                        launchGoogleSearch(context, searchQuery)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpiar",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GoogleBlue)
                                .clickable {
                                    keyboardController?.hide()
                                    launchGoogleSearch(context, searchQuery)
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Ir",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.horizontalGradient(listOf(GoogleBlue, GoogleBlueDeep)))
                            .clickable { launchGoogleDiscover(context) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Abrir App Google Discover",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Launch,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        discoverTopics.forEach { topic ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(palette.surfaceSubtle)
                                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                                    .clickable { openWebUrl(context, topic.url) }
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = topic.icon,
                                    contentDescription = topic.label,
                                    tint = topic.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = topic.label,
                                    color = palette.inkPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "google_apps_header") {
            EcosystemSectionHeader(
                title = "Apps de Google instaladas",
                count = googleApps.size,
                accentColor = GoogleBlue,
                onRefresh = onRefreshApps
            )
        }

        if (googleAppRows.isEmpty()) {
            item(key = "google_apps_empty") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickWebFallbackChip("Gmail", GoogleRed, Modifier.weight(1f)) {
                        openWebUrl(context, "https://mail.google.com")
                    }
                    QuickWebFallbackChip("Maps", GoogleGreen, Modifier.weight(1f)) {
                        openWebUrl(context, "https://maps.google.com")
                    }
                    QuickWebFallbackChip("YouTube", GoogleRed, Modifier.weight(1f)) {
                        openWebUrl(context, "https://m.youtube.com")
                    }
                    QuickWebFallbackChip("Drive", GoogleBlue, Modifier.weight(1f)) {
                        openWebUrl(context, "https://drive.google.com")
                    }
                }
            }
        } else {
            items(
                items = googleAppRows,
                key = { row -> "g_row_${row.first().packageName}_${row.first().activityName}" }
            ) { rowApps ->
                DeviceAppsGridRow(
                    rowApps = rowApps,
                    accentColor = GoogleBlue,
                    onAppClick = { app ->
                        runCatching {
                            DefaultLauncherHelper.launchPackage(context, app.packageName, app.activityName)
                        }
                    }
                )
            }
        }

        item(key = "google_notifs_header") {
            EcosystemSectionHeader(
                title = "Notificaciones de Google en vivo",
                count = googleNotifications.size,
                accentColor = GoogleBlue,
                onRefresh = null
            )
        }

        if (!isLiveActive) {
            item(key = "google_notif_perm") {
                EcosystemNotificationStatusCard(
                    title = "Acceso a notificaciones desactivado",
                    subtitle = "Activa BB10 Hub Listener para recibir Gmail, Mensajes y alertas en tiempo real.",
                    accentColor = GoogleBlue,
                    isActive = false,
                    onEnable = onEnableNotifications
                )
            }
        } else if (googleNotifications.isEmpty()) {
            item(key = "google_notif_empty") {
                EcosystemNotificationStatusCard(
                    title = "Escucha en vivo activa",
                    subtitle = "Sin notificaciones recientes de Google.",
                    accentColor = GoogleGreen,
                    isActive = true,
                    onEnable = null
                )
            }
        }

        if (googleNotifications.isNotEmpty()) {
            items(items = googleNotifications, key = { "g_msg_${it.id}" }) { msg ->
                EcosystemLiveNotificationRow(
                    message = msg,
                    accentColor = GoogleBlue,
                    onOpenDetail = { onSelectMessage(msg) },
                    onOpenApp = msg.packageName?.let { pkg ->
                        {
                            runCatching { DefaultLauncherHelper.launchPackage(context, pkg) }
                            Unit
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SamsungHubPanel(
    deviceApps: List<InstalledDeviceApp>,
    allMessages: List<HubMessage>,
    isLiveActive: Boolean,
    isDefaultHome: Boolean,
    currentHomeLabel: String,
    onSelectMessage: (HubMessage) -> Unit,
    onRefreshApps: () -> Unit,
    onEnableNotifications: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette

    val samsungApps = remember(deviceApps) { deviceApps.filter { it.isSamsung } }
    val samsungAppRows = remember(samsungApps) { samsungApps.chunked(4) }
    val samsungNotifications = remember(allMessages) {
        allMessages.filter { msg -> !msg.isArchived && isSamsungHubMessage(msg) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "samsung_header_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SamsungCobaltDark, SamsungCobalt, SamsungCobaltBright)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SamsungSEmblem(size = 25.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Samsung One UI Hub",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Inicio actual: $currentHomeLabel",
                            color = Color(0xFFD3E2FF),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SamsungQuickActionTile(
                        title = "Samsung Free",
                        subtitle = "Noticias",
                        icon = Icons.Filled.Newspaper,
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = { launchSamsungFree(context) }
                    )
                    SamsungQuickActionTile(
                        title = "One UI Home",
                        subtitle = "Launcher",
                        icon = Icons.Filled.Home,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val launched = runCatching {
                                DefaultLauncherHelper.launchHomeLauncherPackage(
                                    context,
                                    "com.sec.android.app.launcher"
                                )
                            }.getOrDefault(false)
                            if (!launched) {
                                runCatching { DefaultLauncherHelper.openHomeSettings(context) }
                            }
                        }
                    )
                    SamsungQuickActionTile(
                        title = "Predeterminado",
                        subtitle = if (isDefaultHome) "BB Z30 ★" else "Cambiar",
                        icon = Icons.Filled.SwapHoriz,
                        primary = false,
                        highlightAccent = BB10Colors.ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onRequestDefaultHome
                    )
                }
            }
        }

        item(key = "samsung_apps_header") {
            EcosystemSectionHeader(
                title = "Apps de Samsung en tu dispositivo",
                count = samsungApps.size,
                accentColor = SamsungCobaltBright,
                onRefresh = onRefreshApps
            )
        }

        if (samsungAppRows.isEmpty()) {
            item(key = "samsung_apps_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.card)
                        .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No se detectaron paquetes de Samsung en este dispositivo.",
                        color = palette.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "En un Galaxy aparecerán automáticamente Galería, Notes, Mis Archivos, SmartThings y Galaxy Store.",
                        color = palette.inkSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            items(
                items = samsungAppRows,
                key = { row -> "s_row_${row.first().packageName}_${row.first().activityName}" }
            ) { rowApps ->
                DeviceAppsGridRow(
                    rowApps = rowApps,
                    accentColor = SamsungCobaltBright,
                    onAppClick = { app ->
                        runCatching {
                            DefaultLauncherHelper.launchPackage(context, app.packageName, app.activityName)
                        }
                    }
                )
            }
        }

        item(key = "samsung_notifs_header") {
            EcosystemSectionHeader(
                title = "Notificaciones de Samsung en vivo",
                count = samsungNotifications.size,
                accentColor = SamsungCobaltBright,
                onRefresh = null
            )
        }

        if (!isLiveActive) {
            item(key = "samsung_notif_perm") {
                EcosystemNotificationStatusCard(
                    title = "Acceso a notificaciones desactivado",
                    subtitle = "Activa el permiso para recibir alertas de Samsung One UI en tiempo real.",
                    accentColor = SamsungCobaltBright,
                    isActive = false,
                    onEnable = onEnableNotifications
                )
            }
        } else if (samsungNotifications.isEmpty()) {
            item(key = "samsung_notif_empty") {
                EcosystemNotificationStatusCard(
                    title = "Escucha en vivo activa",
                    subtitle = "Sin notificaciones recientes de Samsung.",
                    accentColor = SamsungCobaltBright,
                    isActive = true,
                    onEnable = null
                )
            }
        }

        if (samsungNotifications.isNotEmpty()) {
            items(items = samsungNotifications, key = { "s_msg_${it.id}" }) { msg ->
                EcosystemLiveNotificationRow(
                    message = msg,
                    accentColor = SamsungCobaltBright,
                    onOpenDetail = { onSelectMessage(msg) },
                    onOpenApp = msg.packageName?.let { pkg ->
                        {
                            runCatching { DefaultLauncherHelper.launchPackage(context, pkg) }
                            Unit
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SamsungQuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightAccent: Color = SamsungCobaltBright
) {
    val palette = BB10ThemeState.palette
    val bgBrush = if (primary) {
        Brush.verticalGradient(colors = listOf(SamsungCobaltBright, SamsungCobalt))
    } else {
        Brush.verticalGradient(colors = listOf(palette.surface, palette.surfaceSubtle))
    }
    val borderColor = if (primary) SamsungCobalt else palette.divider
    val titleColor = if (primary) Color.White else palette.inkPrimary
    val subtitleColor = if (primary) Color(0xFFD6E4FF) else palette.inkSecondary
    val iconTint = if (primary) Color.White else highlightAccent

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            color = titleColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            color = subtitleColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EcosystemSectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    onRefresh: (() -> Unit)?
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = title,
            color = palette.inkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.40f), RoundedCornerShape(3.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (onRefresh != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Actualizar apps",
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun DeviceAppsGridRow(
    rowApps: List<InstalledDeviceApp>,
    accentColor: Color,
    onAppClick: (InstalledDeviceApp) -> Unit
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowApps.forEach { app ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.card)
                    .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                    .clickable { onAppClick(app) }
                    .padding(horizontal = 5.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon!!,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.15f))
                            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.label.take(1).uppercase(),
                            color = accentColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = app.label,
                    color = palette.inkPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        repeat(4 - rowApps.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickWebFallbackChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun EcosystemNotificationStatusCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    isActive: Boolean,
    onEnable: (() -> Unit)?
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.card)
            .border(1.dp, accentColor.copy(alpha = 0.40f), RoundedCornerShape(3.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isActive) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.inkPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = palette.inkSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onEnable != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor)
                    .clickable(onClick = onEnable)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Activar",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EcosystemLiveNotificationRow(
    message: HubMessage,
    accentColor: Color,
    onOpenDetail: () -> Unit,
    onOpenApp: (() -> Unit)?
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (message.isUnread) palette.unreadRowBg else palette.card)
            .border(
                1.dp,
                if (message.isUnread) accentColor.copy(alpha = 0.45f) else palette.divider,
                RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onOpenDetail)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(64.dp)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (message.isUnread) {
                    BB10RedSplatterDot(size = 9.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = message.sender,
                    color = palette.inkPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (message.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formatHubTimestamp(message.timestampMillis),
                    color = if (message.isUnread) accentColor else palette.inkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message.subject,
                color = palette.inkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (message.preview.isNotBlank()) {
                Text(
                    text = message.preview,
                    color = palette.inkMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onOpenApp != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.40f), RoundedCornerShape(3.dp))
                    .clickable(onClick = onOpenApp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Abrir",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DefaultHomeShortcutButton(
    isDefaultHome: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BB10ThemeState.palette
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (isDefaultHome) BB10Colors.ElectricBlue.copy(alpha = 0.18f)
                else palette.surfaceSubtle
            )
            .border(
                1.dp,
                if (isDefaultHome) BB10Colors.ElectricBlue else palette.bevel,
                RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Predeterminado Inicio",
            tint = if (isDefaultHome) Color(0xFFFFB703) else BB10Colors.ElectricBlue,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "Inicio",
            color = palette.inkPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private data class DiscoverTopic(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val url: String
)

private fun isGoogleHubMessage(msg: HubMessage): Boolean {
    val pkg = msg.packageName?.lowercase().orEmpty()
    if (pkg.startsWith("com.google.") || pkg == "com.android.vending" || pkg == "com.android.chrome") {
        return true
    }
    val account = msg.accountLabel.lowercase()
    val sender = msg.sender.lowercase()
    val address = msg.senderAddress.lowercase()
    return account.contains("gmail") ||
        account.contains("google") ||
        address.contains("gmail.com") ||
        sender.contains("google") ||
        sender.contains("gmail")
}

private fun isSamsungHubMessage(msg: HubMessage): Boolean {
    val pkg = msg.packageName?.lowercase().orEmpty()
    if (pkg.startsWith("com.samsung.") || pkg.startsWith("com.sec.") || pkg.startsWith("com.osp.app.")) {
        return true
    }
    val account = msg.accountLabel.lowercase()
    val sender = msg.sender.lowercase()
    return account.contains("samsung") ||
        account.contains("galaxy") ||
        account.contains("smartthings") ||
        sender.contains("samsung") ||
        sender.contains("galaxy")
}

private fun launchGoogleSearch(context: Context, rawQuery: String) {
    val q = rawQuery.trim()
    if (q.isEmpty()) {
        launchGoogleDiscover(context)
        return
    }
    val webSearchLaunched = runCatching {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, q)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    if (!webSearchLaunched) {
        openWebUrl(context, "https://www.google.com/search?q=${Uri.encode(q)}")
    }
}

internal fun launchGoogleDiscover(context: Context) {
    val launched = runCatching {
        DefaultLauncherHelper.launchPackage(context, "com.google.android.googlequicksearchbox")
    }.getOrDefault(false)
    if (!launched) {
        openWebUrl(context, "https://www.google.com")
    }
}

private fun launchSamsungFree(context: Context) {
    val candidates = listOf(
        "com.samsung.android.app.spage",
        "com.sec.android.app.sbrowser",
        "com.sec.android.app.samsungapps"
    )
    for (pkg in candidates) {
        val ok = runCatching {
            DefaultLauncherHelper.launchPackage(context, pkg)
        }.getOrDefault(false)
        if (ok) return
    }
    openWebUrl(context, "https://www.samsung.com")
}

private fun openWebUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
