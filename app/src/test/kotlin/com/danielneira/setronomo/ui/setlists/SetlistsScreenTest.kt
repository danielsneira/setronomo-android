package com.danielneira.setronomo.ui.setlists

import com.danielneira.setronomo.data.Setlist
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import kotlin.test.Test
import kotlin.test.assertEquals

class SetlistsScreenTest {
    private fun song(id: String, setlistId: String) = Song(id, setlistId, "S$id", 120, Measure.entries.first(), 1)

    @Test
    fun `name submit trims and accepts`() {
        assertEquals(SetlistNameSubmit.Accepted("Gig"), setlistNameSubmit("  Gig \n"))
    }

    @Test
    fun `name submit rejects empty and whitespace-only`() {
        val rejected = SetlistNameSubmit.Rejected("Enter a setlist name.")
        assertEquals(rejected, setlistNameSubmit(""))
        assertEquals(rejected, setlistNameSubmit(" \t "))
    }

    @Test
    fun `rows carry live song counts and zero when absent`() {
        val a = Setlist("a", "A")
        val b = Setlist("b", "B")
        val rows = setlistRows(listOf(a, b), mapOf("a" to listOf(song("1", "a"), song("2", "a"))))
        assertEquals(listOf(SetlistRow(a, 2), SetlistRow(b, 0)), rows)
    }
}
