package com.widgetx.data.external

import com.widgetx.data.model.GeocodedLocation
import com.widgetx.data.system.TelemetryFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalFeedParserTest {

    @Test
    fun `parses Open-Meteo geocoding and reverse geocoding results`() {
        val raw = """
            {"results":[{"name":"Dhaka","latitude":23.7104,"longitude":90.4074,"country":"Bangladesh"}]}
        """.trimIndent()
        val loc = ExternalFeedParser.parseGeocoding(raw)
        assertNotNull(loc)
        assertEquals("Dhaka, Bangladesh", loc?.displayLabel)

        val revRaw = """{"city":"Dhaka","countryName":"Bangladesh"}"""
        val rev = ExternalFeedParser.parseReverseGeocode(revRaw, 23.71, 90.41)
        assertEquals("Dhaka, Bangladesh", rev?.displayLabel)
    }

    @Test
    fun `parses Open-Meteo weather with feels-like, hourly, and 7-day forecast`() {
        val raw = """
            {
              "current":{"time":"2026-12-29T14:00","temperature_2m":28.4,"apparent_temperature":30.1,"relative_humidity_2m":68,"wind_speed_10m":11.2,"weather_code":2},
              "hourly":{"time":["2026-12-29T13:00","2026-12-29T14:00","2026-12-29T15:00"],"temperature_2m":[27.5,28.4,29.0],"weather_code":[1,2,2]},
              "daily":{"time":["2026-12-29","2026-12-30"],"temperature_2m_max":[30.0,29.5],"temperature_2m_min":[19.0,18.5],"weather_code":[2,0]}
            }
        """.trimIndent()
        val loc = GeocodedLocation("Dhaka", "Bangladesh", 23.71, 90.41)
        val snap = ExternalFeedParser.parseOpenMeteoWeather(raw, loc, fetchedAtMillis = 1000L)
        assertNotNull(snap)
        assertEquals(28.4, snap?.temperatureC ?: 0.0, 0.01)
        assertEquals(30.1, snap?.feelsLikeC ?: 0.0, 0.01)
        assertEquals("Partly Cloudy", snap?.conditionLabel)
        assertEquals("Open-Meteo", snap?.sourceLabel)
        assertEquals(2, snap?.hourlyPoints?.size)
        assertEquals("14:00", snap?.hourlyPoints?.first()?.hourLabel)
        assertEquals(2, snap?.forecastDays?.size)
        assertNotNull(TelemetryFormatter.formatHourlySummary(snap?.hourlyPoints.orEmpty()))
        assertNotNull(TelemetryFormatter.formatForecastSummary(snap?.forecastDays.orEmpty()))
    }

    @Test
    fun `parses wttr fallback response`() {
        val raw = """
            {
              "current_condition":[{"temp_C":"26","FeelsLikeC":"28","humidity":"70","windspeedKmph":"9","weatherDesc":[{"value":"Haze"}]}],
              "weather":[{"date":"2026-12-29","maxtempC":"29","mintempC":"18","hourly":[{"time":"1200","tempC":"26"},{"time":"1500","tempC":"28"}]}]
            }
        """.trimIndent()
        val loc = GeocodedLocation("Dhaka", "Bangladesh", 23.71, 90.41)
        val snap = ExternalFeedParser.parseWttrInWeather(raw, loc, fetchedAtMillis = 2000L)
        assertNotNull(snap)
        assertEquals("wttr.in", snap?.sourceLabel)
        assertEquals(26.0, snap?.temperatureC ?: 0.0, 0.01)
        assertEquals(28.0, snap?.feelsLikeC ?: 0.0, 0.01)
        assertEquals("Haze", snap?.conditionLabel)
        assertEquals(2, snap?.hourlyPoints?.size)
    }

    @Test
    fun `parses Frankfurter FX and CoinGecko prices`() {
        val fxRaw = """{"base":"USD","rates":{"EUR":0.92,"GBP":0.79}}"""
        val cryptoRaw = """{"bitcoin":{"usd":95000.5},"ethereum":{"usd":3200.0}}"""

        val fx = ExternalFeedParser.parseFrankfurterFx(fxRaw)
        val crypto = ExternalFeedParser.parseCoinGeckoPrices(cryptoRaw)
        val merged = ExternalFeedParser.mergeMarketSnapshot(fx, crypto, fetchedAtMillis = 2000L)

        assertNotNull(merged)
        assertEquals(0.92, merged?.fxRates?.get("EUR") ?: 0.0, 0.001)
        assertEquals(95000.5, merged?.cryptoUsd?.get("bitcoin") ?: 0.0, 0.1)
    }

    @Test
    fun `formats throughput and uptime cleanly`() {
        assertEquals("1.5 MB/s", TelemetryFormatter.formatBytesPerSec(1_572_864.0))
        assertEquals("12 KB/s", TelemetryFormatter.formatBytesPerSec(12_288.0))
        assertEquals("2d 5h", TelemetryFormatter.formatUptime((2L * 24 + 5) * 3_600_000L))
    }

    @Test
    fun `malformed JSON returns null cleanly`() {
        assertNull(ExternalFeedParser.parseGeocoding("{not valid"))
        assertNull(ExternalFeedParser.parseOpenMeteoWeather("{}", GeocodedLocation("X", null, 0.0, 0.0)))
        assertNull(ExternalFeedParser.parseWttrInWeather("{}", GeocodedLocation("X", null, 0.0, 0.0)))
        assertNull(ExternalFeedParser.parseFrankfurterFx("oops"))
        assertNull(ExternalFeedParser.parseCoinGeckoPrices("[]"))
    }
}
