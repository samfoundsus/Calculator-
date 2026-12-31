package com.example.data.settings

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AngleUnit(val key: String) {
    DEGREES("deg"),
    RADIANS("rad");

    companion object {
        fun fromKey(key: String?): AngleUnit =
            entries.firstOrNull { it.key == key } ?: DEGREES
    }
}

enum class HistoryLimit(val key: String, val maxEntries: Int?) {
    LIMIT_25("25", 25),
    LIMIT_50("50", 50),
    LIMIT_100("100", 100),
    LIMIT_200("200", 200),
    UNLIMITED("unlimited", null);

    companion object {
        fun fromKey(key: String?): HistoryLimit =
            entries.firstOrNull { it.key == key } ?: LIMIT_100
    }
}

enum class UnitSystem(val key: String) {
    METRIC("metric"),
    IMPERIAL("imperial");

    companion object {
        fun fromKey(key: String?): UnitSystem =
            entries.firstOrNull { it.key == key } ?: METRIC
    }
}

enum class RatesUpdateFrequency(val key: String, val intervalMillis: Long?) {
    ALWAYS("always", 0L),
    HOURS_6("6h", 6L * 60L * 60L * 1000L),
    DAILY("24h", 24L * 60L * 60L * 1000L),
    MANUAL("manual", null);

    companion object {
        fun fromKey(key: String?): RatesUpdateFrequency =
            entries.firstOrNull { it.key == key } ?: DAILY
    }
}

enum class AppFont(val key: String) {
    APP_FONT("google_sans"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): AppFont =
            entries.firstOrNull { it.key == key } ?: APP_FONT
    }
}

enum class ContrastLevel(val key: String) {
    DEFAULT("default"),
    MEDIUM("medium"),
    HIGH("high");

    companion object {
        fun fromKey(key: String?): ContrastLevel =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

data class CalculatorSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val contrastLevel: ContrastLevel = ContrastLevel.DEFAULT,
    val appFont: AppFont = AppFont.APP_FONT,
    val appAnimations: Boolean = true,
    val keyAnimations: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val decimalPrecision: Int = DEFAULT_DECIMAL_PRECISION,
    val angleUnit: AngleUnit = AngleUnit.DEGREES,
    val historyLimit: HistoryLimit = HistoryLimit.LIMIT_100,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
    val latestKnownVersionTag: String = "",
    val latestKnownChangelog: String = "",
    val memoryValue: String? = null,
    val lastAnswerValue: String? = null,
    val defaultCurrency: String = DEFAULT_CURRENCY,
    val defaultUnitSystem: UnitSystem = UnitSystem.METRIC,
    val ratesUpdateFrequency: RatesUpdateFrequency = RatesUpdateFrequency.DAILY,
    val lastConverterCategory: String = "currency",
    val rememberedUnitPairs: Map<String, Pair<String, String>> = emptyMap()
) {
    companion object {
        const val MIN_DECIMAL_PRECISION = 2
        const val MAX_DECIMAL_PRECISION = 15
        const val DEFAULT_DECIMAL_PRECISION = 10
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val DEFAULT_CURRENCY = "USD"
    }
}
