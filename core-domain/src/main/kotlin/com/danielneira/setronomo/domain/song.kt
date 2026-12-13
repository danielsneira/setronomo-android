// Song-name validation for R5 (plan §5), pure per R9; roadmap P1.4.
//
// R5: "Saving requires a non-empty trimmed name of at most 60 characters. BPM and measure come
// from the current session and are not editable in the save form. Duplicate names are allowed."
//
// The validator owns the trim and the length rule, so `SaveSongDialog` and the repository cannot
// each grow their own. Its success result carries the trimmed name, so no caller trims twice.
// Why a name was rejected is an enum and not a message: user-facing text belongs in `Strings`.

package com.danielneira.setronomo.domain

/** R5's maximum length, counted after trimming. */
const val SONG_NAME_MAX: Int = 60

/** Why a song name was rejected (R5). */
enum class SongNameError { EMPTY, TOO_LONG }

/** The outcome of [validateSongName]: a trimmed valid name, or the reason it was rejected. */
sealed interface SongNameResult

/** A valid name, already trimmed. */
data class ValidSongName(val name: String) : SongNameResult

/** A rejected name and the R5 rule it broke. */
data class RejectedSongName(val reason: SongNameError) : SongNameResult

/**
 * Trims [raw], then requires a non-empty name of at most [SONG_NAME_MAX] characters (R5).
 * Duplicate names are not checked here: R5 allows them.
 */
fun validateSongName(raw: String): SongNameResult {
    val name = raw.trim()

    if (name.isEmpty()) {
        return RejectedSongName(SongNameError.EMPTY)
    }

    if (name.length > SONG_NAME_MAX) {
        return RejectedSongName(SongNameError.TOO_LONG)
    }

    return ValidSongName(name)
}
