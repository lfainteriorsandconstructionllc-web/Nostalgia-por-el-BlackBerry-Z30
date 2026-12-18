package com.lfa.bbz30.calculator

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class CalculatorMode {
    STANDARD,
    SCIENTIFIC,
    CONVERTER,
    TIP
}

enum class AngleUnit {
    DEG,
    RAD
}

data class TapeEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val numericValue: Double,
    val angleUnit: AngleUnit
)

sealed class EvalResult {
    data class Success(val value: Double) : EvalResult()
    data class Failure(val message: String) : EvalResult()
}

data class CalculatorUiState(
    val mode: CalculatorMode = CalculatorMode.STANDARD,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val isSecondMode: Boolean = false,
    val isHyperbolicMode: Boolean = false,
    val displayValue: String = "0",
    val expressionLine: String = "",
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val isError: Boolean = false,
    val errorMessage: String? = null,
    val tape: List<TapeEntry> = emptyList(),
    val showTape: Boolean = true,
    val openParenCount: Int = 0
)

/**
 * Safe recursive-descent mathematical expression parser & evaluator.
 * Supports Ans, implicit multiplication, parentheses, powers ^(2), roots, trig (DEG/RAD), and factorials.
 */
object SafeExpressionEvaluator {

    private const val ZERO_EPS = 1e-12
    private const val MAX_FACTORIAL_N = 170

