package com.danielneira.setronomo.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ConfirmDialogTest {
    @Test
    fun `setlist dialog names the setlist and its song count`() {
        val c = setlistDeleteConfirm("Gig", 3)
        assertEquals("Delete setlist?", c.title)
        assertEquals("\"Gig\" and its 3 songs will be deleted.", c.message)
    }

    @Test
    fun `setlist dialog uses the singular for one song`() {
        assertEquals("\"Gig\" and its 1 song will be deleted.", setlistDeleteConfirm("Gig", 1).message)
    }

    @Test
    fun `song dialog names the song`() {
        val c = songDeleteConfirm("Blues")
        assertEquals("Delete song?", c.title)
        assertEquals("\"Blues\" will be deleted from this setlist.", c.message)
    }
}
