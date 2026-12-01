package com.example

import com.example.converter.BmiCategory
import com.example.converter.ConverterCatalog
import com.example.converter.ConverterCategory
import com.example.data.currency.CurrencyRateClient
import com.example.data.settings.UnitSystem
import com.example.math.CalculatorEngine
import com.example.math.EvaluationResult
import com.example.math.ExpressionFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ConverterAndBmiTest {

    @Test
    fun lengthWeightTemperatureAndDataConversionsAreExact() {
        val kmToM = ConverterCatalog.convert(BigDecimal("2.5"), ConverterCategory.LENGTH, "km", "m")
        assertEquals(0, kmToM!!.compareTo(BigDecimal("2500")))

        val ftToIn = ConverterCatalog.convert(BigDecimal("3"), ConverterCategory.LENGTH, "ft", "in")
        assertEquals("36", ExpressionFormatter.formatForDisplay(ftToIn!!, 6))

        val cToF = ConverterCatalog.convert(BigDecimal("100"), ConverterCategory.TEMPERATURE, "c", "f")
        assertEquals("212", ExpressionFormatter.formatForDisplay(cToF!!, 6))

        val fToC = ConverterCatalog.convert(BigDecimal("32"), ConverterCategory.TEMPERATURE, "f", "c")
        assertEquals("0", ExpressionFormatter.formatForDisplay(fToC!!, 6))

        val negativeEq = ConverterCatalog.convert(BigDecimal("-40"), ConverterCategory.TEMPERATURE, "c", "f")
        assertEquals("−40", ExpressionFormatter.formatForDisplay(negativeEq!!, 6))

        val gbToMb = ConverterCatalog.convert(BigDecimal("2"), ConverterCategory.DATA, "GB", "MB")
        assertEquals("2,000", ExpressionFormatter.formatForDisplay(gbToMb!!, 6))

        val gibToMib = ConverterCatalog.convert(BigDecimal("1"), ConverterCategory.DATA, "GiB", "MiB")
        assertEquals("1,024", ExpressionFormatter.formatForDisplay(gibToMib!!, 6))
    }

    @Test
    fun inlineMathInConverterFieldEvaluatesBeforeConverting() {
        // Example from spec: 5*12 km -> 60 km -> 60,000 m
        val evaluated = CalculatorEngine.evaluate("5×12", isPreview = true) as EvaluationResult.Success
        assertEquals(0, evaluated.value.compareTo(BigDecimal("60")))
        val meters = ConverterCatalog.convert(evaluated.value, ConverterCategory.LENGTH, "km", "m")
        assertEquals("60,000", ExpressionFormatter.formatForDisplay(meters!!, 6))
    }

    @Test
    fun currencyConversionWorksOfflineUsingCachedUsdRates() {
        val cachedRates = mapOf(
            "USD" to BigDecimal.ONE,
            "EUR" to BigDecimal("0.92"),
            "GBP" to BigDecimal("0.79")
        )
        val usdToEur = ConverterCatalog.convert(
            value = BigDecimal("100"),
            category = ConverterCategory.CURRENCY,
            fromUnitId = "USD",
            toUnitId = "EUR",
            currencyRatesFromUsd = cachedRates
        )
        assertEquals("92", ExpressionFormatter.formatForDisplay(usdToEur!!, 2))

        val eurToGbp = ConverterCatalog.convert(
            value = BigDecimal("92"),
            category = ConverterCategory.CURRENCY,
            fromUnitId = "EUR",
            toUnitId = "GBP",
            currencyRatesFromUsd = cachedRates
        )
        assertEquals("79", ExpressionFormatter.formatForDisplay(eurToGbp!!, 2))
    }

    @Test
    fun currencyClientOnlyAllowsTrustedHttpsEndpoints() {
        assertTrue(CurrencyRateClient.isAllowedEndpoint("https://open.er-api.com/v6/latest/USD"))
        assertTrue(CurrencyRateClient.isAllowedEndpoint("https://api.frankfurter.app/latest?from=USD"))
        assertFalse(CurrencyRateClient.isAllowedEndpoint("http://open.er-api.com/v6/latest/USD"))
        assertFalse(CurrencyRateClient.isAllowedEndpoint("https://untrusted.example.com/rates"))
    }

    @Test
    fun bmiCalculatesCorrectlyForMetricAndImperialAndCategories() {
        val normalMetric = ConverterCatalog.calculateBmi(
            unitSystem = UnitSystem.METRIC,
            heightCmOrFeet = BigDecimal("175"),
            weightKgOrLb = BigDecimal("70")
        )
        assertNotNull(normalMetric)
        assertEquals("22.9", normalMetric!!.formattedBmi)
        assertEquals(BmiCategory.NORMAL, normalMetric.category)

        val underweight = ConverterCatalog.calculateBmi(
            unitSystem = UnitSystem.METRIC,
            heightCmOrFeet = BigDecimal("180"),
            weightKgOrLb = BigDecimal("55")
        )
        assertEquals(BmiCategory.UNDERWEIGHT, underweight!!.category)

        val overweight = ConverterCatalog.calculateBmi(
            unitSystem = UnitSystem.METRIC,
            heightCmOrFeet = BigDecimal("170"),
            weightKgOrLb = BigDecimal("80")
        )
        assertEquals(BmiCategory.OVERWEIGHT, overweight!!.category)

        val obese = ConverterCatalog.calculateBmi(
            unitSystem = UnitSystem.METRIC,
            heightCmOrFeet = BigDecimal("170"),
            weightKgOrLb = BigDecimal("95")
        )
        assertEquals(BmiCategory.OBESE, obese!!.category)

        val imperialNormal = ConverterCatalog.calculateBmi(
            unitSystem = UnitSystem.IMPERIAL,
            heightCmOrFeet = BigDecimal("5"),
            heightInches = BigDecimal("9"),
            weightKgOrLb = BigDecimal("154")
        )
        assertNotNull(imperialNormal)
        assertEquals("22.7", imperialNormal!!.formattedBmi)
        assertEquals(BmiCategory.NORMAL, imperialNormal.category)
    }
}