    fun evaluate(
        rawExpression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        ansValue: Double = 0.0
    ): EvalResult {
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) return EvalResult.Success(0.0)
        return try {
            val tokens = tokenize(cleaned, ansValue)
            if (tokens.isEmpty()) return EvalResult.Success(0.0)
            val parser = Parser(tokens, angleUnit)
            val value = parser.parseExpression()
            if (parser.hasRemaining()) {
                return EvalResult.Failure("Error de sintaxis")
            }
            validateDouble(value)
        } catch (e: MathEvalException) {
            EvalResult.Failure(e.message ?: "Error")
        } catch (_: Exception) {
            EvalResult.Failure("Error de sintaxis")
        }
    }

    fun applyTrig(name: String, input: Double, angleUnit: AngleUnit): EvalResult {
        return try {
            val result = evaluateFunction(name, input, angleUnit)
            validateDouble(result)
        } catch (e: MathEvalException) {
            EvalResult.Failure(e.message ?: "Error de dominio")
        } catch (_: Exception) {
            EvalResult.Failure("Error")
        }
    }

    fun factorial(x: Double): Double {
        if (x.isNaN() || x.isInfinite() || x < 0.0) throw MathEvalException("Error de dominio")
        if (abs(x - floor(x)) > 1e-10) throw MathEvalException("Requiere entero")
        val n = x.toInt()
        if (n > MAX_FACTORIAL_N) throw MathEvalException("Desbordamiento")
        var acc = 1.0
        for (i in 2..n) {
            acc *= i.toDouble()
            if (acc.isInfinite()) throw MathEvalException("Desbordamiento")
        }
        return acc
    }

    fun evaluateFunction(rawName: String, arg: Double, angleUnit: AngleUnit): Double {
        val name = rawName.lowercase(Locale.US)
        val toRad: (Double) -> Double = { v -> if (angleUnit == AngleUnit.DEG) v * PI / 180.0 else v }
        val fromRad: (Double) -> Double = { v -> if (angleUnit == AngleUnit.DEG) v * 180.0 / PI else v }

        val res = when (name) {
            "sin" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val mod = ((arg % 360.0) + 360.0) % 360.0
                    if (abs(mod) < ZERO_EPS || abs(mod - 180.0) < ZERO_EPS || abs(mod - 360.0) < ZERO_EPS) 0.0
                    else sin(toRad(arg))
                } else {
                    snapZero(sin(arg))
                }
            }
            "cos" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val mod = ((arg % 360.0) + 360.0) % 360.0
                    if (abs(mod - 90.0) < ZERO_EPS || abs(mod - 270.0) < ZERO_EPS) 0.0
                    else cos(toRad(arg))
                } else {
                    snapZero(cos(arg))
                }
            }
            "tan" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val mod = ((arg % 180.0) + 180.0) % 180.0
                    if (abs(mod - 90.0) < ZERO_EPS) throw MathEvalException("Indefinido")
                    if (abs(mod) < ZERO_EPS || abs(mod - 180.0) < ZERO_EPS) 0.0
                    else tan(toRad(arg))
                } else {
                    val c = cos(arg)
                    if (abs(c) < ZERO_EPS) throw MathEvalException("Indefinido")
                    snapZero(tan(arg))
                }
            }
            "asin", "sin⁻¹" -> {
                if (arg < -1.0 || arg > 1.0) throw MathEvalException("Error de dominio")
                fromRad(asin(arg))
            }
            "acos", "cos⁻¹" -> {
                if (arg < -1.0 || arg > 1.0) throw MathEvalException("Error de dominio")
                fromRad(acos(arg))
            }
            "atan", "tan⁻¹" -> fromRad(atan(arg))
            "sinh" -> sinh(arg)
            "cosh" -> cosh(arg)
            "tanh" -> tanh(arg)
            "asinh", "sinh⁻¹" -> ln(arg + sqrt(arg * arg + 1.0))
            "acosh", "cosh⁻¹" -> {
                if (arg < 1.0) throw MathEvalException("Error de dominio")
                ln(arg + sqrt(arg * arg - 1.0))
            }
            "atanh", "tanh⁻¹" -> {
                if (arg <= -1.0 || arg >= 1.0) throw MathEvalException("Error de dominio")
                0.5 * ln((1.0 + arg) / (1.0 - arg))
            }
            "ln" -> {
                if (arg <= 0.0) throw MathEvalException("Error de dominio")
                ln(arg)
            }
            "log", "log10" -> {
                if (arg <= 0.0) throw MathEvalException("Error de dominio")
                log10(arg)
            }
            "exp", "e^x" -> exp(arg)
            "pow10", "10^x" -> 10.0.pow(arg)
            "sqrt", "√" -> {
                if (arg < 0.0) throw MathEvalException("Error de dominio")
                sqrt(arg)
            }
            "cbrt", "∛" -> cbrt(arg)
            "abs" -> abs(arg)
            "sq", "x²" -> arg * arg
            "cube", "x³" -> arg * arg * arg
            "inv", "1/x" -> {
                if (arg == 0.0) throw MathEvalException("No se divide por 0")
                1.0 / arg
            }
            "fact", "n!" -> factorial(arg)
            else -> throw MathEvalException("Error")
        }

        if (res.isNaN()) throw MathEvalException("Error de dominio")
        if (res.isInfinite()) throw MathEvalException("Desbordamiento")
        return if (res == -0.0) 0.0 else res
    }

    private fun snapZero(v: Double): Double = if (abs(v) < ZERO_EPS) 0.0 else v

    private fun validateDouble(v: Double): EvalResult = when {
        v.isNaN() -> EvalResult.Failure("Error de dominio")
        v.isInfinite() -> EvalResult.Failure("Desbordamiento")
        else -> EvalResult.Success(if (v == -0.0) 0.0 else v)
    }

    private class MathEvalException(message: String) : RuntimeException(message)

    private sealed class LexToken {
        data class Num(val value: Double) : LexToken()
        data class Ident(val name: String) : LexToken()
        data class Op(val ch: Char) : LexToken()
        data object LParen : LexToken()
        data object RParen : LexToken()
    }

    private fun tokenize(input: String, ansValue: Double): List<LexToken> {
        val result = mutableListOf<LexToken>()
        var i = 0
        val n = input.length
        while (i < n) {
            val c = input[i]
            when {
                c.isWhitespace() || c == ',' -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var sawDot = (c == '.')
                    i++
                    while (i < n && (input[i].isDigit() || (!sawDot && input[i] == '.'))) {
                        if (input[i] == '.') sawDot = true
                        i++
                    }
                    if (i < n && (input[i] == 'E' || input[i] == 'e')) {
                        val next = if (i + 1 < n) input[i + 1] else '\u0000'
                        val next2 = if (i + 2 < n) input[i + 2] else '\u0000'
                        val hasExpDigits = next.isDigit() ||
                            ((next == '+' || next == '-' || next == '−') && next2.isDigit())
                        if (hasExpDigits) {
                            i++
                            if (i < n && (input[i] == '+' || input[i] == '-' || input[i] == '−')) i++
                            while (i < n && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i).replace('−', '-')
                    val parsed = numStr.toDoubleOrNull() ?: throw MathEvalException("Error de sintaxis")
                    result.add(LexToken.Num(parsed))
                }
                c == 'π' -> {
                    result.add(LexToken.Num(PI))
                    i++
                }
                c == '√' -> {
                    result.add(LexToken.Ident("sqrt"))
                    i++
                }
                c == '∛' -> {
                    result.add(LexToken.Ident("cbrt"))
                    i++
                }
                c.isLetter() -> {
                    val start = i
                    i++
                    while (i < n && (input[i].isLetterOrDigit() || input[i] == '⁻' || input[i] == '¹')) {
                        i++
                    }
                    val word = input.substring(start, i)
                    when (word.lowercase(Locale.US)) {
                        "pi" -> result.add(LexToken.Num(PI))
                        "e" -> result.add(LexToken.Num(E))
                        "ans" -> result.add(LexToken.Num(ansValue))
                        else -> result.add(LexToken.Ident(word))
                    }
                }
                c == '+' -> { result.add(LexToken.Op('+')); i++ }
                c == '-' || c == '−' -> { result.add(LexToken.Op('-')); i++ }
                c == '*' || c == '×' -> { result.add(LexToken.Op('*')); i++ }
                c == '/' || c == '÷' -> { result.add(LexToken.Op('/')); i++ }
                c == '^' -> { result.add(LexToken.Op('^')); i++ }
                c == '!' -> { result.add(LexToken.Op('!')); i++ }
                c == '%' -> { result.add(LexToken.Op('%')); i++ }
                c == '(' -> { result.add(LexToken.LParen); i++ }
                c == ')' -> { result.add(LexToken.RParen); i++ }
                else -> throw MathEvalException("Error de sintaxis")
            }
        }
        return result
    }

    private class Parser(
        private val tokens: List<LexToken>,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0

        fun hasRemaining(): Boolean = pos < tokens.size
        private fun peek(): LexToken? = if (pos < tokens.size) tokens[pos] else null
        private fun consume(): LexToken = tokens[pos++]

        fun parseExpression(): Double = parseAddSub()

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (true) {
                val tok = peek()
                if (tok is LexToken.Op && (tok.ch == '+' || tok.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = if (tok.ch == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                when {
                    tok is LexToken.Op && (tok.ch == '*' || tok.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        if (tok.ch == '/') {
                            if (right == 0.0) throw MathEvalException("No se divide por 0")
                            left /= right
                        } else {
                            left *= right
                        }
                    }
                    tok is LexToken.LParen || tok is LexToken.Ident || tok is LexToken.Num -> {
                        val right = parseUnary()
                        left *= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            val tok = peek()
            if (tok is LexToken.Op && tok.ch == '+') {
                consume()
                return parseUnary()
            }
            if (tok is LexToken.Op && tok.ch == '-') {
                consume()
                return -parseUnary()
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            val tok = peek()
            if (tok is LexToken.Op && tok.ch == '^') {
                consume()
                val exponent = parseUnary()
                val res = base.pow(exponent)
                if (res.isNaN()) throw MathEvalException("Error de dominio")
                if (res.isInfinite()) throw MathEvalException("Desbordamiento")
                return res
            }
            return base
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                val tok = peek()
                if (tok is LexToken.Op && tok.ch == '!') {
                    consume()
                    value = factorial(value)
                } else if (tok is LexToken.Op && tok.ch == '%') {
                    consume()
                    value /= 100.0
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val tok = peek() ?: throw MathEvalException("Error de sintaxis")
            return when (tok) {
                is LexToken.Num -> {
                    consume()
                    tok.value
                }
                is LexToken.Ident -> {
                    consume()
                    val arg = if (peek() is LexToken.LParen) {
                        consume()
                        val inner = parseExpression()
                        if (peek() is LexToken.RParen) consume()
                        inner
                    } else {
                        parseUnary()
                    }
                    evaluateFunction(tok.name, arg, angleUnit)
                }
                is LexToken.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() is LexToken.RParen) consume()
                    inner
                }
                else -> throw MathEvalException("Error de sintaxis")
            }
        }
    }
}

/**
 * Authentic BlackBerry PlayBook Expression-Line Calculator Engine.
 * Matches the real PlayBook LCD behavior shown in 02_calculadora_playbook.jpg ("(")
 * and 04_home_tarjeta_activa_calculadora.jpg ("Ans^(2)"), with chronological paper tape ("Cálculos anteriores").
 */
class PlayBookMathEngine {

    private var exprBuffer: String = ""
    private var lastResult: Double = 0.0
    private var hasLastAnswer: Boolean = false
    private var justEvaluated: Boolean = false
    private var nextTapeId: Long = 1L

    var state: CalculatorUiState = CalculatorUiState()
        private set

    fun setMode(mode: CalculatorMode): CalculatorUiState {
        state = state.copy(
            mode = mode,
            isSecondMode = if (mode != CalculatorMode.SCIENTIFIC) false else state.isSecondMode,
            isHyperbolicMode = if (mode != CalculatorMode.SCIENTIFIC) false else state.isHyperbolicMode
        )
        return state
    }

    fun loadPersistedTape(entries: List<TapeEntry>): CalculatorUiState {
        val maxId = entries.maxOfOrNull { it.id } ?: 0L
        nextTapeId = maxOf(nextTapeId, maxId + 1L)
        val latest = entries.lastOrNull()
        if (latest != null) {
            lastResult = latest.numericValue
            hasLastAnswer = true
        }
        state = state.copy(tape = entries.takeLast(50))
        return state
    }

    fun toggleAngleUnit(): CalculatorUiState {
        val next = if (state.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
        state = state.copy(angleUnit = next)
        return state
    }

    fun toggleSecondMode(): CalculatorUiState {
        state = state.copy(isSecondMode = !state.isSecondMode)
        return state
    }

    fun toggleHyperbolicMode(): CalculatorUiState {
        state = state.copy(isHyperbolicMode = !state.isHyperbolicMode)
        return state
    }

    fun toggleTape(): CalculatorUiState {
        state = state.copy(showTape = !state.showTape)
        return state
    }

    fun clearTape(): CalculatorUiState {
        state = state.copy(tape = emptyList())
        return state
    }

    fun recallFromTape(entry: TapeEntry): CalculatorUiState {
        clearErrorIfNeeded()
        val raw = formatRawNumber(entry.numericValue)
        if (justEvaluated || exprBuffer.isEmpty()) {
            exprBuffer = raw
            justEvaluated = false
        } else {
            val last = exprBuffer.last()
            exprBuffer = if (last in listOf('+', '-', '−', '×', '÷', '^', '(')) {
                exprBuffer + raw
            } else {
                raw
            }
        }
        return syncDisplay()
    }

    fun onDigit(digit: String): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = ""
            justEvaluated = false
        }
        if (exprBuffer.length >= 42) return state
        exprBuffer = when {
            exprBuffer == "0" -> digit
            exprBuffer.endsWith("Ans") -> "$exprBuffer×$digit"
            else -> exprBuffer + digit
        }
        return syncDisplay()
    }

    fun onDecimal(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "0."
            justEvaluated = false
            return syncDisplay()
        }
        val trailingNum = extractTrailingNumber(exprBuffer)
        if (trailingNum.contains('.')) return state
        exprBuffer = when {
            exprBuffer.isEmpty() -> "0."
            exprBuffer.last().isDigit() -> "$exprBuffer."
            exprBuffer.endsWith("Ans") || exprBuffer.endsWith(")") -> "$exprBuffer×0."
            else -> "${exprBuffer}0."
        }
        return syncDisplay()
    }

    fun onBinaryOperator(op: String): CalculatorUiState {
        clearErrorIfNeeded()
        val normalized = when (op) {
            "−" -> "-"
            "*" -> "×"
            "/" -> "÷"
            else -> op
        }
        if (justEvaluated) {
            exprBuffer = "Ans$normalized"
            justEvaluated = false
            return syncDisplay()
        }
        if (exprBuffer.isEmpty()) {
            exprBuffer = if (hasLastAnswer) "Ans$normalized" else "0$normalized"
            return syncDisplay()
        }
        val last = exprBuffer.last()
        if (last in listOf('+', '-', '×', '÷', '^')) {
            exprBuffer = exprBuffer.dropLast(1) + normalized
        } else if (last == '(' && normalized != "-") {
            return state
        } else {
            exprBuffer += normalized
        }
        return syncDisplay()
    }

    fun onToggleSign(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = if (hasLastAnswer) "-Ans" else "-"
            justEvaluated = false
            return syncDisplay()
        }
        if (exprBuffer.isEmpty()) {
            exprBuffer = "-"
            return syncDisplay()
        }
        if (exprBuffer.endsWith("(-")) {
            exprBuffer = exprBuffer.dropLast(2)
            return syncDisplay()
        }
        if (exprBuffer == "-") {
            exprBuffer = ""
            return syncDisplay()
        }
        val last = exprBuffer.last()
        if (last in listOf('+', '-', '×', '÷', '^', '(')) {
            exprBuffer += "(-"
            return syncDisplay()
        }
        // Toggle minus sign right before the trailing number token
        val numStart = findTrailingNumberStart(exprBuffer)
        if (numStart >= 0) {
            if (numStart >= 2 && exprBuffer.substring(numStart - 2, numStart) == "(-") {
                exprBuffer = exprBuffer.removeRange(numStart - 2, numStart)
            } else if (numStart == 1 && exprBuffer[0] == '-') {
                exprBuffer = exprBuffer.drop(1)
            } else if (numStart == 0) {
                exprBuffer = "-$exprBuffer"
            } else {
                exprBuffer = exprBuffer.substring(0, numStart) + "(-" + exprBuffer.substring(numStart)
            }
        } else {
            exprBuffer += "(-"
        }
        return syncDisplay()
    }

    fun onLeftParen(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "("
            justEvaluated = false
            return syncDisplay()
        }
        exprBuffer += "("
        return syncDisplay()
    }

    fun onRightParen(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) return state
        if (countOpenParens(exprBuffer) <= 0) return state
        exprBuffer += ")"
        return syncDisplay()
    }

    fun onSquare(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "Ans^(2)"
            justEvaluated = false
            return syncDisplay()
        }
        exprBuffer = when {
            exprBuffer.isEmpty() -> if (hasLastAnswer) "Ans^(2)" else "0^(2)"
            exprBuffer.last() in listOf('+', '-', '×', '÷', '^', '(') -> "${exprBuffer}Ans^(2)"
            else -> "${exprBuffer}^(2)"
        }
        return syncDisplay()
    }

    fun onSquareRoot(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "√(Ans)"
            justEvaluated = false
            return syncDisplay()
        }
        exprBuffer += "√("
        return syncDisplay()
    }

    fun onConstant(symbol: String, value: Double): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = symbol
            justEvaluated = false
            return syncDisplay()
        }
        exprBuffer += symbol
        return syncDisplay()
    }

    fun onExp(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "Ans×10^("
            justEvaluated = false
            return syncDisplay()
        }
        exprBuffer += if (exprBuffer.isEmpty()) "10^(" else "×10^("
        return syncDisplay()
    }

    fun onPercent(): CalculatorUiState {
        clearErrorIfNeeded()
        if (justEvaluated) {
            exprBuffer = "Ans%"
            justEvaluated = false
            return syncDisplay()
        }
        if (exprBuffer.isNotEmpty() && exprBuffer.last() !in listOf('+', '-', '×', '÷', '^', '(')) {
            exprBuffer += "%"
        }
        return syncDisplay()
    }

    fun onUnaryFunction(fnKey: String): CalculatorUiState {
        clearErrorIfNeeded()
        if (fnKey == "sq") return onSquare()
        if (fnKey == "sqrt") return onSquareRoot()

        val prefix = when (fnKey) {
            "cube" -> {
                exprBuffer = if (justEvaluated || exprBuffer.isEmpty()) "Ans^(3)" else "${exprBuffer}^(3)"
                justEvaluated = false
                return syncDisplay()
            }
            "inv" -> {
                exprBuffer = if (justEvaluated) "1/(Ans)" else "1/("
                justEvaluated = false
                return syncDisplay()
            }
            "fact" -> {
                exprBuffer = if (justEvaluated) "Ans!" else "${exprBuffer.ifEmpty { "0" }}!"
                justEvaluated = false
                return syncDisplay()
            }
            "exp" -> "e^("
            "pow10" -> "10^("
            "cbrt" -> "∛("
            else -> "$fnKey("
        }

        if (justEvaluated) {
            exprBuffer = "${prefix}Ans)"
            justEvaluated = false
        } else {
            exprBuffer += prefix
        }
        return syncDisplay()
    }

    fun onBackspace(): CalculatorUiState {
        if (state.isError) return onClearAll()
        if (justEvaluated) {
            exprBuffer = ""
            justEvaluated = false
            return syncDisplay()
        }
        if (exprBuffer.isEmpty()) return state
        exprBuffer = when {
            exprBuffer.endsWith("Ans") -> exprBuffer.dropLast(3)
            exprBuffer.endsWith("√(") -> exprBuffer.dropLast(2)
            else -> exprBuffer.dropLast(1)
        }
        return syncDisplay()
    }

    fun onClearAll(): CalculatorUiState {
        exprBuffer = ""
        justEvaluated = false
        state = state.copy(
            displayValue = "0",
            expressionLine = "",
            isError = false,
            errorMessage = null,
            openParenCount = 0
        )
        return state
    }

    fun onEquals(): CalculatorUiState {
        if (state.isError) return onClearAll()
        if (exprBuffer.isEmpty()) return state

        val openCount = countOpenParens(exprBuffer)
        val completedExpr = if (openCount > 0) exprBuffer + ")".repeat(openCount) else exprBuffer

        // Clean display expression for the paper tape (e.g. replace Ans with its numeric value if user started with Ans)
        val eval = SafeExpressionEvaluator.evaluate(completedExpr, state.angleUnit, lastResult)
        if (eval is EvalResult.Failure) {
            exprBuffer = ""
            justEvaluated = false
            state = state.copy(
                displayValue = eval.message,
                expressionLine = completedExpr,
                isError = true,
                errorMessage = eval.message,
                openParenCount = 0
            )
            return state
        }

        val result = (eval as EvalResult.Success).value
        val formattedResult = formatDisplayNumber(result)
        val tapeExpr = completedExpr.replace("Ans", formatRawNumber(lastResult))

        lastResult = result
        hasLastAnswer = true
        justEvaluated = true
        exprBuffer = ""

        val newEntry = TapeEntry(
            id = nextTapeId++,
            expression = tapeExpr,
            result = formattedResult,
            numericValue = result,
            angleUnit = state.angleUnit
        )
        val updatedTape = (state.tape + newEntry).takeLast(50)

        state = state.copy(
            displayValue = formattedResult,
            expressionLine = "$tapeExpr =",
            isError = false,
            errorMessage = null,
            tape = updatedTape,
            openParenCount = 0
        )
        return state
    }

    fun onMemoryClear(): CalculatorUiState {
        state = state.copy(memoryValue = 0.0, hasMemory = false)
        return state
    }

    fun onMemoryRecall(): CalculatorUiState {
        clearErrorIfNeeded()
        val memStr = formatRawNumber(state.memoryValue)
        if (justEvaluated || exprBuffer.isEmpty()) {
            exprBuffer = memStr
            justEvaluated = false
        } else {
            val last = exprBuffer.last()
            exprBuffer = if (last in listOf('+', '-', '×', '÷', '^', '(')) {
                exprBuffer + memStr
            } else {
                "$exprBuffer×$memStr"
            }
        }
        return syncDisplay()
    }

    fun onMemoryAdd(): CalculatorUiState {
        if (state.isError) return state
        val active = resolveCurrentValue() ?: return state
        val updated = state.memoryValue + active
        if (updated.isInfinite() || updated.isNaN()) return state
        state = state.copy(memoryValue = updated, hasMemory = true)
        return state
    }

    fun onMemorySubtract(): CalculatorUiState {
        if (state.isError) return state
        val active = resolveCurrentValue() ?: return state
        val updated = state.memoryValue - active
        if (updated.isInfinite() || updated.isNaN()) return state
        state = state.copy(memoryValue = updated, hasMemory = true)
        return state
    }

    private fun resolveCurrentValue(): Double? {
        if (justEvaluated || exprBuffer.isEmpty()) return lastResult
        val openCount = countOpenParens(exprBuffer)
        val closed = if (openCount > 0) exprBuffer + ")".repeat(openCount) else exprBuffer
        return (SafeExpressionEvaluator.evaluate(closed, state.angleUnit, lastResult) as? EvalResult.Success)?.value
    }

    private fun clearErrorIfNeeded() {
        if (state.isError) onClearAll()
    }

    private fun syncDisplay(): CalculatorUiState {
        state = state.copy(
            displayValue = if (exprBuffer.isEmpty()) "0" else exprBuffer,
            expressionLine = "",
            isError = false,
            errorMessage = null,
            openParenCount = countOpenParens(exprBuffer)
        )
        return state
    }

    private fun countOpenParens(text: String): Int {
        var depth = 0
        for (ch in text) {
            if (ch == '(') depth++
            else if (ch == ')' && depth > 0) depth--
        }
        return depth
    }

    private fun extractTrailingNumber(text: String): String {
        val start = findTrailingNumberStart(text)
        return if (start >= 0) text.substring(start) else ""
    }

    private fun findTrailingNumberStart(text: String): Int {
        if (text.isEmpty()) return -1
        var idx = text.lastIndex
        if (!text[idx].isDigit() && text[idx] != '.') return -1
        while (idx > 0 && (text[idx - 1].isDigit() || text[idx - 1] == '.')) {
            idx--
        }
        return idx
    }

    companion object {
        private val GROUPING_SYMBOLS = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }

        fun formatRawNumber(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            val clean = if (value == -0.0) 0.0 else value
            if (clean == 0.0) return "0"
            val absVal = abs(clean)
            if (absVal >= 1e12 || absVal < 1e-7) {
                val bd = BigDecimal.valueOf(clean).round(MathContext(10, RoundingMode.HALF_UP))
                return bd.toString().replace("E+", "E")
            }
            val bd = BigDecimal.valueOf(clean)
                .round(MathContext(12, RoundingMode.HALF_UP))
                .stripTrailingZeros()
            return bd.toPlainString()
        }

        fun formatDisplayNumber(value: Double): String {
            if (value.isNaN()) return "Error de dominio"
            if (value.isInfinite()) return "Desbordamiento"
            val clean = if (value == -0.0) 0.0 else value
            if (clean == 0.0) return "0"
            val absVal = abs(clean)
            if (absVal >= 1e12 || absVal < 1e-7) {
                val df = DecimalFormat("0.########E0", GROUPING_SYMBOLS)
                return df.format(clean)
            }
            val bd = BigDecimal.valueOf(clean)
                .round(MathContext(12, RoundingMode.HALF_UP))
                .stripTrailingZeros()
            val plain = bd.toPlainString()
            return formatGroupedNumericString(plain)
        }

        fun formatEditableInput(raw: String): String {
            if (raw.isEmpty()) return "0"
            if (raw.contains('E')) return raw
            val negative = raw.startsWith('-')
            val unsigned = if (negative) raw.drop(1) else raw
            val dotIdx = unsigned.indexOf('.')
            val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
            val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx) else ""
            val groupedInt = groupDigits(intPart.ifEmpty { "0" })
            return (if (negative) "-" else "") + groupedInt + fracPart
        }

        private fun formatGroupedNumericString(plain: String): String {
            val negative = plain.startsWith('-')
            val unsigned = if (negative) plain.drop(1) else plain
            val dotIdx = unsigned.indexOf('.')
            val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
            val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx) else ""
            val groupedInt = groupDigits(intPart)
            return (if (negative) "-" else "") + groupedInt + fracPart
        }

        private fun groupDigits(digits: String): String {
            if (digits.length <= 3) return digits
            val sb = StringBuilder(digits.length + digits.length / 3)
            var count = 0
            for (i in digits.length - 1 downTo 0) {
                if (count > 0 && count % 3 == 0) sb.append(',')
                sb.append(digits[i])
                count++
            }
            return sb.reverse().toString()
        }
    }
}

