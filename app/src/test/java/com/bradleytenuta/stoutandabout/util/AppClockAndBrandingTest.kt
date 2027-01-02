package com.bradleytenuta.stoutandabout.util

import com.bradleytenuta.stoutandabout.domain.Branding
import com.bradleytenuta.stoutandabout.pages.pubs.formatPassportDate
import com.bradleytenuta.stoutandabout.pages.pubs.formatVisitCountLabel
import com.bradleytenuta.stoutandabout.pages.pubs.formatVisitTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AppClockAndBrandingTest {

    private fun clockAtUtc(isoTimestamp: String): Clock =
        Clock.fixed(Instant.parse(isoTimestamp), ZoneOffset.UTC)

    @Test
    fun isNightTime_switchesStrictlyAt2100And0600LocalTime() {
        assertTrue(AppClock.isNightTime(clockAtUtc("2027-01-02T00:00:00Z")))
        assertTrue(AppClock.isNightTime(clockAtUtc("2027-01-02T05:59:59Z")))
        assertFalse(AppClock.isNightTime(clockAtUtc("2027-01-02T06:00:00Z")))
        assertFalse(AppClock.isNightTime(clockAtUtc("2027-01-02T14:00:00Z")))
        assertFalse(AppClock.isNightTime(clockAtUtc("2027-01-02T20:59:59Z")))
        assertTrue(AppClock.isNightTime(clockAtUtc("2027-01-02T21:00:00Z")))
        assertTrue(AppClock.isNightTime(clockAtUtc("2027-01-02T22:30:00Z")))
        assertTrue(AppClock.isNightTime(clockAtUtc("2027-01-02T23:59:59Z")))
    }

    @Test
    fun brandingFromBrandName_matchesKnownChainsAndFallsBackToDefault() {
        assertEquals(Branding.GREENE_KING, Branding.fromBrandName("Greene King"))
        assertEquals(Branding.GREENE_KING, Branding.fromBrandName("greene king"))
        assertEquals(Branding.WETHERSPOON, Branding.fromBrandName("Wetherspoon"))
        assertEquals(Branding.WETHERSPOON, Branding.fromBrandName("J D Wetherspoon"))
        assertEquals(Branding.DEFAULT, Branding.fromBrandName("Fuller's"))
        assertEquals(Branding.DEFAULT, Branding.fromBrandName(""))
        assertEquals(Branding.DEFAULT, Branding.fromBrandName(null))
    }

    @Test
    fun formatHelpers_formatPassportDateVisitCountAndTimestampCleanly() {
        assertEquals("2 Jan 2027", formatPassportDate("2027-01-02"))
        assertEquals("invalid-date", formatPassportDate("invalid-date"))

        assertEquals("1 visit", formatVisitCountLabel(1))
        assertEquals("2 visits", formatVisitCountLabel(2))
        assertEquals("4 visits", formatVisitCountLabel(4))

        val epochMs = Instant.parse("2027-01-02T17:30:45Z").toEpochMilli()
        assertEquals("2 Jan 2027 • 17:30:45", formatVisitTimestamp(epochMs, ZoneOffset.UTC))
    }
}
