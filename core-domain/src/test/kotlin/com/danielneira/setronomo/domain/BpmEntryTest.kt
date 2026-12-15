// BpmEntryTest — R1's direct entry: in range, clamped low, clamped high, empty, non-numeric.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class BpmEntryTest {
    @Test
    fun `an in-range number is accepted as typed`() {
        assertEquals(BpmEntryResult.Accepted(144), parseBpmEntry("144"))
        assertEquals(BpmEntryResult.Accepted(30), parseBpmEntry("30"))
        assertEquals(BpmEntryResult.Accepted(300), parseBpmEntry("300"))
    }

    @Test
    fun `a number below 30 clamps to 30`() {
        assertEquals(BpmEntryResult.Accepted(30), parseBpmEntry("5"))
        assertEquals(BpmEntryResult.Accepted(30), parseBpmEntry("-40"))
    }

    @Test
    fun `a number above 300 clamps to 300`() {
        assertEquals(BpmEntryResult.Accepted(300), parseBpmEntry("999"))
        assertEquals(BpmEntryResult.Accepted(300), parseBpmEntry("1" + "0".repeat(400)))
    }

    @Test
    fun `a non-integer rounds half up`() {
        assertEquals(BpmEntryResult.Accepted(121), parseBpmEntry("120.5"))
        assertEquals(BpmEntryResult.Accepted(120), parseBpmEntry("120.4"))
    }

    @Test
    fun `surrounding whitespace is ignored`() {
        assertEquals(BpmEntryResult.Accepted(90), parseBpmEntry("  90 \n"))
    }

    @Test
    fun `empty or blank text is rejected`() {
        assertEquals(BpmEntryResult.Rejected, parseBpmEntry(""))
        assertEquals(BpmEntryResult.Rejected, parseBpmEntry("   "))
    }

    @Test
    fun `non-numeric text is rejected`() {
        for (raw in listOf("abc", "12a", "1,5", "NaN", "Infinity", "-", ".", "1e3", "0x10")) {
            assertEquals(BpmEntryResult.Rejected, parseBpmEntry(raw), raw)
        }
    }
}
