package com.example.converter

import com.example.data.settings.UnitSystem
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Currency
import java.util.Locale

enum class ConverterCategory(val key: String) {
    CURRENCY("currency"),
    LENGTH("length"),
    WEIGHT("weight"),
    TEMPERATURE("temperature"),
    AREA("area"),
    VOLUME("volume"),
    SPEED("speed"),
    TIME("time"),
    DATA("data");

    companion object {
        fun fromKey(key: String?): ConverterCategory =
            entries.firstOrNull { it.key == key } ?: CURRENCY
    }
}

data class ConverterUnit(
    val id: String,
    val name: String,
    val symbol: String,
    val factorToBase: BigDecimal = BigDecimal.ONE,
    val searchKeywords: String = ""
)

enum class BmiCategory {
    UNDERWEIGHT,
    NORMAL,
    OVERWEIGHT,
    OBESE
}

data class BmiResult(
    val bmi: BigDecimal,
    val formattedBmi: String,
    val category: BmiCategory,
    val healthyMinWeight: BigDecimal,
    val healthyMaxWeight: BigDecimal
)

object ConverterCatalog {

    private val MC = MathContext(24, RoundingMode.HALF_UP)

    private val POPULAR_CURRENCIES = listOf(
        ConverterUnit("USD", "US Dollar", "$", searchKeywords = "united states america dollar"),
        ConverterUnit("EUR", "Euro", "€", searchKeywords = "europe eurozone"),
        ConverterUnit("GBP", "British Pound", "£", searchKeywords = "uk united kingdom sterling"),
        ConverterUnit("JPY", "Japanese Yen", "¥", searchKeywords = "japan yen"),
        ConverterUnit("INR", "Indian Rupee", "₹", searchKeywords = "india rupee"),
        ConverterUnit("CAD", "Canadian Dollar", "CA$", searchKeywords = "canada dollar"),
        ConverterUnit("AUD", "Australian Dollar", "A$", searchKeywords = "australia dollar"),
        ConverterUnit("CHF", "Swiss Franc", "CHF", searchKeywords = "switzerland franc"),
        ConverterUnit("CNY", "Chinese Yuan", "¥", searchKeywords = "china renminbi rmb yuan"),
        ConverterUnit("HKD", "Hong Kong Dollar", "HK$", searchKeywords = "hong kong"),
        ConverterUnit("SGD", "Singapore Dollar", "S$", searchKeywords = "singapore"),
        ConverterUnit("NZD", "New Zealand Dollar", "NZ$", searchKeywords = "new zealand"),
        ConverterUnit("KRW", "South Korean Won", "₩", searchKeywords = "korea won"),
        ConverterUnit("MXN", "Mexican Peso", "MX$", searchKeywords = "mexico peso"),
        ConverterUnit("BRL", "Brazilian Real", "R$", searchKeywords = "brazil real"),
        ConverterUnit("SEK", "Swedish Krona", "kr", searchKeywords = "sweden krona"),
        ConverterUnit("NOK", "Norwegian Krone", "kr", searchKeywords = "norway krone"),
        ConverterUnit("DKK", "Danish Krone", "kr", searchKeywords = "denmark krone"),
        ConverterUnit("PLN", "Polish Zloty", "zł", searchKeywords = "poland zloty"),
        ConverterUnit("CZK", "Czech Koruna", "Kč", searchKeywords = "czech koruna"),
        ConverterUnit("TRY", "Turkish Lira", "₺", searchKeywords = "turkey lira"),
        ConverterUnit("ZAR", "South African Rand", "R", searchKeywords = "south africa rand"),
        ConverterUnit("AED", "UAE Dirham", "د.إ", searchKeywords = "dubai emirates uae dirham"),
        ConverterUnit("SAR", "Saudi Riyal", "﷼", searchKeywords = "saudi arabia riyal"),
        ConverterUnit("THB", "Thai Baht", "฿", searchKeywords = "thailand baht"),
        ConverterUnit("IDR", "Indonesian Rupiah", "Rp", searchKeywords = "indonesia rupiah"),
        ConverterUnit("MYR", "Malaysian Ringgit", "RM", searchKeywords = "malaysia ringgit"),
        ConverterUnit("PHP", "Philippine Peso", "₱", searchKeywords = "philippines peso"),
        ConverterUnit("VND", "Vietnamese Dong", "₫", searchKeywords = "vietnam dong"),
        ConverterUnit("TWD", "New Taiwan Dollar", "NT$", searchKeywords = "taiwan dollar"),
        ConverterUnit("ILS", "Israeli New Shekel", "₪", searchKeywords = "israel shekel"),
        ConverterUnit("PKR", "Pakistani Rupee", "₨", searchKeywords = "pakistan rupee"),
        ConverterUnit("EGP", "Egyptian Pound", "E£", searchKeywords = "egypt pound"),
        ConverterUnit("NGN", "Nigerian Naira", "₦", searchKeywords = "nigeria naira"),
        ConverterUnit("ARS", "Argentine Peso", "AR$", searchKeywords = "argentina peso"),
        ConverterUnit("CLP", "Chilean Peso", "CL$", searchKeywords = "chile peso"),
        ConverterUnit("COP", "Colombian Peso", "CO$", searchKeywords = "colombia peso"),
        ConverterUnit("UAH", "Ukrainian Hryvnia", "₴", searchKeywords = "ukraine hryvnia")
    )

