package com.example.data.currency

import com.example.data.settings.RatesUpdateFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

data class CachedCurrencyRates(
    val ratesFromUsd: Map<String, BigDecimal> = emptyMap(),
    val updatedAtMillis: Long? = null
) {
    val isAvailable: Boolean get() = ratesFromUsd.isNotEmpty()
}

class CurrencyRateRepository(
    private val currencyRateDao: CurrencyRateDao
) {
    val cachedRates: Flow<CachedCurrencyRates> = currencyRateDao.observeAllRates()
        .map { entities ->
            if (entities.isEmpty()) {
                CachedCurrencyRates()
            } else {
                val map = LinkedHashMap<String, BigDecimal>(entities.size)
                var latestTs: Long? = null
                for (entity in entities) {
                    val bd = entity.rateFromUsd.toBigDecimalOrNull()
                    if (bd != null && bd.signum() > 0) {
                        map[entity.code] = bd
                    }
                    if (latestTs == null || entity.updatedAtMillis > latestTs) {
                        latestTs = entity.updatedAtMillis
                    }
                }
                CachedCurrencyRates(
                    ratesFromUsd = map,
                    updatedAtMillis = latestTs
                )
            }
        }

    suspend fun shouldAutoRefresh(frequency: RatesUpdateFrequency): Boolean {
        val count = currencyRateDao.getRatesCount()
        if (count == 0) {
            return frequency != RatesUpdateFrequency.MANUAL
        }
        val intervalMs = frequency.intervalMillis ?: return false
        if (intervalMs == 0L) return true
        val lastUpdated = currencyRateDao.getLatestUpdatedTimestamp() ?: return true
        return (System.currentTimeMillis() - lastUpdated) >= intervalMs
    }

    suspend fun refreshRates(): CurrencyFetchResult {
        val result = CurrencyRateClient.fetchLatestUsdRates()
        if (result is CurrencyFetchResult.Success) {
            val entities = result.ratesFromUsd.map { (code, rate) ->
                CurrencyRateEntity(
                    code = code,
                    rateFromUsd = rate.toPlainString(),
                    updatedAtMillis = result.fetchedAtMillis
                )
            }
            currencyRateDao.replaceAllRates(entities)
        }
        return result
    }
}
