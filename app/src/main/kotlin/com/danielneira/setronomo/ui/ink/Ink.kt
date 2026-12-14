package com.danielneira.setronomo.ui.ink

import androidx.compose.ui.graphics.Color

/**
 * The sheets' muted grey: outlines and placeholder text. A hint painted in any other grey is
 * how these drift, so the four modals share this one value (port of the source's `ink.ts`,
 * `MUTED_INK = '#767676'`).
 */
const val MUTED_INK_ARGB: Long = 0xFF767676

object Ink {
    val muted: Color = Color(MUTED_INK_ARGB)
}
