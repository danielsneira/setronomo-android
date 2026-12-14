package com.danielneira.setronomo.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class RoutesTest {
    @Test
    fun `two top-level destinations start with the metronome`() {
        assertEquals(listOf("metronome", "setlists"), Routes.topLevel)
    }

    @Test
    fun `the detail route is nested setlist id`() {
        assertEquals("setlist/{id}", Routes.SETLIST_DETAIL)
        assertEquals("setlist/abc", Routes.setlistDetail("abc"))
    }

    @Test
    fun `the detail highlights the setlists tab`() {
        assertEquals(Routes.SETLISTS, Routes.tabOf(Routes.SETLIST_DETAIL))
        assertEquals(Routes.SETLISTS, Routes.tabOf(Routes.SETLISTS))
        assertEquals(Routes.METRONOME, Routes.tabOf(Routes.METRONOME))
    }
}
