package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// R21: "A song's duration is optional. When set, it is a whole number of seconds from 1 to 3599
// inclusive, stored as `duration_seconds` per §6 and shown as minutes and seconds — `3:45`, and
// `0:45` under a minute — on the song row and in the edit form. A song without one is valid and
// shows no duration rather than a placeholder, and editing a song may set, change or clear it."
class DurationTest {
    @Test
    fun `the bounds are 1 and 3599 whole seconds`() {
        assertEquals(1, DURATION_MIN_SECONDS)
        assertEquals(3599, DURATION_MAX_SECONDS)
    }

    @Test
    fun `225 seconds is shown as 3 45`() {
        assertEquals("3:45", formatDuration(225))
    }

    @Test
    fun `45 seconds is shown as 0 45 with the leading zero`() {
        assertEquals("0:45", formatDuration(45))
    }

    @Test
    fun `the bounds are shown as 0 01 and 59 59`() {
        assertEquals("0:01", formatDuration(DURATION_MIN_SECONDS))
        assertEquals("59:59", formatDuration(DURATION_MAX_SECONDS))
        assertEquals("1:00", formatDuration(60))
    }

    @Test
    fun `formatting a value outside the range is rejected`() {
        assertFailsWith<IllegalArgumentException> { formatDuration(0) }
        assertFailsWith<IllegalArgumentException> { formatDuration(3600) }
    }

    @Test
    fun `typed m ss parses to seconds and ignores surrounding whitespace`() {
        assertEquals(ValidDuration(225), parseDuration("3:45"))
        assertEquals(ValidDuration(45), parseDuration("0:45"))
        assertEquals(ValidDuration(245), parseDuration("  4:05 "))
    }

    @Test
    fun `parsing what the row shows round trips both bounds`() {
        for (seconds in listOf(DURATION_MIN_SECONDS, 45, 225, DURATION_MAX_SECONDS)) {
            assertEquals(ValidDuration(seconds), parseDuration(formatDuration(seconds)))
        }
    }

    @Test
    fun `an empty or blank field means no duration, never zero`() {
        assertEquals(ValidDuration(null), parseDuration(""))
        assertEquals(ValidDuration(null), parseDuration("   "))
    }

    @Test
    fun `values outside 1 to 3599 are refused not clamped`() {
        val outOfRange = RejectedDuration(DurationInputError.OUT_OF_RANGE)
        assertEquals(outOfRange, parseDuration("0:00"))
        assertEquals(outOfRange, parseDuration("60:00"))
        assertEquals(outOfRange, parseDuration("99:59"))
    }

    @Test
    fun `text that is not m ss is refused`() {
        val notADuration = RejectedDuration(DurationInputError.NOT_A_DURATION)
        for (raw in listOf("45", "3:5", "3:75", "3:45:00", "abc", "3,45", "-1:00", "3:45m")) {
            assertEquals(notADuration, parseDuration(raw), raw)
        }
    }
}
