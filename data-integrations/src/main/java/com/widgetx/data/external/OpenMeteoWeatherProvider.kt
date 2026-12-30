package com.widgetx.data.external

import com.widgetx.core.network.HttpClientProvider
import com.widgetx.data.model.DataFeedState
import com.widgetx.data.model.GeocodedLocation
import com.widgetx.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale

/**
 * Fetches live weather using free, keyless public APIs:
 * 1. Primary: Open-Meteo (feels-like, humidity, wind, hourly, 7-day forecast)
 * 2. Fallback: wttr.in (?format=j1) when Open-Meteo fails or is unavailable
 * 3. Reverse geocoding: BigDataCloud (keyless) when auto-detecting device coordinates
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

    suspend fun configureCoordinatesAndFetch(lat: Double, lon: Double): DataFeedState<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            val fallbackLabel = String.format(Locale.US, "%.2f, %.2f", lat, lon)
            val resolved = runCatching {
                val revUrl = "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                    "?latitude=$lat&longitude=$lon&localityLanguage=en"
                val req = Request.Builder().url(revUrl).get().build()
                HttpClientProvider.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        ExternalFeedParser.parseReverseGeocode(resp.body?.string().orEmpty(), lat, lon)
                    } else null
                }
            }.getOrNull() ?: GeocodedLocation(name = fallbackLabel, country = null, latitude = lat, longitude = lon)

            cache.saveWeatherLocation(resolved)
            fetchForConfiguredLocation()
        }

    suspend fun fetchForConfiguredLocation(): DataFeedState<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val location = cache.getWeatherLocation() ?: return@withContext DataFeedState.NotConfigured
        val cached = cache.getWeather()

        // 1. Primary: Open-Meteo (current + feels-like + humidity + wind + hourly + 7-day daily)
        val primaryUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${location.latitude}&longitude=${location.longitude}" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code" +
            "&forecast_days=7" +
            "&timezone=auto"

        var primaryError = "Open-Meteo unavailable"
        val primarySnapshot = try {
            HttpClientProvider.client.newCall(Request.Builder().url(primaryUrl).get().build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    ExternalFeedParser.parseOpenMeteoWeather(resp.body?.string().orEmpty(), location)
                } else {
                    primaryError = "Open-Meteo HTTP ${resp.code}"
                    null
                }
            }
        } catch (_: IOException) {
            primaryError = "Offline"
            null
        }

        if (primarySnapshot != null) {
            cache.saveWeather(primarySnapshot)
            return@withContext DataFeedState.Fresh(primarySnapshot, primarySnapshot.fetchedAtMillis)
        }

        // 2. Fallback: wttr.in keyless JSON API
        val fallbackUrl = String.format(Locale.US, "https://wttr.in/%.4f,%.4f?format=j1", location.latitude, location.longitude)
        val fallbackSnapshot = try {
            HttpClientProvider.client.newCall(Request.Builder().url(fallbackUrl).get().build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    ExternalFeedParser.parseWttrInWeather(resp.body?.string().orEmpty(), location)
                } else null
            }
        } catch (_: IOException) {
            null
        }

        if (fallbackSnapshot != null) {
            cache.saveWeather(fallbackSnapshot)
            return@withContext DataFeedState.Fresh(fallbackSnapshot, fallbackSnapshot.fetchedAtMillis)
        }

        // 3. Offline / Both providers failed -> honest Stale cache or Error
        if (cached != null) DataFeedState.Stale(cached, cached.fetchedAtMillis, primaryError)
        else DataFeedState.Error(primaryError)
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
}