    val popularCurrencies: List<ConverterUnit> = POPULAR_CURRENCIES

    // Base: meter (m)
    private val LENGTH_UNITS = listOf(
        ConverterUnit("mm", "Millimeter", "mm", BigDecimal("0.001")),
        ConverterUnit("cm", "Centimeter", "cm", BigDecimal("0.01")),
        ConverterUnit("m", "Meter", "m", BigDecimal.ONE),
        ConverterUnit("km", "Kilometer", "km", BigDecimal("1000")),
        ConverterUnit("in", "Inch", "in", BigDecimal("0.0254")),
        ConverterUnit("ft", "Foot", "ft", BigDecimal("0.3048"), "feet"),
        ConverterUnit("yd", "Yard", "yd", BigDecimal("0.9144")),
        ConverterUnit("mi", "Mile", "mi", BigDecimal("1609.344")),
        ConverterUnit("nmi", "Nautical mile", "nmi", BigDecimal("1852")),
        ConverterUnit("um", "Micrometer", "μm", BigDecimal("0.000001"), "micron")
    )

    // Base: kilogram (kg)
    private val WEIGHT_UNITS = listOf(
        ConverterUnit("mg", "Milligram", "mg", BigDecimal("0.000001")),
        ConverterUnit("g", "Gram", "g", BigDecimal("0.001")),
        ConverterUnit("kg", "Kilogram", "kg", BigDecimal.ONE),
        ConverterUnit("t", "Metric ton", "t", BigDecimal("1000"), "tonne"),
        ConverterUnit("oz", "Ounce", "oz", BigDecimal("0.028349523125")),
        ConverterUnit("lb", "Pound", "lb", BigDecimal("0.45359237"), "lbs"),
        ConverterUnit("st", "Stone", "st", BigDecimal("6.35029318")),
        ConverterUnit("ton_us", "US short ton", "ton", BigDecimal("907.18474"))
    )

    // Temperature uses exact affine equations
    private val TEMPERATURE_UNITS = listOf(
        ConverterUnit("c", "Celsius", "°C", searchKeywords = "centigrade"),
        ConverterUnit("f", "Fahrenheit", "°F"),
        ConverterUnit("k", "Kelvin", "K")
    )

    // Base: square meter (m²)
    private val AREA_UNITS = listOf(
        ConverterUnit("mm2", "Square millimeter", "mm²", BigDecimal("0.000001")),
        ConverterUnit("cm2", "Square centimeter", "cm²", BigDecimal("0.0001")),
        ConverterUnit("m2", "Square meter", "m²", BigDecimal.ONE),
        ConverterUnit("ha", "Hectare", "ha", BigDecimal("10000")),
        ConverterUnit("km2", "Square kilometer", "km²", BigDecimal("1000000")),
        ConverterUnit("in2", "Square inch", "in²", BigDecimal("0.00064516")),
        ConverterUnit("ft2", "Square foot", "ft²", BigDecimal("0.09290304"), "sqft"),
        ConverterUnit("yd2", "Square yard", "yd²", BigDecimal("0.83612736")),
        ConverterUnit("ac", "Acre", "ac", BigDecimal("4046.8564224")),
        ConverterUnit("mi2", "Square mile", "mi²", BigDecimal("2589988.110336"))
    )

