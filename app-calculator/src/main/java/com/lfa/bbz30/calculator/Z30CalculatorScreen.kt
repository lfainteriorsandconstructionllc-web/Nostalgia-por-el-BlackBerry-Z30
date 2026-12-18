package com.lfa.bbz30.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookBevelKey
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookKeyStyle
import kotlinx.coroutines.delay
import kotlin.math.E
import kotlin.math.PI

@Composable
fun Z30CalculatorScreen(onBack: () -> Unit) {
    PlayBookCalculatorScreen(onMinimize = onBack)
}

@Composable
fun PlayBookCalculatorScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val engine = remember {
        PlayBookMathEngine().apply {
            val saved = PlayBookCalculatorStore.loadTape(context)
            loadPersistedTape(saved)
        }
    }
    var state by remember { mutableStateOf(engine.state) }
    var converterState by remember { mutableStateOf(ConverterUiState()) }
    var tipState by remember { mutableStateOf(TipUiState()) }

    var copiedNonce by remember { mutableIntStateOf(0) }
    var copiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(state.tape) {
        PlayBookCalculatorStore.saveTape(context, state.tape)
    }

    LaunchedEffect(copiedNonce) {
        if (copiedNonce > 0) {
            copiedRecently = true
            delay(1500L)
            copiedRecently = false
        }
    }

    fun triggerHaptic() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun copyToClipboard(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        triggerHaptic()
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Calculadora PlayBook", clean))
            Toast.makeText(context, "Copiado: $clean", Toast.LENGTH_SHORT).show()
        }
        copiedNonce++
    }

    fun dispatch(action: () -> CalculatorUiState) {
        triggerHaptic()
        state = action()
    }

    // Responsive 2-panel layout:
    // - Landscape: exact 36% Left Petrol-Teal Tape | 64% Right Dark Graphite Calculator (02_calculadora_playbook.jpg)
    // - Portrait: 30% Top Petrol-Teal Tape | 70% Bottom Dark Graphite Calculator so all 6x5 keys keep crisp proportions
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.CalcGraphiteBottom)
    ) {
        // On unfolded foldables (e.g. Galaxy Z Fold ~750dp wide) or landscape, render full horizontal PlayBook 2-panel layout!
        val isPortrait = maxWidth < 580.dp

        val rightCalculatorBody: @Composable (Modifier) -> Unit = { bodyMod ->
            Box(modifier = bodyMod) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF565B63),
                                PlayBookColors.CalcGraphiteTop,
                                Color(0xFF42464D),
                                PlayBookColors.CalcGraphiteBottom
                            )
                        )
                    )
                    if (!isPortrait) {
                        drawLine(
                            color = Color(0xFF7B8089),
                            start = Offset(0.8.dp.toPx(), 0f),
                            end = Offset(0.8.dp.toPx(), size.height),
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }
                }

                when (state.mode) {
                    CalculatorMode.STANDARD -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayBookDarkExpressionLcd(
                                state = state,
                                copiedRecently = copiedRecently,
                                onCopyResult = { copyToClipboard(state.displayValue) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.22f)
                            )

                            PlayBookExactSixByFiveKeypad(
                                onKey = ::dispatch,
                                engine = engine,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.78f)
                            )
                        }
                    }

                    CalculatorMode.SCIENTIFIC -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayBookDarkExpressionLcd(
                                state = state,
                                copiedRecently = copiedRecently,
                                onCopyResult = { copyToClipboard(state.displayValue) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.21f)
                            )

                            PlayBookScientificExtendedKeypad(
                                state = state,
                                onKey = ::dispatch,
                                engine = engine,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.79f)
                            )
                        }
                    }

                    CalculatorMode.CONVERTER -> {
                        PlayBookConverterModeView(
                            state = converterState,
                            copiedRecently = copiedRecently,
                            onStateChange = { converterState = it },
                            onCopyText = ::copyToClipboard,
                            onHaptic = ::triggerHaptic,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }

                    CalculatorMode.TIP -> {
                        PlayBookTipModeView(
                            state = tipState,
                            copiedRecently = copiedRecently,
                            onStateChange = { tipState = it },
                            onCopyText = ::copyToClipboard,
                            onHaptic = ::triggerHaptic,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        if (isPortrait) {
            Column(modifier = Modifier.fillMaxSize()) {
                PlayBookPetrolTapePanel(
                    entries = state.tape,
                    activeMode = state.mode,
                    angleUnit = state.angleUnit,
                    isPortrait = true,
                    onRecallEntry = { entry -> dispatch { engine.recallFromTape(entry) } },
                    onClearTape = { dispatch { engine.clearTape() } },
                    onModeSelect = { mode -> dispatch { engine.setMode(mode) } },
                    onToggleAngle = { dispatch { engine.toggleAngleUnit() } },
                    onBack = onMinimize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.30f)
                )
                rightCalculatorBody(
                    Modifier
                        .fillMaxWidth()
                        .weight(0.70f)
                )
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                PlayBookPetrolTapePanel(
                    entries = state.tape,
                    activeMode = state.mode,
                    angleUnit = state.angleUnit,
                    isPortrait = false,
                    onRecallEntry = { entry -> dispatch { engine.recallFromTape(entry) } },
                    onClearTape = { dispatch { engine.clearTape() } },
                    onModeSelect = { mode -> dispatch { engine.setMode(mode) } },
                    onToggleAngle = { dispatch { engine.toggleAngleUnit() } },
                    onBack = onMinimize,
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                )
                rightCalculatorBody(
                    Modifier
                        .weight(0.64f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

/**
 * Exact 6 columns x 5 rows keypad from 02_calculadora_playbook.jpg:
 * Row 1: M+, M-, MR, MC (cyan), ← (silver), C (orange-red)
 * Row 2: 7, 8, 9 (ice-white), (-), (, ) (metallic blue-grey)
 * Row 3: 4, 5, 6 (ice-white), x², √ (metallic blue-grey) | Col 6: = (tall cyan, spans rows 3-5)
 * Row 4: 1, 2, 3 (ice-white), ×, ÷ (metallic blue-grey) | Col 6: =
 * Row 5: 0 (double-wide ice-white), . (ice-white), +, − (metallic blue-grey) | Col 6: =
 */
@Composable
private fun PlayBookExactSixByFiveKeypad(
    onKey: (() -> CalculatorUiState) -> Unit,
    engine: PlayBookMathEngine,
    modifier: Modifier = Modifier
) {
    val gap = 5.5.dp

    BoxWithConstraints(modifier = modifier) {
        val colW = ((maxWidth - gap * 5) / 6f).coerceAtLeast(36.dp)
        val rowH = ((maxHeight - gap * 4) / 5f).coerceAtLeast(34.dp)
        val digitSp = minOf(rowH.value * 0.44f, colW.value * 0.54f).coerceIn(22f, 40f).sp
        val opSp = minOf(rowH.value * 0.35f, colW.value * 0.42f).coerceIn(17f, 32f).sp
        val memSp = minOf(rowH.value * 0.27f, colW.value * 0.33f).coerceIn(14.5f, 24f).sp
        val clearSp = minOf(rowH.value * 0.34f, colW.value * 0.44f).coerceIn(19f, 30f).sp
        val backSp = minOf(rowH.value * 0.40f, colW.value * 0.48f).coerceIn(22f, 38f).sp
        val eqSp = minOf(rowH.value * 0.46f, colW.value * 0.56f).coerceIn(26f, 44f).sp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            // ROW 1: M+, M-, MR, MC (Cyan), ← (Silver sculpted arrow), C (Orange-Red)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                PlayBookKeyWell("M+", { onKey { engine.onMemoryAdd() } }, PlayBookKeyStyle.MEMORY_CYAN, memSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("M-", { onKey { engine.onMemorySubtract() } }, PlayBookKeyStyle.MEMORY_CYAN, memSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("MR", { onKey { engine.onMemoryRecall() } }, PlayBookKeyStyle.MEMORY_CYAN, memSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("MC", { onKey { engine.onMemoryClear() } }, PlayBookKeyStyle.MEMORY_CYAN, memSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("←", { onKey { engine.onBackspace() } }, PlayBookKeyStyle.BACKSPACE_SILVER, backSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("C", { onKey { engine.onClearAll() } }, PlayBookKeyStyle.CLEAR_COPPER, clearSp, Modifier.width(colW).height(rowH))
            }

            // ROW 2: 7, 8, 9 (Ice-White), (-), (, ) (Metallic Blue-Grey)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                PlayBookKeyWell("7", { onKey { engine.onDigit("7") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("8", { onKey { engine.onDigit("8") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("9", { onKey { engine.onDigit("9") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("(-)", { onKey { engine.onToggleSign() } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 0.86f).sp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("(", { onKey { engine.onLeftParen() } }, PlayBookKeyStyle.OPERATOR_STEEL, opSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell(")", { onKey { engine.onRightParen() } }, PlayBookKeyStyle.OPERATOR_STEEL, opSp, Modifier.width(colW).height(rowH))
            }

            // ROWS 3, 4, 5: Left 5 columns + Right Column 6 Tall Vertical Cyan "=" Key
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Column(
                    modifier = Modifier.width(colW * 5 + gap * 4),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    // ROW 3: 4, 5, 6, x², √
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell("4", { onKey { engine.onDigit("4") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("5", { onKey { engine.onDigit("5") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("6", { onKey { engine.onDigit("6") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("x²", { onKey { engine.onSquare() } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 0.88f).sp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("√", { onKey { engine.onSquareRoot() } }, PlayBookKeyStyle.OPERATOR_STEEL, opSp, Modifier.width(colW).height(rowH))
                    }

                    // ROW 4: 1, 2, 3, ×, ÷
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell("1", { onKey { engine.onDigit("1") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("2", { onKey { engine.onDigit("2") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("3", { onKey { engine.onDigit("3") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("×", { onKey { engine.onBinaryOperator("×") } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 1.12f).sp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("÷", { onKey { engine.onBinaryOperator("÷") } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 1.12f).sp, Modifier.width(colW).height(rowH))
                    }

                    // ROW 5: 0 (double-wide), ., +, −
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell("0", { onKey { engine.onDigit("0") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW * 2 + gap).height(rowH))
                        PlayBookKeyWell(".", { onKey { engine.onDecimal() } }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("+", { onKey { engine.onBinaryOperator("+") } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 1.12f).sp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("−", { onKey { engine.onBinaryOperator("-") } }, PlayBookKeyStyle.OPERATOR_STEEL, (opSp.value * 1.12f).sp, Modifier.width(colW).height(rowH))
                    }
                }

                // Column 6 Tall Vertical Vibrant Cyan "=" Key spanning Rows 3, 4, and 5
                PlayBookKeyWell(
                    label = "=",
                    onClick = { onKey { engine.onEquals() } },
                    style = PlayBookKeyStyle.EQUALS_CYAN,
                    fontSize = eqSp,
                    modifier = Modifier
                        .width(colW)
                        .height(rowH * 3 + gap * 2)
                )
            }
        }
    }
}

/**
 * Extended Scientific Keypad (accessible via discreet "Cient" pill at bottom of teal panel)
 * preserving identical dark-graphite channels, ice-white numerals, cyan memory/equals, and orange C.
 */
@Composable
private fun PlayBookScientificExtendedKeypad(
    state: CalculatorUiState,
    onKey: (() -> CalculatorUiState) -> Unit,
    engine: PlayBookMathEngine,
    modifier: Modifier = Modifier
) {
    val gap = 5.dp
    BoxWithConstraints(modifier = modifier) {
        val colW = ((maxWidth - gap * 7) / 8f).coerceAtLeast(30.dp)
        val rowH = ((maxHeight - gap * 4) / 5f).coerceAtLeast(32.dp)
        val fnSp = if (colW < 64.dp) 13.sp else 15.sp
        val numSp = if (colW < 64.dp) 19.sp else 22.sp

        val sinLbl = if (state.isSecondMode) "sin⁻¹" else "sin"
        val cosLbl = if (state.isSecondMode) "cos⁻¹" else "cos"
        val tanLbl = if (state.isSecondMode) "tan⁻¹" else "tan"
        val sinKey = if (state.isSecondMode) "asin" else "sin"
        val cosKey = if (state.isSecondMode) "acos" else "cos"
        val tanKey = if (state.isSecondMode) "atan" else "tan"

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                PlayBookKeyWell("2nd", { onKey { engine.toggleSecondMode() } }, if (state.isSecondMode) PlayBookKeyStyle.MEMORY_CYAN else PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("π", { onKey { engine.onConstant("π", PI) } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("M+", { onKey { engine.onMemoryAdd() } }, PlayBookKeyStyle.MEMORY_CYAN, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("M-", { onKey { engine.onMemorySubtract() } }, PlayBookKeyStyle.MEMORY_CYAN, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("MR", { onKey { engine.onMemoryRecall() } }, PlayBookKeyStyle.MEMORY_CYAN, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("MC", { onKey { engine.onMemoryClear() } }, PlayBookKeyStyle.MEMORY_CYAN, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("←", { onKey { engine.onBackspace() } }, PlayBookKeyStyle.BACKSPACE_SILVER, numSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("C", { onKey { engine.onClearAll() } }, PlayBookKeyStyle.CLEAR_COPPER, fnSp, Modifier.width(colW).height(rowH))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                PlayBookKeyWell(sinLbl, { onKey { engine.onUnaryFunction(sinKey) } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell(cosLbl, { onKey { engine.onUnaryFunction(cosKey) } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("7", { onKey { engine.onDigit("7") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("8", { onKey { engine.onDigit("8") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("9", { onKey { engine.onDigit("9") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("(-)", { onKey { engine.onToggleSign() } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell("(", { onKey { engine.onLeftParen() } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                PlayBookKeyWell(")", { onKey { engine.onRightParen() } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                Column(modifier = Modifier.width(colW * 7 + gap * 6), verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell(tanLbl, { onKey { engine.onUnaryFunction(tanKey) } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("ln", { onKey { engine.onUnaryFunction("ln") } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("4", { onKey { engine.onDigit("4") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("5", { onKey { engine.onDigit("5") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("6", { onKey { engine.onDigit("6") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("x²", { onKey { engine.onSquare() } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("√", { onKey { engine.onSquareRoot() } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell("log", { onKey { engine.onUnaryFunction("log") } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("xʸ", { onKey { engine.onBinaryOperator("^") } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("1", { onKey { engine.onDigit("1") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("2", { onKey { engine.onDigit("2") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("3", { onKey { engine.onDigit("3") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("×", { onKey { engine.onBinaryOperator("×") } }, PlayBookKeyStyle.OPERATOR_STEEL, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("÷", { onKey { engine.onBinaryOperator("÷") } }, PlayBookKeyStyle.OPERATOR_STEEL, numSp, Modifier.width(colW).height(rowH))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PlayBookKeyWell("e", { onKey { engine.onConstant("e", E) } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("n!", { onKey { engine.onUnaryFunction("fact") } }, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("0", { onKey { engine.onDigit("0") } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW * 2 + gap).height(rowH))
                        PlayBookKeyWell(".", { onKey { engine.onDecimal() } }, PlayBookKeyStyle.DIGIT_GRAPHITE, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("+", { onKey { engine.onBinaryOperator("+") } }, PlayBookKeyStyle.OPERATOR_STEEL, numSp, Modifier.width(colW).height(rowH))
                        PlayBookKeyWell("−", { onKey { engine.onBinaryOperator("-") } }, PlayBookKeyStyle.OPERATOR_STEEL, numSp, Modifier.width(colW).height(rowH))
                    }
                }
                PlayBookKeyWell("=", { onKey { engine.onEquals() } }, PlayBookKeyStyle.EQUALS_CYAN, 28.sp, Modifier.width(colW).height(rowH * 3 + gap * 2))
            }
        }
    }
}

/**
 * Shared Recessed Keybed Container kept for Converter & Tip modes.
 */
@Composable
internal fun PlayBookRecessedKeybed(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PlayBookColors.CalcChannelDark)
            .padding(6.dp)
    ) {
        content()
    }
}

/**
 * Precision-milled dark-charcoal key-well socket (#1E2126) housing a single 3D molded PlayBook key.
 */
@Composable
internal fun PlayBookKeyWell(
    label: String,
    onClick: () -> Unit,
    style: PlayBookKeyStyle,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    subLabel: String? = null
) {
    val wellRadius = 8.dp
    Box(
        modifier = modifier.clip(RoundedCornerShape(wellRadius))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = wellRadius.toPx()
            // Deep sunken dark channel cavity (#1E2126)
            drawRoundRect(
                color = PlayBookColors.CalcChannelDark,
                cornerRadius = CornerRadius(r, r)
            )
            // Subtle molded socket rim around key cavity
            val stroke = 1.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF14161A),
                        Color(0xFF282C33),
                        Color(0xFF5D626B)
                    )
                ),
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = stroke)
            )
        }

        PlayBookBevelKey(
            label = label,
            onClick = onClick,
            style = style,
            subLabel = subLabel,
            fontSize = fontSize,
            cornerRadius = 6.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
        )
    }
}
