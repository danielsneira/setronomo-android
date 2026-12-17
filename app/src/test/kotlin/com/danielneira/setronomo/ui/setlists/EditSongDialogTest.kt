package com.danielneira.setronomo.ui.setlists

import com.danielneira.setronomo.ui.metronome.SaveSongSubmit
import kotlin.test.Test
import kotlin.test.assertEquals

class EditSongDialogTest {
    @Test
    fun emptyAndWhitespaceNamesAreRejected() {
        assertEquals(SaveSongSubmit.Rejected("Enter a song name."), editSongSubmit(""))
        assertEquals(SaveSongSubmit.Rejected("Enter a song name."), editSongSubmit("   "))
    }

    @Test
    fun aSixtyOneCharacterNameIsRejected() {
        assertEquals(
            SaveSongSubmit.Rejected("A song name has at most 60 characters."),
            editSongSubmit("a".repeat(61)),
        )
    }

    @Test
    fun aValidNameIsHandedUpTrimmed() {
        assertEquals(SaveSongSubmit.Accepted("Red"), editSongSubmit("  Red "))
        assertEquals(SaveSongSubmit.Accepted("a".repeat(60)), editSongSubmit("a".repeat(60)))
    }
}
