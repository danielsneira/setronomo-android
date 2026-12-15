package com.danielneira.setronomo.ui.metronome

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TapTempoSurfaceTest {
    @Test
    fun firstTapOnlyRecordsATimestampAndLeavesBpmUnchanged() {
        assertNull(TapTempoSurface().tap(1_000L))
    }

    @Test
    fun secondTapConfirmsTheTempoFromTheInjectedInterval() {
        val surface = TapTempoSurface()
        surface.tap(0L)
        assertEquals(120, surface.tap(500L))
    }

    @Test
    fun tapSeriesUsesTheMeanOfTheIntervals() {
        val surface = TapTempoSurface()
        surface.tap(0L)
        surface.tap(500L)
        assertEquals(126, surface.tap(950L)) // mean 475 ms -> 60000 / 475 = 126.3
    }

    @Test
    fun gapOverTwoSecondsStartsANewSeries() {
        val surface = TapTempoSurface()
        surface.tap(0L)
        surface.tap(500L)
        assertNull(surface.tap(3_000L))
        assertEquals(120, surface.tap(3_500L))
    }
}
