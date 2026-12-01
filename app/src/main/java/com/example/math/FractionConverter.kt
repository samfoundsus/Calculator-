package com.example.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

sealed interface FractionResult {
    data class Fraction(
        val whole: Long,
        val numerator: Long,
        val denominator: Long,
        val isNegative: Boolean,
        val formatted: String
    ) : FractionResult

    data class WholeNumber(val formatted: String) : FractionResult

    data object NotSimpleFraction : FractionResult
}

/**
 * Converts a [BigDecimal] into a clean simple fraction or mixed number using continued fractions.
 *
 * Examples:
 * - 0.75 -> "3/4"
 * - -0.75 -> "−3/4"
 * - 1.75 -> "1 3/4"
 * - 7/3 (2.3333333333...) -> "2 1/3"
 * - π, √2, 1.2345E15 -> [FractionResult.NotSimpleFraction]
 */
object FractionConverter {

    private const val MAX_DENOMINATOR = 1000L
    private const val MAX_WHOLE_PART = 1_000_000L
    private val TOLERANCE = BigDecimal("1E-9")
    private val MC = MathContext(34, RoundingMode.HALF_UP)

    fun toFraction(value: BigDecimal): FractionResult {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }

        if (normalized.compareTo(BigDecimal.ZERO) == 0) {
            return FractionResult.WholeNumber("0")
        }

        val isNegative = normalized.signum() < 0
        val absVal = normalized.abs()

        // Values too large cannot be represented as readable mixed numbers
        if (absVal >= BigDecimal(MAX_WHOLE_PART)) {
            return FractionResult.NotSimpleFraction
        }

        // Exact integer check (or within tolerance of an integer from transcendental rounding)
        val nearestInt = absVal.setScale(0, RoundingMode.HALF_UP)
        if (absVal.subtract(nearestInt).abs() <= TOLERANCE) {
            val wholeLong = nearestInt.longValueExact()
            val formatted = if (isNegative && wholeLong != 0L) "−$wholeLong" else wholeLong.toString()
            return FractionResult.WholeNumber(formatted)
        }

        // Very tiny non-zero values cannot be expressed with denominator <= MAX_DENOMINATOR
        val minRepresentable = BigDecimal.ONE.divide(BigDecimal(MAX_DENOMINATOR), MC)
        if (absVal < minRepresentable.subtract(TOLERANCE)) {
            return FractionResult.NotSimpleFraction
        }

        val wholePartBd = absVal.setScale(0, RoundingMode.DOWN)
        val wholePart = wholePartBd.longValueExact()
        val fracPart = absVal.subtract(wholePartBd)

        val (num, den) = bestRationalApproximation(fracPart, MAX_DENOMINATOR)
            ?: return FractionResult.NotSimpleFraction

        // Verify accuracy against the full-precision BigDecimal fractional part
        val approx = BigDecimal(num).divide(BigDecimal(den), MC)
        if (approx.subtract(fracPart).abs() > TOLERANCE) {
            return FractionResult.NotSimpleFraction
        }

        // Normalize edge case where approximation rounds up to 1/1
        if (num == 0L) {
            val formatted = if (isNegative && wholePart != 0L) "−$wholePart" else wholePart.toString()
            return FractionResult.WholeNumber(formatted)
        }
        if (num == den) {
            val adjustedWhole = wholePart + 1L
            val formatted = if (isNegative) "−$adjustedWhole" else adjustedWhole.toString()
            return FractionResult.WholeNumber(formatted)
        }

        val g = gcd(num, den)
        val reducedNum = num / g
        val reducedDen = den / g

        val signPrefix = if (isNegative) "−" else ""
        val formatted = if (wholePart > 0L) {
            "$signPrefix$wholePart $reducedNum/$reducedDen"
        } else {
            "$signPrefix$reducedNum/$reducedDen"
        }

        return FractionResult.Fraction(
            whole = wholePart,
            numerator = reducedNum,
            denominator = reducedDen,
            isNegative = isNegative,
            formatted = formatted
        )
    }

    /**
     * Finds the best rational p/q (0 <= p <= q <= maxDenominator) approximating [target] in (0, 1)
     * using continued fraction convergents and semiconvergents.
     */
    private fun bestRationalApproximation(
        target: BigDecimal,
        maxDenominator: Long
    ): Pair<Long, Long>? {
        val x = target.toDouble()
        if (!x.isFinite() || x <= 0.0 || x >= 1.0) return null

        var hPrev2 = 0L
        var hPrev1 = 1L
        var kPrev2 = 1L
        var kPrev1 = 0L

        var rem = x
        var bestNum = 0L
        var bestDen = 1L
        var bestErr = abs(x)

        for (step in 0 until 64) {
            val a = kotlin.math.floor(rem).toLong()
            val hNext = a * hPrev1 + hPrev2
            val kNext = a * kPrev1 + kPrev2

            if (kNext > maxDenominator) {
                // Check best admissible semiconvergent within denominator cap
                val maxA = (maxDenominator - kPrev2) / kPrev1
                if (maxA > 0L) {
                    val semiH = maxA * hPrev1 + hPrev2
                    val semiK = maxA * kPrev1 + kPrev2
                    if (semiK in 1..maxDenominator) {
                        val err = abs(x - semiH.toDouble() / semiK.toDouble())
                        if (err < bestErr) {
                            bestNum = semiH
                            bestDen = semiK
                        }
                    }
                }
                break
            }

            if (kNext > 0L) {
                val err = abs(x - hNext.toDouble() / kNext.toDouble())
                if (err < bestErr) {
                    bestErr = err
                    bestNum = hNext
                    bestDen = kNext
                }
            }

            hPrev2 = hPrev1
            hPrev1 = hNext
            kPrev2 = kPrev1
            kPrev1 = kNext

            val frac = rem - a.toDouble()
            if (frac < 1e-13) break
            rem = 1.0 / frac
            if (!rem.isFinite() || rem > 1e15) break
        }

        return if (bestDen in 1..maxDenominator) bestNum to bestDen else null
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0L) 1L else x
    }
}