    // Base: liter (L)
    private val VOLUME_UNITS = listOf(
        ConverterUnit("ml", "Milliliter", "mL", BigDecimal("0.001")),
        ConverterUnit("cl", "Centiliter", "cL", BigDecimal("0.01")),
        ConverterUnit("l", "Liter", "L", BigDecimal.ONE, "litre"),
        ConverterUnit("m3", "Cubic meter", "m³", BigDecimal("1000")),
        ConverterUnit("tsp", "Teaspoon (US)", "tsp", BigDecimal("0.00492892159375")),
        ConverterUnit("tbsp", "Tablespoon (US)", "tbsp", BigDecimal("0.01478676478125")),
        ConverterUnit("floz", "Fluid ounce (US)", "fl oz", BigDecimal("0.0295735295625")),
        ConverterUnit("cup", "Cup (US)", "cup", BigDecimal("0.2365882365")),
        ConverterUnit("pt", "Pint (US)", "pt", BigDecimal("0.473176473")),
        ConverterUnit("qt", "Quart (US)", "qt", BigDecimal("0.946352946")),
        ConverterUnit("gal_us", "Gallon (US)", "gal", BigDecimal("3.785411784")),
        ConverterUnit("gal_uk", "Gallon (UK)", "gal UK", BigDecimal("4.54609"))
    )

    // Base: meters per second (m/s)
    private val SPEED_UNITS = listOf(
        ConverterUnit("ms", "Meters per second", "m/s", BigDecimal.ONE),
        ConverterUnit("kmh", "Kilometers per hour", "km/h", BigDecimal("1").divide(BigDecimal("3.6"), MC), "kph"),
        ConverterUnit("mph", "Miles per hour", "mph", BigDecimal("0.44704")),
        ConverterUnit("fts", "Feet per second", "ft/s", BigDecimal("0.3048")),
        ConverterUnit("kn", "Knot", "kn", BigDecimal("1852").divide(BigDecimal("3600"), MC), "knots"),
        ConverterUnit("mach", "Mach (sea level)", "Ma", BigDecimal("340.29"))
    )

    // Base: second (s)
    private val TIME_UNITS = listOf(
        ConverterUnit("ms_t", "Millisecond", "ms", BigDecimal("0.001")),
        ConverterUnit("s", "Second", "s", BigDecimal.ONE),
        ConverterUnit("min", "Minute", "min", BigDecimal("60")),
        ConverterUnit("h", "Hour", "h", BigDecimal("3600")),
        ConverterUnit("d", "Day", "d", BigDecimal("86400")),
        ConverterUnit("wk", "Week", "wk", BigDecimal("604800")),
        ConverterUnit("mo", "Month (avg)", "mo", BigDecimal("2629746")),
        ConverterUnit("yr", "Year (avg)", "yr", BigDecimal("31556952"))
    )

    // Base: byte (B)
    private val DATA_UNITS = listOf(
        ConverterUnit("bit", "Bit", "b", BigDecimal("0.125")),
        ConverterUnit("B", "Byte", "B", BigDecimal.ONE),
        ConverterUnit("KB", "Kilobyte (1000 B)", "KB", BigDecimal("1000")),
        ConverterUnit("MB", "Megabyte (1000 KB)", "MB", BigDecimal("1000000")),
        ConverterUnit("GB", "Gigabyte (1000 MB)", "GB", BigDecimal("1000000000")),
        ConverterUnit("TB", "Terabyte (1000 GB)", "TB", BigDecimal("1000000000000")),
        ConverterUnit("PB", "Petabyte (1000 TB)", "PB", BigDecimal("1000000000000000")),
        ConverterUnit("KiB", "Kibibyte (1024 B)", "KiB", BigDecimal("1024")),
        ConverterUnit("MiB", "Mebibyte (1024 KiB)", "MiB", BigDecimal("1048576")),
        ConverterUnit("GiB", "Gibibyte (1024 MiB)", "GiB", BigDecimal("1073741824")),
        ConverterUnit("TiB", "Tebibyte (1024 GiB)", "TiB", BigDecimal("1099511627776"))
    )

