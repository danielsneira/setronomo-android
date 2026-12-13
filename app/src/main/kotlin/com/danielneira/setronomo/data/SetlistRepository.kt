// The data seam over SPEC §6's two tables (plan §6 "The four layers — Data", §8.2), roadmap P2.1.
//
// One repository, because a song belongs to exactly one setlist. `created_at` / `updated_at` are
// written by the schema but read by no rule and no screen, so they stay out of these types.
// R21's optional duration (`durationSeconds`, whole seconds 1..3599, `null` = none) arrived with
// migration 2 in P2.8 (T11); the default `null` keeps every version-1 call site valid.

package com.danielneira.setronomo.data

import com.danielneira.setronomo.domain.Measure

/** A setlist row, as the setlists screen lists it. */
data class Setlist(val id: String, val name: String)

/** A song row, at its stored position inside one setlist (R13). */
data class Song(
    val id: String,
    /** The one setlist this row belongs to: never shared, never moved. */
    val setlistId: String,
    val name: String,
    val bpm: Int,
    val measure: Measure,
    /** One-based and contiguous from 1 inside its setlist (R8, R13). */
    val position: Int,
    /** R21: whole seconds from 1 to 3599; `null` is "no duration", never 0. */
    val durationSeconds: Int? = null,
)

/** The three values the save form captures (R18) and an edit replaces. */
data class SongValues(
    val name: String,
    val bpm: Int,
    val measure: Measure,
    /** R21: `null` clears the duration; the save form (R18) never asks for one. */
    val durationSeconds: Int? = null,
)

/** Which neighbour a song swaps with (R13). */
enum class MoveDirection { UP, DOWN }

/**
 * The one thing both implementations must honour that the types cannot state: an id that does
 * not exist makes a mutation a no-op.
 */
interface SetlistRepository {
    /** Every setlist, in creation order. */
    suspend fun listSetlists(): List<Setlist>

    /** Adds a setlist that holds no songs yet. */
    suspend fun createSetlist(name: String): Setlist

    /** Renames a setlist and keeps its songs. */
    suspend fun renameSetlist(id: String, name: String)

    /** Removes the setlist and every song in it (R19; the confirmation is R20's). */
    suspend fun deleteSetlist(id: String)

    /** A setlist's songs in stored position order. */
    suspend fun listSongs(setlistId: String): List<Song>

    /** One song by id, for the one-tap load of R6; `null` once it is gone. */
    suspend fun getSong(id: String): Song?

    /** Appends a song at the end of its setlist (R18). */
    suspend fun createSong(setlistId: String, values: SongValues): Song

    /** Replaces the editable values and leaves the position alone. */
    suspend fun updateSong(id: String, values: SongValues)

    /** Removes a song and renumbers the survivors contiguously from 1 (R8). */
    suspend fun deleteSong(id: String)

    /** Swaps a song with its neighbour; at either end it is a no-op (R13). */
    suspend fun moveSong(id: String, direction: MoveDirection)
}
