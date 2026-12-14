package com.danielneira.setronomo.ui.ink

import kotlin.test.Test
import kotlin.test.assertEquals

class InkTest {
    @Test
    fun `muted ink is the source's one grey 767676`() {
        assertEquals(0xFF767676, MUTED_INK_ARGB)
        assertEquals(0x76 / 255f, Ink.muted.red, 0.0001f)
    }
}
