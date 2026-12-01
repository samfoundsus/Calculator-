package com.example.tools

import com.example.data.settings.AngleUnit
import com.example.math.ExpressionFormatter
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class ComplexNumber(val re: Double, val im: Double) {

    val magnitude: Double
        get() = hypot(re, im)

    val angleRadians: Double
        get() = if (abs(re) < EPSILON && abs(im) < EPSILON) 0.0 else atan2(im, re)

    val angleDegrees: Double
        get() = Math.toDegrees(angleRadians)

    fun isFinite(): Boolean = re.isFinite() && im.isFinite()

    fun cleaned(): ComplexNumber = ComplexNumber(
        re = if (abs(re) < EPSILON) 0.0 else re,
        im = if (abs(im) < EPSILON) 0.0 else im
    )

    operator fun plus(other: ComplexNumber): ComplexNumber =
        ComplexNumber(re + other.re, im + other.im)

    operator fun minus(other: ComplexNumber): ComplexNumber =
        ComplexNumber(re - other.re, im - other.im)

    operator fun unaryMinus(): ComplexNumber = ComplexNumber(-re, -im)

    operator fun times(other: ComplexNumber): ComplexNumber =
        ComplexNumber(
            re = re * other.re - im * other.im,
            im = re * other.im + im * other.re
        )

    fun divOrNull(other: ComplexNumber): ComplexNumber? {
        val denom = other.re * other.re + other.im * other.im
        if (denom == 0.0 || !denom.isFinite()) return null
        return ComplexNumber(
            re = (re * other.re + im * other.im) / denom,
            im = (im * other.re - re * other.im) / denom
        )
    }

    /**
     * Principal complex square root:
     * √(-4) = 2i, √(i) = √2/2 + (√2/2)i.
     */
    fun sqrtPrincipal(): ComplexNumber {
        val r = magnitude
        if (r == 0.0) return ZERO
        val realPart = sqrt(((r + re) / 2.0).coerceAtLeast(0.0))
        val imagMag = sqrt(((r - re) / 2.0).coerceAtLeast(0.0))
        val imagPart = if (im < 0.0) -imagMag else imagMag
        return ComplexNumber(realPart, imagPart).cleaned()
    }

    /**
     * Complex power z^w = exp(w * ln(z)), with exact fast path for small integer exponents
     * and clean zero-base handling.
     */
    fun powOrNull(exponent: ComplexNumber): ComplexNumber? {
        val base = cleaned()
        val expClean = exponent.cleaned()

        // 0^w
        if (base.re == 0.0 && base.im == 0.0) {
            return when {
                expClean.re == 0.0 && expClean.im == 0.0 -> ONE
                expClean.re > 0.0 && expClean.im == 0.0 -> ZERO
                else -> null
            }
        }

        // Exact integer exponent fast path (avoids small floating trig drift on i^2, (1+i)^4, etc.)
        if (expClean.im == 0.0 && abs(expClean.re - expClean.re.roundToLong()) < 1e-12 && abs(expClean.re) <= 1000) {
            val n = expClean.re.roundToLong()
            if (n == 0L) return ONE
            val positive = abs(n)
            var result = ONE
            var factor = base
            var k = positive
            while (k > 0L) {
                if ((k and 1L) == 1L) result *= factor
                k = k shr 1
                if (k > 0L) factor *= factor
                if (!result.isFinite() || !factor.isFinite()) return null
            }
            val finalVal = if (n < 0L) ONE.divOrNull(result) else result
            return finalVal?.takeIf { it.isFinite() }?.cleaned()
        }

        // Real base > 0 and real exponent
        if (base.im == 0.0 && base.re > 0.0 && expClean.im == 0.0) {
            val value = base.re.pow(expClean.re)
            return if (value.isFinite()) ComplexNumber(value, 0.0).cleaned() else null
        }

        // General complex power: z^w = exp(w * (ln(r) + i*theta))
        val r = base.magnitude
        val theta = base.angleRadians
        val lnR = ln(r)
        val a = expClean.re * lnR - expClean.im * theta
        val b = expClean.re * theta + expClean.im * lnR
        val expA = exp(a)
        if (!expA.isFinite()) return null
        val res = ComplexNumber(expA * cos(b), expA * sin(b))
        return if (res.isFinite()) res.cleaned() else null
    }

    fun formatRectangular(precision: Int = 6): String {
        val c = cleaned()
        val hasRe = c.re != 0.0
        val hasIm = c.im != 0.0
        if (!hasRe && !hasIm) return "0"
        val reStr = formatComponent(c.re, precision)
        if (!hasIm) return reStr

        val absIm = abs(c.im)
        val isUnitIm = abs(absIm - 1.0) < 1e-10
        val imMagStr = if (isUnitIm) "i" else "${formatComponent(absIm, precision)}i"

        if (!hasRe) {
            return if (c.im < 0.0) "−$imMagStr" else imMagStr
        }
        val sign = if (c.im < 0.0) " − " else " + "
        return "$reStr$sign$imMagStr"
    }

    fun formatPolar(angleUnit: AngleUnit, precision: Int = 6): String {
        val c = cleaned()
        val r = formatComponent(c.magnitude, precision)
        val angleValue = if (angleUnit == AngleUnit.DEGREES) c.angleDegrees else c.angleRadians
        val cleanAngle = if (abs(angleValue) < EPSILON) 0.0 else angleValue
        val angleStr = formatComponent(cleanAngle, precision.coerceAtMost(4))
        val suffix = if (angleUnit == AngleUnit.DEGREES) "°" else " rad"
        return "$r ∠ $angleStr$suffix"
    }

    companion object {
        const val EPSILON = 1e-11
        val ZERO = ComplexNumber(0.0, 0.0)
        val ONE = ComplexNumber(1.0, 0.0)
        val I = ComplexNumber(0.0, 1.0)

        private fun formatComponent(value: Double, precision: Int): String {
            if (abs(value) < EPSILON) return "0"
            if (!value.isFinite()) return "∞"
            val bd = BigDecimal.valueOf(value)
                .setScale(precision.coerceIn(1, 10), RoundingMode.HALF_UP)
                .stripTrailingZeros()
            return ExpressionFormatter.formatForDisplay(bd, precision)
        }
    }
}

