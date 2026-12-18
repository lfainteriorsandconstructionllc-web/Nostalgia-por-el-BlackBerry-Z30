package com.lfa.bbz30.media

import android.media.MediaPlayer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10ActionBar
import com.lfa.bbz30.designsystem.BB10ActionItem
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10TopHeader
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun Z30MediaScreen(
    onBack: () -> Unit,
    initialTabIndex: Int = 0
) {
    val context = LocalContext.current

    var library by remember { mutableStateOf(Z30MediaRepository.initialDemoLibrary()) }
    var scanTrigger by remember { mutableIntStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }

    var activeTab by remember(initialTabIndex) {
        mutableStateOf(
            when (initialTabIndex) {
                1 -> MediaTab.PHOTOS
                2 -> MediaTab.VIDEOS
                else -> MediaTab.MUSIC
            }
        )
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Music player state
    var currentTrackIndex by remember { mutableIntStateOf(0) }
    var isMusicPlaying by remember { mutableStateOf(true) }
    var musicPositionSec by remember { mutableFloatStateOf(34f) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(RepeatMode.ALL) }

    // Photos state
    var selectedAlbum by remember { mutableStateOf(PhotoAlbumFilter.ALL) }
    var favoritePhotoIds by remember {
        mutableStateOf(
            library.photos.filter { it.defaultFavorite }.map { it.id }.toSet()
        )
    }
    var viewerPhotoId by remember { mutableStateOf<String?>(null) }

    // Video state
    var activeVideoId by remember { mutableStateOf<String?>(null) }

    // Safe MediaStore scan (wrapped in runCatching)
    LaunchedEffect(scanTrigger) {
        isScanning = true
        val scanned = runCatching {
            Z30MediaRepository.scanLibrary(context)
        }.getOrNull()
        if (scanned != null) {
            library = scanned
            if (currentTrackIndex >= scanned.tracks.size) {
                currentTrackIndex = 0
            }
        }
        if (scanTrigger > 0) {
            delay(250L)
        }
        isScanning = false
    }

    val currentTrack = library.tracks.getOrNull(currentTrackIndex) ?: library.tracks.firstOrNull()

    // Optional real MediaPlayer for local MediaStore audio files (demo tracks use simulated clock)
    val localPlayerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(currentTrack?.id, currentTrack?.contentUri) {
        localPlayerHolder[0]?.run {
            try {
                stop()
                release()
            } catch (_: Exception) {
            }
        }
        localPlayerHolder[0] = null

        val uri = currentTrack?.contentUri
        if (uri != null) {
            try {
                val mp = MediaPlayer().apply {
                    setDataSource(context, uri)
                    prepare()
                    if (isMusicPlaying) start()
                }
                localPlayerHolder[0] = mp
            } catch (_: Exception) {
                localPlayerHolder[0] = null
            }
        }

        onDispose {
            localPlayerHolder[0]?.run {
                try {
                    stop()
                    release()
                } catch (_: Exception) {
                }
            }
            localPlayerHolder[0] = null
        }
    }

    LaunchedEffect(isMusicPlaying) {
        val mp = localPlayerHolder[0] ?: return@LaunchedEffect
        try {
            if (isMusicPlaying && !mp.isPlaying) {
                mp.start()
            } else if (!isMusicPlaying && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {
        }
    }

    fun selectNextTrack() {
        val count = library.tracks.size
        if (count <= 0) return
        currentTrackIndex = if (shuffleEnabled && count > 1) {
            var candidate = Random.nextInt(count)
            if (candidate == currentTrackIndex) {
                candidate = (candidate + 1) % count
            }
            candidate
        } else {
            (currentTrackIndex + 1) % count
        }
        musicPositionSec = 0f
    }

    fun selectPrevTrack() {
        val count = library.tracks.size
        if (count <= 0) return
        if (musicPositionSec > 4f) {
            musicPositionSec = 0f
            try {
                localPlayerHolder[0]?.seekTo(0)
            } catch (_: Exception) {
            }
        } else {
            currentTrackIndex = if (currentTrackIndex == 0) count - 1 else currentTrackIndex - 1
            musicPositionSec = 0f
        }
    }

    // Live music playback progress ticker
    LaunchedEffect(currentTrack?.id, isMusicPlaying, repeatMode, shuffleEnabled, library.tracks.size) {
        val track = currentTrack ?: return@LaunchedEffect
        while (isMusicPlaying) {
            delay(100L)
            val nextSec = musicPositionSec + 0.1f
            if (nextSec >= track.durationSec.toFloat()) {
                when (repeatMode) {
                    RepeatMode.ONE -> {
                        musicPositionSec = 0f
                        try {
                            localPlayerHolder[0]?.seekTo(0)
                        } catch (_: Exception) {
                        }
                    }
                    RepeatMode.ALL -> {
                        selectNextTrack()
                    }
                    RepeatMode.OFF -> {
                        if (currentTrackIndex < library.tracks.lastIndex) {
                            selectNextTrack()
                        } else {
                            musicPositionSec = track.durationSec.toFloat()
                            isMusicPlaying = false
                        }
                    }
                }
            } else {
                musicPositionSec = nextSec
            }
        }
    }

    val filteredPhotos = remember(library.photos, selectedAlbum, favoritePhotoIds) {
        when (selectedAlbum) {
            PhotoAlbumFilter.ALL -> library.photos
            PhotoAlbumFilter.FAVORITES -> library.photos.filter { it.id in favoritePhotoIds }
            PhotoAlbumFilter.CAMERA -> library.photos.filter { it.album == PhotoAlbumFilter.CAMERA }
            PhotoAlbumFilter.ARCHITECTURE -> library.photos.filter { it.album == PhotoAlbumFilter.ARCHITECTURE }
        }
    }

    val headerSubtitle = when (activeTab) {
        MediaTab.MUSIC -> "Music • ${library.tracks.size} Tracks"
        MediaTab.PHOTOS -> "Photos • ${library.photos.size} Items"
        MediaTab.VIDEOS -> "Videos • ${library.videos.size} Clips"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BB10TopHeader(
                title = "Media",
                subtitle = headerSubtitle,
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF14171D))
                                .border(
                                    1.dp,
                                    if (isScanning) BB10Colors.AmberAccent else BB10Colors.HairlineDivider,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable(enabled = !isScanning) { scanTrigger++ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Rescan MediaStore",
                                tint = if (isScanning) BB10Colors.AmberAccent else BB10Colors.ElectricBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF14171D))
                                .border(
                                    1.dp,
                                    if (isMusicPlaying) BB10Colors.ElectricBlue.copy(alpha = 0.7f) else BB10Colors.HairlineDivider,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { activeTab = MediaTab.MUSIC }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        when {
                                            isScanning -> BB10Colors.AmberAccent
                                            isMusicPlaying -> BB10Colors.ElectricBlue
                                            else -> BB10Colors.TextMuted
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isScanning -> "SCANNING"
                                    isMusicPlaying -> "AUDIO LIVE"
                                    else -> "AMOLED HD"
                                },
                                color = if (isMusicPlaying) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    MediaTab.MUSIC -> {
                        Z30MusicTab(
                            tracks = library.tracks,
                            currentTrackIndex = currentTrackIndex,
                            isPlaying = isMusicPlaying,
                            positionSec = musicPositionSec,
                            shuffleEnabled = shuffleEnabled,
                            repeatMode = repeatMode,
                            localAudioCount = library.localAudioCount,
                            onSelectTrack = { index ->
                                if (index == currentTrackIndex) {
                                    isMusicPlaying = !isMusicPlaying
                                } else {
                                    currentTrackIndex = index
                                    musicPositionSec = 0f
                                    isMusicPlaying = true
                                }
                            },
                            onTogglePlayPause = { isMusicPlaying = !isMusicPlaying },
                            onPrev = { selectPrevTrack() },
                            onNext = { selectNextTrack() },
                            onSeekFraction = { frac ->
                                val dur = currentTrack?.durationSec?.toFloat() ?: 1f
                                val targetSec = frac * dur
                                musicPositionSec = targetSec
                                try {
                                    localPlayerHolder[0]?.seekTo((targetSec * 1000f).toInt())
                                } catch (_: Exception) {
                                }
                            },
                            onToggleShuffle = { shuffleEnabled = !shuffleEnabled },
                            onCycleRepeat = {
                                repeatMode = when (repeatMode) {
                                    RepeatMode.OFF -> RepeatMode.ALL
                                    RepeatMode.ALL -> RepeatMode.ONE
                                    RepeatMode.ONE -> RepeatMode.OFF
                                }
                            }
                        )
                    }

                    MediaTab.PHOTOS -> {
                        Z30PhotosTab(
                            photos = library.photos,
                            selectedAlbum = selectedAlbum,
                            favoriteIds = favoritePhotoIds,
                            onSelectAlbum = { selectedAlbum = it },
                            onOpenPhoto = { photo ->
                                viewerPhotoId = photo.id
                            }
                        )
                    }

                    MediaTab.VIDEOS -> {
                        Z30VideosTab(
                            videos = library.videos,
                            localVideoCount = library.localVideoCount,
                            onOpenVideo = { video ->
                                isMusicPlaying = false
                                activeVideoId = video.id
                            }
                        )
                    }
                }
            }

            BB10ActionBar(
                onBack = onBack,
                actions = listOf(
                    BB10ActionItem(
                        label = MediaTab.MUSIC.label,
                        icon = Icons.Filled.LibraryMusic,
                        selected = activeTab == MediaTab.MUSIC,
                        onClick = {
                            showOverflowMenu = false
                            activeTab = MediaTab.MUSIC
                        }
                    ),
                    BB10ActionItem(
                        label = MediaTab.PHOTOS.label,
                        icon = Icons.Filled.PhotoLibrary,
                        selected = activeTab == MediaTab.PHOTOS,
                        onClick = {
                            showOverflowMenu = false
                            activeTab = MediaTab.PHOTOS
                        }
                    ),
                    BB10ActionItem(
                        label = MediaTab.VIDEOS.label,
                        icon = Icons.Filled.Movie,
                        selected = activeTab == MediaTab.VIDEOS,
                        onClick = {
                            showOverflowMenu = false
                            activeTab = MediaTab.VIDEOS
                        }
                    )
                ),
                onOverflowClick = { showOverflowMenu = !showOverflowMenu }
            )
        }

        // BB10 Overflow Menu Panel
        if (showOverflowMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable { showOverflowMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 62.dp)
                        .width(232.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF14151A))
                        .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = "MEDIA OPTIONS",
                        style = BB10Typography.SectionHeader,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                    BB10Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showOverflowMenu = false
                                scanTrigger++
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = BB10Colors.ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Rescan MediaStore",
                            style = BB10Typography.BodyPrimary,
                            fontSize = 13.sp
                        )
                    }
                    BB10Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showOverflowMenu = false
                                selectedAlbum = PhotoAlbumFilter.ALL
                                favoritePhotoIds = library.photos
                                    .filter { it.defaultFavorite }
                                    .map { it.id }
                                    .toSet()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = null,
                            tint = BB10Colors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Reset Photo Filters",
                            style = BB10Typography.BodyPrimary,
                            fontSize = 13.sp
                        )
                    }
                    BB10Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E1014))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LOCAL INDEXED",
                            color = BB10Colors.TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${library.totalLocalCount} FILES",
                            color = BB10Colors.ElectricBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Fullscreen BB10 Photo Viewer Overlay
        val openPhotoId = viewerPhotoId
        if (openPhotoId != null) {
            val viewerList = if (filteredPhotos.any { it.id == openPhotoId }) filteredPhotos else library.photos
            val photoIdx = viewerList.indexOfFirst { it.id == openPhotoId }.coerceAtLeast(0)
            Z30PhotoViewerOverlay(
                photos = viewerList,
                currentIndex = photoIdx,
                favoriteIds = favoritePhotoIds,
                onNavigateIndex = { newIndex ->
                    viewerPhotoId = viewerList.getOrNull(newIndex)?.id
                },
                onToggleFavorite = { id ->
                    favoritePhotoIds = if (id in favoritePhotoIds) {
                        favoritePhotoIds - id
                    } else {
                        favoritePhotoIds + id
                    }
                },
                onClose = { viewerPhotoId = null }
            )
        }

        // Fullscreen BB10 Video Player Overlay
        val openVideoId = activeVideoId
        if (openVideoId != null) {
            val videoIdx = library.videos.indexOfFirst { it.id == openVideoId }.coerceAtLeast(0)
            Z30VideoPlayerOverlay(
                videos = library.videos,
                currentVideoIndex = videoIdx,
                onSelectVideoIndex = { newIdx ->
                    activeVideoId = library.videos.getOrNull(newIdx)?.id
                },
                onClose = { activeVideoId = null }
            )
        }
    }
}
