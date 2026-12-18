package com.lfa.bbz30.calculator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookColors

/**
 * Petrol-Teal Metallic Panel + Warm Yellow-Cream Serrated Paper Tape ("Cálculos anteriores")
 * matching 02_calculadora_playbook.jpg & 04_home_tarjeta_activa_calculadora.jpg 1:1.
 * Adapts cleanly to both Landscape (left vertical panel) and Portrait (top horizontal split).
 */
@Composable
internal fun PlayBookPetrolTapePanel(
    entries: List<TapeEntry>,
    activeMode: CalculatorMode,
    angleUnit: AngleUnit,
    isPortrait: Boolean = false,
    onRecallEntry: (TapeEntry) -> Unit,
    onClearTape: () -> Unit,
    onModeSelect: (CalculatorMode) -> Unit,
    onToggleAngle: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showModeStrip by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val maxPaperListHeight = if (isPortrait) {
            (maxHeight * 0.56f).coerceIn(72.dp, 190.dp)
        } else {
            (maxHeight * 0.42f).coerceIn(110.dp, 280.dp)
        }

        // Pure metallic petrol-teal background (#0D74A6 -> #055E8A -> #00486E)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E76A8),
                        PlayBookColors.CalcPetrolTop,
                        PlayBookColors.CalcPetrolMid,
                        PlayBookColors.CalcPetrolBottom,
                        Color(0xFF004569)
                    )
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A8EC4).copy(alpha = 0.44f),
                        Color(0xFF096C9D).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.48f, h * 0.55f),
                    radius = maxOf(w, h) * 0.72f
                ),
                radius = maxOf(w, h) * 0.72f,
                center = Offset(w * 0.48f, h * 0.55f)
            )

            // Dark recessed seam shadow separating the petrol-teal panel from the graphite body
            if (!isPortrait) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF002438).copy(alpha = 0.50f),
                            Color(0xFF001624).copy(alpha = 0.75f)
                        ),
                        startX = w - 12.dp.toPx(),
                        endX = w
                    ),
                    topLeft = Offset(w - 12.dp.toPx(), 0f),
                    size = Size(12.dp.toPx(), h)
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF001E2E).copy(alpha = 0.55f)
                        ),
                        startY = h - 10.dp.toPx(),
                        endY = h
                    ),
                    topLeft = Offset(0f, h - 10.dp.toPx()),
                    size = Size(w, 10.dp.toPx())
                )
            }
        }

        val paperTapeBlock: @Composable (Modifier) -> Unit = { tapeMod ->
            Column(modifier = tapeMod) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top bright white/silver paper roll header strip ("Cálculos anteriores")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFFFFFFF),
                                            PlayBookColors.CalcPaperRollHeader,
                                            Color(0xFFEDF2F5)
                                        )
                                    )
                                )
                                .padding(top = 8.dp, bottom = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cálculos anteriores",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF282C32),
                                letterSpacing = 0.15.sp
                            )
                        }

                        // Subtle upper sawtooth tear-bar shadow crease transitioning into warm yellow-cream paper
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFE9D7A0),
                                            PlayBookColors.CalcPaperYellowTop,
                                            PlayBookColors.CalcPaperYellowMid,
                                            PlayBookColors.CalcPaperYellowTop
                                        )
                                    )
                                )
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .align(Alignment.TopCenter)
                            ) {
                                val teeth = 15
                                val step = size.width / teeth
                                val lip = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    for (i in teeth - 1 downTo 0) {
                                        lineTo(i * step + step * 0.5f, size.height * 0.72f)
                                        lineTo(i * step, 0f)
                                    }
                                    close()
                                }
                                drawPath(lip, Color(0xFFEEF2F5))
                                drawPath(
                                    lip,
                                    color = Color(0x368C7848),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                // Scrollable right-aligned calculation history on warm yellow-cream paper
                                if (entries.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 18.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = "Sin cálculos",
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF7D704E),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 68.dp, max = maxPaperListHeight),
                                        contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp)
                                    ) {
                                        itemsIndexed(entries, key = { _, item -> item.id }) { idx, entry ->
                                            PlayBookPaperTapeRow(
                                                entry = entry,
                                                showTopDivider = idx > 0,
                                                onClick = { onRecallEntry(entry) }
                                            )
                                        }
                                    }
                                }

                                // Bottom-left "Borrar todo" with slatted trash bin icon
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable(enabled = entries.isNotEmpty(), onClick = onClearTape)
                                            .padding(horizontal = 4.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val alpha = if (entries.isNotEmpty()) 1f else 0.42f
                                        TrashBinGlyph(
                                            tint = Color(0xFF23262B).copy(alpha = alpha),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Borrar todo",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF23262B).copy(alpha = alpha)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Top-left & top-right angled cyan slot corner guides (seen at top corners in 02 & 04 photos)
                    Canvas(modifier = Modifier.fillMaxWidth().height(30.dp)) {
                        val corner = 12.dp.toPx()
                        val leftFlap = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(corner, 0f)
                            lineTo(0f, corner * 1.45f)
                            close()
                        }
                        val rightFlap = Path().apply {
                            moveTo(size.width, 0f)
                            lineTo(size.width - corner, 0f)
                            lineTo(size.width, corner * 1.45f)
                            close()
                        }
                        drawPath(leftFlap, Color(0xFF72C5E8).copy(alpha = 0.62f))
                        drawPath(rightFlap, Color(0xFF72C5E8).copy(alpha = 0.62f))
                    }
                }

                // 15 bold, sharp triangular sawtooth teeth (dientes de sierra) casting shadow onto petrol-teal
                PlayBookSawtoothBottomEdge(
                    paperColor = PlayBookColors.CalcPaperYellowMid,
                    teethCount = 15,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                )
            }
        }

        val embossedEmblemBlock: @Composable (Modifier) -> Unit = { embMod ->
            Row(
                modifier = embMod
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showModeStrip = !showModeStrip }
                    )
                    .padding(horizontal = if (isPortrait) 6.dp else 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isPortrait) 5.dp else 8.dp)
            ) {
                Canvas(modifier = Modifier.size(width = if (isPortrait) 22.dp else 30.dp, height = if (isPortrait) 16.dp else 22.dp)) {
                    val scale = if (isPortrait) 0.73f else 1f
                    val pw = 6.6.dp.toPx() * scale
                    val ph = 4.3.dp.toPx() * scale
                    val pips = listOf(
                        Offset(3.dp.toPx() * scale, 4.dp.toPx() * scale), Offset(2.dp.toPx() * scale, 10.5.dp.toPx() * scale),
                        Offset(11.5.dp.toPx() * scale, 3.dp.toPx() * scale), Offset(10.5.dp.toPx() * scale, 9.5.dp.toPx() * scale), Offset(9.5.dp.toPx() * scale, 16.dp.toPx() * scale),
                        Offset(20.dp.toPx() * scale, 7.dp.toPx() * scale), Offset(19.dp.toPx() * scale, 13.5.dp.toPx() * scale)
                    )
                    pips.forEach { pt ->
                        drawOval(
                            color = Color(0xFF2FA0D4).copy(alpha = 0.45f),
                            topLeft = Offset(pt.x, pt.y + 1.dp.toPx()),
                            size = Size(pw, ph)
                        )
                        drawOval(
                            color = Color(0xFF003552).copy(alpha = 0.88f),
                            topLeft = pt,
                            size = Size(pw, ph)
                        )
                    }
                }
                Text(
                    text = "PlayBook",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = if (isPortrait) 16.5.sp else 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = Color(0xFF003552).copy(alpha = 0.86f),
                        shadow = Shadow(
                            color = Color(0xFF31A2D6).copy(alpha = 0.42f),
                            offset = Offset(0f, 1.3f),
                            blurRadius = 0.5f
                        )
                    )
                )
            }
        }

        if (isPortrait) {
            // Portrait: Left 63% warm yellow serrated paper tape + Right 37% debossed PlayBook emblem & smoked-glass mode/window pill
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top
            ) {
                paperTapeBlock(
                    Modifier
                        .weight(0.63f)
                        .padding(start = 12.dp, end = 6.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(0.37f)
                        .fillMaxHeight()
                        .padding(top = 8.dp, bottom = 8.dp, end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onBack != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x5500263B))
                                .border(0.8.dp, Color(0x7586DCFF), RoundedCornerShape(4.dp))
                                .clickable(onClick = onBack)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "▾ Ventana",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEAF7FF)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    embossedEmblemBlock(Modifier)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x40002438))
                            .border(0.75.dp, Color(0x6670D2FF), RoundedCornerShape(4.dp))
                            .clickable { showModeStrip = !showModeStrip }
                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = when (activeMode) {
                                CalculatorMode.STANDARD -> "Modo: Calc ▾"
                                CalculatorMode.SCIENTIFIC -> "Modo: Cient ▾"
                                CalculatorMode.CONVERTER -> "Modo: Conv ▾"
                                CalculatorMode.TIP -> "Modo: Prop ▾"
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFD8F3FF)
                        )
                    }
                }
            }
        } else {
            // Landscape & Unfolded Z Fold: 1:1 horizontal PlayBook 2-panel layout — top serrated yellow paper + debossed emblem below
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                paperTapeBlock(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(22.dp))
                embossedEmblemBlock(Modifier)
                if (onBack != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x5500263B))
                                .border(0.8.dp, Color(0x7586DCFF), RoundedCornerShape(4.dp))
                                .clickable(onClick = onBack)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "▾ Ventana",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEAF7FF)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x40002438))
                                .border(0.75.dp, Color(0x6670D2FF), RoundedCornerShape(4.dp))
                                .clickable { showModeStrip = !showModeStrip }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when (activeMode) {
                                    CalculatorMode.STANDARD -> "Modo: Calc ▾"
                                    CalculatorMode.SCIENTIFIC -> "Modo: Cient ▾"
                                    CalculatorMode.CONVERTER -> "Modo: Conv ▾"
                                    CalculatorMode.TIP -> "Modo: Prop ▾"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFD8F3FF)
                            )
                        }
                    }
                }
            }
        }

        // Hidden by default so panel stays 100% pure like 02_calculadora_playbook.jpg; tap debossed PlayBook logo to switch mode
        if (showModeStrip || activeMode != CalculatorMode.STANDARD) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    CalculatorMode.STANDARD to "Calc",
                    CalculatorMode.SCIENTIFIC to "Cient",
                    CalculatorMode.CONVERTER to "Conv",
                    CalculatorMode.TIP to "Prop"
                ).forEach { (mode, label) ->
                    val selected = activeMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) Color(0x70002B42) else Color(0x38002538))
                            .border(
                                width = 0.8.dp,
                                color = if (selected) Color(0x9960D2FF) else Color(0x455AB5DF),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable {
                                onModeSelect(mode)
                                if (mode == CalculatorMode.STANDARD) showModeStrip = false
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color(0xFFEAF7FF) else Color(0xCCCBE9F8)
                        )
                    }
                }
                if (activeMode == CalculatorMode.SCIENTIFIC) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x55002D45))
                            .border(0.8.dp, Color(0x7560D2FF), RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleAngle)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = angleUnit.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9EE4FF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayBookPaperTapeRow(
    entry: TapeEntry,
    showTopDivider: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) Color(0x180088CC) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        if (showTopDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(Color(0xFFDFCD98))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "${entry.expression} =",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF23272C),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
            Text(
                text = entry.result,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF111417),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun PlayBookSawtoothBottomEdge(
    paperColor: Color,
    teethCount: Int = 15,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = teethCount.coerceAtLeast(10)
        val step = size.width / count
        val tipY = size.height - 2.dp.toPx()
        val valleyY = 0.5.dp.toPx()

        val shadowPath = Path().apply {
            moveTo(0f, valleyY + 2.5.dp.toPx())
            for (i in 0 until count) {
                val midX = i * step + step * 0.5f
                val endX = (i + 1) * step
                lineTo(midX, size.height)
                lineTo(endX, valleyY + 2.5.dp.toPx())
            }
        }
        drawPath(
            path = shadowPath,
            color = Color(0xFF002134).copy(alpha = 0.62f),
            style = Stroke(width = 2.2.dp.toPx())
        )

        val paperPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, valleyY)
            for (i in count - 1 downTo 0) {
                val midX = i * step + step * 0.5f
                val leftX = i * step
                lineTo(midX, tipY)
                lineTo(leftX, valleyY)
            }
            close()
        }
        drawPath(path = paperPath, color = paperColor)
    }
}

