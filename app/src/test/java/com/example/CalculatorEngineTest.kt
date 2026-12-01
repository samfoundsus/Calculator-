package com.example

import com.example.data.settings.AngleUnit
import com.example.math.CalculatorEngine
import com.example.math.EvaluationResult
import com.example.math.MathErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun evalDisplay(
        expr: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        precision: Int = 10
    ): String {
        val result = CalculatorEngine.evaluate(expr, angleUnit, precision, isPreview = false)
        assertTrue("Expected Success for '$expr' but got $result", result is EvaluationResult.Success)
        return (result as EvaluationResult.Success).displayFormatted
    }

    private fun evalError(
        expr: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES
    ): MathErrorType {
        val result = CalculatorEngine.evaluate(expr, angleUnit, 10, isPreview = false)
        assertTrue("Expected Error for '$expr' but got $result", result is EvaluationResult.Error)
        return (result as EvaluationResult.Error).type
    }

    @Test
    fun decimalArithmeticHasNoDoubleRoundingError() {
        assertEquals("0.3", evalDisplay("0.1+0.2"))
        assertEquals("0.1", evalDisplay("0.3−0.2"))
        assertEquals("0.06", evalDisplay("0.2×0.3"))
        assertEquals("3", evalDisplay("0.3÷0.1"))
    }

    @Test
    fun percentMatchesGoogleCalculatorSemantics() {
        assertEquals("220", evalDisplay("200+10%"))
        assertEquals("180", evalDisplay("200−10%"))
        assertEquals("20", evalDisplay("200×10%"))
        assertEquals("2,000", evalDisplay("200÷10%"))
        assertEquals("0.5", evalDisplay("50%"))
        assertEquals("231", evalDisplay("200+10%+5%"))
    }

    @Test
    fun operatorPrecedenceAndParentheses() {
        assertEquals("14", evalDisplay("2+3×4"))
        assertEquals("20", evalDisplay("(2+3)×4"))
        assertEquals("14", evalDisplay("2(3+4)"))
        assertEquals("45", evalDisplay("(2+3)(4+5)"))
        assertEquals("512", evalDisplay("2^3^2"))
        assertEquals("−4", evalDisplay("−2^2"))
        assertEquals("4", evalDisplay("(−2)^2"))
    }

    @Test
    fun scientificFunctionsAndConstants() {
        assertEquals("0.5", evalDisplay("sin(30)", AngleUnit.DEGREES))
        assertEquals("0", evalDisplay("cos(90)", AngleUnit.DEGREES))
        assertEquals("1", evalDisplay("tan(45)", AngleUnit.DEGREES))
        assertEquals("0", evalDisplay("sin(π)", AngleUnit.RADIANS))
        assertEquals("1", evalDisplay("cos(0)", AngleUnit.RADIANS))
        assertEquals("30", evalDisplay("sin⁻¹(0.5)", AngleUnit.DEGREES))
        assertEquals("2", evalDisplay("log(100)"))
        assertEquals("1", evalDisplay("ln(e)"))
        assertEquals("3", evalDisplay("√(9)"))
        assertEquals("120", evalDisplay("5!"))
        assertEquals("1", evalDisplay("0!"))
        assertEquals("1,024", evalDisplay("2^10"))
    }

    @Test
    fun clearErrorsForDivideByZeroAndBadInput() {
        assertEquals(MathErrorType.DIVIDE_BY_ZERO, evalError("5÷0"))
        assertEquals(MathErrorType.DIVIDE_BY_ZERO, evalError("10÷(5−5)"))
        assertEquals(MathErrorType.DOMAIN_ERROR, evalError("√(−1)"))
        assertEquals(MathErrorType.DOMAIN_ERROR, evalError("log(0)"))
        assertEquals(MathErrorType.DOMAIN_ERROR, evalError("tan(90)", AngleUnit.DEGREES))
        assertEquals(MathErrorType.DOMAIN_ERROR, evalError("sin⁻¹(2)"))
        assertEquals(MathErrorType.SYNTAX_ERROR, evalError("5++"))
        assertEquals(MathErrorType.SYNTAX_ERROR, evalError("()"))
    }

    @Test
    fun decimalPrecisionSettingIsRespected() {
        assertEquals("3.14", evalDisplay("π", precision = 2))
        assertEquals("3.14159", evalDisplay("π", precision = 5))
        assertEquals("0.3333", evalDisplay("1÷3", precision = 4))
    }
}
