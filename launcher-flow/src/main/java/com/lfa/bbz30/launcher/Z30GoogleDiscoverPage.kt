package com.lfa.bbz30.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10StatusBar
import com.lfa.bbz30.designsystem.BB10ThemeModeChip
import com.lfa.bbz30.designsystem.BB10ThemeState
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.DefaultLauncherHelper
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

private val DiscoverBlue = Color(0xFF4285F4)
private val DiscoverRed = Color(0xFFEA4335)
private val DiscoverYellow = Color(0xFFFBBC05)
private val DiscoverGreen = Color(0xFF34A853)

@Composable
internal fun Z30GoogleDiscoverPage(
    deviceApps: List<InstalledDeviceApp>,
    onLaunchExternalApp: (InstalledDeviceApp) -> Unit,
    onPullQuickSettingsDelta: (Float) -> Unit,
    onPullQuickSettingsEnd: (Float) -> Unit,
    onOpenQuickSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val palette = BB10ThemeState.palette

    var selectedTopic by remember { mutableStateOf(Z30DiscoverTopic.FOR_YOU) }
    var searchQuery by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf<String?>(null) }
    var articles by remember { mutableStateOf<List<Z30DiscoverArticle>>(emptyList()) }
    var snapshot by remember { mutableStateOf<Z30DiscoverSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var readerArticle by remember { mutableStateOf<Z30DiscoverArticle?>(null) }

    val googleApps = remember(deviceApps) { deviceApps.filter { it.isGoogle }.take(8) }

    fun reloadFeed(topic: Z30DiscoverTopic = selectedTopic, query: String? = activeQuery) {
        scope.launch {
            isLoading = true
            val newsJob = launch {
                articles = Z30GoogleDiscoverRepository.fetchArticles(context, topic, query)
            }
            if (snapshot == null) {
                launch {
                    snapshot = Z30GoogleDiscoverRepository.fetchSnapshot(context)
                }
            }
            newsJob.join()
            isLoading = false
        }
    }

    LaunchedEffect(selectedTopic, activeQuery) {
        reloadFeed(selectedTopic, activeQuery)
    }

    // Embedded in-app BB10 WebView reader when an article or Google Search is opened
    val currentArticle = readerArticle
    if (currentArticle != null) {
        Z30DiscoverArticleReader(
            article = currentArticle,
            onClose = { readerArticle = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas.copy(alpha = if (palette.isDark) 0.92f else 0.96f))
    ) {
        // Authentic Z30 Top Status Bar with 1:1 Quick Settings pull-down hook
        Z30PullDownStatusBar(
            darkText = !palette.isDark,
            onPullDelta = onPullQuickSettingsDelta,
            onPullEnd = onPullQuickSettingsEnd,
            onTap = onOpenQuickSettings
        )

        // Crisp 4-color Google hairline bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(DiscoverBlue))
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(DiscoverRed))
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(DiscoverYellow))
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(DiscoverGreen))
        }

        // Google Discover Header + Theme Switch + Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(palette.headerStart, palette.headerEnd))
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Z30GoogleGLogo(size = 24.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Google Discover",
                    color = palette.inkPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = if (activeQuery != null) "Resultados: \"$activeQuery\"" else "Feed en directo • BlackBerry Z30",
                    color = palette.inkSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BB10ThemeModeChip()
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.surfaceSubtle)
                    .border(1.dp, palette.bevel, RoundedCornerShape(3.dp))
                    .clickable {
                        scope.launch {
                            isLoading = true
                            snapshot = Z30GoogleDiscoverRepository.fetchSnapshot(context)
                            articles = Z30GoogleDiscoverRepository.fetchArticles(context, selectedTopic, activeQuery)
                            isLoading = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Actualizar Discover",
                    tint = DiscoverBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        BB10Divider(color = palette.divider)

        // Search bar + Topic tabs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.inputBg)
                    .border(1.dp, palette.inputBorder, RoundedCornerShape(3.dp))
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Buscar en Google",
                    tint = DiscoverBlue,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Buscar en Google o filtrar noticias...",
                            color = palette.inkMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        cursorBrush = SolidColor(DiscoverBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                val q = searchQuery.trim()
                                if (q.isNotEmpty()) {
                                    activeQuery = q
                                } else {
                                    activeQuery = null
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty() || activeQuery != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable {
                                searchQuery = ""
                                activeQuery = null
                            },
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
                        .height(28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(DiscoverBlue)
                        .clickable {
                            keyboard?.hide()
                            val q = searchQuery.trim()
                            if (q.isNotEmpty()) {
                                val enc = URLEncoder.encode(q, "UTF-8")
                                readerArticle = Z30DiscoverArticle(
                                    id = "google_web_$q",
                                    title = "Google: $q",
                                    sourceName = "Búsqueda de Google",
                                    sourceDomain = "google.com",
                                    link = "https://www.google.com/search?q=$enc",
                                    relativeTime = "Ahora",
                                    relatedHeadlines = emptyList()
                                )
                            }
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "WEB",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Topic selector strip (sharp BB10 tabs, zero Material 3 rounded pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Z30DiscoverTopic.entries.forEach { topic ->
                    val selected = activeQuery == null && topic == selectedTopic
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (selected) DiscoverBlue.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
                                else palette.surfaceSubtle
                            )
                            .border(
                                1.dp,
                                if (selected) DiscoverBlue else palette.divider,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable {
                                activeQuery = null
                                selectedTopic = topic
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = topic.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) DiscoverBlue else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                color = DiscoverBlue,
                trackColor = palette.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        } else {
            BB10Divider(color = palette.divider)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Weather + Markets Snapshot Card
            snapshot?.let { snap ->
                item(key = "discover_snapshot") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.card)
                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = null,
                                    tint = DiscoverYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "${snap.weather.tempFahrenheit} (${snap.weather.tempCelsius}) • ${snap.weather.condition}",
                                        color = palette.inkPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${snap.weather.location} • Humedad ${snap.weather.humidity}",
                                        color = palette.inkSecondary,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = snap.updatedAt,
                                color = palette.inkMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (snap.quotes.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                snap.quotes.take(4).forEach { q ->
                                    val chg = q.changePercent
                                    val chgColor = when {
                                        chg == null -> palette.inkSecondary
                                        chg >= 0.0 -> BB10Colors.StatusGreen
                                        else -> BB10Colors.AlertRed
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(palette.surfaceSubtle)
                                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = q.symbol,
                                            color = palette.inkMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = q.valueText,
                                            color = palette.inkPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        if (chg != null) {
                                            Text(
                                                text = String.format(Locale.US, "%+.1f%%", chg),
                                                color = chgColor,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Installed Google Apps Strip (if present on device)
            if (googleApps.isNotEmpty()) {
                item(key = "discover_google_apps") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.card)
                            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        googleApps.forEach { app ->
                            Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .clickable { onLaunchExternalApp(app) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.surfaceSubtle)
                                        .border(1.dp, palette.divider, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon!!,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
                                        )
                                    } else {
                                        Text(
                                            text = app.label.take(1),
                                            color = DiscoverBlue,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = app.label,
                                    color = palette.inkSecondary,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Live News Feed Cards
            items(
                items = articles,
                key = { it.id }
            ) { article ->
                Z30DiscoverNewsCard(
                    article = article,
                    onClick = { readerArticle = article },
                    onOpenExternal = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.link)).apply {
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun Z30DiscoverNewsCard(
    article: Z30DiscoverArticle,
    onClick: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val palette = BB10ThemeState.palette
    val accentColors = listOf(DiscoverBlue, DiscoverRed, DiscoverGreen, BB10Colors.ElectricBlue)
    val accent = accentColors[(article.sourceName.hashCode() and 0x7FFFFFFF) % accentColors.size]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(palette.card)
            .border(1.dp, palette.divider, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(92.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = article.sourceName.take(1).uppercase(),
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = article.sourceName,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = article.relativeTime,
                        color = palette.inkMuted,
                        fontSize = 10.5.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Abrir en navegador",
                        tint = palette.inkMuted,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable(onClick = onOpenExternal)
                    )
                }

                Text(
                    text = article.title,
                    color = palette.inkPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (article.relatedHeadlines.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.surfaceSubtle)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        article.relatedHeadlines.forEach { rel ->
                            Text(
                                text = "• $rel",
                                color = palette.inkSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Z30DiscoverArticleReader(
    article: Z30DiscoverArticle,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val palette = BB10ThemeState.palette
    var progress by remember { mutableIntStateOf(10) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        BB10TopHeader(
            title = article.sourceName,
            subtitle = article.title,
            followTheme = true,
            trailing = { BB10ThemeModeChip() }
        )

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = DiscoverBlue,
                trackColor = palette.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    webViewClient = WebViewClient()
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(article.link)
                    webViewRef = this
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        BB10ActionBar(
            onBack = onClose,
            followTheme = true,
            actions = listOf(
                BB10ActionItem(
                    label = "Recargar",
                    icon = Icons.Filled.Refresh,
                    onClick = { webViewRef?.reload() }
                ),
                BB10ActionItem(
                    label = "Compartir",
                    icon = Icons.Filled.Share,
                    isSignature = true,
                    onClick = {
                        runCatching {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, article.title)
                                putExtra(Intent.EXTRA_TEXT, "${article.title}\n${article.link}")
                            }
                            val chooser = Intent.createChooser(send, "Compartir noticia").apply {
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                        }
                    }
                ),
                BB10ActionItem(
                    label = "Navegador",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = {
                        runCatching {
                            val view = Intent(Intent.ACTION_VIEW, Uri.parse(article.link)).apply {
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(view)
                        }
                    }
                )
            )
        )
    }
}

@Composable
internal fun Z30GoogleGLogo(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawCircle(color = Color.White, radius = d * 0.49f, center = Offset(cx, cy))
        val strokeW = d * 0.17f
        val inset = strokeW * 1.15f
        val arcSize = Size(d - inset * 2f, d - inset * 2f)
        val topLeft = Offset((this.size.width - arcSize.width) / 2f, (this.size.height - arcSize.height) / 2f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Butt)

        drawArc(DiscoverRed, 215f, 100f, false, topLeft, arcSize, style = stroke)
        drawArc(DiscoverYellow, 145f, 72f, false, topLeft, arcSize, style = stroke)
        drawArc(DiscoverGreen, 42f, 105f, false, topLeft, arcSize, style = stroke)
        drawArc(DiscoverBlue, -5f, 52f, false, topLeft, arcSize, style = stroke)
        drawLine(
            color = DiscoverBlue,
            start = Offset(cx, cy),
            end = Offset(topLeft.x + arcSize.width + strokeW * 0.42f, cy),
            strokeWidth = strokeW * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}
