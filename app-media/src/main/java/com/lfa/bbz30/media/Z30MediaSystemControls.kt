package com.lfa.bbz30.media

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbz30.designsystem.BB10Colors
import kotlin.math.roundToInt

fun shareMediaInfo(
    context: Context,
    subject: String,
    text: String
) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Media Info").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

@Composable
fun BB10SystemVolumeBar(
    modifier: Modifier = Modifier,
    onMuteStateChanged: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioManager = remember(context) {
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }

    val maxVolume = remember(audioManager) {
        runCatching { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull()
            ?.coerceAtLeast(1) ?: 15
    }

    var currentVolume by remember(audioManager) {
        mutableIntStateOf(
            runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }
                .getOrNull()
                ?.coerceIn(0, maxVolume) ?: (maxVolume / 2)
        )
    }
    var lastNonZeroVolume by remember {
        mutableIntStateOf(currentVolume.takeIf { it > 0 } ?: (maxVolume / 2).coerceAtLeast(1))
    }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    fun refreshVolumeFromSystem() {
        val sysVol = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull()
            ?.coerceIn(0, maxVolume)
        if (sysVol != null) {
            currentVolume = sysVol
            if (sysVol > 0) lastNonZeroVolume = sysVol
            onMuteStateChanged?.invoke(sysVol == 0)
        }
    }

    DisposableEffect(lifecycleOwner, audioManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshVolumeFromSystem()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun applyVolumeLevel(targetVol: Int) {
        val clamped = targetVol.coerceIn(0, maxVolume)
        currentVolume = clamped
        if (clamped > 0) lastNonZeroVolume = clamped
        runCatching {
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        }
        onMuteStateChanged?.invoke(clamped == 0)
    }

    fun applyVolumeFraction(fraction: Float) {
        val target = (fraction.coerceIn(0f, 1f) * maxVolume).roundToInt()
        applyVolumeLevel(target)
    }

    val isMuted = currentVolume == 0
    val volumeFraction = currentVolume.toFloat() / maxVolume.toFloat()
    val volumePercent = (volumeFraction * 100f).roundToInt()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0E1015))
            .border(
                1.dp,
                if (isMuted) BB10Colors.AlertRed.copy(alpha = 0.65f) else BB10Colors.HairlineDivider,
                RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Industrial Mute / Unmute Toggle
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (isMuted) BB10Colors.AlertRed.copy(alpha = 0.2f) else Color(0xFF171A21))
                .border(
                    1.dp,
                    if (isMuted) BB10Colors.AlertRed else BB10Colors.MetallicBevel,
                    RoundedCornerShape(3.dp)
                )
                .clickable {
                    if (isMuted) {
                        applyVolumeLevel(lastNonZeroVolume.coerceAtLeast(1))
                    } else {
                        lastNonZeroVolume = currentVolume.coerceAtLeast(1)
                        applyVolumeLevel(0)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) "Unmute System Audio" else "Mute System Audio",
                tint = if (isMuted) BB10Colors.AlertRed else BB10Colors.ElectricBlue,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Interactive Segmented Industrial BB10 LED Volume Track
        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(maxVolume) {
                    detectTapGestures { offset ->
                        applyVolumeFraction(offset.x / trackWidthPx)
                    }
                }
                .pointerInput(maxVolume) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        applyVolumeFraction(change.position.x / trackWidthPx)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val segments = 16
                val gap = 2.5.dp.toPx()
                val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
                val litSegments = (volumeFraction * segments).roundToInt().coerceIn(0, segments)
                val barHeight = size.height * 0.62f
                val topY = (size.height - barHeight) / 2f

                for (i in 0 until segments) {
                    val x = i * (segWidth + gap)
                    val lit = !isMuted && i < litSegments
                    val segColor = when {
                        !lit -> Color(0xFF23262E)
                        i >= 14 -> BB10Colors.AmberAccent
                        i >= 11 -> Color(0xFF34D2FF)
                        else -> BB10Colors.ElectricBlue
                    }
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(x, topY),
                        size = Size(segWidth, barHeight),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = if (isMuted) "MUTE" else "%3d%%".format(volumePercent),
            color = if (isMuted) BB10Colors.AlertRed else BB10Colors.ElectricBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
