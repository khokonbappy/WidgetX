package com.widgetx.data.external

import com.widgetx.core.network.HttpClientProvider
import com.widgetx.data.model.DataFeedState
import com.widgetx.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder

/**
 * Fetches live weather via the free, keyless Open-Meteo Geocoding & Forecast APIs.
 * Falls back honestly to Stale (with cached data) or Error when offline or unavailable.
 */
class OpenMeteoWeatherProvider(
    private val cache: ExternalDataCache,
) {
    suspend fun configureCityAndFetch(cityQuery: String): DataFeedState<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val trimmed = cityQuery.trim()
        if (trimmed.isEmpty()) return@withContext DataFeedState.NotConfigured

        val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
        val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
        val geoReq = Request.Builder().url(geoUrl).get().build()

        val location = try {
            HttpClientProvider.client.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext DataFeedState.Error("Geocoding failed (HTTP ${resp.code}).")
                }
                ExternalFeedParser.parseGeocoding(resp.body?.string().orEmpty())
                    ?: return@withContext DataFeedState.Error("City \"$trimmed\" not found.")
            }
        } catch (_: IOException) {
            return@withContext DataFeedState.Error("Network unavailable while searching for city.")
        }

        cache.saveWeatherLocation(location)
        fetchForConfiguredLocation()
    }

    suspend fun fetchForConfiguredLocation(): DataFeedState<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val location = cache.getWeatherLocation() ?: return@withContext DataFeedState.NotConfigured
        val cached = cache.getWeather()

        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${location.latitude}&longitude=${location.longitude}" +
            "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&timezone=auto"

        val request = Request.Builder().url(url).get().build()
        try {
            HttpClientProvider.client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext staleOrError(cached, "Weather HTTP ${resp.code}")
                }
                val parsed = ExternalFeedParser.parseOpenMeteoWeather(
                    rawBody = resp.body?.string().orEmpty(),
                    location = location,
                ) ?: return@withContext staleOrError(cached, "Malformed weather response")

                cache.saveWeather(parsed)
                DataFeedState.Fresh(parsed, parsed.fetchedAtMillis)
            }
        } catch (_: IOException) {
            staleOrError(cached, "Offline")
        }
    }

    fun readCachedState(): DataFeedState<WeatherSnapshot> {
        val location = cache.getWeatherLocation() ?: return DataFeedState.NotConfigured
        val cached = cache.getWeather() ?: return DataFeedState.Error("No cached weather for ${location.displayLabel} yet.")
        val age = System.currentTimeMillis() - cached.fetchedAtMillis
        return if (age > ExternalDataCache.STALE_THRESHOLD_MILLIS) {
            DataFeedState.Stale(cached, cached.fetchedAtMillis, "Older than 2h")
        } else {
            DataFeedState.Fresh(cached, cached.fetchedAtMillis)
        }
    }

    private fun staleOrError(cached: WeatherSnapshot?, reason: String): DataFeedState<WeatherSnapshot> =
        if (cached != null) DataFeedState.Stale(cached, cached.fetchedAtMillis, reason)
        else DataFeedState.Error(reason)
}
