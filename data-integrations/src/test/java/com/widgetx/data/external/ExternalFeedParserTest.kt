package com.widgetx.data.external

import com.widgetx.data.model.GeocodedLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalFeedParserTest {

    @Test
    fun `parses Open-Meteo geocoding result`() {
        val raw = """
            {"results":[{"name":"Dhaka","latitude":23.7104,"longitude":90.4074,"country":"Bangladesh"}]}
        """.trimIndent()
        val loc = ExternalFeedParser.parseGeocoding(raw)
        assertNotNull(loc)
        assertEquals("Dhaka, Bangladesh", loc?.displayLabel)
    }

    @Test
    fun `parses Open-Meteo weather snapshot and maps WMO code`() {
        val raw = """
            {"current":{"temperature_2m":28.4,"relative_humidity_2m":68,"wind_speed_10m":11.2,"weather_code":2}}
        """.trimIndent()
        val loc = GeocodedLocation("Dhaka", "Bangladesh", 23.71, 90.41)
        val snap = ExternalFeedParser.parseOpenMeteoWeather(raw, loc, fetchedAtMillis = 1000L)
        assertNotNull(snap)
        assertEquals(28.4, snap?.temperatureC ?: 0.0, 0.01)
        assertEquals("Partly Cloudy", snap?.conditionLabel)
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
    fun `malformed JSON returns null cleanly`() {
        assertNull(ExternalFeedParser.parseGeocoding("{not valid"))
        assertNull(ExternalFeedParser.parseOpenMeteoWeather("{}", GeocodedLocation("X", null, 0.0, 0.0)))
        assertNull(ExternalFeedParser.parseFrankfurterFx("oops"))
        assertNull(ExternalFeedParser.parseCoinGeckoPrices("[]"))
    }
}
