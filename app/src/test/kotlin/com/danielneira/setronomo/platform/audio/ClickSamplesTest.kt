package com.danielneira.setronomo.platform.audio

import com.danielneira.setronomo.domain.Accent
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ClickSamplesTest {
    private val rates = listOf(44100, 48000, 96000)

    private fun peak(s: ShortArray): Int = s.maxOf { abs(it.toInt()) }

    private fun crossings(s: ShortArray, fromMs: Int, toMs: Int, rate: Int): Int {
        var last = 0
        var count = 0
        for (i in fromMs * rate / 1000 until toMs * rate / 1000) {
            val sign = s[i].toInt().compareTo(0)
            if (sign == 0) continue
            if (last != 0 && sign != last) count++
            last = sign
        }
        return count
    }

    @Test
    fun `click is 30 ms long at the injected rate`() {
        assertEquals(1440, synthesizeClick(48000, Accent.ACCENT).size)
        assertEquals(1323, synthesizeClick(44100, Accent.PLAIN).size)
        assertEquals(2880, synthesizeClick(96000, Accent.PLAIN).size)
    }

    @Test
    fun `accent peaks near 0_7 and never above it`() {
        val p = peak(synthesizeClick(48000, Accent.ACCENT))
        val max = (0.7 * Short.MAX_VALUE).toInt() + 1
        assertTrue(p <= max, "peak $p above $max")
        assertTrue(p >= (0.9 * max).toInt(), "peak $p too low")
    }

    @Test
    fun `plain peaks near 0_5 and never above it`() {
        val p = peak(synthesizeClick(48000, Accent.PLAIN))
        val max = (0.5 * Short.MAX_VALUE).toInt() + 1
        assertTrue(p <= max, "peak $p above $max")
        assertTrue(p >= (0.9 * max).toInt(), "peak $p too low")
    }

    @Test
    fun `accent is louder than plain`() {
        assertTrue(peak(synthesizeClick(48000, Accent.ACCENT)) > peak(synthesizeClick(48000, Accent.PLAIN)))
    }

    @Test
    fun `first and last samples are exactly zero at every rate`() {
        for (rate in rates) for (level in Accent.values()) {
            val s = synthesizeClick(rate, level)
            assertEquals(0, s.first().toInt(), "first sample, $rate $level")
            assertEquals(0, s.last().toInt(), "last sample, $rate $level")
        }
    }

    @Test
    fun `plain is 1000 Hz and accent is 1500 Hz`() {
        // Between 1 ms and 7 ms (6 ms): 1000 Hz is 6 cycles = 12 crossings, 1500 Hz is 18.
        val plain = crossings(synthesizeClick(48000, Accent.PLAIN), 1, 7, 48000)
        val accent = crossings(synthesizeClick(48000, Accent.ACCENT), 1, 7, 48000)
        assertTrue(abs(plain - 12) <= 1, "plain crossings $plain")
        assertTrue(abs(accent - 18) <= 1, "accent crossings $accent")
    }

    @Test
    fun `release fades to zero over the last half millisecond`() {
        for (level in Accent.values()) {
            val s = synthesizeClick(48000, level)
            val tail = s.takeLast(24).maxOf { abs(it.toInt()) }
            assertTrue(tail <= peak(s) / 100, "tail $tail not faded for $level")
        }
    }

    @Test
    fun `a non-positive rate is rejected`() {
        assertFailsWith<IllegalArgumentException> { synthesizeClick(0, Accent.PLAIN) }
        assertFailsWith<IllegalArgumentException> { synthesizeClick(-48000, Accent.ACCENT) }
    }
}
