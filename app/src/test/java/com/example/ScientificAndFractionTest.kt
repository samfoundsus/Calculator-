package com.example

import com.example.data.settings.AngleUnit
import com.example.math.CalculatorEngine
import com.example.math.DomainErrorDetail
import com.example.math.EvaluationResult
import com.example.math.ExpressionFormatter
import com.example.math.FractionConverter
import com.example.math.FractionResult
import com.example.math.MathErrorType
import com.example.math.ScientificConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ScientificAndFractionTest {

    private fun evalDisplay(
        expr: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        precision: Int = 10,
        lastAnswer: BigDecimal = BigDecimal.ZERO
    ): String {
        val result = CalculatorEngine.evaluate(
            expression = expr,
            angleUnit = angleUnit,
            decimalPrecision = precision,
            isPreview = false,
            lastAnswer = lastAnswer
        )
        assertTrue("Expected Success for '$expr' but got $result", result is EvaluationResult.Success)
        return (result as EvaluationResult.Success).displayFormatted
    }

    private fun evalValue(
        expr: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        lastAnswer: BigDecimal = BigDecimal.ZERO
    ): BigDecimal {
        val result = CalculatorEngine.evaluate(
            expression = expr,
            angleUnit = angleUnit,
            decimalPrecision = 10,
            isPreview = false,
            lastAnswer = lastAnswer
        )
        assertTrue("Expected Success for '$expr' but got $result", result is EvaluationResult.Success)
        return (result as EvaluationResult.Success).value
    }

    private fun evalError(expr: String): EvaluationResult.Error {
        val result = CalculatorEngine.evaluate(expr, AngleUnit.DEGREES, 10, isPreview = false)
        assertTrue("Expected Error for '$expr' but got $result", result is EvaluationResult.Error)
        return result as EvaluationResult.Error
    }

    @Test
    fun hyperbolicAndInverseHyperbolicFunctionsWorkAccurately() {
        assertEquals("0", evalDisplay("sinh(0)"))
        assertEquals("1", evalDisplay("cosh(0)"))
        assertEquals("0", evalDisplay("tanh(0)"))
        assertEquals("0", evalDisplay("sinh⁻¹(0)"))
        assertEquals("0", evalDisplay("cosh⁻¹(1)"))
        assertEquals("0", evalDisplay("tanh⁻¹(0)"))

        // Round-trip identities
        assertEquals("1.5", evalDisplay("sinh⁻¹(sinh(1.5))", precision = 6))
        assertEquals("2", evalDisplay("cosh⁻¹(cosh(2))", precision = 6))
        assertEquals("0.5", evalDisplay("tanh⁻¹(tanh(0.5))", precision = 6))
    }

    @Test
    fun inverseTrigRespectsDegAndRad() {
        assertEquals("30", evalDisplay("sin⁻¹(0.5)", AngleUnit.DEGREES))
        assertEquals("60", evalDisplay("cos⁻¹(0.5)", AngleUnit.DEGREES))
        assertEquals("45", evalDisplay("tan⁻¹(1)", AngleUnit.DEGREES))

        val radSinInv = evalValue("sin⁻¹(1)", AngleUnit.RADIANS).toDouble()
        assertEquals(Math.PI / 2.0, radSinInv, 1e-10)
        val radTanInv = evalValue("tan⁻¹(1)", AngleUnit.RADIANS).toDouble()
        assertEquals(Math.PI / 4.0, radTanInv, 1e-10)
    }

    @Test
    fun pageTwoScientificFunctionsEvaluateProperly() {
        assertEquals("25", evalDisplay("5^2"))
        assertEquals("125", evalDisplay("5^3"))
        assertEquals("0.25", evalDisplay("4^(−1)"))
        assertEquals("0.25", evalDisplay("1÷(4)"))
        assertEquals("3", evalDisplay("3ⁿ√27"))
        assertEquals("−3", evalDisplay("3ⁿ√(−27)"))
        assertEquals("2", evalDisplay("root(4, 16)"))
        assertEquals("7", evalDisplay("abs(−7)"))
        assertEquals("20", evalDisplay("5 nPr 2"))
        assertEquals("10", evalDisplay("5 nCr 2"))
        assertEquals("2,598,960", evalDisplay("52 nCr 5"))
        assertEquals("2", evalDisplay("17 mod 5"))
        assertEquals("2,500,000", evalDisplay("2.5E6"))
        assertEquals("0.00015", evalDisplay("1.5E−4"))
        assertEquals("3", evalDisplay("floor(3.9)"))
        assertEquals("−4", evalDisplay("floor(−3.1)"))
        assertEquals("4", evalDisplay("ceil(3.1)"))
        assertEquals("−3", evalDisplay("ceil(−3.9)"))
        assertEquals("3", evalDisplay("logₓ(2, 8)"))
        assertEquals("4", evalDisplay("logₓ(3, 81)"))
        assertEquals("7", evalDisplay("logₓ(2, 128)"))
        assertEquals("84", evalDisplay("2×Ans", lastAnswer = BigDecimal("42")))
        assertEquals("1.2345E15", evalDisplay("1.2345E15"))
    }

    @Test
    fun scientificConstantsEvaluateCleanly() {
        val planck = ScientificConstants.all.first { it.id == "planck_constant" }
        val speedOfLight = ScientificConstants.all.first { it.id == "speed_of_light" }
        val res = evalDisplay("${planck.insertValue}×${speedOfLight.insertValue}", precision = 6)
        assertTrue("Expected scientific notation for h*c, got $res", res.contains("E-25"))
    }

    @Test
    fun clearDomainErrorsAreReturnedForInvalidInputs() {
        val asinErr = evalError("sin⁻¹(2)")
        assertEquals(MathErrorType.DOMAIN_ERROR, asinErr.type)
        assertEquals(DomainErrorDetail.INVERSE_TRIG_RANGE, asinErr.domainDetail)

        val logErr = evalError("log(−1)")
        assertEquals(MathErrorType.DOMAIN_ERROR, logErr.type)
        assertEquals(DomainErrorDetail.LOG_NON_POSITIVE, logErr.domainDetail)

        val logBaseErr = evalError("logₓ(1, 8)")
        assertEquals(MathErrorType.DOMAIN_ERROR, logBaseErr.type)
        assertEquals(DomainErrorDetail.LOG_INVALID_BASE, logBaseErr.domainDetail)

        val factErr = evalError("(−5)!")
        assertEquals(MathErrorType.DOMAIN_ERROR, factErr.type)
        assertEquals(DomainErrorDetail.NEGATIVE_FACTORIAL, factErr.domainDetail)

        val evenRootErr = evalError("2ⁿ√(−4)")
        assertEquals(MathErrorType.DOMAIN_ERROR, evenRootErr.type)
        assertEquals(DomainErrorDetail.NEGATIVE_ROOT, evenRootErr.domainDetail)

        val acoshErr = evalError("cosh⁻¹(0.5)")
        assertEquals(MathErrorType.DOMAIN_ERROR, acoshErr.type)
        assertEquals(DomainErrorDetail.ACOSH_RANGE, acoshErr.domainDetail)

        val atanhErr = evalError("tanh⁻¹(1)")
        assertEquals(MathErrorType.DOMAIN_ERROR, atanhErr.type)
        assertEquals(DomainErrorDetail.ATANH_RANGE, atanhErr.domainDetail)

        val ncrErr = evalError("3 nCr 5")
        assertEquals(MathErrorType.DOMAIN_ERROR, ncrErr.type)
        assertEquals(DomainErrorDetail.COMBINATORICS_DOMAIN, ncrErr.domainDetail)

        val modZeroErr = evalError("5 mod 0")
        assertEquals(MathErrorType.DIVIDE_BY_ZERO, modZeroErr.type)
    }

    @Test
    fun incompleteScientificPreviewReturnsIncompleteWithoutError() {
        val expPartial = CalculatorEngine.evaluate("2.5E", isPreview = true)
        assertEquals(EvaluationResult.Incomplete, expPartial)

        val expNegPartial = CalculatorEngine.evaluate("2.5E−", isPreview = true)
        assertEquals(EvaluationResult.Incomplete, expNegPartial)

        val logBasePartial = CalculatorEngine.evaluate("logₓ(2, ", isPreview = true)
        assertEquals(EvaluationResult.Incomplete, logBasePartial)
    }

    @Test
    fun fractionConverterHandlesSimpleFractionsMixedNumbersAndIrrationals() {
        val threeFourths = FractionConverter.toFraction(BigDecimal("0.75"))
        assertTrue(threeFourths is FractionResult.Fraction)
        assertEquals("3/4", (threeFourths as FractionResult.Fraction).formatted)

        val negThreeFourths = FractionConverter.toFraction(BigDecimal("-0.75"))
        assertTrue(negThreeFourths is FractionResult.Fraction)
        assertEquals("−3/4", (negThreeFourths as FractionResult.Fraction).formatted)

        val mixed = FractionConverter.toFraction(BigDecimal("1.75"))
        assertTrue(mixed is FractionResult.Fraction)
        assertEquals("1 3/4", (mixed as FractionResult.Fraction).formatted)

        val oneThird = FractionConverter.toFraction(evalValue("1÷3"))
        assertTrue(oneThird is FractionResult.Fraction)
        assertEquals("1/3", (oneThird as FractionResult.Fraction).formatted)

        val sevenThirds = FractionConverter.toFraction(evalValue("7÷3"))
        assertTrue(sevenThirds is FractionResult.Fraction)
        assertEquals("2 1/3", (sevenThirds as FractionResult.Fraction).formatted)

        val whole = FractionConverter.toFraction(BigDecimal("5"))
        assertTrue(whole is FractionResult.WholeNumber)
        assertEquals("5", (whole as FractionResult.WholeNumber).formatted)

        // Irrationals & huge scientific values should report NotSimpleFraction
        assertEquals(FractionResult.NotSimpleFraction, FractionConverter.toFraction(evalValue("π")))
        assertEquals(FractionResult.NotSimpleFraction, FractionConverter.toFraction(evalValue("√(2)")))
        assertEquals(FractionResult.NotSimpleFraction, FractionConverter.toFraction(BigDecimal("1.2345E15")))
    }

    @Test
    fun cursorMappingPreservesArgumentCommasAndSnapsAtomicTokens() {
        val raw = "logₓ(1000, 1000000)"
        val formatted = ExpressionFormatter.formatExpressionForDisplay(raw)
        assertEquals("logₓ(1,000, 1,000,000)", formatted)

        // Raw index at end maps to formatted length
        assertEquals(formatted.length, ExpressionFormatter.rawToFormattedIndex(raw, raw.length))
        assertEquals(raw.length, ExpressionFormatter.formattedToRawIndex(raw, formatted.length))

        // Atomic snapping inside "sinh⁻¹(" and "Ans"
        val raw2 = "Ans+sinh⁻¹(1)"
        assertEquals(0, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw2, 1))
        assertEquals(3, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw2, 2))
        assertEquals(4, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw2, 5))
        assertEquals(11, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw2, 9))
    }
}