@Composable
private fun TrashBinGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.25.dp.toPx()
        drawLine(tint, Offset(w * 0.36f, h * 0.12f), Offset(w * 0.64f, h * 0.12f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.24f), Offset(w * 0.86f, h * 0.24f), strokeWidth = sw, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, h * 0.26f),
            size = Size(w * 0.60f, h * 0.64f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = Stroke(width = sw)
        )
        listOf(0.36f, 0.50f, 0.64f).forEach { fx ->
            drawLine(tint, Offset(w * fx, h * 0.38f), Offset(w * fx, h * 0.78f), strokeWidth = sw * 0.85f)
        }
    }
}

/**
 * Right Panel Recessed Warm Brown-Graphite LCD Display matching 02_calculadora_playbook.jpg & 04 photo:
 * Sharper 3.5.dp corners, deeper sunken dark-umber glass, horizontal reflection split, large bold white readout.
 */
@Composable
internal fun PlayBookDarkExpressionLcd(
    state: CalculatorUiState,
    copiedRecently: Boolean,
    onCopyResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(state.displayValue) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onCopyResult)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF443934),
                        PlayBookColors.CalcLcdTop,
                        Color(0xFF312825),
                        PlayBookColors.CalcLcdBottom
                    )
                ),
                cornerRadius = r
            )

            // Signature crisp horizontal reflection band across upper 53% of dark-brown LCD
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.085f),
                        Color.White.copy(alpha = 0.03f)
                    ),
                    startY = 0f,
                    endY = size.height * 0.53f
                ),
                size = Size(size.width, size.height * 0.53f),
                cornerRadius = r
            )

            // Deep recessed top & left overhang inner shadow
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.58f),
                        Color.Black.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = 12.dp.toPx()
                ),
                size = Size(size.width, 12.dp.toPx()),
                cornerRadius = r
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.36f), Color.Transparent),
                    startX = 0f,
                    endX = 8.dp.toPx()
                ),
                size = Size(8.dp.toPx(), size.height)
            )

            val sw = 1.5.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF181412),
                        Color(0xFF282320),
                        Color(0xFF70757E)
                    )
                ),
                topLeft = Offset(sw / 2f, sw / 2f),
                size = Size(size.width - sw, size.height - sw),
                cornerRadius = r,
                style = Stroke(width = sw)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.hasMemory) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF00A8E8).copy(alpha = 0.24f))
                        .border(0.8.dp, Color(0xFF00B4F0), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(text = "M", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5AD4FF))
                }
            }
            if (copiedRecently) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF2ECC71).copy(alpha = 0.24f))
                        .border(0.8.dp, Color(0xFF2ECC71), RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(text = "COPIADO", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8FF5BA))
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            val len = state.displayValue.length
            val heightCap = (maxHeight.value * 0.62f).coerceIn(36f, 58f)
            val fontSize = when {
                state.isError -> minOf(heightCap, 28f).sp
                len <= 11 -> heightCap.sp
                len <= 17 -> (heightCap * 0.80f).coerceAtLeast(28f).sp
                else -> (heightCap * 0.64f).coerceAtLeast(22f).sp
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.displayValue,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = fontSize,
                        color = if (state.isError) Color(0xFFFF8866) else Color.White,
                        letterSpacing = 0.3.sp
                    ),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
internal fun PlayBookLcdGlassFrame(
    modifier: Modifier = Modifier,
    showDividerHairline: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF423834), PlayBookColors.CalcLcdTop, PlayBookColors.CalcLcdBottom)
                )
            )
            .border(1.2.dp, Color(0xFF636870), RoundedCornerShape(7.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (showDividerHairline) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha = 0.10f))
            )
        }
        content()
    }
}

@Composable
internal fun LcdMicroIndicator(
    text: String,
    lit: Boolean,
    litColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (lit) litColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(
                width = 0.75.dp,
                color = if (lit) litColor.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.20f),
                shape = RoundedCornerShape(3.dp)
            )
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (lit) Color.White else Color.White.copy(alpha = 0.45f),
            maxLines = 1
        )
    }
}
