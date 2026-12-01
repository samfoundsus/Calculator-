package com.example.math

import com.example.data.settings.AngleUnit
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.acosh
import kotlin.math.asin
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atanh
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * High-precision BigDecimal expression parser and evaluator.
 *
 * Key guarantees:
 * - Zero IEEE-754 double rounding artifacts for decimal arithmetic (e.g., 0.1 + 0.2 == 0.3).
 * - Google Calculator percent semantics (200 + 10% == 220, 200 - 10% == 180, 200 × 10% == 20).
 * - Full scientific function set: Deg/Rad trig & inverse trig, hyperbolic & inverse hyperbolic,
 *   log, ln, arbitrary-base logₓ, e, π, Ans, ^, ⁿ√, √, !, |x|, nPr, nCr, mod, EXP, floor, ceil.
 * - API 26+ safe (does not call BigDecimal.sqrt which requires API 33+).
 */
object CalculatorEngine {

    private val INTERNAL_MC = MathContext(34, RoundingMode.HALF_UP)
    private val TRANSCENDENTAL_MC = MathContext(15, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")
    private val HALF = BigDecimal("0.5")
    private val BIG_PI = BigDecimal("3.141592653589793238462643383279503")
    private val BIG_E = BigDecimal("2.718281828459045235360287471352662")
    private val MAX_ABS_VALUE = BigDecimal("1E300")
    private const val MAX_FACTORIAL_INT = 170
    private const val MAX_COMBINATORICS_N = 10_000

    private class MathException(
        val errorType: MathErrorType,
        val domainDetail: DomainErrorDetail? = null
    ) : RuntimeException()

    private sealed interface Token {
        data class NumberToken(val value: BigDecimal) : Token
        data class FunctionToken(val name: String) : Token
        data class ConstantToken(val symbol: String) : Token
        data object Plus : Token
        data object Minus : Token
        data object Multiply : Token
        data object Divide : Token
        data object Mod : Token
        data object Npr : Token
        data object Ncr : Token
        data object Power : Token
        data object NthRoot : Token
        data object Percent : Token
        data object Factorial : Token
        data object Sqrt : Token
        data object LeftParen : Token
        data object RightParen : Token
        data object Comma : Token
    }

    private data class TermValue(
        val value: BigDecimal,
        val isAdditivePercent: Boolean = false
    )

    private val MULTI_ARG_FUNCTIONS = setOf("logₓ", "logBase", "root", "nPr", "nCr", "log")

    /**
     * Evaluates an expression string.
     *
     * @param expression The raw expression string.
     * @param angleUnit Current angle mode (Degrees or Radians).
     * @param decimalPrecision Number of decimal places for display formatting (2..15).
     * @param isPreview When true, incomplete trailing operators/exponents/arguments return
     *                  [EvaluationResult.Incomplete] instead of an error.
     * @param lastAnswer The previous evaluated result used when the expression references `Ans`.
     */
    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        decimalPrecision: Int = 10,
        isPreview: Boolean = false,
        lastAnswer: BigDecimal = BigDecimal.ZERO
    ): EvaluationResult {
        val cleaned = normalizeInput(expression)
        if (cleaned.isEmpty()) return EvaluationResult.Empty

        return try {
            val tokens = tokenize(cleaned, isPreview) ?: return EvaluationResult.Incomplete
            if (tokens.isEmpty()) return EvaluationResult.Empty

            val normalizedTokens = if (isPreview) {
                preparePreviewTokens(tokens) ?: return EvaluationResult.Incomplete
            } else {
                autoCloseParentheses(tokens)
            }

            if (normalizedTokens.isEmpty()) return EvaluationResult.Incomplete

            val parser = Parser(normalizedTokens, angleUnit, lastAnswer, isPreview)
            val result = parser.parseExpression()

            if (!parser.isAtEnd()) {
                throw MathException(MathErrorType.SYNTAX_ERROR)
            }

            checkBounds(result)
            val finalValue = cleanResult(result)

            EvaluationResult.Success(
                value = finalValue,
                displayFormatted = ExpressionFormatter.formatForDisplay(finalValue, decimalPrecision),
                copyFormatted = ExpressionFormatter.formatForCopy(finalValue, decimalPrecision),
                expressionReady = ExpressionFormatter.formatForExpression(finalValue, decimalPrecision)
            )
        } catch (e: MathException) {
            if (isPreview && e.errorType == MathErrorType.SYNTAX_ERROR) {
                EvaluationResult.Incomplete
            } else {
                EvaluationResult.Error(e.errorType, e.domainDetail)
            }
        } catch (_: ArithmeticException) {
            EvaluationResult.Error(MathErrorType.OVERFLOW)
        } catch (_: NumberFormatException) {
            if (isPreview) EvaluationResult.Incomplete
            else EvaluationResult.Error(MathErrorType.SYNTAX_ERROR)
        }
    }

