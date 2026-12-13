// SongTest — R5's name rule: non-empty, trimmed, at most 60 characters (plan §5 R5, §10 T05);
// roadmap P1.4.
//
// R5: "Saving requires a non-empty trimmed name of at most 60 characters. BPM and measure come
// from the current session and are not editable in the save form. Duplicate names are allowed."
//
// Every test below is named after the sentence it covers. The BPM/measure capture and the
// duplicate-name flow live in `SaveSongDialog` and the repository battery, not here.

package com.danielneira.setronomo.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SongTest {
    @Test
    fun `a saved song name must not be empty`() {
        assertEquals(RejectedSongName(SongNameError.EMPTY), validateSongName(""))
    }

    @Test
    fun `a saved song name must not be whitespace only`() {
        assertEquals(RejectedSongName(SongNameError.EMPTY), validateSongName("   "))
        assertEquals(RejectedSongName(SongNameError.EMPTY), validateSongName(" \t\n "))
    }

    @Test
    fun `a saved song name of exactly 60 characters after trimming is valid, and the boundary is inclusive`() {
        assertEquals(60, SONG_NAME_MAX)
        val sixty = "a".repeat(60)

        assertEquals(ValidSongName(sixty), validateSongName(sixty))
        assertEquals(ValidSongName(sixty), validateSongName("  $sixty  "), "padding is trimmed before the length check")
    }

    @Test
    fun `a saved song name of 61 characters after trimming is rejected as too long`() {
        val sixtyOne = "a".repeat(61)

        assertEquals(RejectedSongName(SongNameError.TOO_LONG), validateSongName(sixtyOne))
        assertEquals(RejectedSongName(SongNameError.TOO_LONG), validateSongName("  $sixtyOne  "))
    }

    @Test
    fun `the validated song name is returned trimmed`() {
        assertEquals(ValidSongName("Song 1"), validateSongName("  Song 1 \t"))
        assertEquals(ValidSongName("Song 1"), validateSongName("Song 1"))
    }
}
