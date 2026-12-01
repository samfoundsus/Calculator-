package com.example.data.currency

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.math.BigDecimal
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

sealed interface CurrencyFetchResult {
    data class Success(
        val ratesFromUsd: Map<String, BigDecimal>,
        val fetchedAtMillis: Long
    ) : CurrencyFetchResult

    data object NoInternet : CurrencyFetchResult
    data object Failed : CurrencyFetchResult
}

/**
 * Fetches latest USD-based exchange rates from free, keyless HTTPS endpoints.
 * Primary: open.er-api.com (160+ currencies, no API key).
 * Fallback: api.frankfurter.app (ECB rates, no API key).
 */
object CurrencyRateClient {

    private const val PRIMARY_ENDPOINT = "https://open.er-api.com/v6/latest/USD"
    private const val FALLBACK_ENDPOINT = "https://api.frankfurter.app/latest?from=USD"
    private val ALLOWED_HOSTS = setOf("open.er-api.com", "api.frankfurter.app")
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private val CURRENCY_CODE_REGEX = Regex("^[A-Z]{3}$")

    suspend fun fetchLatestUsdRates(): CurrencyFetchResult = withContext(Dispatchers.IO) {
        val primary = fetchFromEndpoint(PRIMARY_ENDPOINT)
        if (primary is CurrencyFetchResult.Success) {
            return@withContext primary
        }
        val fallback = fetchFromEndpoint(FALLBACK_ENDPOINT)
        if (fallback is CurrencyFetchResult.Success) {
            return@withContext fallback
        }
        if (primary is CurrencyFetchResult.NoInternet || fallback is CurrencyFetchResult.NoInternet) {
            CurrencyFetchResult.NoInternet
        } else {
            CurrencyFetchResult.Failed
        }
    }

    private fun fetchFromEndpoint(endpointUrl: String): CurrencyFetchResult {
        if (!isAllowedEndpoint(endpointUrl)) return CurrencyFetchResult.Failed

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Calculator-Android-Converter")
            }

            if (connection.responseCode !in 200..299) {
                return CurrencyFetchResult.Failed
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val ratesJson = json.optJSONObject("rates") ?: return CurrencyFetchResult.Failed

            val parsed = LinkedHashMap<String, BigDecimal>()
            parsed["USD"] = BigDecimal.ONE

            val keys = ratesJson.keys()
            while (keys.hasNext()) {
                val code = keys.next().uppercase()
                if (!CURRENCY_CODE_REGEX.matches(code)) continue
                val rawValue = ratesJson.opt(code) ?: continue
                val rate = try {
                    BigDecimal(rawValue.toString())
                } catch (_: NumberFormatException) {
                    null
                }
                if (rate != null && rate.signum() > 0) {
                    parsed[code] = rate
                }
            }

            if (parsed.size < 2) {
                CurrencyFetchResult.Failed
            } else {
                CurrencyFetchResult.Success(
                    ratesFromUsd = parsed,
                    fetchedAtMillis = System.currentTimeMillis()
                )
            }
        } catch (_: UnknownHostException) {
            CurrencyFetchResult.NoInternet
        } catch (_: ConnectException) {
            CurrencyFetchResult.NoInternet
        } catch (_: SocketTimeoutException) {
            CurrencyFetchResult.NoInternet
        } catch (_: Exception) {
            CurrencyFetchResult.Failed
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isAllowedEndpoint(urlString: String): Boolean {
        return try {
            val url = URL(urlString)
            url.protocol.equals("https", ignoreCase = true) &&
                url.host.lowercase() in ALLOWED_HOSTS
        } catch (_: Exception) {
            false
        }
    }
}
