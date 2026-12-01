package com.example.tools

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class PercentChangeResult(
    val delta: BigDecimal,
    val percentChange: BigDecimal,
    val isIncrease: Boolean,
    val isDecrease: Boolean
)

data class DiscountResult(
    val savings: BigDecimal,
    val finalPrice: BigDecimal
)

data class TipSplitResult(
    val tipAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val perPersonTotal: BigDecimal,
    val perPersonTip: BigDecimal
)

object PercentageTools {
    private val HUNDRED = BigDecimal("100")
    private val MC = MathContext(16, RoundingMode.HALF_UP)

    fun percentOf(percent: BigDecimal, value: BigDecimal): BigDecimal {
        return value.multiply(percent, MC).divide(HUNDRED, MC).stripTrailingZeros()
    }

    /**
     * Computes percent change from [fromValue] to [toValue].
     * Returns null when [fromValue] is zero.
     */
    fun percentChange(fromValue: BigDecimal, toValue: BigDecimal): PercentChangeResult? {
        if (fromValue.compareTo(BigDecimal.ZERO) == 0) return null
        val delta = toValue.subtract(fromValue, MC)
        val pct = delta.divide(fromValue.abs(), MC).multiply(HUNDRED, MC)
        return PercentChangeResult(
            delta = delta.stripTrailingZeros(),
            percentChange = pct.stripTrailingZeros(),
            isIncrease = delta.compareTo(BigDecimal.ZERO) > 0,
            isDecrease = delta.compareTo(BigDecimal.ZERO) < 0
        )
    }

    fun calculateDiscount(
        originalPrice: BigDecimal,
        discountPercent: BigDecimal
    ): DiscountResult? {
        if (originalPrice < BigDecimal.ZERO || discountPercent < BigDecimal.ZERO) return null
        val savings = originalPrice.multiply(discountPercent, MC)
            .divide(HUNDRED, MC)
            .setScale(2, RoundingMode.HALF_UP)
        val finalPrice = (originalPrice - savings)
            .coerceAtLeast(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)
        return DiscountResult(
            savings = savings,
            finalPrice = finalPrice
        )
    }

    fun calculateTipAndSplit(
        billAmount: BigDecimal,
        tipPercent: BigDecimal,
        peopleCount: Int
    ): TipSplitResult? {
        if (billAmount < BigDecimal.ZERO || tipPercent < BigDecimal.ZERO || peopleCount < 1) return null
        val people = BigDecimal.valueOf(peopleCount.toLong())
        val tipAmount = billAmount.multiply(tipPercent, MC)
            .divide(HUNDRED, MC)
            .setScale(2, RoundingMode.HALF_UP)
        val totalAmount = billAmount.add(tipAmount).setScale(2, RoundingMode.HALF_UP)
        val perPersonTotal = totalAmount.divide(people, 2, RoundingMode.HALF_UP)
        val perPersonTip = tipAmount.divide(people, 2, RoundingMode.HALF_UP)
        return TipSplitResult(
            tipAmount = tipAmount,
            totalAmount = totalAmount,
            perPersonTotal = perPersonTotal,
            perPersonTip = perPersonTip
        )
    }
}
