package com.lfa.bbz30.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookKeyStyle
import java.util.Locale
import kotlin.math.ceil

// =========================================================================
// CONVERTER DOMAIN MODELS & EXACT CONVERSION ENGINE
// =========================================================================

internal enum class ConverterCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMPERATURE("Temp"),
    AREA("Area"),
    VOLUME("Volume"),
    SPEED("Speed"),
    DATA("Data"),
    TIME("Time")
}

internal data class UnitDef(
    val symbol: String,
    val name: String,
    val toBaseFactor: Double = 1.0
)

internal object PlayBookUnitConverter {

    fun unitsFor(category: ConverterCategory): List<UnitDef> = when (category) {
        ConverterCategory.LENGTH -> listOf(
            UnitDef("m", "Meters", 1.0),
            UnitDef("km", "Kilometers", 1000.0),
            UnitDef("cm", "Centimeters", 0.01),
            UnitDef("mm", "Millimeters", 0.001),
            UnitDef("mi", "Miles", 1609.344),
            UnitDef("yd", "Yards", 0.9144),
            UnitDef("ft", "Feet", 0.3048),
            UnitDef("in", "Inches", 0.0254)
        )
        ConverterCategory.WEIGHT -> listOf(
            UnitDef("kg", "Kilograms", 1.0),
            UnitDef("g", "Grams", 0.001),
            UnitDef("mg", "Milligrams", 1e-6),
            UnitDef("lb", "Pounds", 0.45359237),
            UnitDef("oz", "Ounces", 0.028349523125),
            UnitDef("t", "Metric Tons", 1000.0)
        )
        ConverterCategory.TEMPERATURE -> listOf(
            UnitDef("°C", "Celsius", 1.0),
            UnitDef("°F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
        ConverterCategory.AREA -> listOf(
            UnitDef("m²", "Sq Meters", 1.0),
            UnitDef("km²", "Sq Kilometers", 1_000_000.0),
            UnitDef("cm²", "Sq Centimeters", 0.0001),
            UnitDef("ft²", "Sq Feet", 0.09290304),
            UnitDef("yd²", "Sq Yards", 0.83612736),
            UnitDef("ac", "Acres", 4046.8564224),
            UnitDef("ha", "Hectares", 10_000.0)
        )
        ConverterCategory.VOLUME -> listOf(
            UnitDef("L", "Liters", 1.0),
            UnitDef("mL", "Milliliters", 0.001),
            UnitDef("m³", "Cubic Meters", 1000.0),
            UnitDef("gal", "US Gallons", 3.785411784),
            UnitDef("qt", "US Quarts", 0.946352946),
            UnitDef("pt", "US Pints", 0.473176473),
            UnitDef("cup", "US Cups", 0.2365882365),
            UnitDef("fl oz", "Fluid Ounces", 0.0295735295625)
        )
        ConverterCategory.SPEED -> listOf(
            UnitDef("km/h", "Km / Hour", 1.0 / 3.6),
            UnitDef("mph", "Miles / Hour", 0.44704),
            UnitDef("m/s", "Meters / Sec", 1.0),
            UnitDef("kn", "Knots", 0.5144444444),
            UnitDef("ft/s", "Feet / Sec", 0.3048)
        )
        ConverterCategory.DATA -> listOf(
            UnitDef("B", "Bytes", 1.0),
            UnitDef("KB", "Kilobytes", 1_000.0),
            UnitDef("MB", "Megabytes", 1_000_000.0),
            UnitDef("GB", "Gigabytes", 1_000_000_000.0),
            UnitDef("TB", "Terabytes", 1_000_000_000_000.0),
            UnitDef("KiB", "Kibibytes", 1024.0),
            UnitDef("MiB", "Mebibytes", 1_048_576.0),
            UnitDef("GiB", "Gibibytes", 1_073_741_824.0)
        )
        ConverterCategory.TIME -> listOf(
            UnitDef("s", "Seconds", 1.0),
            UnitDef("ms", "Milliseconds", 0.001),
            UnitDef("min", "Minutes", 60.0),
            UnitDef("hr", "Hours", 3600.0),
            UnitDef("day", "Days", 86_400.0),
            UnitDef("wk", "Weeks", 604_800.0),
            UnitDef("yr", "Years (365d)", 31_536_000.0)
        )
    }

    fun convert(category: ConverterCategory, value: Double, from: UnitDef, to: UnitDef): Double {
        if (from.symbol == to.symbol) return value
        return if (category == ConverterCategory.TEMPERATURE) {
            val celsius = when (from.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            when (to.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val baseVal = value * from.toBaseFactor
            baseVal / to.toBaseFactor
        }
    }
}

// =========================================================================
// CONVERTER MODE UI (Brushed Silver Housing + Green-Silver LCD + 3D Keypad)
// =========================================================================

internal data class ConverterUiState(
    val category: ConverterCategory = ConverterCategory.LENGTH,
    val fromIndex: Int = 0,
    val toIndex: Int = 4, // m -> mi
    val rawInput: String = "1"
) {
    val units: List<UnitDef> get() = PlayBookUnitConverter.unitsFor(category)
    val fromUnit: UnitDef get() = units[fromIndex.coerceIn(0, units.lastIndex)]
    val toUnit: UnitDef get() = units[toIndex.coerceIn(0, units.lastIndex)]
    val inputNumeric: Double get() = rawInput.toDoubleOrNull() ?: 0.0
    val outputNumeric: Double get() = PlayBookUnitConverter.convert(category, inputNumeric, fromUnit, toUnit)
    val formattedInput: String get() = PlayBookMathEngine.formatEditableInput(rawInput)
    val formattedOutput: String get() = PlayBookMathEngine.formatDisplayNumber(outputNumeric)
}

@Composable
internal fun PlayBookConverterModeView(
    state: ConverterUiState,
    copiedRecently: Boolean,
    onStateChange: (ConverterUiState) -> Unit,
    onCopyText: (String) -> Unit,
    onHaptic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val units = state.units
    val catScroll = rememberScrollState()

    fun appendDigit(d: String) {
        onHaptic()
        val cur = state.rawInput
        if (cur.length >= 16) return
        val next = when {
            cur == "0" -> d
            cur == "-0" -> "-$d"
            else -> cur + d
        }
        onStateChange(state.copy(rawInput = next))
    }

    fun appendDecimal() {
        onHaptic()
        if (state.rawInput.contains('.')) return
        val next = if (state.rawInput.isEmpty() || state.rawInput == "-") "${state.rawInput}0." else "${state.rawInput}."
        onStateChange(state.copy(rawInput = next))
    }

    fun backspace() {
        onHaptic()
        val dropped = state.rawInput.dropLast(1)
        val next = if (dropped.isEmpty() || dropped == "-") "0" else dropped
        onStateChange(state.copy(rawInput = next))
    }

    fun clearAll() {
        onHaptic()
        onStateChange(state.copy(rawInput = "0"))
    }

    fun toggleSign() {
        onHaptic()
        val next = when {
            state.rawInput.startsWith('-') -> state.rawInput.drop(1)
            state.rawInput == "0" -> "0"
            else -> "-${state.rawInput}"
        }
        onStateChange(state.copy(rawInput = next))
    }

    fun swapUnits() {
        onHaptic()
        onStateChange(state.copy(fromIndex = state.toIndex, toIndex = state.fromIndex))
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Category Selector Bar (Brushed Silver Beveled Chips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .horizontalScroll(catScroll),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConverterCategory.entries.forEach { cat ->
                val selected = cat == state.category
                val shape = RoundedCornerShape(5.dp)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(shape)
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(Color(0xFF43A0E6), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFFF6F9FC), Color(0xFFD0D9E3)))
                            }
                        )
                        .border(
                            1.dp,
                            if (selected) Color(0xFF0E4578) else Color(0xFF8894A3),
                            shape
                        )
                        .clickable {
                            onHaptic()
                            val newUnits = PlayBookUnitConverter.unitsFor(cat)
                            onStateChange(
                                state.copy(
                                    category = cat,
                                    fromIndex = 0,
                                    toIndex = if (newUnits.size > 1) 1 else 0
                                )
                            )
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) Color.White else PlayBookColors.InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // 2. Classic Recessed Green-Silver LCD Input/Output Readout
        PlayBookLcdGlassFrame(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.28f),
            showDividerHairline = false,
            onClick = { onCopyText(state.formattedOutput) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Input side
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LcdMicroIndicator(
                            text = "FROM",
                            lit = true,
                            litColor = PlayBookColors.PlayBookRoyalBlue
                        )
                        Text(
                            text = "${state.fromUnit.name} (${state.fromUnit.symbol})",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD4CCC6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${state.formattedInput} ${state.fromUnit.symbol}",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = Color.White,
                            shadow = Shadow(
                                color = Color(0xFF3E4E3E).copy(alpha = 0.25f),
                                offset = Offset(1.2f, 1.8f),
                                blurRadius = 1.4f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Center Swap Button inside LCD bar
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFF5F8FB), Color(0xFFCAD4DF)))
                        )
                        .border(1.dp, Color(0xFF6B7786), RoundedCornerShape(6.dp))
                        .clickable(onClick = ::swapUnits),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = "Swap Units",
                        tint = PlayBookColors.PlayBookRoyalBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Output side
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${state.toUnit.name} (${state.toUnit.symbol})",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD4CCC6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LcdMicroIndicator(
                            text = if (copiedRecently) "COPIED" else "TO",
                            lit = true,
                            litColor = if (copiedRecently) Color(0xFF177640) else Color(0xFFC96206)
                        )
                    }
                    Text(
                        text = "${state.formattedOutput} ${state.toUnit.symbol}",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (state.formattedOutput.length > 11) 24.sp else 30.sp,
                            color = Color.White,
                            shadow = Shadow(
                                color = Color(0xFF3E4E3E).copy(alpha = 0.28f),
                                offset = Offset(1.4f, 2f),
                                blurRadius = 1.6f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        // 3. Recessed Keybed: Left Unit Selectors (From/To) + Right 3D PlayBook Numeric Keypad
        PlayBookRecessedKeybed(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.72f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left 50%: Two metallic unit selector lists (FROM & TO)
                Row(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitSelectorColumn(
                        header = "FROM UNIT",
                        units = units,
                        selectedIndex = state.fromIndex,
                        accentColor = PlayBookColors.PlayBookRoyalBlue,
                        onSelect = { idx ->
                            onHaptic()
                            onStateChange(state.copy(fromIndex = idx))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    UnitSelectorColumn(
                        header = "TO UNIT",
                        units = units,
                        selectedIndex = state.toIndex,
                        accentColor = PlayBookColors.PlayBookOrange,
                        onSelect = { idx ->
                            onHaptic()
                            onStateChange(state.copy(toIndex = idx))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // Right 48%: Authentic 3D PlayBook Numeric Keypad
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                ) {
                    val gap = 6.dp
                    val colW = ((maxWidth - gap * 3) / 4f).coerceAtLeast(36.dp)
                    val rowH = ((maxHeight - gap * 3) / 4f).coerceAtLeast(32.dp)
                    val digitSp = if (colW < 64.dp) 18.sp else 21.sp
                    val fnSp = if (colW < 64.dp) 13.sp else 15.sp

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("7", { appendDigit("7") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("8", { appendDigit("8") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("9", { appendDigit("9") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("⌫", ::backspace, PlayBookKeyStyle.CLEAR_COPPER, fnSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("4", { appendDigit("4") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("5", { appendDigit("5") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("6", { appendDigit("6") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("C", ::clearAll, PlayBookKeyStyle.CLEAR_COPPER, fnSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("1", { appendDigit("1") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("2", { appendDigit("2") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("3", { appendDigit("3") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("±", ::toggleSign, PlayBookKeyStyle.OPERATOR_STEEL, digitSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("0", { appendDigit("0") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell(".", ::appendDecimal, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("⇄", ::swapUnits, PlayBookKeyStyle.OPERATOR_STEEL, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("Copy", { onCopyText(state.formattedOutput) }, PlayBookKeyStyle.EQUALS_CYAN, fnSp, Modifier.width(colW).height(rowH))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitSelectorColumn(
    header: String,
    units: List<UnitDef>,
    selectedIndex: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF1A2028))
            .border(1.dp, Color(0xFF46505E), RoundedCornerShape(7.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF303844), Color(0xFF232A33)))
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = header,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = if (accentColor == PlayBookColors.PlayBookRoyalBlue) Color(0xFF66C2FF) else PlayBookColors.AmberOrangeTop
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF11151B))
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(units) { idx, unit ->
                val selected = idx == selectedIndex
                val rowAccent = if (accentColor == PlayBookColors.PlayBookRoyalBlue) Color(0xFF43A0E6) else PlayBookColors.PlayBookOrange
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(rowAccent.copy(alpha = 0.34f), rowAccent.copy(alpha = 0.20f))
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF29303A), Color(0xFF20262F)))
                            }
                        )
                        .border(
                            width = if (selected) 1.4.dp else 0.9.dp,
                            color = if (selected) rowAccent else Color(0xFF39424E),
                            shape = RoundedCornerShape(5.dp)
                        )
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = unit.name,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else Color(0xFFD5DDE6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit.symbol,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else Color(0xFF9AA7B7)
                    )
                }
            }
        }
    }
}

// =========================================================================
// TIP CALCULATOR MODE UI (Brushed Silver Housing + Green-Silver LCD + 3D Keypad)
// =========================================================================

internal data class TipUiState(
    val billInput: String = "48.50",
    val tipPercent: Int = 18,
    val splitCount: Int = 2,
    val roundUpTotal: Boolean = false
) {
    val billAmount: Double get() = billInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val rawTipAmount: Double get() = billAmount * (tipPercent / 100.0)
    val rawTotalAmount: Double get() = billAmount + rawTipAmount
    val totalAmount: Double get() = if (roundUpTotal && rawTotalAmount > 0.0) ceil(rawTotalAmount) else rawTotalAmount
    val effectiveTipAmount: Double get() = (totalAmount - billAmount).coerceAtLeast(0.0)
    val perPersonAmount: Double get() = totalAmount / splitCount.coerceIn(1, 20)

    fun copySummary(): String = String.format(
        Locale.US,
        "Bill: $%.2f | Tip (%d%%): $%.2f | Total: $%.2f | Per Person (%d): $%.2f",
        billAmount, tipPercent, effectiveTipAmount, totalAmount, splitCount, perPersonAmount
    )
}

@Composable
internal fun PlayBookTipModeView(
    state: TipUiState,
    copiedRecently: Boolean,
    onStateChange: (TipUiState) -> Unit,
    onCopyText: (String) -> Unit,
    onHaptic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tipPresets = listOf(10, 15, 18, 20, 25)
    val splitPresets = listOf(1, 2, 3, 4, 6, 8)

    fun fmtMoney(v: Double): String = String.format(Locale.US, "$%.2f", v)

    fun appendDigit(d: String) {
        onHaptic()
        val cur = state.billInput
        val dotIdx = cur.indexOf('.')
        if (dotIdx >= 0 && cur.length - dotIdx - 1 >= 2) return // max 2 decimal places
        if (cur.length >= 10) return
        val next = when {
            cur == "0" -> d
            else -> cur + d
        }
        onStateChange(state.copy(billInput = next))
    }

    fun appendDoubleZero() {
        onHaptic()
        val cur = state.billInput
        if (cur == "0" || cur.isEmpty()) return
        val dotIdx = cur.indexOf('.')
        if (dotIdx >= 0) {
            val remaining = 2 - (cur.length - dotIdx - 1)
            if (remaining <= 0) return
            onStateChange(state.copy(billInput = cur + "0".repeat(remaining)))
        } else if (cur.length <= 8) {
            onStateChange(state.copy(billInput = cur + "00"))
        }
    }

    fun appendDecimal() {
        onHaptic()
        if (state.billInput.contains('.')) return
        val next = if (state.billInput.isEmpty()) "0." else "${state.billInput}."
        onStateChange(state.copy(billInput = next))
    }

    fun backspace() {
        onHaptic()
        val dropped = state.billInput.dropLast(1)
        onStateChange(state.copy(billInput = if (dropped.isEmpty()) "0" else dropped))
    }

    fun clearBill() {
        onHaptic()
        onStateChange(state.copy(billInput = "0"))
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Classic Recessed Green-Silver LCD Tip/Total/Per-Person Breakdown
        PlayBookLcdGlassFrame(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.30f),
            showDividerHairline = false,
            onClick = { onCopyText(state.copySummary()) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TipLcdMetricBlock(
                    badge = "BILL",
                    badgeColor = PlayBookColors.PlayBookRoyalBlue,
                    value = if (state.billInput.endsWith('.')) "$${state.billInput}" else fmtMoney(state.billAmount),
                    subText = "Subtotal",
                    large = false,
                    modifier = Modifier.weight(0.24f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.75f)
                        .background(Color(0xFF72866E).copy(alpha = 0.45f))
                )
                TipLcdMetricBlock(
                    badge = "TIP ${state.tipPercent}%",
                    badgeColor = Color(0xFFC96206),
                    value = fmtMoney(state.effectiveTipAmount),
                    subText = if (state.roundUpTotal) "Rounded ↑" else "Exact",
                    large = false,
                    modifier = Modifier.weight(0.24f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.75f)
                        .background(Color(0xFF72866E).copy(alpha = 0.45f))
                )
                TipLcdMetricBlock(
                    badge = "TOTAL",
                    badgeColor = PlayBookColors.LcdInkDark,
                    value = fmtMoney(state.totalAmount),
                    subText = "Bill + Tip",
                    large = false,
                    modifier = Modifier.weight(0.24f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.75f)
                        .background(Color(0xFF72866E).copy(alpha = 0.45f))
                )
                TipLcdMetricBlock(
                    badge = if (copiedRecently) "COPIED" else "PER PERSON (÷${state.splitCount})",
                    badgeColor = if (copiedRecently) Color(0xFF177640) else PlayBookColors.PlayBookRoyalBlue,
                    value = fmtMoney(state.perPersonAmount),
                    subText = if (state.splitCount == 1) "Single payer" else "Split ${state.splitCount} ways",
                    large = true,
                    modifier = Modifier.weight(0.28f)
                )
            }
        }

        // 2. Recessed Keybed: Left Tip % & Split Controls + Right 3D PlayBook Numeric Keypad
        PlayBookRecessedKeybed(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.70f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left 52%: Tip % Presets + Stepper + Split People Controls (Machined Dark-Graphite Deck)
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1D232C), Color(0xFF161B22)))
                        )
                        .border(1.dp, Color(0xFF46505E), RoundedCornerShape(7.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tip % Section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TIP PERCENTAGE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFF66C2FF)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayBookKeyWell(
                                    label = "−",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(tipPercent = (state.tipPercent - 1).coerceIn(0, 100)))
                                    },
                                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                                    fontSize = 15.sp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "${state.tipPercent}%",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.TextBright,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(46.dp)
                                )
                                PlayBookKeyWell(
                                    label = "+",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(tipPercent = (state.tipPercent + 1).coerceIn(0, 100)))
                                    },
                                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                                    fontSize = 15.sp,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            tipPresets.forEach { pct ->
                                val active = state.tipPercent == pct
                                PlayBookKeyWell(
                                    label = "$pct%",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(tipPercent = pct))
                                    },
                                    style = if (active) PlayBookKeyStyle.OPERATOR_STEEL else PlayBookKeyStyle.DIGIT_GRAPHITE,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                )
                            }
                        }
                    }

                    // Split People Section (1..20)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SPLIT PEOPLE (1–20)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFF66C2FF)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayBookKeyWell(
                                    label = "−",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(splitCount = (state.splitCount - 1).coerceIn(1, 20)))
                                    },
                                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                                    fontSize = 15.sp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "${state.splitCount}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.TextBright,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(36.dp)
                                )
                                PlayBookKeyWell(
                                    label = "+",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(splitCount = (state.splitCount + 1).coerceIn(1, 20)))
                                    },
                                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                                    fontSize = 15.sp,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            splitPresets.forEach { cnt ->
                                val active = state.splitCount == cnt
                                PlayBookKeyWell(
                                    label = "${cnt}×",
                                    onClick = {
                                        onHaptic()
                                        onStateChange(state.copy(splitCount = cnt))
                                    },
                                    style = if (active) PlayBookKeyStyle.OPERATOR_STEEL else PlayBookKeyStyle.DIGIT_GRAPHITE,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                )
                            }
                        }
                    }

                    // Bottom Rounding Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TOTAL ROUNDING",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = PlayBookColors.TextSilver
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayBookKeyWell(
                                label = "Exact",
                                onClick = {
                                    onHaptic()
                                    onStateChange(state.copy(roundUpTotal = false))
                                },
                                style = if (!state.roundUpTotal) PlayBookKeyStyle.OPERATOR_STEEL else PlayBookKeyStyle.FUNCTION_SLATE,
                                fontSize = 11.5.sp,
                                modifier = Modifier.width(68.dp).height(30.dp)
                            )
                            PlayBookKeyWell(
                                label = "Round ↑",
                                onClick = {
                                    onHaptic()
                                    onStateChange(state.copy(roundUpTotal = true))
                                },
                                style = if (state.roundUpTotal) PlayBookKeyStyle.EQUALS_CYAN else PlayBookKeyStyle.FUNCTION_SLATE,
                                fontSize = 11.5.sp,
                                modifier = Modifier.width(74.dp).height(30.dp)
                            )
                        }
                    }
                }

                // Right 48%: Authentic 3D PlayBook Numeric Keypad for Bill Entry
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                ) {
                    val gap = 6.dp
                    val colW = ((maxWidth - gap * 3) / 4f).coerceAtLeast(36.dp)
                    val rowH = ((maxHeight - gap * 3) / 4f).coerceAtLeast(32.dp)
                    val digitSp = if (colW < 64.dp) 18.sp else 21.sp
                    val fnSp = if (colW < 64.dp) 13.sp else 15.sp

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("7", { appendDigit("7") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("8", { appendDigit("8") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("9", { appendDigit("9") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("⌫", ::backspace, PlayBookKeyStyle.CLEAR_COPPER, fnSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("4", { appendDigit("4") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("5", { appendDigit("5") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("6", { appendDigit("6") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("C", ::clearBill, PlayBookKeyStyle.CLEAR_COPPER, fnSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("1", { appendDigit("1") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("2", { appendDigit("2") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("3", { appendDigit("3") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("00", ::appendDoubleZero, PlayBookKeyStyle.OPERATOR_STEEL, fnSp, Modifier.width(colW).height(rowH))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            PlayBookKeyWell("0", { appendDigit("0") }, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW * 2 + gap).height(rowH))
                            PlayBookKeyWell(".", ::appendDecimal, PlayBookKeyStyle.DIGIT_GRAPHITE, digitSp, Modifier.width(colW).height(rowH))
                            PlayBookKeyWell("Copy", { onCopyText(state.copySummary()) }, PlayBookKeyStyle.EQUALS_CYAN, fnSp, Modifier.width(colW).height(rowH))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TipLcdMetricBlock(
    badge: String,
    badgeColor: Color,
    value: String,
    subText: String,
    large: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = if (large) Alignment.End else Alignment.Start
    ) {
        LcdMicroIndicator(
            text = badge,
            lit = true,
            litColor = badgeColor
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = if (large) 28.sp else 21.sp,
                color = Color.White,
                shadow = Shadow(
                    color = Color(0xFF3E4E3E).copy(alpha = 0.28f),
                    offset = Offset(1.2f, 1.8f),
                    blurRadius = 1.5f
                )
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (large) TextAlign.End else TextAlign.Start
        )
        Text(
            text = subText,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFD4CCC6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
