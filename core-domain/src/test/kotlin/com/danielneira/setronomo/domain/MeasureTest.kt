// MeasureTest — R2's ticks per bar and accent map (plan §5 R2, §10 T03); roadmap P1.2.
//
// R2: "The measure decides ticks per bar and accent position: 2/4 gives 2 ticks, 3/4 gives 3, 4/4
// gives 4, and 6/8 gives 6 ticks grouped as 3 plus 3, with an accent on tick 1 and a second accent
// on tick 4. Every other tick is plain. There are exactly two accent levels, accent and plain."
//
// Every test below is named after the sentence it covers. Ticks are zero-based in code and
// one-based in R2's sentence, so R2's "tick 1" is index 0 and its "tick 4" is index 3.
//
// Every expected accent array is written out explicitly rather than derived, exactly as the source
// `measure.test.ts` does it: a test that recomputed the expected values would re-run the
// implementation's arithmetic and would pass for a wrong accent map.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MeasureTest {
    // The only thing any accent test asks of the implementation: `accentAt` once per tick of the
    // measure. The expected array beside each call is the spec, not a second reading of the code.
    private fun accentsOf(measure: Measure): List<Accent> =
        (0 until ticksPerBar(measure)).map { tick -> accentAt(measure, tick) }

    @Test
    fun `the measure decides ticks per bar, so 2 4 gives 2, 3 4 gives 3, 4 4 gives 4 and 6 8 gives 6`() {
        assertEquals(2, ticksPerBar(Measure.TWO_FOUR), "2/4 gives 2 ticks")
        assertEquals(3, ticksPerBar(Measure.THREE_FOUR), "3/4 gives 3")
        assertEquals(4, ticksPerBar(Measure.FOUR_FOUR), "4/4 gives 4")
        assertEquals(6, ticksPerBar(Measure.SIX_EIGHT), "6/8 gives 6 ticks")
    }

    @Test
    fun `only tick 1 of a two-four bar is accented`() {
        assertEquals(listOf(Accent.ACCENT, Accent.PLAIN), accentsOf(Measure.TWO_FOUR))
    }

    @Test
    fun `only tick 1 of a three-four bar is accented`() {
        assertEquals(listOf(Accent.ACCENT, Accent.PLAIN, Accent.PLAIN), accentsOf(Measure.THREE_FOUR))
    }

    @Test
    fun `only tick 1 of a four-four bar is accented`() {
        assertEquals(
            listOf(Accent.ACCENT, Accent.PLAIN, Accent.PLAIN, Accent.PLAIN),
            accentsOf(Measure.FOUR_FOUR),
        )
    }

    @Test
    fun `a six-eight bar is grouped as 3 plus 3, accenting tick 1 and tick 4 and nothing else`() {
        assertEquals(
            listOf(
                Accent.ACCENT,
                Accent.PLAIN,
                Accent.PLAIN,
                Accent.ACCENT,
                Accent.PLAIN,
                Accent.PLAIN,
            ),
            accentsOf(Measure.SIX_EIGHT),
            "6/8 accents tick 1 (index 0) and tick 4 (index 3), every other tick plain",
        )
    }

    @Test
    fun `there are exactly two accent levels, so a tick outside the bar is rejected rather than given a third`() {
        assertEquals(2, Accent.entries.size, "R2 allows exactly two accent levels, accent and plain")
        assertEquals(listOf(Accent.ACCENT, Accent.PLAIN), Accent.entries)

        // R2's bar has no tick past its last one. Answering `plain` there would turn a caller's
        // out-of-range index into a level the spec does not have, so it is refused instead.
        val pastTwoFour = assertFailsWith<IllegalArgumentException> { accentAt(Measure.TWO_FOUR, 2) }
        assertTrue(
            pastTwoFour.message.orEmpty().contains("tick"),
            "the rejection must name the offending tick, was: ${pastTwoFour.message}",
        )
        assertFailsWith<IllegalArgumentException> { accentAt(Measure.SIX_EIGHT, 6) }
        assertFailsWith<IllegalArgumentException> { accentAt(Measure.FOUR_FOUR, -1) }
    }
}
