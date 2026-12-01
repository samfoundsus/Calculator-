package com.example

import com.example.data.settings.AngleUnit
import com.example.tools.ComplexEngine
import com.example.tools.ComplexErrorType
import com.example.tools.ComplexEvalResult
import com.example.tools.DateAgeCalculator
import com.example.tools.NumberBase
import com.example.tools.PercentageTools
import com.example.tools.ProgrammerEngine
import com.example.tools.ProgrammerOp
import com.example.tools.StatisticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class MoreToolsTest {

    // --- Date & Age Calculator ---

    @Test
    fun dateDifference_exactPeriodAndTotalDays() {
        val diff = DateAgeCalculator.calculateDateDifference(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2025, 3, 15)
        )
        assertEquals(1, diff.years)
        assertEquals(2, diff.months)
        assertEquals(14, diff.days)
        assertEquals(439L, diff.totalDays) // 2024 is leap year (366) + 31 (Jan) + 28 (Feb) + 14
        assertFalse(diff.isEndBeforeStart)
    }

    @Test
    fun dateAddAndSubtract() {
        val start = LocalDate.of(2025, 1, 15)
        assertEquals(
            LocalDate.of(2026, 4, 25),
            DateAgeCalculator.addOrSubtract(start, years = 1, months = 3, days = 10, add = true)
        )
        assertEquals(
            LocalDate.of(2024, 12, 5),
            DateAgeCalculator.addOrSubtract(start, years = 0, months = 1, days = 10, add = false)
        )
    }

    @Test
    fun ageCalculator_exactAndNextBirthday_leapYearSafe() {
        val result = DateAgeCalculator.calculateAge(
            birthDate = LocalDate.of(2000, 2, 29),
            asOfDate = LocalDate.of(2025, 2, 20)
        )
        assertNotNull(result)
        assertEquals(24, result!!.years)
        assertEquals(11, result.months)
        assertEquals(22, result.days)
        assertEquals(8L, result.daysUntilNextBirthday) // Feb 28, 2025
        assertEquals(LocalDate.of(2025, 2, 28), result.nextBirthdayDate)
        assertFalse(result.isBirthdayToday)

        assertNull(
            DateAgeCalculator.calculateAge(
                birthDate = LocalDate.of(2030, 1, 1),
                asOfDate = LocalDate.of(2025, 1, 1)
            )
        )
    }

    // --- Percentage, Discount & Tip ---

    @Test
    fun percentageTools_exactBigDecimalCalculations() {
        assertEquals(
            0,
            BigDecimal("45").compareTo(PercentageTools.percentOf(BigDecimal("15"), BigDecimal("300")))
        )

        val change = PercentageTools.percentChange(BigDecimal("80"), BigDecimal("100"))
        assertNotNull(change)
        assertTrue(change!!.isIncrease)
        assertEquals(0, BigDecimal("25").compareTo(change.percentChange))
        assertEquals(0, BigDecimal("20").compareTo(change.delta))
        assertNull(PercentageTools.percentChange(BigDecimal.ZERO, BigDecimal("10")))

        val discount = PercentageTools.calculateDiscount(BigDecimal("120"), BigDecimal("25"))!!
        assertEquals(BigDecimal("30.00"), discount.savings)
        assertEquals(BigDecimal("90.00"), discount.finalPrice)

        val tip = PercentageTools.calculateTipAndSplit(BigDecimal("100"), BigDecimal("20"), peopleCount = 4)!!
        assertEquals(BigDecimal("20.00"), tip.tipAmount)
        assertEquals(BigDecimal("120.00"), tip.totalAmount)
        assertEquals(BigDecimal("30.00"), tip.perPersonTotal)
        assertEquals(BigDecimal("5.00"), tip.perPersonTip)
    }

    // --- Programmer Mode ---

    @Test
    fun programmerEngine_baseConversionsAndBitwise() {
        assertEquals("FF", ProgrammerEngine.formatRaw(255L, NumberBase.HEX))
        assertEquals("377", ProgrammerEngine.formatRaw(255L, NumberBase.OCT))
        assertEquals("1111 1111", ProgrammerEngine.formatGrouped(255L, NumberBase.BIN))
        assertEquals(255L, ProgrammerEngine.parse("FF", NumberBase.HEX))

        assertEquals(0b1000L, ProgrammerEngine.applyBinary(0b1100L, ProgrammerOp.AND, 0b1010L))
        assertEquals(0b1110L, ProgrammerEngine.applyBinary(0b1100L, ProgrammerOp.OR, 0b1010L))
        assertEquals(0b0110L, ProgrammerEngine.applyBinary(0b1100L, ProgrammerOp.XOR, 0b1010L))
        assertEquals(-1L, ProgrammerEngine.applyNot(0L))
        assertEquals(16L, ProgrammerEngine.applyBinary(4L, ProgrammerOp.SHL, 2L))
        assertEquals(4L, ProgrammerEngine.applyBinary(16L, ProgrammerOp.SHR, 2L))
        assertNull(ProgrammerEngine.applyBinary(10L, ProgrammerOp.DIV, 0L))
    }

    // --- Statistics ---

    @Test
    fun statisticsEngine_exactMetrics() {
        // Classic dataset: 2, 4, 4, 4, 5, 5, 7, 9 -> mean=5, median=4.5, mode=4, popVar=4, popStd=2
        val values = StatisticsEngine.parseNumberList("2, 4, 4, 4, 5, 5, 7, 9")
        val stats = StatisticsEngine.calculate(values)
        assertNotNull(stats)
        assertEquals(8, stats!!.count)
        assertEquals(0, BigDecimal("40").compareTo(stats.sum))
        assertEquals(0, BigDecimal("5").compareTo(stats.mean))
        assertEquals(0, BigDecimal("4.5").compareTo(stats.median))
        assertTrue(stats.hasMode)
        assertEquals(1, stats.modes.size)
        assertEquals(0, BigDecimal("4").compareTo(stats.modes.first()))
        assertEquals(0, BigDecimal("2").compareTo(stats.min))
        assertEquals(0, BigDecimal("9").compareTo(stats.max))
        assertEquals(0, BigDecimal("7").compareTo(stats.range))
        assertEquals(0, BigDecimal("4").compareTo(stats.populationVariance))
        assertEquals(0, BigDecimal("2").compareTo(stats.populationStdDev))
        assertNotNull(stats.sampleVariance)
        assertNotNull(stats.sampleStdDev)

        // Single element -> sample variance & stddev should be null
        val single = StatisticsEngine.calculate(StatisticsEngine.parseNumberList("42"))!!
        assertEquals(1, single.count)
        assertNull(single.sampleVariance)
        assertNull(single.sampleStdDev)
    }

    // --- Complex Numbers ---

    @Test
    fun complexEngine_arithmeticPowersRootsAndPolar() {
        val addRes = ComplexEngine.evaluate("(3+4i)+(1−2i)") as ComplexEvalResult.Success
        assertEquals("4 + 2i", addRes.value.formatRectangular())

        val mulRes = ComplexEngine.evaluate("(1+i)(1−i)") as ComplexEvalResult.Success
        assertEquals("2", mulRes.value.formatRectangular())

        val powRes = ComplexEngine.evaluate("(1+i)^2") as ComplexEvalResult.Success
        assertEquals("2i", powRes.value.formatRectangular())

        val iSq = ComplexEngine.evaluate("i^2") as ComplexEvalResult.Success
        assertEquals("−1", iSq.value.formatRectangular())

        val rootNeg = ComplexEngine.evaluate("√(−4)") as ComplexEvalResult.Success
        assertEquals("2i", rootNeg.value.formatRectangular())
        assertEquals("2 ∠ 90°", rootNeg.value.formatPolar(AngleUnit.DEGREES))

        val rect34 = ComplexEngine.evaluate("3+4i") as ComplexEvalResult.Success
        assertEquals(5.0, rect34.value.magnitude, 1e-9)
        assertEquals(53.1301, rect34.value.angleDegrees, 1e-3)

        val divZero = ComplexEngine.evaluate("(1+i)÷0") as ComplexEvalResult.Error
        assertEquals(ComplexErrorType.DIVIDE_BY_ZERO, divZero.type)
    }
}
