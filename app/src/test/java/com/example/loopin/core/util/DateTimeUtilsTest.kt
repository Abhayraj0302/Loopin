package com.example.loopin.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class DateTimeUtilsTest {

    private fun millis(dateTime: LocalDateTime): Long =
        dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val now = LocalDateTime.of(2026, 6, 15, 18, 0)

    @Test
    fun lastSeenWithoutATimestampIsOffline() {
        assertEquals("Offline", DateTimeUtils.formatLastSeen(0L, millis(now)))
    }

    @Test
    fun lastSeenWithinAMinuteIsJustNow() {
        assertEquals(
            "last seen just now",
            DateTimeUtils.formatLastSeen(millis(now.minusSeconds(20)), millis(now))
        )
    }

    @Test
    fun lastSeenNamesTheDay() {
        val today = DateTimeUtils.formatLastSeen(millis(now.minusHours(3)), millis(now))
        val yesterday = DateTimeUtils.formatLastSeen(millis(now.minusDays(1)), millis(now))
        val lastWeek = DateTimeUtils.formatLastSeen(millis(now.minusDays(4)), millis(now))
        val longAgo = DateTimeUtils.formatLastSeen(millis(now.minusDays(40)), millis(now))

        assertTrue(today, today.startsWith("last seen today at "))
        assertTrue(yesterday, yesterday.startsWith("last seen yesterday at "))
        assertTrue(lastWeek, lastWeek.contains(" at "))
        assertEquals("last seen 06/05/26", longAgo)
    }

    @Test
    fun epochDayChangesAtLocalMidnight() {
        val beforeMidnight = millis(LocalDateTime.of(2026, 6, 15, 23, 59))
        val afterMidnight = millis(LocalDateTime.of(2026, 6, 16, 0, 1))
        assertEquals(1L, epochDayOf(afterMidnight) - epochDayOf(beforeMidnight))
    }
}
