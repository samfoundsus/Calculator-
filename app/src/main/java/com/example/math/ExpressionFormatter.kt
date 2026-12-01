package com.example.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object ExpressionFormatter {

    private val SCIENTIFIC_UPPER_THRESHOLD = BigDecimal("1E12")
    private val SCIENTIFIC_LOWER_THRESHOLD = BigDecimal("1E-9")

    private val ATOMIC_TOKENS = listOf(
        "sinh⁻¹(", "cosh⁻¹(", "tanh⁻¹(",
        "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "floor(", "sinh(", "cosh(", "tanh(",
        "ceil(", "root(", "logₓ(", "abs(",
        "sin(", "cos(", "tan(",
        "log(", "ln(",
        " nPr ", " nCr ", " mod ",
        "Ans", "ⁿ√", ", "
    )

    private data class FormatMapping(
        val formatted: String,
        val rawToFormatted: IntArray,
        val formattedToRaw: IntArray
    )

    /**
     * Formats a BigDecimal result for human-readable display (grouped thousands, typographic minus,
     * and scientific notation like 1.2345E15 for very large or very small values).
     */
    fun formatForDisplay(value: BigDecimal, decimalPrecision: Int): String {
        val normalized = normalizeZero(value)
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"

        val isNegative = normalized.signum() < 0
        val absVal = normalized.abs()
        val precision = decimalPrecision.coerceIn(2, 15)

        val formattedAbs = if (
            absVal >= SCIENTIFIC_UPPER_THRESHOLD ||
            (absVal < SCIENTIFIC_LOWER_THRESHOLD && absVal.compareTo(BigDecimal.ZERO) > 0)
        ) {
            formatScientific(absVal, precision)
        } else {
            val rounded = absVal
                .setScale(precision, RoundingMode.HALF_UP)
                .stripTrailingZeros()
            val plain = rounded.toPlainString()
            if (plain.length > 16 && !plain.contains('.')) {
                formatScientific(absVal, precision)
            } else {
                addThousandsSeparators(plain)
            }
        }

        return if (isNegative) "−$formattedAbs" else formattedAbs
    }

    /**
     * Formats a BigDecimal for clipboard copying (clean ASCII minus, no grouping commas).
     */
    fun formatForCopy(value: BigDecimal, decimalPrecision: Int): String {
        return formatForExpression(value, decimalPrecision).replace('−', '-')
    }

    /**
     * Formats a BigDecimal for inserting back into an expression (no commas, typographic minus).
     */
    fun formatForExpression(value: BigDecimal, decimalPrecision: Int): String {
        val normalized = normalizeZero(value)
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"

        val isNegative = normalized.signum() < 0
        val absVal = normalized.abs()
        val precision = decimalPrecision.coerceIn(2, 15)

        val formattedAbs = if (
            absVal >= SCIENTIFIC_UPPER_THRESHOLD ||
            (absVal < SCIENTIFIC_LOWER_THRESHOLD && absVal.compareTo(BigDecimal.ZERO) > 0)
        ) {
            formatScientific(absVal, precision)
        } else {
            absVal
                .setScale(precision, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }

        return if (isNegative) "−$formattedAbs" else formattedAbs
    }

    /**
     * Formats a live expression string by adding thousands grouping commas inside numeric tokens
     * while leaving operators, functions, argument commas, exponents, and decimal fractions untouched.
     */
    fun formatExpressionForDisplay(raw: String): String {
        if (raw.isEmpty()) return ""
        return buildMapping(raw).formatted
    }

    /**
     * Maps a cursor index in [raw] (without synthetic thousands commas) to the matching
     * character offset in [formatExpressionForDisplay(raw)].
     */
    fun rawToFormattedIndex(raw: String, rawIndex: Int): Int {
        val clamped = rawIndex.coerceIn(0, raw.length)
        if (raw.isEmpty()) return 0
        return buildMapping(raw).rawToFormatted[clamped]
    }

    /**
     * Maps a character offset tapped in [formatExpressionForDisplay(raw)] back to a safe
     * cursor index in [raw], snapping outside multi-character atomic tokens like "sin(" or "Ans".
     */
    fun formattedToRawIndex(raw: String, formattedIndex: Int): Int {
        if (raw.isEmpty()) return 0
        val mapping = buildMapping(raw)
        val clamped = formattedIndex.coerceIn(0, mapping.formatted.length)
        val rawIndex = mapping.formattedToRaw[clamped]
        return snapCursorOutsideAtomicTokens(raw, rawIndex)
    }

    /**
     * Ensures the cursor never lands inside an atomic multi-character token such as "sin(", "sinh⁻¹(",
     * "Ans", " nPr ", " nCr ", " mod ", or "ⁿ√".
     */
    fun snapCursorOutsideAtomicTokens(raw: String, rawIndex: Int): Int {
        val clamped = rawIndex.coerceIn(0, raw.length)
        var i = 0
        while (i < raw.length) {
            val matched = ATOMIC_TOKENS.firstOrNull { raw.startsWith(it, startIndex = i) }
            if (matched != null) {
                val start = i
                val end = i + matched.length
                if (clamped in (start + 1) until end) {
                    return if (clamped - start < end - clamped) start else end
                }
                i = end
            } else {
                i++
            }
        }
        return clamped
    }

    /**
     * Strips only thousands-grouping commas (commas directly between digits with no space) while
     * preserving argument separators like ", " when reusing formatted history expressions.
     */
    fun stripThousandsCommas(formatted: String): String {
        return formatted.replace(Regex("(?<=\\d),(?=\\d)"), "")
    }

    private fun buildMapping(raw: String): FormatMapping {
        val out = StringBuilder(raw.length + 8)
        val rawToFormatted = IntArray(raw.length + 1)
        val formattedToRawList = ArrayList<Int>(raw.length + 16)

        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c.isDigit()) {
                val start = i
                while (i < raw.length && raw[i].isDigit()) {
                    i++
                }
                val intPart = raw.substring(start, i)
                val prev = if (start > 0) raw[start - 1] else null
                val inDecimalOrExp = prev == '.' || prev == 'E' ||
                    ((prev == '-' || prev == '+' || prev == '−') && start >= 2 && raw[start - 2] == 'E')

                if (inDecimalOrExp || intPart.length <= 3) {
                    for (offset in intPart.indices) {
                        val rawPos = start + offset
                        rawToFormatted[rawPos] = out.length
                        formattedToRawList.add(rawPos)
                        out.append(intPart[offset])
                    }
                } else {
                    val firstGroup = intPart.length % 3
                    var offset = 0
                    while (offset < intPart.length) {
                        val rawPos = start + offset
                        rawToFormatted[rawPos] = out.length
                        if (offset > 0 && (offset - firstGroup) % 3 == 0) {
                            // Synthetic thousands comma: maps back to the raw boundary right before this digit
                            formattedToRawList.add(rawPos)
                            out.append(',')
                        }
                        formattedToRawList.add(rawPos)
                        out.append(intPart[offset])
                        offset++
                    }
                }
            } else {
                rawToFormatted[i] = out.length
                formattedToRawList.add(i)
                out.append(c)
                i++
            }
        }

        rawToFormatted[raw.length] = out.length
        formattedToRawList.add(raw.length)

        val formattedToRaw = IntArray(formattedToRawList.size) { formattedToRawList[it] }
        return FormatMapping(
            formatted = out.toString(),
            rawToFormatted = rawToFormatted,
            formattedToRaw = formattedToRaw
        )
    }

    private fun formatScientific(absVal: BigDecimal, precision: Int): String {
        val sigFigs = precision.coerceIn(2, 12)
        val mc = MathContext(sigFigs, RoundingMode.HALF_UP)
        val rounded = absVal.round(mc)
        val exponent = rounded.precision() - rounded.scale() - 1
        val mantissa = rounded.movePointLeft(exponent).stripTrailingZeros()
        val mantissaStr = mantissa.toPlainString()
        return "${mantissaStr}E$exponent"
    }

    private fun addThousandsSeparators(plainNumber: String): String {
        val dotIndex = plainNumber.indexOf('.')
        return if (dotIndex == -1) {
            groupIntegerDigits(plainNumber)
        } else {
            val intPart = plainNumber.substring(0, dotIndex)
            val fracPart = plainNumber.substring(dotIndex)
            groupIntegerDigits(intPart) + fracPart
        }
    }

    private fun groupIntegerDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val firstGroup = digits.length % 3
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
        }
        var i = firstGroup
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }

    private fun normalizeZero(value: BigDecimal): BigDecimal {
        return if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value
    }
}
