package com.lfa.bbz30.media

import android.content.Context
import android.media.AudioManager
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.lfa.bbz30.designsystem.BB10Typography
import kotlinx.coroutines.delay

@Composable
fun Z30VideosTab(
    videos: List<VideoItem>,
    localVideoCount: Int,
    onOpenVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val hdCount = remember(videos) { videos.count { it.resolutionTag.contains("1080") } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VIDEO LIBRARY • ${videos.size} CLIPS",
                style = BB10Typography.SectionHeader
            )
            Text(
                text = if (localVideoCount > 0) "$localVideoCount LOCAL • $hdCount HD" else "$hdCount FULL HD 1080P",
                color = BB10Colors.TextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        BB10Divider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.CanvasBlack),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                VideoCardItem(
                    video = video,
                    onClick = { onOpenVideo(video) }
                )
            }
        }
    }
}

@Composable
private fun VideoCardItem(
    video: VideoItem,
    onClick: () -> Unit
) {
    val isFullHd = video.resolutionTag.contains("1080")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF191B21), Color(0xFF111216)))
            )
            .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        // Widescreen 16:9 Thumbnail Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(BB10Colors.CanvasBlack)
        ) {
            VideoFrameArtwork(
                style = video.sceneStyle,
                progressFraction = 0.24f,
                isPlaying = false,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle dark vignette for crisp badge readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x55000000), Color.Transparent, Color(0x88000000))
                        )
                    )
            )

            // Top-left resolution & FPS tags
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xD9080A0E))
                        .border(
                            1.dp,
                            if (isFullHd) BB10Colors.ElectricBlue else BB10Colors.MetallicBevel,
                            RoundedCornerShape(2.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = video.resolutionTag,
                        color = if (isFullHd) BB10Colors.ElectricBlue else BB10Colors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xC2080A0E))
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(2.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = video.fpsLabel,
                        color = BB10Colors.TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (video.isLocal) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xCC00384D))
                            .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LOCAL",
                            color = BB10Colors.TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Center Industrial Play Reticle
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC0D1016))
                    .border(1.dp, BB10Colors.ElectricBlue.copy(alpha = 0.9f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play Video",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Bottom-right duration badge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xDF000000))
                    .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(2.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatDurationSeconds(video.durationSec),
                    color = BB10Colors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        BB10Divider()

        // Metadata row below frame
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = BB10Typography.BodyPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = video.subtitle,
                    style = BB10Typography.BodySecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = video.sizeLabel,
                    color = BB10Colors.ElectricBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = video.dateLabel,
                    color = BB10Colors.TextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun Z30VideoPlayerOverlay(
    videos: List<VideoItem>,
    currentVideoIndex: Int,
    onSelectVideoIndex: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }
    val safeIndex = currentVideoIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
    val video = videos.getOrNull(safeIndex) ?: return

    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var isMuted by remember {
        mutableStateOf(
            runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 }
                .getOrDefault(false)
        )
    }
    var positionSec by remember(video.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(video.id, isPlaying) {
        while (isPlaying) {
            delay(50L)
            val next = positionSec + 0.05f
            if (next >= video.durationSec.toFloat()) {
                positionSec = 0f
            } else {
                positionSec = next
            }
        }
    }

    val progress = (positionSec / video.durationSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        // Top Player Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101116))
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
                        text = video.title,
                        style = BB10Typography.ScreenTitle,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.resolutionTag}  •  ${video.fpsLabel}  •  ${video.sizeLabel}",
                        color = BB10Colors.ElectricBlue,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1B1D23))
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(4.dp))
                        .clickable {
                            shareMediaInfo(
                                context = context,
                                subject = "Video: ${video.title}",
                                text = buildString {
                                    appendLine("BlackBerry Z30 Video")
                                    appendLine("Title: ${video.title}")
                                    appendLine("Details: ${video.subtitle}")
                                    append("Specs: ${video.resolutionTag} • ${video.fpsLabel} • ${formatDurationSeconds(video.durationSec)} • ${video.sizeLabel}")
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Video Info",
                        tint = BB10Colors.ElectricBlue,
                        modifier = Modifier.size(17.dp)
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
                        contentDescription = "Close Video Player",
                        tint = BB10Colors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            BB10Divider()
        }

        // Center Widescreen Theater Playback Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.CanvasBlack)
                .clickable { isPlaying = !isPlaying },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .border(1.dp, Color(0xFF232730))
            ) {
                VideoFrameArtwork(
                    style = video.sceneStyle,
                    progressFraction = progress,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left live playback indicator HUD
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xCC000000))
                        .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(2.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (isPlaying) BB10Colors.StatusGreen else BB10Colors.AmberAccent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "PLAYING" else "PAUSED",
                        color = BB10Colors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    if (isMuted) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• MUTED",
                            color = BB10Colors.AlertRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Pause center indicator
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xD90A0C10))
                            .border(1.dp, BB10Colors.ElectricBlue, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume",
                            tint = BB10Colors.ElectricBlue,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        // Bottom Industrial Video Control Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111216))
        ) {
            BB10Divider(color = BB10Colors.MetallicBevel.copy(alpha = 0.7f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                BB10ScrubberBar(
                    progress = progress,
                    onSeekFraction = { frac ->
                        positionSec = frac * video.durationSec.toFloat()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDurationSeconds(positionSec.toInt()),
                        color = BB10Colors.ElectricBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isMuted) "AUDIO MUTED" else "STEREO PCM AUDIO",
                        color = if (isMuted) BB10Colors.AlertRed else BB10Colors.TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = formatDurationSeconds(video.durationSec),
                        color = BB10Colors.TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real Android System Volume Bar (AudioManager.STREAM_MUSIC + Mute Toggle)
                BB10SystemVolumeBar(
                    modifier = Modifier.fillMaxWidth(),
                    onMuteStateChanged = { muted -> isMuted = muted }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VideoControlButton(
                        icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute Audio" else "Mute Audio",
                        highlighted = !isMuted,
                        alert = isMuted,
                        onClick = {
                            val nextMuted = !isMuted
                            isMuted = nextMuted
                            runCatching {
                                val am = audioManager ?: return@runCatching
                                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                am.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    if (nextMuted) 0 else (max / 2).coerceAtLeast(1),
                                    0
                                )
                            }
                        }
                    )

                    VideoControlButton(
                        icon = Icons.Filled.Replay10,
                        contentDescription = "Back 10s",
                        highlighted = false,
                        alert = false,
                        onClick = {
                            positionSec = (positionSec - 10f).coerceAtLeast(0f)
                        }
                    )

                    // Primary Play/Pause button
                    Box(
                        modifier = Modifier
                            .width(82.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
                            )
                            .border(1.dp, Color(0xFF6AE0FF), RoundedCornerShape(4.dp))
                            .clickable { isPlaying = !isPlaying },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    VideoControlButton(
                        icon = Icons.Filled.Forward10,
                        contentDescription = "Forward 10s",
                        highlighted = false,
                        alert = false,
                        onClick = {
                            positionSec = (positionSec + 10f).coerceAtMost(video.durationSec.toFloat())
                        }
                    )

                    VideoControlButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = "Next Video",
                        highlighted = false,
                        alert = false,
                        onClick = {
                            if (videos.size > 1) {
                                val nextIdx = if (safeIndex >= videos.lastIndex) 0 else safeIndex + 1
                                onSelectVideoIndex(nextIdx)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoControlButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    alert: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        alert -> BB10Colors.AlertRed
        highlighted -> BB10Colors.ElectricBlue
        else -> BB10Colors.MetallicBevel
    }
    val tintColor = when {
        alert -> BB10Colors.AlertRed
        highlighted -> BB10Colors.ElectricBlue
        else -> BB10Colors.TextPrimary
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlighted) BB10Colors.ElectricBlueGlow else Color(0xFF191B21))
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
