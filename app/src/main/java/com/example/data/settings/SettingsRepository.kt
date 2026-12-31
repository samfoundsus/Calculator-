package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.calculatorSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calculator_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CONTRAST_LEVEL = stringPreferencesKey("contrast_level")
        val APP_FONT = stringPreferencesKey("app_font")
        val APP_ANIMATIONS = booleanPreferencesKey("app_animations")
        val KEY_ANIMATIONS = booleanPreferencesKey("key_animations")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val HISTORY_LIMIT = stringPreferencesKey("history_limit")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val LATEST_KNOWN_VERSION_TAG = stringPreferencesKey("latest_known_version_tag")
        val LATEST_KNOWN_CHANGELOG = stringPreferencesKey("latest_known_changelog")
        val MEMORY_VALUE = stringPreferencesKey("memory_value")
        val LAST_ANSWER_VALUE = stringPreferencesKey("last_answer_value")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val DEFAULT_UNIT_SYSTEM = stringPreferencesKey("default_unit_system")
        val RATES_UPDATE_FREQUENCY = stringPreferencesKey("rates_update_frequency")
        val LAST_CONVERTER_CATEGORY = stringPreferencesKey("last_converter_category")

        const val CATEGORY_PAIR_PREFIX = "converter_pair_"
    }

    val settingsFlow: Flow<CalculatorSettings> = context.calculatorSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val rememberedPairs = LinkedHashMap<String, Pair<String, String>>()
            for ((key, value) in prefs.asMap()) {
                val name = key.name
                if (name.startsWith(Keys.CATEGORY_PAIR_PREFIX) && value is String) {
                    val parts = value.split("|")
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        val categoryKey = name.removePrefix(Keys.CATEGORY_PAIR_PREFIX)
                        rememberedPairs[categoryKey] = parts[0] to parts[1]
                    }
                }
            }

            CalculatorSettings(
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
                contrastLevel = ContrastLevel.fromKey(prefs[Keys.CONTRAST_LEVEL]),
                appFont = AppFont.fromKey(prefs[Keys.APP_FONT]),
                appAnimations = prefs[Keys.APP_ANIMATIONS] ?: true,
                keyAnimations = prefs[Keys.KEY_ANIMATIONS] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                decimalPrecision = (prefs[Keys.DECIMAL_PRECISION]
                    ?: CalculatorSettings.DEFAULT_DECIMAL_PRECISION)
                    .coerceIn(
                        CalculatorSettings.MIN_DECIMAL_PRECISION,
                        CalculatorSettings.MAX_DECIMAL_PRECISION
                    ),
                angleUnit = AngleUnit.fromKey(prefs[Keys.ANGLE_UNIT]),
                historyLimit = HistoryLimit.fromKey(prefs[Keys.HISTORY_LIMIT]),
                autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
                lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
                latestKnownVersionTag = prefs[Keys.LATEST_KNOWN_VERSION_TAG] ?: "",
                latestKnownChangelog = prefs[Keys.LATEST_KNOWN_CHANGELOG] ?: "",
                memoryValue = prefs[Keys.MEMORY_VALUE]?.takeIf { it.isNotBlank() },
                lastAnswerValue = prefs[Keys.LAST_ANSWER_VALUE]?.takeIf { it.isNotBlank() },
                defaultCurrency = prefs[Keys.DEFAULT_CURRENCY]
                    ?.takeIf { it.length == 3 }
                    ?: CalculatorSettings.DEFAULT_CURRENCY,
                defaultUnitSystem = UnitSystem.fromKey(prefs[Keys.DEFAULT_UNIT_SYSTEM]),
                ratesUpdateFrequency = RatesUpdateFrequency.fromKey(prefs[Keys.RATES_UPDATE_FREQUENCY]),
                lastConverterCategory = prefs[Keys.LAST_CONVERTER_CATEGORY] ?: "currency",
                rememberedUnitPairs = rememberedPairs
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setContrastLevel(level: ContrastLevel) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.CONTRAST_LEVEL] = level.key
        }
    }

    suspend fun setAppFont(font: AppFont) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.APP_FONT] = font.key
        }
    }

    suspend fun setAppAnimations(enabled: Boolean) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.APP_ANIMATIONS] = enabled
        }
    }

    suspend fun setKeyAnimations(enabled: Boolean) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.KEY_ANIMATIONS] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setDecimalPrecision(precision: Int) {
        val clamped = precision.coerceIn(
            CalculatorSettings.MIN_DECIMAL_PRECISION,
            CalculatorSettings.MAX_DECIMAL_PRECISION
        )
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.DECIMAL_PRECISION] = clamped
        }
    }

    suspend fun setAngleUnit(unit: AngleUnit) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.ANGLE_UNIT] = unit.key
        }
    }

    suspend fun setHistoryLimit(limit: HistoryLimit) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.HISTORY_LIMIT] = limit.key
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }

    suspend fun recordUpdateCheck(
        timestampMs: Long,
        versionTag: String? = null,
        changelog: String? = null
    ) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_MS] = timestampMs
            if (!versionTag.isNullOrBlank()) {
                prefs[Keys.LATEST_KNOWN_VERSION_TAG] = versionTag
            }
            if (!changelog.isNullOrBlank()) {
                prefs[Keys.LATEST_KNOWN_CHANGELOG] = changelog
            }
        }
    }

    suspend fun setMemoryValue(value: String?) {
        context.calculatorSettingsDataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(Keys.MEMORY_VALUE)
            } else {
                prefs[Keys.MEMORY_VALUE] = value
            }
        }
    }

    suspend fun setLastAnswerValue(value: String?) {
        context.calculatorSettingsDataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(Keys.LAST_ANSWER_VALUE)
            } else {
                prefs[Keys.LAST_ANSWER_VALUE] = value
            }
        }
    }

    suspend fun setDefaultCurrency(currencyCode: String) {
        val normalized = currencyCode.trim().uppercase()
        if (normalized.length != 3) return
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CURRENCY] = normalized
        }
    }

    suspend fun setDefaultUnitSystem(system: UnitSystem) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_UNIT_SYSTEM] = system.key
        }
    }

    suspend fun setRatesUpdateFrequency(frequency: RatesUpdateFrequency) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.RATES_UPDATE_FREQUENCY] = frequency.key
        }
    }

    suspend fun setLastConverterCategory(categoryKey: String) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[Keys.LAST_CONVERTER_CATEGORY] = categoryKey
        }
    }

    suspend fun setRememberedUnitPair(categoryKey: String, fromId: String, toId: String) {
        context.calculatorSettingsDataStore.edit { prefs ->
            prefs[stringPreferencesKey("${Keys.CATEGORY_PAIR_PREFIX}$categoryKey")] = "$fromId|$toId"
        }
    }
}
