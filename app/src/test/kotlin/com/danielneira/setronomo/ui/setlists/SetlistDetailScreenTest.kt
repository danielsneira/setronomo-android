package com.danielneira.setronomo.ui.setlists

import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SetlistDetailScreenTest {
    private val first = Song("s1", "setlist", "Song 1", 120, Measure.FOUR_FOUR, 1)
    private val second = Song("s2", "setlist", "Song 2", 300, Measure.SIX_EIGHT, 2, durationSeconds = 225)

    @Test
    fun `rows keep the stored name, bpm and measure in stored order (R6)`() {
        val rows = songRows(listOf(first, second))

        assertEquals(listOf("Song 1", "Song 2"), rows.map { it.name })
        assertEquals(listOf(120, 300), rows.map { it.bpm })
        assertEquals(listOf(Measure.FOUR_FOUR, Measure.SIX_EIGHT), rows.map { it.measure })
    }

    @Test
    fun `row text shows bpm and measure and no duration before P4 18 (R21)`() {
        assertEquals("Song 2 · 300 BPM · Measure 6/8", songRowVisible(songRows(listOf(second)).single()))
    }

    @Test
    fun `a row hands up the stored song it was built from for the one-tap load`() {
        val rows = songRows(listOf(first, second))

        assertSame(first, rows[0].song)
        assertSame(second, rows[1].song)
    }
}
