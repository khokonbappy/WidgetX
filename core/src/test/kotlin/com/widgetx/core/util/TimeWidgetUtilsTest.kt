package com.widgetx.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeWidgetUtilsTest {

    @Test
    fun `validates ISO dates and time zones accurately`() {
        assertTrue(TimeWidgetUtils.isValidIsoDate("2027-01-01"))
        assertFalse(TimeWidgetUtils.isValidIsoDate("2027-13-40"))
        assertFalse(TimeWidgetUtils.isValidIsoDate("not-a-date"))

        assertTrue(TimeWidgetUtils.isValidTimeZone("Asia/Dhaka"))
        assertTrue(TimeWidgetUtils.isValidTimeZone("UTC"))
        assertFalse(TimeWidgetUtils.isValidTimeZone("Mars/Olympus_Mons"))
    }

    @Test
    fun `formats countdown for reached past dates`() {
        assertEquals("REACHED", TimeWidgetUtils.formatCountdown("2020-01-01", nowMillis = 1_800_000_000_000L))
    }

    @Test
    fun `formats UTC offset label for Dhaka`() {
        assertEquals("UTC+6", TimeWidgetUtils.formatUtcOffsetLabel("Asia/Dhaka"))
    }
}
