package com.danielneira.setronomo.ui.components

import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import kotlin.test.Test
import kotlin.test.assertEquals

class BeatDotsTest {
    private fun marked(measure: Measure, running: Boolean, beatIndex: Int): List<Int> =
        beatDots(measure, running, beatIndex).filter { it.marked }.map { it.position }

    @Test
    fun `dots count the measure`() {
        assertEquals(2, beatDots(Measure.TWO_FOUR, false, 1).size)
        assertEquals(3, beatDots(Measure.THREE_FOUR, false, 1).size)
        assertEquals(4, beatDots(Measure.FOUR_FOUR, false, 1).size)
        assertEquals(6, beatDots(Measure.SIX_EIGHT, false, 1).size)
    }

    @Test
    fun `nothing is marked while stopped`() {
        assertEquals(emptyList(), marked(Measure.FOUR_FOUR, false, 1))
        assertEquals(emptyList(), marked(Measure.SIX_EIGHT, false, 7))
    }

    @Test
    fun `six eight accents dots one and four only`() {
        val accents = beatDots(Measure.SIX_EIGHT, false, 1).map { it.accent }
        assertEquals(
            listOf(Accent.ACCENT, Accent.PLAIN, Accent.PLAIN, Accent.ACCENT, Accent.PLAIN, Accent.PLAIN),
            accents,
        )
    }

    @Test
    fun `marked dot follows the bar position across bars`() {
        // beatIndex keeps climbing past the measure (5, 6, 7); the dot wraps with the bar.
        assertEquals(listOf(1), marked(Measure.FOUR_FOUR, true, 1))
        assertEquals(listOf(4), marked(Measure.FOUR_FOUR, true, 4))
        assertEquals(listOf(1), marked(Measure.FOUR_FOUR, true, 5))
        assertEquals(listOf(2), marked(Measure.FOUR_FOUR, true, 6))
        assertEquals(listOf(3), marked(Measure.FOUR_FOUR, true, 7))
        assertEquals(listOf(1), marked(Measure.SIX_EIGHT, true, 7))
    }

    @Test
    fun `a measure change restarting at beat one marks the first dot`() {
        assertEquals(listOf(1), marked(Measure.THREE_FOUR, true, 1))
        assertEquals(emptyList(), marked(Measure.THREE_FOUR, false, 1))
    }

    @Test
    fun `tick in bar is zero based`() {
        assertEquals(0, tickInBar(Measure.TWO_FOUR, 1))
        assertEquals(1, tickInBar(Measure.TWO_FOUR, 2))
        assertEquals(0, tickInBar(Measure.TWO_FOUR, 3))
    }
}
