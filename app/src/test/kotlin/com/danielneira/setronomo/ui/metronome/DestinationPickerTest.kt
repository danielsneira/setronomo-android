package com.danielneira.setronomo.ui.metronome

import com.danielneira.setronomo.data.Setlist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DestinationPickerTest {
    private val a = Setlist("a", "Alpha")
    private val b = Setlist("b", "Beta")
    private val required = SaveDestination.Rejected("Choose a setlist to save into.")

    @Test
    fun oneSetlistReceivesTheSongAndAsksNothing() {
        assertEquals(SaveDestination.Target("a"), resolveDestination(listOf(a), null))
        assertFalse(destinationPickerVisible(listOf(a)))
    }

    @Test
    fun twoSetlistsWithNothingChosenWriteNothing() {
        assertEquals(required, resolveDestination(listOf(a, b), null))
        assertTrue(destinationPickerVisible(listOf(a, b)))
    }

    @Test
    fun anUnknownChoiceIsTreatedAsNoChoice() {
        assertEquals(required, resolveDestination(listOf(a, b), "gone"))
    }

    @Test
    fun twoSetlistsWithAChoiceTargetThatOne() {
        assertEquals(SaveDestination.Target("b"), resolveDestination(listOf(a, b), "b"))
        assertEquals(SaveDestination.Target("a"), resolveDestination(listOf(b, a), "a"))
    }

    @Test
    fun noSetlistsHandsOffToNaming() {
        assertEquals(SaveDestination.NeedsNewSetlist, resolveDestination(emptyList(), null))
    }
}
