package com.danielneira.setronomo.tools.driftlog

import kotlin.test.Test
import kotlin.test.assertEquals

class DriftLogTest {
    @Test
    fun `60 seconds at 120 BPM prints 121 beats`() {
        val report = driftReport()
        assertEquals(121, report.lines.size)
        assertEquals(0L, report.lines.first().timestampMs)
        assertEquals(60_000L, report.lines.last().timestampMs)
    }

    @Test
    fun `every interval is exactly 500 ms`() {
        val intervals = driftReport().lines.drop(1).map { it.intervalMs }
        assertEquals(List(120) { 500L }, intervals)
    }

    @Test
    fun `summary line reports cumulative drift of 0 ms`() {
        val report = driftReport()
        assertEquals(0L, report.driftMs)
        assertEquals("drift: 0 ms over 120 beats", formatReport(report).lines().last())
    }
}
