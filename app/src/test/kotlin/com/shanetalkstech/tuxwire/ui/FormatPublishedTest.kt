package com.shanetalkstech.tuxwire.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for [formatPublished]: dates from this year are short, dates from any
 * other year carry the year so an old article is not mistaken for a new one.
 */
class FormatPublishedTest {
    // A fixed zone and "now", so the tests give the same answer on every phone and every day.
    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 12, 31, 12, 0, 0, 0, zone).toInstant()

    /** Seconds since 1970 for a moment in the test zone. */
    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toEpochSecond()

    private fun show(epoch: Long): String {
        // Month names follow the phone's language; pin it so the expected text is stable.
        Locale.setDefault(Locale.US)
        return formatPublished(epoch, zone, now)
    }

    @Test
    fun aDateFromThisYearHasNoYear() {
        assertEquals("Dec 28, 12:00", show(at(2026, 12, 28, 12, 0)))
    }

    @Test
    fun aDateFromAnotherYearShowsTheYear() {
        assertEquals("Dec 28, 2019, 12:00", show(at(2019, 12, 28, 12, 0)))
        // Even a few days ago, when it crosses New Year.
        assertEquals("Dec 30, 2025, 08:05", show(at(2025, 12, 30, 8, 5)))
    }

    @Test
    fun theYearFollowsTheTimeZone() {
        // 23:30 on Dec 31, 2025 in UTC is already 2026 in Tokyo (UTC+9).
        val tokyo = ZoneId.of("Asia/Tokyo")
        val epoch = at(2025, 12, 31, 23, 30)
        val nowInTokyo2026 = Instant.parse("2026-06-01T00:00:00Z")
        Locale.setDefault(Locale.US)
        assertEquals("Jan 1, 08:30", formatPublished(epoch, tokyo, nowInTokyo2026))
    }
}
