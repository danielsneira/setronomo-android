package com.danielneira.setronomo.ui.setlists

import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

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

    @Test
    fun `move up is disabled on the first row and move down on the last, a single row has neither (R13)`() {
        assertFalse(canMoveUp(0))
        assertTrue(canMoveUp(1))
        assertTrue(canMoveDown(0, 2))
        assertFalse(canMoveDown(1, 2))
        assertFalse(canMoveDown(0, 1))
    }

    @Test
    fun `advance targets the next song in stored order from the current one (R14)`() {
        val third = Song("s3", "setlist", "Song 3", 90, Measure.THREE_FOUR, 3)
        val songs = listOf(first, second, third)

        assertSame(second, advanceTarget(songs, "s1"))
        assertSame(third, advanceTarget(songs, "s2"))
    }

    @Test
    fun `advance has no target at the last song, so its control is disabled (R14)`() {
        assertNull(advanceTarget(listOf(first, second), "s2"))
    }

    @Test
    fun `advance has no target without a current song or when the current one is not listed (R14)`() {
        assertNull(advanceTarget(listOf(first, second), null))
        assertNull(advanceTarget(listOf(first, second), "gone"))
    }

    @Test
    fun `only the song whose id the session holds is current, so its row is selected (R6)`() {
        assertTrue(isCurrent(second, "s2"))
        assertFalse(isCurrent(first, "s2"))
    }

    @Test
    fun `no song is current without a current id or when the id is not listed`() {
        assertFalse(isCurrent(first, null))
        assertFalse(isCurrent(first, "gone"))
    }
}
