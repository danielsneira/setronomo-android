package com.danielneira.setronomo.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ControlTest {
    @Test
    fun theTouchFloorIs44Dp() = assertEquals(44, CONTROL_MIN_DP)

    @Test
    fun aWordControlPaintsItsLabel() = assertEquals("Start", controlPainted("Start", null))

    @Test
    fun aSymbolControlPaintsTheSymbolAndNotTheSentence() =
        assertEquals("+", controlPainted("Increase BPM", "+"))
}
