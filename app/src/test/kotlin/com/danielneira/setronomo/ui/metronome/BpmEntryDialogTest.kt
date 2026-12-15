package com.danielneira.setronomo.ui.metronome

import com.danielneira.setronomo.ui.strings.Strings
import kotlin.test.Test
import kotlin.test.assertEquals

class BpmEntryDialogTest {
    @Test
    fun `in range is accepted`() {
        assertEquals(BpmEntrySubmit.Accepted(150), bpmEntrySubmit("150", 120))
    }

    @Test
    fun `clamped low and high show the clamped value`() {
        assertEquals(BpmEntrySubmit.Accepted(30), bpmEntrySubmit("3", 120))
        assertEquals(BpmEntrySubmit.Accepted(300), bpmEntrySubmit("4000", 120))
    }

    @Test
    fun `empty and non-numeric keep the previous BPM and reset the field`() {
        val expected = BpmEntrySubmit.Rejected("120", Strings.BpmEntry.REJECTED)
        assertEquals(expected, bpmEntrySubmit("", 120))
        assertEquals(expected, bpmEntrySubmit("fast", 120))
    }
}
