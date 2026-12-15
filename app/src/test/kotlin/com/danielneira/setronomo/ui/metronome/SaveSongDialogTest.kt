package com.danielneira.setronomo.ui.metronome

import kotlin.test.Test
import kotlin.test.assertEquals

class SaveSongDialogTest {
    @Test
    fun emptyNameIsRejectedWithTheEmptyMessage() {
        assertEquals(SaveSongSubmit.Rejected("Enter a song name."), saveSongSubmit(""))
    }

    @Test
    fun whitespaceOnlyNameIsRejectedWithTheEmptyMessage() {
        assertEquals(SaveSongSubmit.Rejected("Enter a song name."), saveSongSubmit("  \t\n "))
    }

    @Test
    fun aSixtyOneCharacterNameIsRejectedWithTheTooLongMessage() {
        assertEquals(
            SaveSongSubmit.Rejected("A song name has at most 60 characters."),
            saveSongSubmit("a".repeat(61)),
        )
    }

    @Test
    fun aValidNameIsHandedUpTrimmed() {
        assertEquals(SaveSongSubmit.Accepted("Blue"), saveSongSubmit("  Blue  "))
        assertEquals(SaveSongSubmit.Accepted("a".repeat(60)), saveSongSubmit("a".repeat(60)))
    }
}
