package com.widgetx.data.external

import com.widgetx.core.network.HttpClientProvider
import com.widgetx.data.model.DataFeedState
import com.widgetx.data.model.MarketSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException

/**
 * Fetches live FX rates (Frankfurter) and Crypto spot prices (CoinGecko) using free, keyless APIs.
 */
class MarketFeedProvider(
    private val cache: ExternalDataCache,
) {
    suspend fun refreshMarkets(): DataFeedState<MarketSnapshot> = withContext(Dispatchers.IO) {
        val cached = cache.getMarkets()
        var fxResult: Pair<String, Map<String, Double>>? = null
        var cryptoResult: Map<String, Double>? = null
        var lastError: String? = null

        try {
            val fxReq = Request.Builder()
                .url("https://api.frankfurter.app/latest?from=USD&to=EUR,GBP,JPY")
                .get()
                .build()
            HttpClientProvider.client.newCall(fxReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    fxResult = ExternalFeedParser.parseFrankfurterFx(resp.body?.string().orEmpty())
                } else {
                    lastError = "FX HTTP ${resp.code}"
                }
            }
        } catch (_: IOException) {
            lastError = "Offline"
        }

        try {
            val cryptoReq = Request.Builder()
                .url("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum&vs_currencies=usd")
                .get()
                .build()
            HttpClientProvider.client.newCall(cryptoReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    cryptoResult = ExternalFeedParser.parseCoinGeckoPrices(resp.body?.string().orEmpty())
                } else if (lastError == null) {
                    lastError = "Crypto HTTP ${resp.code}"
                }
            }
        } catch (_: IOException) {
            if (lastError == null) lastError = "Offline"
        }

        val merged = ExternalFeedParser.mergeMarketSnapshot(fxResult, cryptoResult)
        if (merged != null) {
            cache.saveMarkets(merged)
            DataFeedState.Fresh(merged, merged.fetchedAtMillis)
        } else if (cached != null) {
            DataFeedState.Stale(cached, cached.fetchedAtMillis, lastError ?: "Unavailable")
        } else {
            DataFeedState.Error(lastError ?: "No market data available.")
        }
    }

    fun readCachedState(): DataFeedState<MarketSnapshot> {
        val cached = cache.getMarkets() ?: return DataFeedState.NotConfigured
        val age = System.currentTimeMillis() - cached.fetchedAtMillis
        return if (age > ExternalDataCache.STALE_THRESHOLD_MILLIS) {
            DataFeedState.Stale(cached, cached.fetchedAtMillis, "Older than 2h")
        } else {
            DataFeedState.Fresh(cached, cached.fetchedAtMillis)
        }
    }
}
