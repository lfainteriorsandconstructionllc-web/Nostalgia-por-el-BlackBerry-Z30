package com.lfa.bbz30.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.Z30StockWallpaper
import com.lfa.bbz30.designsystem.PlayBookTypography

@Composable
fun PlayBookStartPortal(
    bookmarks: List<BrowserBookmark>,
    onNavigate: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var portalQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cols = if (maxWidth < 560.dp) 2 else 3
        val hPad = if (maxWidth < 560.dp) 14.dp else 32.dp
        // Authentic PlayBook OS 2.0 Luminous Royal-Blue Stock Wallpaper backdrop
        Z30StockWallpaper(style = com.lfa.bbz30.designsystem.Z30WallpaperStyle.PLAYBOOK_CLASSIC_BLUE, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPad, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Branding header over luminous blue wallpaper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4CC4FF), PlayBookColors.PlayBookRoyalBlue, Color(0xFF10558E))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = "PlayBook Browser",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = "PlayBook Web Portal",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "BLACKBERRY TABLET OS • SPEED DIAL & LIVE WEB ENGINE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFC9ECFF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Recessed crisp white center quick-search / direct URL input
            val submitSearch = {
                val target = normalizeBrowserInput(portalQuery)
                if (target != PLAYBOOK_HOME_URL) {
                    focusManager.clearFocus()
                    onNavigate(target)
                }
            }
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlayBookColors.PaperWhite)
                    .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .padding(start = 12.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (portalQuery.isEmpty()) {
                        Text(
                            text = "Search the web or enter URL (e.g. wikipedia.org)",
                            style = PlayBookTypography.Caption,
                            color = PlayBookColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = portalQuery,
                        onValueChange = { portalQuery = it },
                        singleLine = true,
                        textStyle = PlayBookTypography.Body.copy(color = PlayBookColors.InkPrimary),
                        cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { submitSearch() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                            )
                        )
                        .border(1.dp, Color(0xFF0E4578), RoundedCornerShape(4.dp))
                        .clickable { submitSearch() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "GO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Go",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section header
            Row(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPEED DIAL BOOKMARKS",
                    style = PlayBookTypography.SectionCap,
                    color = Color(0xFFD6F1FF)
                )
                Text(
                    text = "${bookmarks.size} pinned sites",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Responsive 2-column (phone) or 3-column (landscape/tablet) Glossy Frosted Speed-Dial Grid
            val rows = bookmarks.chunked(cols)
            Column(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { bookmark ->
                            SpeedDialTile(
                                bookmark = bookmark,
                                onOpen = { onNavigate(bookmark.url) },
                                onOpenNewTab = { onOpenInNewTab(bookmark.url) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    bookmark: BrowserBookmark,
    onOpen: () -> Unit,
    onOpenNewTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0xFFEAF1F8).copy(alpha = 0.86f),
                        Color(0xFFDCE7F2).copy(alpha = 0.84f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.72f), shape)
            .clickable(onClick = onOpen)
    ) {
        // Classic PlayBook glossy top reflection sheen + left color accent edge
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.44f
                ),
                size = Size(size.width, size.height * 0.44f)
            )
            drawRect(
                color = bookmark.accentColor,
                topLeft = Offset.Zero,
                size = Size(4.dp.toPx(), size.height)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Glossy Metallic Emblem Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                bookmark.accentColor,
                                Color(
                                    red = (bookmark.accentColor.red * 0.72f).coerceIn(0f, 1f),
                                    green = (bookmark.accentColor.green * 0.72f).coerceIn(0f, 1f),
                                    blue = (bookmark.accentColor.blue * 0.72f).coerceIn(0f, 1f),
                                    alpha = 1f
                                )
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bookmark.badgeText,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = bookmark.subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = PlayBookColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Open in new tab quick icon
            Box(
                modifier = Modifier
                    .align(Alignment.Top)
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PlayBookColors.PaperWhite.copy(alpha = 0.9f))
                    .border(0.8.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenNewTab),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open in new tab",
                    tint = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