enum class ComplexErrorType {
    DIVIDE_BY_ZERO,
    SYNTAX_ERROR,
    OVERFLOW
}

sealed interface ComplexEvalResult {
    data class Success(val value: ComplexNumber) : ComplexEvalResult
    data object Incomplete : ComplexEvalResult
    data class Error(val type: ComplexErrorType) : ComplexEvalResult
}

object ComplexEngine {

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data object ImaginaryUnit : Token
        data object Pi : Token
        data object Euler : Token
        data class Op(val symbol: Char) : Token // +, -, *, /, ^
        data object Sqrt : Token
        data object LParen : Token
        data object RParen : Token
    }

    private class ComplexMathException(val type: ComplexErrorType) : RuntimeException()

    fun evaluate(rawExpression: String, isPreview: Boolean = false): ComplexEvalResult {
        val trimmed = rawExpression.trim()
        if (trimmed.isEmpty()) return ComplexEvalResult.Incomplete

        val normalized = if (isPreview) {
            autoCloseParens(stripTrailingOperators(trimmed))
        } else {
            autoCloseParens(trimmed)
        }
        if (normalized.isEmpty()) return ComplexEvalResult.Incomplete

        return try {
            val tokens = tokenize(normalized)
            if (tokens.isEmpty()) return ComplexEvalResult.Incomplete
            val expanded = insertImplicitMultiplication(tokens)
            val parser = Parser(expanded)
            val value = parser.parseExpression()
            if (parser.hasMore()) {
                return if (isPreview) ComplexEvalResult.Incomplete else ComplexEvalResult.Error(ComplexErrorType.SYNTAX_ERROR)
            }
            if (!value.isFinite()) {
                return ComplexEvalResult.Error(ComplexErrorType.OVERFLOW)
            }
            ComplexEvalResult.Success(value.cleaned())
        } catch (e: ComplexMathException) {
            if (isPreview && e.type == ComplexErrorType.SYNTAX_ERROR) {
                ComplexEvalResult.Incomplete
            } else {
                ComplexEvalResult.Error(e.type)
            }
        } catch (_: Exception) {
            if (isPreview) ComplexEvalResult.Incomplete else ComplexEvalResult.Error(ComplexErrorType.SYNTAX_ERROR)
        }
    }

    private fun stripTrailingOperators(expr: String): String {
        var s = expr.trimEnd()
        while (s.isNotEmpty() && s.last() in charArrayOf('+', '-', '−', '×', '*', '÷', '/', '^', '(', '√')) {
            s = s.dropLast(1).trimEnd()
        }
        return s
    }

    private fun autoCloseParens(expr: String): String {
        var open = 0
        for (c in expr) {
            when (c) {
                '(' -> open++
                ')' -> if (open > 0) open--
            }
        }
        return if (open > 0) expr + ")".repeat(open) else expr
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var idx = 0
        while (idx < input.length) {
            val ch = input[idx]
            when {
                ch.isWhitespace() || ch == ',' -> idx++
                ch.isDigit() || ch == '.' -> {
                    val start = idx
                    var hasDot = false
                    while (idx < input.length && (input[idx].isDigit() || (input[idx] == '.' && !hasDot))) {
                        if (input[idx] == '.') hasDot = true
                        idx++
                    }
                    val numStr = input.substring(start, idx)
                    if (numStr == ".") throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
                    val value = numStr.toDoubleOrNull()
                        ?: throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
                    tokens.add(Token.Number(value))
                }
                ch == 'i' || ch == 'I' -> {
                    tokens.add(Token.ImaginaryUnit)
                    idx++
                }
                ch == 'π' -> {
                    tokens.add(Token.Pi)
                    idx++
                }
                ch == 'e' -> {
                    tokens.add(Token.Euler)
                    idx++
                }
                ch == '√' -> {
                    tokens.add(Token.Sqrt)
                    idx++
                }
                ch == '+' -> {
                    tokens.add(Token.Op('+'))
                    idx++
                }
                ch == '-' || ch == '−' -> {
                    tokens.add(Token.Op('-'))
                    idx++
                }
                ch == '×' || ch == '*' -> {
                    tokens.add(Token.Op('*'))
                    idx++
                }
                ch == '÷' || ch == '/' -> {
                    tokens.add(Token.Op('/'))
                    idx++
                }
                ch == '^' -> {
                    tokens.add(Token.Op('^'))
                    idx++
                }
                ch == '(' -> {
                    tokens.add(Token.LParen)
                    idx++
                }
                ch == ')' -> {
                    tokens.add(Token.RParen)
                    idx++
                }
                else -> throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val out = mutableListOf<Token>()
        for (i in tokens.indices) {
            val curr = tokens[i]
            if (out.isNotEmpty()) {
                val prev = out.last()
                val prevCanMultiply = prev is Token.Number ||
                    prev is Token.ImaginaryUnit ||
                    prev is Token.Pi ||
                    prev is Token.Euler ||
                    prev is Token.RParen
                val currCanBeMultiplied = curr is Token.ImaginaryUnit ||
                    curr is Token.Pi ||
                    curr is Token.Euler ||
                    curr is Token.LParen ||
                    curr is Token.Sqrt ||
                    (curr is Token.Number && (prev is Token.ImaginaryUnit || prev is Token.RParen))
                if (prevCanMultiply && currCanBeMultiplied) {
                    out.add(Token.Op('*'))
                }
            }
            out.add(curr)
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): ComplexNumber {
            var left = parseTerm()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                    consume()
                    val right = parseTerm()
                    left = if (tok.symbol == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): ComplexNumber {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '*' || tok.symbol == '/')) {
                    consume()
                    val right = parseUnary()
                    left = if (tok.symbol == '*') {
                        left * right
                    } else {
                        left.divOrNull(right) ?: throw ComplexMathException(ComplexErrorType.DIVIDE_BY_ZERO)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): ComplexNumber {
            val tok = peek()
            return when {
                tok is Token.Op && tok.symbol == '+' -> {
                    consume()
                    parseUnary()
                }
                tok is Token.Op && tok.symbol == '-' -> {
                    consume()
                    -parseUnary()
                }
                tok is Token.Sqrt -> {
                    consume()
                    parsePower().sqrtPrincipal()
                }
                else -> parsePower()
            }
        }

        private fun parsePower(): ComplexNumber {
            val base = parsePrimary()
            val tok = peek()
            return if (tok is Token.Op && tok.symbol == '^') {
                consume()
                val exponent = parseUnary()
                base.powOrNull(exponent) ?: throw ComplexMathException(ComplexErrorType.OVERFLOW)
            } else {
                base
            }
        }

        private fun parsePrimary(): ComplexNumber {
            val tok = peek() ?: throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
            return when (tok) {
                is Token.Number -> {
                    consume()
                    ComplexNumber(tok.value, 0.0)
                }
                Token.ImaginaryUnit -> {
                    consume()
                    ComplexNumber.I
                }
                Token.Pi -> {
                    consume()
                    ComplexNumber(PI, 0.0)
                }
                Token.Euler -> {
                    consume()
                    ComplexNumber(kotlin.math.E, 0.0)
                }
                Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() != Token.RParen) {
                        throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
                    }
                    consume()
                    inner
                }
                Token.Sqrt -> {
                    consume()
                    parsePower().sqrtPrincipal()
                }
                else -> throw ComplexMathException(ComplexErrorType.SYNTAX_ERROR)
            }
        }
    }
}
