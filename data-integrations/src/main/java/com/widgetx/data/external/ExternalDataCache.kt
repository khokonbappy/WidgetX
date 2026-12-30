package com.widgetx.data.external

import android.content.Context
import com.widgetx.data.model.ForecastDay
import com.widgetx.data.model.GeocodedLocation
import com.widgetx.data.model.HourlyForecastPoint
import com.widgetx.data.model.MarketSnapshot
import com.widgetx.data.model.WeatherSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CachedHourlyPoint(
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int = 0,
)

@Serializable
private data class CachedForecastDay(
    val isoDate: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val weatherCode: Int = 0,
    val conditionLabel: String = "Variable",
)

@Serializable
private data class CachedWeatherRecord(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val feelsLikeC: Double? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Double? = null,
    val weatherCode: Int = 0,
    val conditionLabel: String,
    val fetchedAtMillis: Long,
    val sourceLabel: String = "Open-Meteo",
    val hourlyPoints: List<CachedHourlyPoint> = emptyList(),
    val forecastDays: List<CachedForecastDay> = emptyList(),
)

@Serializable
private data class CachedMarketRecord(
    val fxBase: String,
    val fxRates: Map<String, Double>,
    val cryptoUsd: Map<String, Double>,
    val fetchedAtMillis: Long,
)

/**
 * Local SharedPreferences JSON cache for real external API snapshots.
 * Enables honest offline/stale rendering without inventing fake fallback numbers.
 */
class ExternalDataCache(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun saveWeatherLocation(location: GeocodedLocation) {
        prefs.edit()
            .putString(KEY_LOC_NAME, location.name)
            .putString(KEY_LOC_COUNTRY, location.country)
            .putString(KEY_LOC_LAT, location.latitude.toString())
            .putString(KEY_LOC_LON, location.longitude.toString())
            .apply()
    }

    fun getWeatherLocation(): GeocodedLocation? {
        val name = prefs.getString(KEY_LOC_NAME, null) ?: return null
        val lat = prefs.getString(KEY_LOC_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LOC_LON, null)?.toDoubleOrNull() ?: return null
        val country = prefs.getString(KEY_LOC_COUNTRY, null)
        return GeocodedLocation(name = name, country = country, latitude = lat, longitude = lon)
    }

    fun setAutoLocationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_LOC, enabled).apply()
    }

    fun isAutoLocationEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_LOC, false)

    fun saveWeather(snapshot: WeatherSnapshot) {
        val rec = CachedWeatherRecord(
            locationLabel = snapshot.locationLabel,
            latitude = snapshot.latitude,
            longitude = snapshot.longitude,
            temperatureC = snapshot.temperatureC,
            feelsLikeC = snapshot.feelsLikeC,
            humidityPercent = snapshot.humidityPercent,
            windSpeedKmh = snapshot.windSpeedKmh,
            weatherCode = snapshot.weatherCode,
            conditionLabel = snapshot.conditionLabel,
            fetchedAtMillis = snapshot.fetchedAtMillis,
            sourceLabel = snapshot.sourceLabel,
            hourlyPoints = snapshot.hourlyPoints.map {
                CachedHourlyPoint(it.hourLabel, it.temperatureC, it.weatherCode)
            },
            forecastDays = snapshot.forecastDays.map {
                CachedForecastDay(it.isoDate, it.tempMaxC, it.tempMinC, it.weatherCode, it.conditionLabel)
            },
        )
        prefs.edit().putString(KEY_WEATHER_JSON, json.encodeToString(CachedWeatherRecord.serializer(), rec)).apply()
    }

    fun getWeather(): WeatherSnapshot? = runCatching {
        val raw = prefs.getString(KEY_WEATHER_JSON, null) ?: return null
        val rec = json.decodeFromString(CachedWeatherRecord.serializer(), raw)
        WeatherSnapshot(
            locationLabel = rec.locationLabel,
            latitude = rec.latitude,
            longitude = rec.longitude,
            temperatureC = rec.temperatureC,
            feelsLikeC = rec.feelsLikeC,
            humidityPercent = rec.humidityPercent,
            windSpeedKmh = rec.windSpeedKmh,
            weatherCode = rec.weatherCode,
            conditionLabel = rec.conditionLabel,
            fetchedAtMillis = rec.fetchedAtMillis,
            sourceLabel = rec.sourceLabel,
            hourlyPoints = rec.hourlyPoints.map {
                HourlyForecastPoint(it.hourLabel, it.temperatureC, it.weatherCode)
            },
            forecastDays = rec.forecastDays.map {
                ForecastDay(it.isoDate, it.tempMaxC, it.tempMinC, it.weatherCode, it.conditionLabel)
            },
        )
    }.getOrNull()

    fun saveMarkets(snapshot: MarketSnapshot) {
        val rec = CachedMarketRecord(
            fxBase = snapshot.fxBase,
            fxRates = snapshot.fxRates,
            cryptoUsd = snapshot.cryptoUsd,
            fetchedAtMillis = snapshot.fetchedAtMillis,
        )
        prefs.edit().putString(KEY_MARKET_JSON, json.encodeToString(CachedMarketRecord.serializer(), rec)).apply()
    }

    fun getMarkets(): MarketSnapshot? = runCatching {
        val raw = prefs.getString(KEY_MARKET_JSON, null) ?: return null
        val rec = json.decodeFromString(CachedMarketRecord.serializer(), raw)
        MarketSnapshot(
            fxBase = rec.fxBase,
            fxRates = rec.fxRates,
            cryptoUsd = rec.cryptoUsd,
            fetchedAtMillis = rec.fetchedAtMillis,
        )
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "widgetx_external_cache"
        private const val KEY_LOC_NAME = "loc_name"
        private const val KEY_LOC_COUNTRY = "loc_country"
        private const val KEY_LOC_LAT = "loc_lat"
        private const val KEY_LOC_LON = "loc_lon"
        private const val KEY_AUTO_LOC = "auto_loc_enabled"
        private const val KEY_WEATHER_JSON = "weather_json"
        private const val KEY_MARKET_JSON = "market_json"
        const val STALE_THRESHOLD_MILLIS = 2L * 60L * 60L * 1000L // 2 hours
    }
}
