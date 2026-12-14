// The one string table (N4, D6; plan §9.3), mirroring the source's `src/strings.ts` section for
// section. Fixed copy is `const val`; interpolated copy is a function, so no screen assembles copy
// of its own and a later Spanish translation is a change to this file alone.
//
// D6, quoted from the source: "Every user-facing string (D6): a later Spanish translation is a
// change to this table and touches no component. Interpolation is a function, so no screen
// assembles copy of its own."

package com.danielneira.setronomo.ui.strings

import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.domain.SONG_NAME_MAX
import com.danielneira.setronomo.domain.formatDuration

/** One word every screen shares, written once so a rename cannot split them. */
private fun songsText(count: Int): String = if (count == 1) "1 song" else "$count songs"

object Strings {
    object Common {
        const val SAVE = "Save"
        const val CANCEL = "Cancel"
        const val DELETE = "Delete"
    }

    /** One formatter per value a screen shows, so a row and a form cannot drift. */
    object Format {
        fun bpm(bpm: Int): String = "$bpm BPM"

        fun measure(measure: Measure): String = "Measure ${measure.symbol}"

        /** R21's `3:45` and `0:45`, from the one duration formatter in the domain. */
        fun duration(seconds: Int): String = formatDuration(seconds)
    }

    /**
     * Painted, never spoken: the accessible name stays the sentence. The arrows are triangles
     * so the pair aligns in the em box; U+23F7 drew a missing-glyph box on device.
     */
    object Symbol {
        const val DECREASE_BPM = "-"
        const val INCREASE_BPM = "+"
        const val MOVE_UP = "▲"
        const val MOVE_DOWN = "▼"
    }

    object Navigation {
        const val METRONOME = "Metronome"
        const val SETLISTS = "Setlists"
    }

    object Metronome {
        const val DECREASE = "Decrease BPM"
        const val INCREASE = "Increase BPM"

        /**
         * The readout is the entry point too (R1), so it is a control: its spoken name says
         * what pressing the number does and which tempo it would change.
         */
        fun editBpm(bpm: Int): String = "Set the tempo, currently $bpm BPM"

        const val TAP = "Tap tempo"
        const val START = "Start"
        const val STOP = "Stop"
        const val SAVE = "Save song"
    }

    /**
     * §7 item 1's dots. A dot paints a shape and never a label, so its name is the whole
     * sentence: which beat, of how many, and whether it is the one sounding.
     */
    object BeatDots {
        fun beat(position: Int, of: Int, accent: Accent, sounding: Boolean): String {
            val level = if (accent == Accent.ACCENT) "accented" else "plain"

            return if (sounding) {
                "Beat $position of $of is $level and sounding."
            } else {
                "Beat $position of $of is $level."
            }
        }
    }

    object BpmEntry {
        const val TITLE = "Set BPM"
        const val FIELD = "BPM"

        /** R1 rejects text that is not a tempo; the field is reset to the one still in force. */
        const val REJECTED = "Enter a BPM as a number."
    }

    object SongName {
        const val EMPTY = "Enter a song name."
        const val TOO_LONG = "A song name has at most $SONG_NAME_MAX characters."
    }

    /** R21's optional length: one field, one format, and the range it must hold. */
    object SongDuration {
        const val FIELD = "Duration"

        /** Painted above the box: a placeholder is not a label, and it goes once text is typed. */
        const val LABEL = "Duration (m:ss)"
        const val PLACEHOLDER = "m:ss"
        const val NOT_FORMAT = "Enter a duration as m:ss, like 3:45."
        const val OUT_OF_RANGE = "A duration runs from 0:01 to 59:59. Leave it empty for none."
    }

    object SaveSong {
        const val NAME_FIELD = "Song name"
        const val NAME_PLACEHOLDER = "Song name"

        /** T04: R19 leaves zero setlists reachable, so the save flow asks for one. */
        const val CREATE_SETLIST_TITLE = "No setlists yet. Name the one to save into."

        /** T08: with more than one setlist the destination is the human's, never a default. */
        const val DESTINATION = "Save into"

        fun into(name: String): String = "Save into $name"
        const val SETLIST_REQUIRED = "Choose a setlist to save into."
        const val SETLISTS_FAILED = "Setlists could not be loaded. Try again."
        const val SETLIST_FAILED = "The setlist could not be created. Try again."
        const val SAVE_FAILED = "The song could not be saved. Try again."
    }

    object Setlists {
        const val CREATE = "New setlist"
        const val CREATE_TITLE = "New setlist"
        fun renameTitle(name: String): String = "Rename $name"
        const val NAME_FIELD = "Setlist name"
        const val EMPTY_NAME = "Enter a setlist name."
        fun open(name: String): String = "Open $name"
        fun rename(name: String): String = "Rename $name"
        fun remove(name: String): String = "Delete $name"
        fun songCount(count: Int): String = songsText(count)
        const val EMPTY = "No setlists yet."
        const val DETAIL_TITLE = "Setlist"
        const val DELETE_TITLE = "Delete setlist?"

        /** R20: the dialog names the setlist and the songs that go with it. */
        fun deleteMessage(name: String, songCount: Int): String =
            "\"$name\" and its ${songsText(songCount)} will be deleted."

        const val LOAD_FAILED = "Setlists could not be loaded."
        const val CHANGE_FAILED = "The setlist could not be changed."
    }

    object Songs {
        const val EMPTY = "No songs in this setlist yet."
        fun load(name: String): String = "Load $name"
        fun edit(name: String): String = "Edit $name"
        fun remove(name: String): String = "Delete $name"
        fun moveUp(name: String): String = "Move $name up"
        fun moveDown(name: String): String = "Move $name down"
        const val ADVANCE = "Next song"

        /** §7 item 3's one Start/Stop: it names the song, so it cannot be read as a row's. */
        fun start(name: String): String = "Start $name"
        fun stop(name: String): String = "Stop $name"
        fun editTitle(name: String): String = "Edit $name"
        const val DELETE_TITLE = "Delete song?"

        /** R20, applied to a song's own delete: the dialog names the song. */
        fun deleteMessage(name: String): String = "\"$name\" will be deleted from this setlist."

        const val LOAD_FAILED = "Songs could not be loaded."
        const val CHANGE_FAILED = "The song could not be changed."
    }

    object Database {
        const val FAILED = "Songs could not be loaded from the database."
    }

    /** Shown where the metronome would be: its audio setup failed, so there is no engine. */
    object Audio {
        const val FAILED = "The metronome could not start its audio."
    }
}
