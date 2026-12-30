package com.widgetx.data.external

import com.widgetx.data.model.ForecastDay
import com.widgetx.data.model.GeocodedLocation
import com.widgetx.data.model.HourlyForecastPoint
import com.widgetx.data.model.MarketSnapshot
import com.widgetx.data.model.WeatherSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure Kotlin parsers for Open-Meteo (primary: current + feels-like + hourly + 7-day),
 * wttr.in (keyless fallback), BigDataCloud reverse geocoding, Frankfurter FX, and CoinGecko.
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

    fun parseReverseGeocode(rawBody: String, lat: Double, lon: Double): GeocodedLocation? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val city = root["city"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: root["locality"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: root["principalSubdivision"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@runCatching null
        val country = root["countryName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        GeocodedLocation(name = city, country = country, latitude = lat, longitude = lon)
    }.getOrNull()

    fun parseOpenMeteoWeather(
        rawBody: String,
        location: GeocodedLocation,
        fetchedAtMillis: Long = System.currentTimeMillis(),
    ): WeatherSnapshot? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val current = root["current"]?.jsonObject ?: return@runCatching null
        val temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val feelsLike = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull
        val humidity = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull
        val wind = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull
        val code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
        val currentTimePrefix = current["time"]?.jsonPrimitive?.contentOrNull?.take(13) // YYYY-MM-DDTHH

        val hourlyPoints = runCatching {
            val hourly = root["hourly"]?.jsonObject ?: return@runCatching emptyList()
            val times = hourly["time"]?.jsonArray.orEmpty()
            val temps = hourly["temperature_2m"]?.jsonArray.orEmpty()
            val codes = hourly["weather_code"]?.jsonArray.orEmpty()
            val count = minOf(times.size, temps.size)
            val startIdx = if (currentTimePrefix != null) {
                (0 until count).firstOrNull {
                    times[it].jsonPrimitive.contentOrNull?.startsWith(currentTimePrefix) == true
                } ?: 0
            } else 0
            (startIdx until minOf(count, startIdx + 8)).mapNotNull { idx ->
                val rawTime = times[idx].jsonPrimitive.contentOrNull ?: return@mapNotNull null
                val t = temps[idx].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                val hCode = codes.getOrNull(idx)?.jsonPrimitive?.intOrNull ?: 0
                val hhmm = if (rawTime.length >= 16) rawTime.substring(11, 16) else rawTime.takeLast(5)
                HourlyForecastPoint(hourLabel = hhmm, temperatureC = t, weatherCode = hCode)
            }
        }.getOrDefault(emptyList())

        val forecastDays = runCatching {
            val daily = root["daily"]?.jsonObject ?: return@runCatching emptyList()
            val dates = daily["time"]?.jsonArray.orEmpty()
            val highs = daily["temperature_2m_max"]?.jsonArray.orEmpty()
            val lows = daily["temperature_2m_min"]?.jsonArray.orEmpty()
            val codes = daily["weather_code"]?.jsonArray.orEmpty()
            val count = minOf(dates.size, highs.size, lows.size, 7)
            (0 until count).mapNotNull { idx ->
                val date = dates[idx].jsonPrimitive.contentOrNull ?: return@mapNotNull null
                val hi = highs[idx].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                val lo = lows[idx].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                val dCode = codes.getOrNull(idx)?.jsonPrimitive?.intOrNull ?: 0
                ForecastDay(
                    isoDate = date,
                    tempMaxC = hi,
                    tempMinC = lo,
                    weatherCode = dCode,
                    conditionLabel = wmoCodeToLabel(dCode),
                )
            }
        }.getOrDefault(emptyList())

        WeatherSnapshot(
            locationLabel = location.displayLabel,
            latitude = location.latitude,
            longitude = location.longitude,
            temperatureC = temp,
            feelsLikeC = feelsLike,
            humidityPercent = humidity,
            windSpeedKmh = wind,
            weatherCode = code,
            conditionLabel = wmoCodeToLabel(code),
            fetchedAtMillis = fetchedAtMillis,
            sourceLabel = "Open-Meteo",
            hourlyPoints = hourlyPoints,
            forecastDays = forecastDays,
        )
    }.getOrNull()

    /**
     * Parses free keyless wttr.in `?format=j1` JSON response as an automatic fallback
     * whenever Open-Meteo is unreachable or returns an error.
     */
    fun parseWttrInWeather(
        rawBody: String,
        location: GeocodedLocation,
        fetchedAtMillis: Long = System.currentTimeMillis(),
    ): WeatherSnapshot? = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val current = root["current_condition"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
        val temp = current["temp_C"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@runCatching null
        val feelsLike = current["FeelsLikeC"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
        val humidity = current["humidity"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
        val wind = current["windspeedKmph"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
        val desc = current["weatherDesc"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("value")?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifEmpty { "Variable" }

        val weatherDays = root["weather"]?.jsonArray.orEmpty()
        val forecastDays = weatherDays.take(7).mapNotNull { elem ->
            val obj = elem.jsonObject
            val date = obj["date"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val hi = obj["maxtempC"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            val lo = obj["mintempC"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            ForecastDay(
                isoDate = date,
                tempMaxC = hi,
                tempMinC = lo,
                weatherCode = 0,
                conditionLabel = desc,
            )
        }

        val hourlyPoints = weatherDays.firstOrNull()?.jsonObject?.get("hourly")?.jsonArray.orEmpty()
            .take(8)
            .mapNotNull { elem ->
                val obj = elem.jsonObject
                val t = obj["tempC"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
                val rawTime = obj["time"]?.jsonPrimitive?.contentOrNull ?: "0"
                val hh = (rawTime.toIntOrNull() ?: 0) / 100
                HourlyForecastPoint(
                    hourLabel = String.format(java.util.Locale.US, "%02d:00", hh.coerceIn(0, 23)),
                    temperatureC = t,
                    weatherCode = 0,
                )
            }

        WeatherSnapshot(
            locationLabel = location.displayLabel,
            latitude = location.latitude,
            longitude = location.longitude,
            temperatureC = temp,
            feelsLikeC = feelsLike,
            humidityPercent = humidity,
            windSpeedKmh = wind,
            weatherCode = 0,
            conditionLabel = desc,
            fetchedAtMillis = fetchedAtMillis,
            sourceLabel = "wttr.in",
            hourlyPoints = hourlyPoints,
            forecastDays = forecastDays,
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
