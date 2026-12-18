package com.lfa.bbz30.media

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Colors
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.BB10Typography

@Composable
fun BB10ScrubberBar(
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier
            .height(26.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / barWidthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / barWidthPx).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()
            val fillW = size.width * clamped

            // Track background
            drawRoundRect(
                color = Color(0xFF252830),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Active glow halo
            if (fillW > 2f) {
                drawRoundRect(
                    color = BB10Colors.ElectricBlue.copy(alpha = 0.25f),
                    topLeft = Offset(0f, cy - trackH * 1.1f),
                    size = Size(fillW, trackH * 2.2f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = BB10Colors.ElectricBlue,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }

            // Sharp industrial square-beveled thumb
            val thumbSize = 12.dp.toPx()
            val thumbX = (fillW - thumbSize / 2f).coerceIn(0f, (size.width - thumbSize).coerceAtLeast(0f))
            drawRoundRect(
                color = BB10Colors.ElectricBlue,
                topLeft = Offset(thumbX, cy - thumbSize / 2f),
                size = Size(thumbSize, thumbSize),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            val innerSize = 4.dp.toPx()
            drawRect(
                color = Color.White,
                topLeft = Offset(thumbX + (thumbSize - innerSize) / 2f, cy - innerSize / 2f),
                size = Size(innerSize, innerSize)
            )
        }
    }
}

@Composable
fun Z30MusicTab(
    tracks: List<MusicTrack>,
    currentTrackIndex: Int,
    isPlaying: Boolean,
    positionSec: Float,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    localAudioCount: Int,
    onSelectTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTrack = tracks.getOrNull(currentTrackIndex) ?: tracks.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BB10Colors.CanvasBlack)
    ) {
        if (activeTrack != null) {
            NowPlayingHeroCard(
                track = activeTrack,
                isPlaying = isPlaying,
                positionSec = positionSec,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                onTogglePlayPause = onTogglePlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onSeekFraction = onSeekFraction,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        // Section strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BB10Colors.SurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PLAYLIST • ${tracks.size} TRACKS",
                style = BB10Typography.SectionHeader
            )
            Text(
                text = if (localAudioCount > 0) "$localAudioCount LOCAL + DEMO" else "BB10 DEMO CATALOG",
                color = BB10Colors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            )
        }
        BB10Divider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BB10Colors.SurfaceDark),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                val isCurrent = index == currentTrackIndex
                TrackListRow(
                    index = index,
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    onClick = { onSelectTrack(index) }
                )
            }
        }
    }
}

@Composable
private fun NowPlayingHeroCard(
    track: MusicTrack,
    isPlaying: Boolean,
    positionSec: Float,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress = (positionSec / track.durationSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A1C22), Color(0xFF111216), Color(0xFF0C0D10))
                )
            )
            .border(1.dp, BB10Colors.MetallicBevel.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
            .padding(12.dp)
    ) {
        // Cover + Track Metadata + Stereo Equalizer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(
                        1.dp,
                        if (isPlaying) BB10Colors.ElectricBlue.copy(alpha = 0.85f) else BB10Colors.MetallicBevel,
                        RoundedCornerShape(4.dp)
                    )
            ) {
                AlbumCoverArtwork(
                    style = track.artStyle,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
                // Small industrial format corner badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color(0xCC000000))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = track.formatBadge,
                        color = BB10Colors.ElectricBlue,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (isPlaying) BB10Colors.ElectricBlue else BB10Colors.TextMuted)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                        color = if (isPlaying) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF161920))
                            .border(1.dp, BB10Colors.HairlineDivider, RoundedCornerShape(3.dp))
                            .clickable {
                                shareMediaInfo(
                                    context = context,
                                    subject = "Now Playing: ${track.title}",
                                    text = buildString {
                                        appendLine("Now Playing on BlackBerry Z30")
                                        appendLine("Track: ${track.title}")
                                        appendLine("Artist: ${track.artist}")
                                        appendLine("Album: ${track.album}")
                                        append("Format: ${track.formatBadge} • ${formatDurationSeconds(track.durationSec)}")
                                    }
                                )
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Track Info",
                                tint = BB10Colors.ElectricBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "SHARE",
                                color = BB10Colors.TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = track.title,
                    style = BB10Typography.ScreenTitle,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist}  •  ${track.album}",
                    style = BB10Typography.BodySecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Stereo Equalizer Bar Strip
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "L/R",
                        color = BB10Colors.TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StereoEqualizerVisualizer(
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive BB10 Scrubber
        BB10ScrubberBar(
            progress = progress,
            onSeekFraction = onSeekFraction,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDurationSeconds(positionSec.toInt()),
                color = BB10Colors.ElectricBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = formatDurationSeconds(track.durationSec),
                color = BB10Colors.TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Industrial Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportSmallButton(
                icon = Icons.Filled.Shuffle,
                contentDescription = "Shuffle",
                active = shuffleEnabled,
                onClick = onToggleShuffle
            )

            TransportMediumButton(
                icon = Icons.Filled.SkipPrevious,
                contentDescription = "Previous",
                onClick = onPrev
            )

            // Primary BB10 Beveled Play/Pause Button
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isPlaying) {
                            Brush.verticalGradient(listOf(BB10Colors.ElectricBlue, BB10Colors.ElectricBluePressed))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF282B33), Color(0xFF191B21)))
                        }
                    )
                    .border(
                        1.dp,
                        if (isPlaying) Color(0xFF66DCFF) else BB10Colors.ElectricBlue,
                        RoundedCornerShape(4.dp)
                    )
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (isPlaying) Color.Black else BB10Colors.ElectricBlue,
                    modifier = Modifier.size(26.dp)
                )
            }

            TransportMediumButton(
                icon = Icons.Filled.SkipNext,
                contentDescription = "Next",
                onClick = onNext
            )

            TransportSmallButton(
                icon = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                contentDescription = "Repeat",
                active = repeatMode != RepeatMode.OFF,
                onClick = onCycleRepeat
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Real Android System Volume Bar (AudioManager.STREAM_MUSIC + Mute Toggle)
        BB10SystemVolumeBar(
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TransportSmallButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) BB10Colors.ElectricBlueGlow else Color(0xFF16181D))
            .border(
                1.dp,
                if (active) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TransportMediumButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF23252C), Color(0xFF16181D))))
            .border(1.dp, BB10Colors.MetallicBevel, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = BB10Colors.TextPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun TrackListRow(
    index: Int,
    track: MusicTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) BB10Colors.ElectricBlueGlow else BB10Colors.SurfaceDark)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left active electric blue bar
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(60.dp)
                    .background(if (isCurrent) BB10Colors.ElectricBlue else Color.Transparent)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Cover thumbnail
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .border(
                        1.dp,
                        if (isCurrent) BB10Colors.ElectricBlue else BB10Colors.HairlineDivider,
                        RoundedCornerShape(3.dp)
                    )
            ) {
                AlbumCoverArtwork(
                    style = track.artStyle,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = BB10Typography.BodyPrimary,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isCurrent) BB10Colors.ElectricBlue else BB10Colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${track.artist}  •  ${track.album}",
                    style = BB10Typography.BodySecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isCurrent) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "Active Track",
                    tint = BB10Colors.ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Text(
                    text = "%02d".format(index + 1),
                    color = BB10Colors.TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = formatDurationSeconds(track.durationSec),
                color = if (isCurrent) BB10Colors.ElectricBlue else BB10Colors.TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(end = 14.dp)
            )
        }
        BB10Divider()
    }
}