    /**
     * Checks whether the expression contains any operator, function, scientific exponent, or
     * constant that makes showing a live preview helpful.
     */
    fun shouldShowLivePreview(expression: String): Boolean {
        val cleaned = expression.trim()
        if (cleaned.isEmpty()) return false
        val stripped = ExpressionFormatter.stripThousandsCommas(cleaned)
        val plainNumberRegex = Regex("^[−-]?\\d*(\\.\\d*)?$")
        return !plainNumberRegex.matches(stripped)
    }

    /**
     * Distinguishes thousands-grouping commas from function argument separators:
     * - ", " (comma + space) is always converted to ';' (unambiguous argument separator).
     * - Commas inside multi-argument functions like logₓ(2,8) are preserved as ','.
     * - Commas outside multi-argument functions (e.g. 1,234+5,678) are stripped as thousands separators.
     */
    private fun normalizeInput(expression: String): String {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return ""

        // First mark explicit ", " separators as ';' before removing spaces
        val withExplicitSep = trimmed.replace(", ", ";")
        val noSpaces = withExplicitSep.replace(" ", "")

        if (!noSpaces.contains(',')) return noSpaces

        // Keep ',' only when inside a multi-arg function call; strip thousands commas elsewhere
        val sb = StringBuilder(noSpaces.length)
        val parenStack = ArrayDeque<Boolean>() // true if this '(' belongs to a multi-arg function
        var i = 0
        while (i < noSpaces.length) {
            val ch = noSpaces[i]
            if (ch == '(') {
                val prefix = noSpaces.substring(0, i)
                val isMultiArg = MULTI_ARG_FUNCTIONS.any { fn -> prefix.endsWith(fn) }
                parenStack.addLast(isMultiArg)
                sb.append(ch)
                i++
            } else if (ch == ')') {
                if (parenStack.isNotEmpty()) parenStack.removeLast()
                sb.append(ch)
                i++
            } else if (ch == ',') {
                if (parenStack.lastOrNull() == true) {
                    sb.append(',')
                }
                i++
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun tokenize(input: String, isPreview: Boolean): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotCount = 0
                    while (i < n && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') dotCount++
                        i++
                    }
                    if (dotCount > 1) throw MathException(MathErrorType.SYNTAX_ERROR)
                    var numStr = input.substring(start, i)
                    if (numStr == ".") throw MathException(MathErrorType.SYNTAX_ERROR)

                    // Optional scientific notation exponent part (e.g. 1.5E12 or 1.5E−4)
                    if (i < n && input[i] == 'E') {
                        val expStart = i
                        i++
                        if (i < n && (input[i] == '+' || input[i] == '-' || input[i] == '−')) {
                            i++
                        }
                        val digitStart = i
                        while (i < n && input[i].isDigit()) {
                            i++
                        }
                        if (i > digitStart) {
                            val expPart = input.substring(expStart, i).replace('−', '-')
                            numStr += expPart
                        } else if (isPreview && i == n) {
                            // User is halfway through typing "2.5E" or "2.5E−"
                            return null
                        } else {
                            throw MathException(MathErrorType.SYNTAX_ERROR)
                        }
                    }

                    val bd = BigDecimal(numStr)
                    tokens.add(Token.NumberToken(bd))
                }
                ch == '+' -> {
                    tokens.add(Token.Plus)
                    i++
                }
                ch == '-' || ch == '−' -> {
                    tokens.add(Token.Minus)
                    i++
                }
                ch == '*' || ch == '×' -> {
                    tokens.add(Token.Multiply)
                    i++
                }
                ch == '/' || ch == '÷' -> {
                    tokens.add(Token.Divide)
                    i++
                }
                ch == '^' -> {
                    tokens.add(Token.Power)
                    i++
                }
                ch == '%' -> {
                    tokens.add(Token.Percent)
                    i++
                }
                ch == '!' -> {
                    tokens.add(Token.Factorial)
                    i++
                }
                input.startsWith("ⁿ√", startIndex = i) -> {
                    tokens.add(Token.NthRoot)
                    i += 2
                }
                ch == '√' -> {
                    tokens.add(Token.Sqrt)
                    i++
                }
                ch == 'π' -> {
                    tokens.add(Token.ConstantToken("π"))
                    i++
                }
                ch == '(' -> {
                    tokens.add(Token.LeftParen)
                    i++
                }
                ch == ')' -> {
                    tokens.add(Token.RightParen)
                    i++
                }
                ch == ',' || ch == ';' -> {
                    tokens.add(Token.Comma)
                    i++
                }
                ch.isLetter() -> {
                    val matched = matchIdentifier(input, i)
                        ?: throw MathException(MathErrorType.SYNTAX_ERROR)
                    when (matched) {
                        "e" -> tokens.add(Token.ConstantToken("e"))
                        "pi" -> tokens.add(Token.ConstantToken("π"))
                        "Ans", "ans" -> tokens.add(Token.ConstantToken("Ans"))
                        "mod" -> tokens.add(Token.Mod)
                        "nPr" -> {
                            // Support both infix "5 nPr 2" and function form "nPr(5, 2)"
                            if (i + matched.length < n && input[i + matched.length] == '(') {
                                tokens.add(Token.FunctionToken("nPr"))
                            } else {
                                tokens.add(Token.Npr)
                            }
                        }
                        "nCr" -> {
                            if (i + matched.length < n && input[i + matched.length] == '(') {
                                tokens.add(Token.FunctionToken("nCr"))
                            } else {
                                tokens.add(Token.Ncr)
                            }
                        }
                        else -> tokens.add(Token.FunctionToken(matched))
                    }
                    i += matched.length
                }
                else -> throw MathException(MathErrorType.SYNTAX_ERROR)
            }
        }
        return tokens
    }

    private fun matchIdentifier(input: String, index: Int): String? {
        // Ordered strictly longest-first so e.g. "sinh⁻¹" matches before "sinh" or "sin"
        val candidates = listOf(
            "sinh⁻¹", "cosh⁻¹", "tanh⁻¹",
            "logBase",
            "sin⁻¹", "cos⁻¹", "tan⁻¹",
            "asinh", "acosh", "atanh",
            "floor",
            "sinh", "cosh", "tanh",
            "asin", "acos", "atan",
            "ceil", "root", "logₓ",
            "sin", "cos", "tan",
            "abs", "mod", "nPr", "nCr",
            "Ans", "ans",
            "log", "ln", "pi", "e"
        )
        for (candidate in candidates) {
            if (input.startsWith(candidate, startIndex = index)) {
                return candidate
            }
        }
        return null
    }

    private fun preparePreviewTokens(tokens: List<Token>): List<Token>? {
        val trimmed = tokens.toMutableList()
        while (trimmed.isNotEmpty()) {
            val last = trimmed.last()
            val isTrailingIncomplete = last is Token.Plus ||
                last is Token.Minus ||
                last is Token.Multiply ||
                last is Token.Divide ||
                last is Token.Mod ||
                last is Token.Npr ||
                last is Token.Ncr ||
                last is Token.Power ||
                last is Token.NthRoot ||
                last is Token.Sqrt ||
                last is Token.FunctionToken ||
                last is Token.LeftParen ||
                last is Token.Comma
            if (isTrailingIncomplete) {
                trimmed.removeAt(trimmed.lastIndex)
            } else {
                break
            }
        }
        if (trimmed.isEmpty()) return null
        return autoCloseParentheses(trimmed)
    }

    private fun autoCloseParentheses(tokens: List<Token>): List<Token> {
        var openCount = 0
        for (t in tokens) {
            when (t) {
                is Token.LeftParen -> openCount++
                is Token.RightParen -> openCount--
                else -> Unit
            }
        }
        if (openCount <= 0) return tokens
        val closed = tokens.toMutableList()
        repeat(openCount) { closed.add(Token.RightParen) }
        return closed
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
        private val lastAnswer: BigDecimal,
        private val isPreview: Boolean
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token {
            if (pos >= tokens.size) throw MathException(MathErrorType.SYNTAX_ERROR)
            return tokens[pos++]
        }

        // Expression := Term ( ('+' | '-') Term )*
        // Applies Google Calculator percentage semantics when right-hand term is a pure percent.
        fun parseExpression(): BigDecimal {
            var left = parseTerm().value
            while (!isAtEnd()) {
                when (peek()) {
                    is Token.Plus -> {
                        consume()
                        val right = parseTerm()
                        left = if (right.isAdditivePercent) {
                            left.add(left.multiply(right.value, INTERNAL_MC), INTERNAL_MC)
                        } else {
                            left.add(right.value, INTERNAL_MC)
                        }
                        checkBounds(left)
                    }
                    is Token.Minus -> {
                        consume()
                        val right = parseTerm()
                        left = if (right.isAdditivePercent) {
                            left.subtract(left.multiply(right.value, INTERNAL_MC), INTERNAL_MC)
                        } else {
                            left.subtract(right.value, INTERNAL_MC)
                        }
                        checkBounds(left)
                    }
                    else -> break
                }
            }
            return left
        }

        // Term := Combinatorics ( ('*' | '/' | 'mod' | implicit-mul) Combinatorics )*
        private fun parseTerm(): TermValue {
            val first = parseCombinatorics()
            var result = first.value
            var hasMultiplicativeOps = false

            while (!isAtEnd()) {
                when (peek()) {
                    is Token.Multiply -> {
                        consume()
                        hasMultiplicativeOps = true
                        val right = parseCombinatorics().value
                        result = result.multiply(right, INTERNAL_MC)
                        checkBounds(result)
                    }
                    is Token.Divide -> {
                        consume()
                        hasMultiplicativeOps = true
                        val right = parseCombinatorics().value
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw MathException(MathErrorType.DIVIDE_BY_ZERO)
                        }
                        result = result.divide(right, INTERNAL_MC)
                        checkBounds(result)
                    }
                    is Token.Mod -> {
                        consume()
                        hasMultiplicativeOps = true
                        val right = parseCombinatorics().value
                        result = bigDecimalMod(result, right)
                        checkBounds(result)
                    }
                    else -> {
                        if (canStartImplicitMultiplication(peek())) {
                            hasMultiplicativeOps = true
                            val right = parseCombinatorics().value
                            result = result.multiply(right, INTERNAL_MC)
                            checkBounds(result)
                        } else {
                            break
                        }
                    }
                }
            }

            return TermValue(
                value = result,
                isAdditivePercent = !hasMultiplicativeOps && first.isAdditivePercent
            )
        }

        // Combinatorics := Power ( ('nPr' | 'nCr') Power )*
        private fun parseCombinatorics(): TermValue {
            val first = parsePower()
            var result = first.value
            var hasCombinatoricsOp = false

            while (!isAtEnd()) {
                when (peek()) {
                    is Token.Npr -> {
                        consume()
                        hasCombinatoricsOp = true
                        val r = parsePower().value
                        result = evalNpr(result, r)
                        checkBounds(result)
                    }
                    is Token.Ncr -> {
                        consume()
                        hasCombinatoricsOp = true
                        val r = parsePower().value
                        result = evalNcr(result, r)
                        checkBounds(result)
                    }
                    else -> break
                }
            }

            return TermValue(
                value = result,
                isAdditivePercent = !hasCombinatoricsOp && first.isAdditivePercent
            )
        }

        private fun canStartImplicitMultiplication(token: Token?): Boolean {
            return token is Token.LeftParen ||
                token is Token.ConstantToken ||
                token is Token.FunctionToken ||
                token is Token.Sqrt ||
                token is Token.NumberToken
        }

        // Power := Unary ( ('^' | 'ⁿ√') Power )?
        // Unary minus binds looser than ^ on base (e.g. -2^2 = -4, 2^-3 = 0.125).
        private fun parsePower(): TermValue {
            var unarySign = 1
            var hasUnary = false
            while (peek() is Token.Plus || peek() is Token.Minus) {
                hasUnary = true
                if (consume() is Token.Minus) unarySign = -unarySign
            }

            val base = parsePostfix()
            val value: BigDecimal
            val isAdditivePercent: Boolean

            when (peek()) {
                is Token.Power -> {
                    consume()
                    val exponent = parsePower().value
                    value = bigDecimalPow(base.value, exponent)
                    isAdditivePercent = false
                }
                is Token.NthRoot -> {
                    consume()
                    val radicand = parsePower().value
                    value = evalNthRoot(base.value, radicand)
                    isAdditivePercent = false
                }
                else -> {
                    value = base.value
                    isAdditivePercent = base.isAdditivePercent && !hasUnary
                }
            }

            val signedValue = if (unarySign < 0) value.negate() else value
            return TermValue(value = signedValue, isAdditivePercent = isAdditivePercent)
        }

        // Postfix := Primary ('%' | '!')*
        private fun parsePostfix(): TermValue {
            var current = parsePrimary()
            var endedWithPercent = false

            while (!isAtEnd()) {
                when (peek()) {
                    is Token.Percent -> {
                        consume()
                        current = current.divide(HUNDRED, INTERNAL_MC)
                        endedWithPercent = true
                    }
                    is Token.Factorial -> {
                        consume()
                        current = bigDecimalFactorial(current)
                        endedWithPercent = false
                    }
                    else -> break
                }
            }

            return TermValue(value = current, isAdditivePercent = endedWithPercent)
        }

        // Primary := Number | Constant | '(' Expr ')' | '√' Power | Function ('(' Args ')' | Power)
        private fun parsePrimary(): BigDecimal {
            val token = peek() ?: throw MathException(MathErrorType.SYNTAX_ERROR)
            return when (token) {
                is Token.NumberToken -> {
                    consume()
                    token.value
                }
                is Token.ConstantToken -> {
                    consume()
                    when (token.symbol) {
                        "π" -> BIG_PI
                        "e" -> BIG_E
                        "Ans" -> lastAnswer
                        else -> throw MathException(MathErrorType.SYNTAX_ERROR)
                    }
                }
                is Token.LeftParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() is Token.RightParen) {
                        consume()
                    } else {
                        throw MathException(MathErrorType.SYNTAX_ERROR)
                    }
                    inner
                }
                is Token.Sqrt -> {
                    consume()
                    val operand = if (peek() is Token.LeftParen) {
                        parsePrimary()
                    } else {
                        parsePower().value
                    }
                    bigDecimalSqrt(operand)
                }
                is Token.FunctionToken -> {
                    consume()
                    val args = mutableListOf<BigDecimal>()
                    if (peek() is Token.LeftParen) {
                        consume()
                        args.add(parseExpression())
                        while (peek() is Token.Comma) {
                            consume()
                            args.add(parseExpression())
                        }
                        if (peek() is Token.RightParen) {
                            consume()
                        } else {
                            throw MathException(MathErrorType.SYNTAX_ERROR)
                        }
                    } else {
                        args.add(parsePower().value)
                    }
                    evaluateFunction(token.name, args, angleUnit, isPreview)
                }
                else -> throw MathException(MathErrorType.SYNTAX_ERROR)
            }
        }
    }

    private fun evaluateFunction(
        name: String,
        args: List<BigDecimal>,
        angleUnit: AngleUnit,
        isPreview: Boolean
    ): BigDecimal {
        // Two-argument functions
        when (name) {
            "logₓ", "logBase" -> {
                if (args.size != 2) {
                    throw MathException(MathErrorType.SYNTAX_ERROR)
                }
                return evalLogBase(base = args[0], value = args[1])
            }
            "root" -> {
                if (args.size != 2) {
                    throw MathException(MathErrorType.SYNTAX_ERROR)
                }
                return evalNthRoot(n = args[0], radicand = args[1])
            }
            "nPr" -> {
                if (args.size != 2) {
                    throw MathException(MathErrorType.SYNTAX_ERROR)
                }
                return evalNpr(args[0], args[1])
            }
            "nCr" -> {
                if (args.size != 2) {
                    throw MathException(MathErrorType.SYNTAX_ERROR)
                }
                return evalNcr(args[0], args[1])
            }
            "log" -> {
                return when (args.size) {
                    1 -> evalLog10(args[0])
                    2 -> evalLogBase(base = args[0], value = args[1])
                    else -> throw MathException(MathErrorType.SYNTAX_ERROR)
                }
            }
        }

        if (args.size != 1) throw MathException(MathErrorType.SYNTAX_ERROR)
        val arg = args[0]

        return when (name) {
            "sin" -> evalSin(arg, angleUnit)
            "cos" -> evalCos(arg, angleUnit)
            "tan" -> evalTan(arg, angleUnit)
            "sin⁻¹", "asin" -> evalAsin(arg, angleUnit)
            "cos⁻¹", "acos" -> evalAcos(arg, angleUnit)
            "tan⁻¹", "atan" -> evalAtan(arg, angleUnit)
            "sinh" -> evalSinh(arg)
            "cosh" -> evalCosh(arg)
            "tanh" -> evalTanh(arg)
            "sinh⁻¹", "asinh" -> evalAsinh(arg)
            "cosh⁻¹", "acosh" -> evalAcosh(arg)
            "tanh⁻¹", "atanh" -> evalAtanh(arg)
            "ln" -> evalLn(arg)
            "abs" -> arg.abs()
            "floor" -> arg.setScale(0, RoundingMode.FLOOR)
            "ceil" -> arg.setScale(0, RoundingMode.CEILING)
            else -> throw MathException(MathErrorType.SYNTAX_ERROR)
        }
    }

    private fun evalSin(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        if (angleUnit == AngleUnit.DEGREES) {
            val mod = normalizeDegrees(arg)
            if (isNearInt(mod, 0) || isNearInt(mod, 180) || isNearInt(mod, 360)) return BigDecimal.ZERO
            if (isNearInt(mod, 90)) return BigDecimal.ONE
            if (isNearInt(mod, 270)) return BigDecimal.ONE.negate()
            if (isNearInt(mod, 30) || isNearInt(mod, 150)) return HALF
            if (isNearInt(mod, 210) || isNearInt(mod, 330)) return HALF.negate()
            val rad = mod * PI / 180.0
            return fromDouble(sin(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        } else {
            val rad = arg.toDouble()
            if (!rad.isFinite()) throw MathException(MathErrorType.OVERFLOW)
            return fromDouble(sin(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        }
    }

    private fun evalCos(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        if (angleUnit == AngleUnit.DEGREES) {
            val mod = normalizeDegrees(arg)
            if (isNearInt(mod, 90) || isNearInt(mod, 270)) return BigDecimal.ZERO
            if (isNearInt(mod, 0) || isNearInt(mod, 360)) return BigDecimal.ONE
            if (isNearInt(mod, 180)) return BigDecimal.ONE.negate()
            if (isNearInt(mod, 60) || isNearInt(mod, 300)) return HALF
            if (isNearInt(mod, 120) || isNearInt(mod, 240)) return HALF.negate()
            val rad = mod * PI / 180.0
            return fromDouble(cos(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        } else {
            val rad = arg.toDouble()
            if (!rad.isFinite()) throw MathException(MathErrorType.OVERFLOW)
            return fromDouble(cos(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        }
    }

    private fun evalTan(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        if (angleUnit == AngleUnit.DEGREES) {
            val mod = normalizeDegrees(arg)
            if (isNearInt(mod, 90) || isNearInt(mod, 270)) {
                throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.TAN_UNDEFINED)
            }
            if (isNearInt(mod, 0) || isNearInt(mod, 180) || isNearInt(mod, 360)) return BigDecimal.ZERO
            if (isNearInt(mod, 45) || isNearInt(mod, 225)) return BigDecimal.ONE
            if (isNearInt(mod, 135) || isNearInt(mod, 315)) return BigDecimal.ONE.negate()
            val rad = mod * PI / 180.0
            return fromDouble(tan(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        } else {
            val rad = arg.toDouble()
            if (!rad.isFinite()) throw MathException(MathErrorType.OVERFLOW)
            if (abs(cos(rad)) < 1e-15) {
                throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.TAN_UNDEFINED)
            }
            return fromDouble(tan(rad), snapTinyNearZero = true, inputMagnitude = abs(rad))
        }
    }

    private fun evalAsin(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        if (arg.compareTo(BigDecimal.ONE) > 0 || arg.compareTo(BigDecimal.ONE.negate()) < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.INVERSE_TRIG_RANGE)
        }
        val rad = asin(arg.toDouble())
        val out = if (angleUnit == AngleUnit.DEGREES) rad * 180.0 / PI else rad
        return fromDouble(out)
    }

    private fun evalAcos(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        if (arg.compareTo(BigDecimal.ONE) > 0 || arg.compareTo(BigDecimal.ONE.negate()) < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.INVERSE_TRIG_RANGE)
        }
        val rad = acos(arg.toDouble())
        val out = if (angleUnit == AngleUnit.DEGREES) rad * 180.0 / PI else rad
        return fromDouble(out)
    }

    private fun evalAtan(arg: BigDecimal, angleUnit: AngleUnit): BigDecimal {
        val rad = atan(arg.toDouble())
        val out = if (angleUnit == AngleUnit.DEGREES) rad * 180.0 / PI else rad
        return fromDouble(out)
    }

    private fun evalSinh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        val d = arg.toDouble()
        if (!d.isFinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(sinh(d))
    }

    private fun evalCosh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
        val d = arg.toDouble()
        if (!d.isFinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(cosh(d))
    }

    private fun evalTanh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        val d = arg.toDouble()
        if (d.isNaN()) throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.GENERIC)
        return fromDouble(tanh(d))
    }

    private fun evalAsinh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        val d = arg.toDouble()
        if (!d.isFinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(asinh(d))
    }

    private fun evalAcosh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ONE) < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.ACOSH_RANGE)
        }
        if (arg.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        val d = arg.toDouble()
        if (!d.isFinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(acosh(d))
    }

    private fun evalAtanh(arg: BigDecimal): BigDecimal {
        if (arg.compareTo(BigDecimal.ONE) >= 0 || arg.compareTo(BigDecimal.ONE.negate()) <= 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.ATANH_RANGE)
        }
        if (arg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        return fromDouble(atanh(arg.toDouble()))
    }

    private fun evalLog10(arg: BigDecimal): BigDecimal {
        if (arg.signum() <= 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        val stripped = arg.stripTrailingZeros()
        if (stripped.unscaledValue() == BigDecimal.ONE.unscaledValue()) {
            return BigDecimal(-stripped.scale())
        }
        val d = arg.toDouble()
        if (d <= 0.0 || !d.isFinite()) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        return fromDouble(log10(d))
    }

    private fun evalLn(arg: BigDecimal): BigDecimal {
        if (arg.signum() <= 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        if (arg.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        if (arg.subtract(BIG_E).abs() < BigDecimal("1E-25")) return BigDecimal.ONE
        val d = arg.toDouble()
        if (d <= 0.0 || !d.isFinite()) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        return fromDouble(ln(d))
    }

    private fun evalLogBase(base: BigDecimal, value: BigDecimal): BigDecimal {
        if (base.signum() <= 0 || base.compareTo(BigDecimal.ONE) == 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_INVALID_BASE)
        }
        if (value.signum() <= 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        if (value.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        if (value.compareTo(base) == 0) return BigDecimal.ONE
        val baseDouble = base.toDouble()
        val valDouble = value.toDouble()
        if (!baseDouble.isFinite() || !valDouble.isFinite() || baseDouble <= 0.0 || valDouble <= 0.0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.LOG_NON_POSITIVE)
        }
        val result = ln(valDouble) / ln(baseDouble)
        return fromDouble(result)
    }

    private fun evalNthRoot(n: BigDecimal, radicand: BigDecimal): BigDecimal {
        if (n.compareTo(BigDecimal.ZERO) == 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.ZERO_ROOT)
        }
        if (radicand.compareTo(BigDecimal.ZERO) == 0) {
            if (n.signum() < 0) throw MathException(MathErrorType.DIVIDE_BY_ZERO)
            return BigDecimal.ZERO
        }
        if (n.compareTo(BigDecimal("2")) == 0) {
            return bigDecimalSqrt(radicand)
        }
        if (n.compareTo(BigDecimal.ONE) == 0) {
            return radicand
        }

        if (radicand.signum() < 0) {
            val strippedN = n.stripTrailingZeros()
            val isOddInteger = if (strippedN.scale() <= 0) {
                try {
                    strippedN.toBigIntegerExact().mod(BigInteger.TWO) != BigInteger.ZERO
                } catch (_: ArithmeticException) {
                    false
                }
            } else {
                false
            }
            if (!isOddInteger) {
                throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.NEGATIVE_ROOT)
            }
            val positiveRoot = evalNthRoot(n, radicand.abs())
            return positiveRoot.negate()
        }

        val exponent = BigDecimal.ONE.divide(n, INTERNAL_MC)
        val res = radicand.toDouble().pow(exponent.toDouble())
        if (res.isNaN()) throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.NEGATIVE_ROOT)
        if (res.isInfinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(res)
    }

    private fun evalNpr(nBd: BigDecimal, rBd: BigDecimal): BigDecimal {
        val (n, r) = validateCombinatoricsArgs(nBd, rBd)
        var acc = BigDecimal.ONE
        for (k in (n - r + 1)..n) {
            acc = acc.multiply(BigDecimal(k), INTERNAL_MC)
            checkBounds(acc)
        }
        return acc
    }

    private fun evalNcr(nBd: BigDecimal, rBd: BigDecimal): BigDecimal {
        val (n, r) = validateCombinatoricsArgs(nBd, rBd)
        val k = minOf(r, n - r)
        var acc = BigInteger.ONE
        for (i in 1..k) {
            acc = acc.multiply(BigInteger.valueOf((n - k + i).toLong()))
                .divide(BigInteger.valueOf(i.toLong()))
        }
        val result = BigDecimal(acc)
        checkBounds(result)
        return result
    }

    private fun validateCombinatoricsArgs(nBd: BigDecimal, rBd: BigDecimal): Pair<Int, Int> {
        if (nBd.signum() < 0 || rBd.signum() < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.COMBINATORICS_DOMAIN)
        }
        val strippedN = nBd.stripTrailingZeros()
        val strippedR = rBd.stripTrailingZeros()
        if (strippedN.scale() > 0 || strippedR.scale() > 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.COMBINATORICS_DOMAIN)
        }
        val n = try {
            strippedN.intValueExact()
        } catch (_: ArithmeticException) {
            throw MathException(MathErrorType.OVERFLOW)
        }
        val r = try {
            strippedR.intValueExact()
        } catch (_: ArithmeticException) {
            throw MathException(MathErrorType.OVERFLOW)
        }
        if (r > n) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.COMBINATORICS_DOMAIN)
        }
        if (n > MAX_COMBINATORICS_N) {
            throw MathException(MathErrorType.OVERFLOW)
        }
        return n to r
    }

    private fun bigDecimalMod(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.compareTo(BigDecimal.ZERO) == 0) {
            throw MathException(MathErrorType.DIVIDE_BY_ZERO)
        }
        val quotient = a.divide(b, INTERNAL_MC).setScale(0, RoundingMode.FLOOR)
        return a.subtract(b.multiply(quotient, INTERNAL_MC), INTERNAL_MC)
    }

    /**
     * Exact BigDecimal Newton-Raphson square root compatible with minSdk 26 (Java 8).
     */
    private fun bigDecimalSqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.NEGATIVE_ROOT)
        }
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE

        val initialDouble = sqrt(x.toDouble())
        var guess = if (initialDouble.isFinite() && initialDouble > 0.0) {
            BigDecimal(initialDouble.toString(), INTERNAL_MC)
        } else {
            val exponent = (x.precision() - x.scale() - 1) / 2
            BigDecimal.ONE.movePointRight(exponent)
        }

        val two = BigDecimal("2")
        val tolerance = BigDecimal.ONE.movePointLeft(32)
        repeat(40) {
            val next = guess.add(x.divide(guess, INTERNAL_MC), INTERNAL_MC)
                .divide(two, INTERNAL_MC)
            val diff = next.subtract(guess).abs()
            guess = next
            if (diff <= tolerance.multiply(guess.abs().max(BigDecimal.ONE), INTERNAL_MC)) {
                return guess
            }
        }
        return guess
    }

    private fun bigDecimalPow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        if (exponent.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ONE
        }
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            if (exponent.signum() < 0) throw MathException(MathErrorType.DIVIDE_BY_ZERO)
            return BigDecimal.ZERO
        }

        val strippedExp = exponent.stripTrailingZeros()
        if (strippedExp.scale() <= 0) {
            val intExp = try {
                strippedExp.intValueExact()
            } catch (_: ArithmeticException) {
                throw MathException(MathErrorType.OVERFLOW)
            }
            if (abs(intExp) > 10000) {
                if (base.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE
                if (base.compareTo(BigDecimal.ONE.negate()) == 0) {
                    return if (intExp % 2 == 0) BigDecimal.ONE else BigDecimal.ONE.negate()
                }
                throw MathException(MathErrorType.OVERFLOW)
            }
            val result = base.pow(intExp, INTERNAL_MC)
            checkBounds(result)
            return result
        }

        if (base.signum() < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.NEGATIVE_ROOT)
        }
        if (exponent.compareTo(HALF) == 0) {
            return bigDecimalSqrt(base)
        }

        val res = base.toDouble().pow(exponent.toDouble())
        if (res.isNaN()) throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.GENERIC)
        if (res.isInfinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(res)
    }

    private fun bigDecimalFactorial(value: BigDecimal): BigDecimal {
        if (value.signum() < 0) {
            throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.NEGATIVE_FACTORIAL)
        }

        val stripped = value.stripTrailingZeros()
        if (stripped.scale() <= 0) {
            val n = try {
                stripped.intValueExact()
            } catch (_: ArithmeticException) {
                throw MathException(MathErrorType.OVERFLOW)
            }
            if (n > MAX_FACTORIAL_INT) throw MathException(MathErrorType.OVERFLOW)
            var acc = BigDecimal.ONE
            for (k in 2..n) {
                acc = acc.multiply(BigDecimal(k), INTERNAL_MC)
            }
            checkBounds(acc)
            return acc
        }

        val x = value.toDouble()
        if (x > MAX_FACTORIAL_INT.toDouble()) throw MathException(MathErrorType.OVERFLOW)
        val gamma = lanczosGamma(x + 1.0)
        if (!gamma.isFinite()) throw MathException(MathErrorType.OVERFLOW)
        return fromDouble(gamma)
    }

    private fun lanczosGamma(z: Double): Double {
        val g = 7.0
        val p = doubleArrayOf(
            0.99999999999980993,
            676.5203681218851,
            -1259.1392167224028,
            771.32342877765313,
            -176.61502916214059,
            12.507343278686905,
            -0.13857109526572012,
            9.9843695780195716e-6,
            1.5056327351493116e-7
        )
        val zMinus1 = z - 1.0
        var x = p[0]
        for (i in 1 until p.size) {
            x += p[i] / (zMinus1 + i)
        }
        val t = zMinus1 + g + 0.5
        return sqrt(2.0 * PI) * t.pow(zMinus1 + 0.5) * exp(-t) * x
    }

    private fun normalizeDegrees(arg: BigDecimal): Double {
        val rem = arg.remainder(BigDecimal("360"), INTERNAL_MC).toDouble()
        return ((rem % 360.0) + 360.0) % 360.0
    }

    private fun isNearInt(value: Double, target: Int): Boolean {
        return abs(value - target.toDouble()) < 1e-12
    }

    private fun fromDouble(
        value: Double,
        snapTinyNearZero: Boolean = false,
        inputMagnitude: Double = 0.0
    ): BigDecimal {
        if (value.isNaN()) throw MathException(MathErrorType.DOMAIN_ERROR, DomainErrorDetail.GENERIC)
        if (value.isInfinite()) throw MathException(MathErrorType.OVERFLOW)
        if (snapTinyNearZero && inputMagnitude > 1e-6 && abs(value) < 1e-14) {
            return BigDecimal.ZERO
        }
        val bd = BigDecimal(value.toString()).round(TRANSCENDENTAL_MC)
        val nearestInt = value.roundToLong()
        if (abs(value) < 1e12 && abs(value - nearestInt.toDouble()) < 1e-12) {
            return BigDecimal(nearestInt)
        }
        return bd
    }

    private fun checkBounds(value: BigDecimal) {
        if (value.abs() > MAX_ABS_VALUE) {
            throw MathException(MathErrorType.OVERFLOW)
        }
    }

    private fun cleanResult(value: BigDecimal): BigDecimal {
        return if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }
    }
}