/**
 * SharedPreferences + org.json persistence for the PlayBook Calculator tape history.
 * Seeds initial entries matching 02_calculadora_playbook.jpg on first fresh run;
 * pressing "Borrar todo" saves an empty JSON array so cleared state persists cleanly.
 */
internal object PlayBookCalculatorStore {
    private const val PREFS_NAME = "pb_calc_prefs"
    private const val KEY_TAPE_JSON = "calc_tape_playbook_v2"

    private val defaultSeedTape = listOf(
        TapeEntry(
            id = 1L,
            expression = "69+10",
            result = "79",
            numericValue = 79.0,
            angleUnit = AngleUnit.DEG
        ),
        TapeEntry(
            id = 2L,
            expression = "32×5",
            result = "160",
            numericValue = 160.0,
            angleUnit = AngleUnit.DEG
        )
    )

    fun loadTape(context: Context): List<TapeEntry> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_TAPE_JSON)) {
            return@runCatching defaultSeedTape
        }
        val raw = prefs.getString(KEY_TAPE_JSON, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = ArrayList<TapeEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val angle = runCatching {
                AngleUnit.valueOf(obj.optString("angleUnit", AngleUnit.DEG.name))
            }.getOrDefault(AngleUnit.DEG)
            list.add(
                TapeEntry(
                    id = obj.optLong("id", i.toLong() + 1L),
                    expression = obj.optString("expression", ""),
                    result = obj.optString("result", "0"),
                    numericValue = obj.optDouble("numericValue", 0.0),
                    angleUnit = angle
                )
            )
        }
        list
    }.getOrDefault(defaultSeedTape)

    fun saveTape(context: Context, entries: List<TapeEntry>) {
        runCatching {
            val arr = JSONArray()
            entries.takeLast(50).forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("expression", entry.expression)
                        put("result", entry.result)
                        put("numericValue", entry.numericValue)
                        put("angleUnit", entry.angleUnit.name)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TAPE_JSON, arr.toString())
                .apply()
        }
    }
}