    fun unitsForCategory(
        category: ConverterCategory,
        availableCurrencyCodes: Set<String> = emptySet()
    ): List<ConverterUnit> {
        return when (category) {
            ConverterCategory.CURRENCY -> buildCurrencyList(availableCurrencyCodes)
            ConverterCategory.LENGTH -> LENGTH_UNITS
            ConverterCategory.WEIGHT -> WEIGHT_UNITS
            ConverterCategory.TEMPERATURE -> TEMPERATURE_UNITS
            ConverterCategory.AREA -> AREA_UNITS
            ConverterCategory.VOLUME -> VOLUME_UNITS
            ConverterCategory.SPEED -> SPEED_UNITS
            ConverterCategory.TIME -> TIME_UNITS
            ConverterCategory.DATA -> DATA_UNITS
        }
    }

    private fun buildCurrencyList(availableCodes: Set<String>): List<ConverterUnit> {
        if (availableCodes.isEmpty()) return POPULAR_CURRENCIES

        val popularById = POPULAR_CURRENCIES.associateBy { it.id }
        val result = mutableListOf<ConverterUnit>()

        // Popular currencies first (that exist in fetched rates)
        for (unit in POPULAR_CURRENCIES) {
            if (unit.id in availableCodes) {
                result.add(unit)
            }
        }
        // Any additional currencies returned by the API
        val extraCodes = availableCodes.filter { it !in popularById }.sorted()
        for (code in extraCodes) {
            val (displayName, symbol) = resolveCurrencyMetadata(code)
            result.add(ConverterUnit(id = code, name = displayName, symbol = symbol))
        }
        return result.ifEmpty { POPULAR_CURRENCIES }
    }

    private fun resolveCurrencyMetadata(code: String): Pair<String, String> {
        return try {
            val currency = Currency.getInstance(code)
            val name = currency.getDisplayName(Locale.getDefault())
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            val sym = currency.getSymbol(Locale.getDefault())
            name to sym
        } catch (_: Exception) {
            code to code
        }
    }

    fun defaultPairForCategory(
        category: ConverterCategory,
        defaultCurrency: String,
        unitSystem: UnitSystem
    ): Pair<String, String> {
        return when (category) {
            ConverterCategory.CURRENCY -> {
                val base = defaultCurrency.uppercase()
                val target = if (base == "EUR") "USD" else "EUR"
                base to target
            }
            ConverterCategory.LENGTH ->
                if (unitSystem == UnitSystem.IMPERIAL) "mi" to "km" else "km" to "mi"
            ConverterCategory.WEIGHT ->
                if (unitSystem == UnitSystem.IMPERIAL) "lb" to "kg" else "kg" to "lb"
            ConverterCategory.TEMPERATURE ->
                if (unitSystem == UnitSystem.IMPERIAL) "f" to "c" else "c" to "f"
            ConverterCategory.AREA ->
                if (unitSystem == UnitSystem.IMPERIAL) "ft2" to "m2" else "m2" to "ft2"
            ConverterCategory.VOLUME ->
                if (unitSystem == UnitSystem.IMPERIAL) "gal_us" to "l" else "l" to "gal_us"
            ConverterCategory.SPEED ->
                if (unitSystem == UnitSystem.IMPERIAL) "mph" to "kmh" else "kmh" to "mph"
            ConverterCategory.TIME -> "h" to "min"
            ConverterCategory.DATA -> "GB" to "MB"
        }
    }

    fun convert(
        value: BigDecimal,
        category: ConverterCategory,
        fromUnitId: String,
        toUnitId: String,
        currencyRatesFromUsd: Map<String, BigDecimal> = emptyMap()
    ): BigDecimal? {
        if (fromUnitId == toUnitId) return value

        if (category == ConverterCategory.CURRENCY) {
            val fromRate = currencyRatesFromUsd[fromUnitId] ?: return null
            val toRate = currencyRatesFromUsd[toUnitId] ?: return null
            if (fromRate.signum() <= 0 || toRate.signum() <= 0) return null
            // value (in fromCurrency) -> USD -> toCurrency
            return value.multiply(toRate, MC).divide(fromRate, MC)
        }

        if (category == ConverterCategory.TEMPERATURE) {
            return convertTemperature(value, fromUnitId, toUnitId)
        }

        val units = unitsForCategory(category)
        val from = units.firstOrNull { it.id == fromUnitId } ?: return null
        val to = units.firstOrNull { it.id == toUnitId } ?: return null
        val inBase = value.multiply(from.factorToBase, MC)
        return inBase.divide(to.factorToBase, MC)
    }

