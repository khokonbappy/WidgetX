package com.widgetx.data.external

import com.widgetx.data.model.GeocodedLocation
import com.widgetx.data.model.MarketSnapshot
import com.widgetx.data.model.WeatherSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Pure Kotlin parsers for Open-Meteo Geocoding/Forecast, Frankfurter FX, and CoinGecko responses.
 * Returns null cleanly on malformed payloads rather than crashing or inventing fake data.
 */
object ExternalFeedParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseGeocoding(rawBody: String): GeocodedLocation? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val first = root["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
        val name = first["name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val lat = first["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val lon = first["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val country = first["country"]?.jsonPrimitive?.contentOrNull
        GeocodedLocation(name = name, country = country, latitude = lat, longitude = lon)
    }.getOrNull()

    fun parseOpenMeteoWeather(
        rawBody: String,
        location: GeocodedLocation,
        fetchedAtMillis: Long = System.currentTimeMillis(),
    ): WeatherSnapshot? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val current = root["current"]?.jsonObject ?: return@runCatching null
        val temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val humidity = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull
        val wind = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull
        val code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
        WeatherSnapshot(
            locationLabel = location.displayLabel,
            latitude = location.latitude,
            longitude = location.longitude,
            temperatureC = temp,
            humidityPercent = humidity,
            windSpeedKmh = wind,
            weatherCode = code,
            conditionLabel = wmoCodeToLabel(code),
            fetchedAtMillis = fetchedAtMillis,
        )
    }.getOrNull()

    fun parseFrankfurterFx(rawBody: String): Pair<String, Map<String, Double>>? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val base = root["base"]?.jsonPrimitive?.contentOrNull ?: "USD"
        val ratesObj = root["rates"]?.jsonObject ?: return@runCatching null
        val map = ratesObj.entries.mapNotNull { (currency, value) ->
            value.jsonPrimitive.doubleOrNull?.let { currency to it }
        }.toMap()
        if (map.isEmpty()) null else base to map
    }.getOrNull()

    fun parseCoinGeckoPrices(rawBody: String): Map<String, Double>? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val map = buildMap {
            root.entries.forEach { (coinId, element) ->
                val usd = element.jsonObject["usd"]?.jsonPrimitive?.doubleOrNull
                if (usd != null) put(coinId, usd)
            }
        }
        if (map.isEmpty()) null else map
    }.getOrNull()

    fun mergeMarketSnapshot(
        fxResult: Pair<String, Map<String, Double>>?,
        cryptoResult: Map<String, Double>?,
        fetchedAtMillis: Long = System.currentTimeMillis(),
    ): MarketSnapshot? {
        if (fxResult == null && cryptoResult == null) return null
        return MarketSnapshot(
            fxBase = fxResult?.first ?: "USD",
            fxRates = fxResult?.second ?: emptyMap(),
            cryptoUsd = cryptoResult ?: emptyMap(),
            fetchedAtMillis = fetchedAtMillis,
        )
    }

    fun wmoCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable"
    }
}
