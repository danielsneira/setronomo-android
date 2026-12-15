package com.danielneira.setronomo.ui.metronome

import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.ui.strings.Strings
import kotlin.test.Test
import kotlin.test.assertEquals

class MetronomeScreenTest {
    @Test
    fun startStopLabelIsStartWhenStopped() = assertEquals("Start", startStopLabel(false))

    @Test
    fun startStopLabelIsStopWhenRunning() = assertEquals("Stop", startStopLabel(true))

    @Test
    fun measureOptionsAreTheFourMeasuresInDomainOrder() =
        assertEquals(
            listOf(Measure.TWO_FOUR, Measure.THREE_FOUR, Measure.FOUR_FOUR, Measure.SIX_EIGHT),
            measureOptions(),
        )

    @Test
    fun measureControlsSpeakTheFourExactNames() =
        assertEquals(
            listOf("Measure 2/4", "Measure 3/4", "Measure 4/4", "Measure 6/8"),
            measureOptions().map { Strings.Format.measure(it) },
        )

    @Test
    fun measureControlsPaintTheExactSymbols() =
        assertEquals(
            listOf("2/4", "3/4", "4/4", "6/8"),
            measureOptions().map { it.symbol },
        )
}