    private fun convertTemperature(value: BigDecimal, fromId: String, toId: String): BigDecimal? {
        val five = BigDecimal("5")
        val nine = BigDecimal("9")
        val thirtyTwo = BigDecimal("32")
        val kelvinOffset = BigDecimal("273.15")

        val celsius = when (fromId) {
            "c" -> value
            "f" -> value.subtract(thirtyTwo, MC).multiply(five, MC).divide(nine, MC)
            "k" -> value.subtract(kelvinOffset, MC)
            else -> return null
        }

        return when (toId) {
            "c" -> celsius
            "f" -> celsius.multiply(nine, MC).divide(five, MC).add(thirtyTwo, MC)
            "k" -> celsius.add(kelvinOffset, MC)
            else -> null
        }
    }

    /**
     * Calculates BMI using exact BigDecimal arithmetic.
     * Supports Metric (cm, kg) and Imperial (ft, in, lb).
     */
    fun calculateBmi(
        unitSystem: UnitSystem,
        heightCmOrFeet: BigDecimal?,
        heightInches: BigDecimal? = null,
        weightKgOrLb: BigDecimal?
    ): BmiResult? {
        if (heightCmOrFeet == null || weightKgOrLb == null) return null
        if (weightKgOrLb.signum() <= 0) return null

        val bmi: BigDecimal
        val minHealthyWeight: BigDecimal
        val maxHealthyWeight: BigDecimal

        val lowThreshold = BigDecimal("18.5")
        val highThreshold = BigDecimal("24.9")

        if (unitSystem == UnitSystem.METRIC) {
            if (heightCmOrFeet.signum() <= 0) return null
            val heightMeters = heightCmOrFeet.divide(BigDecimal("100"), MC)
            val heightSq = heightMeters.multiply(heightMeters, MC)
            if (heightSq.signum() <= 0) return null
            bmi = weightKgOrLb.divide(heightSq, MC)
            minHealthyWeight = lowThreshold.multiply(heightSq, MC).setScale(1, RoundingMode.HALF_UP)
            maxHealthyWeight = highThreshold.multiply(heightSq, MC).setScale(1, RoundingMode.HALF_UP)
        } else {
            val extraInches = heightInches ?: BigDecimal.ZERO
            if (heightCmOrFeet.signum() < 0 || extraInches.signum() < 0) return null
            val totalInches = heightCmOrFeet.multiply(BigDecimal("12"), MC).add(extraInches, MC)
            if (totalInches.signum() <= 0) return null
            val inchesSq = totalInches.multiply(totalInches, MC)
            val imperialFactor = BigDecimal("703")
            bmi = weightKgOrLb.multiply(imperialFactor, MC).divide(inchesSq, MC)
            minHealthyWeight = lowThreshold.multiply(inchesSq, MC)
                .divide(imperialFactor, MC)
                .setScale(1, RoundingMode.HALF_UP)
            maxHealthyWeight = highThreshold.multiply(inchesSq, MC)
                .divide(imperialFactor, MC)
                .setScale(1, RoundingMode.HALF_UP)
        }

        val roundedBmi = bmi.setScale(1, RoundingMode.HALF_UP)
        val category = when {
            roundedBmi < BigDecimal("18.5") -> BmiCategory.UNDERWEIGHT
            roundedBmi < BigDecimal("25.0") -> BmiCategory.NORMAL
            roundedBmi < BigDecimal("30.0") -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }

        return BmiResult(
            bmi = roundedBmi,
            formattedBmi = roundedBmi.toPlainString(),
            category = category,
            healthyMinWeight = minHealthyWeight,
            healthyMaxWeight = maxHealthyWeight
        )
    }
}
