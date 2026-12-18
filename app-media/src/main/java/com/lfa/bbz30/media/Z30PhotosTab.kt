package com.lfa.bbz30.media

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10TabStrip
import com.lfa.bbz30.designsystem.BB10Typography

@Composable
fun Z30PhotosTab(
    photos: List<PhotoItem>,
    selectedAlbum: PhotoAlbumFilter,
    favoriteIds: Set<String>,
    onSelectAlbum: (PhotoAlbumFilter) -> Unit,
    onOpenPhoto: (PhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val filters = PhotoAlbumFilter.entries
    val filteredPhotos = remember(photos, selectedAlbum, favoriteIds) {
        when (selectedAlbum) {
            PhotoAlbumFilter.ALL -> photos
            PhotoAlbumFilter.FAVORITES -> photos.filter { it.id in favoriteIds }
            PhotoAlbumFilter.CAMERA -> photos.filter { it.album == PhotoAlbumFilter.CAMERA }
            PhotoAlbumFilter.ARCHITECTURE -> photos.filter { it.album == PhotoAlbumFilter.ARCHITECTURE }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        BB10TabStrip(
            tabs = filters.map { it.label },
            selectedIndex = filters.indexOf(selectedAlbum).coerceAtLeast(0),
            onSelect = { idx -> onSelectAlbum(filters[idx]) }
        )

        // Compact metadata bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceDark)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selectedAlbum.label.uppercase()} • ${filteredPhotos.size} PHOTOS",
                style = BB10Typography.SectionHeader,
                fontSize = 11.sp
            )
            Text(
                text = "${favoriteIds.size} FAVORITES",
                color = BB10Colors.TextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        BB10Divider()

        if (filteredPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.CanvasBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = BB10Colors.TextMuted,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "NO PHOTOS IN ${selectedAlbum.label.uppercase()}",
                        style = BB10Typography.SectionHeader,
                        color = BB10Colors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap any photo and mark it as Favorite to pin it here.",
                        style = BB10Typography.BodySecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(BB10Colors.CanvasBlack),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filteredPhotos, key = { it.id }) { photo ->
                    val isFav = photo.id in favoriteIds
                    PhotoGridCell(
                        photo = photo,
                        isFavorite = isFav,
                        onClick = { onOpenPhoto(photo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoGridCell(
    photo: PhotoItem,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(BB10Colors.SurfaceDark)
            .border(0.5.dp, Color(0xFF1F2228))
            .clickable(onClick = onClick)
    ) {
        PhotoArtwork(
            photo = photo,
            highDetail = false,
            modifier = Modifier.fillMaxSize()
        )

        if (photo.isLocal) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .background(Color(0xCC000000))
                    .border(0.5.dp, BB10Colors.ElectricBlue.copy(alpha = 0.7f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "LOCAL",
                    color = BB10Colors.ElectricBlue,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .background(Color(0xBF000000), RoundedCornerShape(2.dp))
                    .padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favorite",
                    tint = BB10Colors.AmberAccent,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Subtle dark caption bar at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC000000))
                    )
                )
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Text(
                text = photo.title,
                color = BB10Colors.TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Z30PhotoViewerOverlay(
    photos: List<PhotoItem>,
    currentIndex: Int,
    favoriteIds: Set<String>,
    onNavigateIndex: (Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val safeIndex = currentIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val photo = photos.getOrNull(safeIndex) ?: return
    val isFav = photo.id in favoriteIds
    var showMetadataPanel by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        // Top BB10 Viewer Metadata Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101115))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = BB10Typography.ScreenTitle,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${photo.resolution}  •  ${photo.dateLabel}",
                        style = BB10Typography.BodySecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1A1D24))
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${safeIndex + 1} / ${photos.size}",
                        color = BB10Colors.ElectricBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1B1D23))
                        .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(4.dp))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Viewer",
                        tint = BB10Colors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            BB10Divider()
        }

        // Main AMOLED Photo Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.CanvasBlack)
                .clickable { showMetadataPanel = !showMetadataPanel },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
                    .aspectRatio(4f / 3f)
                    .border(1.dp, Color(0xFF262A32))
            ) {
                PhotoArtwork(
                    photo = photo,
                    highDetail = true,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (showMetadataPanel) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xE0101216))
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = photo.location.uppercase(),
                            color = BB10Colors.ElectricBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (photo.isLocal) "DEVICE STORAGE" else photo.album.label.uppercase(),
                            color = BB10Colors.TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = photo.cameraSpec,
                        color = BB10Colors.TextPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Bottom BB10 Photo Viewer Action Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF121316))
        ) {
            BB10Divider(color = BB10Colors.MetallicBevel.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerBarAction(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    label = "Prev",
                    accentColor = BB10Colors.TextPrimary,
                    highlighted = false,
                    onClick = {
                        if (photos.size > 1) {
                            val prev = if (safeIndex == 0) photos.lastIndex else safeIndex - 1
                            onNavigateIndex(prev)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ViewerBarAction(
                    icon = if (isFav) Icons.Filled.Star else Icons.Filled.StarBorder,
                    label = if (isFav) "Favorited" else "Favorite",
                    accentColor = if (isFav) BB10Colors.AmberAccent else BB10Colors.TextPrimary,
                    highlighted = isFav,
                    onClick = { onToggleFavorite(photo.id) },
                    modifier = Modifier.weight(1f)
                )
                ViewerBarAction(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    accentColor = BB10Colors.ElectricBlue,
                    highlighted = false,
                    onClick = {
                        shareMediaInfo(
                            context = context,
                            subject = "Photo: ${photo.title}",
                            text = buildString {
                                appendLine("BlackBerry Z30 Photo")
                                appendLine("Title: ${photo.title}")
                                appendLine("Location: ${photo.location}")
                                appendLine("Resolution: ${photo.resolution} • ${photo.dateLabel}")
                                append("Camera: ${photo.cameraSpec}")
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                ViewerBarAction(
                    icon = Icons.Filled.Info,
                    label = "Info",
                    accentColor = if (showMetadataPanel) BB10Colors.ElectricBlue else BB10Colors.TextPrimary,
                    highlighted = showMetadataPanel,
                    onClick = { showMetadataPanel = !showMetadataPanel },
                    modifier = Modifier.weight(1f)
                )
                ViewerBarAction(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    label = "Next",
                    accentColor = BB10Colors.TextPrimary,
                    highlighted = false,
                    onClick = {
                        if (photos.size > 1) {
                            val next = if (safeIndex >= photos.lastIndex) 0 else safeIndex + 1
                            onNavigateIndex(next)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ViewerBarAction(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(if (highlighted) BB10Colors.ElectricBlueGlow else Color.Transparent)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = BB10Typography.ActionLabel,
            color = if (highlighted) accentColor else BB10Colors.TextSecondary,
            maxLines = 1
        )
    }
}
