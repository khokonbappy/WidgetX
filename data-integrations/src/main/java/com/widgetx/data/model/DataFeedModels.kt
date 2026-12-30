package com.widgetx.data.model

/**
 * Lifecycle state for any asynchronous/external widget data source.
 * Guarantees honest UI representation of loading, error, offline, and stale states.
 */
sealed interface DataFeedState<out T> {
    data object NotConfigured : DataFeedState<Nothing>
    data object Loading : DataFeedState<Nothing>
    data class Fresh<T>(val data: T, val fetchedAtMillis: Long) : DataFeedState<T>
    data class Stale<T>(val data: T, val fetchedAtMillis: Long, val reason: String) : DataFeedState<T>
    data class Error(val message: String) : DataFeedState<Nothing>
}

data class HourlyForecastPoint(
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
)

data class ForecastDay(
    val isoDate: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val weatherCode: Int,
    val conditionLabel: String,
)

data class WeatherSnapshot(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val feelsLikeC: Double? = null,
    val humidityPercent: Int?,
    val windSpeedKmh: Double?,
    val weatherCode: Int,
    val conditionLabel: String,
    val fetchedAtMillis: Long,
    val sourceLabel: String = "Open-Meteo",
    val hourlyPoints: List<HourlyForecastPoint> = emptyList(),
    val forecastDays: List<ForecastDay> = emptyList(),
)

data class MarketSnapshot(
    val fxBase: String,
    val fxRates: Map<String, Double>,
    val cryptoUsd: Map<String, Double>,
    val fetchedAtMillis: Long,
)

data class GeocodedLocation(
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
) {
    val displayLabel: String
        get() = if (country.isNullOrBlank()) name else "$name, $country"
}
