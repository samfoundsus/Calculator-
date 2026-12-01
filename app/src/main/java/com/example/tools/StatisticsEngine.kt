package com.example.tools

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.sqrt

data class StatisticsResult(
    val count: Int,
    val sum: BigDecimal,
    val mean: BigDecimal,
    val median: BigDecimal,
    val modes: List<BigDecimal>,
    val hasMode: Boolean,
    val min: BigDecimal,
    val max: BigDecimal,
    val range: BigDecimal,
    val populationVariance: BigDecimal,
    val sampleVariance: BigDecimal?,
    val populationStdDev: BigDecimal,
    val sampleStdDev: BigDecimal?
)

object StatisticsEngine {
    private val MC = MathContext(16, RoundingMode.HALF_UP)
    private val TWO = BigDecimal("2")

    /**
     * Parses a flexible list of numbers separated by commas, semicolons, spaces, or newlines.
     */
    fun parseNumberList(raw: String): List<BigDecimal> {
        if (raw.isBlank()) return emptyList()
        val normalized = raw
            .replace('−', '-')
            .replace('–', '-')
            .replace(';', ' ')
            .replace(',', ' ')
            .replace('\n', ' ')
            .replace('\t', ' ')
        return normalized
            .split(' ')
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null else trimmed.toBigDecimalOrNull()
            }
    }

    fun calculate(values: List<BigDecimal>): StatisticsResult? {
        if (values.isEmpty()) return null

        val sorted = values.sorted()
        val count = sorted.size
        val countBd = BigDecimal.valueOf(count.toLong())

        var sum = BigDecimal.ZERO
        for (v in sorted) {
            sum = sum.add(v, MC)
        }

        val mean = sum.divide(countBd, MC)

        val median = if (count % 2 == 1) {
            sorted[count / 2]
        } else {
            sorted[count / 2 - 1].add(sorted[count / 2], MC).divide(TWO, MC)
        }

        // Mode: normalize scale via compareTo equality (stripTrailingZeros)
        val frequencies = LinkedHashMap<BigDecimal, Int>()
        for (v in sorted) {
            val key = normalizeKey(v)
            frequencies[key] = (frequencies[key] ?: 0) + 1
        }
        val maxFreq = frequencies.values.maxOrNull() ?: 1
        val hasMode = maxFreq > 1
        val modes = if (hasMode) {
            frequencies.filterValues { it == maxFreq }.keys.toList()
        } else {
            emptyList()
        }

        val min = sorted.first()
        val max = sorted.last()
        val range = max.subtract(min, MC)

        var sumSquaredDiffs = BigDecimal.ZERO
        for (v in sorted) {
            val diff = v.subtract(mean, MC)
            sumSquaredDiffs = sumSquaredDiffs.add(diff.multiply(diff, MC), MC)
        }

        val popVar = sumSquaredDiffs.divide(countBd, MC)
        val popStd = bigDecimalSqrt(popVar)

        val sampleVar = if (count >= 2) {
            sumSquaredDiffs.divide(BigDecimal.valueOf((count - 1).toLong()), MC)
        } else {
            null
        }
        val sampleStd = sampleVar?.let { bigDecimalSqrt(it) }

        return StatisticsResult(
            count = count,
            sum = normalizeKey(sum),
            mean = normalizeKey(mean),
            median = normalizeKey(median),
            modes = modes,
            hasMode = hasMode,
            min = normalizeKey(min),
            max = normalizeKey(max),
            range = normalizeKey(range),
            populationVariance = normalizeKey(popVar),
            sampleVariance = sampleVar?.let(::normalizeKey),
            populationStdDev = normalizeKey(popStd),
            sampleStdDev = sampleStd?.let(::normalizeKey)
        )
    }

    private fun normalizeKey(value: BigDecimal): BigDecimal {
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        return value.stripTrailingZeros()
    }

    private fun bigDecimalSqrt(value: BigDecimal): BigDecimal {
        if (value.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO
        // Newton-Raphson refinement from Double seed for full BigDecimal precision
        val doubleSeed = sqrt(value.toDouble())
        if (!doubleSeed.isFinite() || doubleSeed == 0.0) return BigDecimal.ZERO
        var x = BigDecimal.valueOf(doubleSeed)
        repeat(6) {
            x = x.add(value.divide(x, MC), MC).divide(TWO, MC)
        }
        return x
    }
}
