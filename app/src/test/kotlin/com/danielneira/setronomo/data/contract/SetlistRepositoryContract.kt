// The battery every SetlistRepository implementation must pass (plan §10 T09, §11.1), roadmap P2.3.
//
// It reaches the seam through its public methods only, so P2.6's SQLite runner subclasses it and
// edits nothing here. R7 is asserted by its memory half only (a write read back through the seam);
// "survives an app restart" needs a second process and belongs to the SQLite runner. R21's
// duration cases (P2.8): round trip, null, set, change, clear.
//
// The seam is `suspend`, but the project carries no coroutines library, so `runSuspending` drives
// a call with the standard library alone. Both implementations answer without ever suspending.

package com.danielneira.setronomo.data.contract

import com.danielneira.setronomo.data.MoveDirection
import com.danielneira.setronomo.data.SEED_SETLIST_NAME
import com.danielneira.setronomo.data.SetlistRepository
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.data.SongValues
import com.danielneira.setronomo.domain.Measure
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Runs one seam call to completion; fails loudly if the call ever suspends for real. */
fun <T> runSuspending(block: suspend () -> T): T {
    var outcome: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
    return checkNotNull(outcome) { "the repository call suspended instead of answering" }.getOrThrow()
}

/** A row without its id, so a test compares values and order without leaning on ids. */
private data class Row(val name: String, val bpm: Int, val measure: Measure, val position: Int)

private fun List<Song>.rows() = map { Row(it.name, it.bpm, it.measure, it.position) }

private fun List<Song>.ids() = map { it.id }

abstract class SetlistRepositoryContract {
    /** A fresh repository for one test, in §6's seeded first-run state. */
    protected abstract fun createRepository(): SetlistRepository

    private fun seedSetlistId(repository: SetlistRepository): String =
        runSuspending { repository.listSetlists() }.first { it.name == SEED_SETLIST_NAME }.id

    private fun readSong(repository: SetlistRepository, id: String): Song =
        checkNotNull(runSuspending { repository.getSong(id) }) { "no song $id in the repository" }

    private fun add(repository: SetlistRepository, setlistId: String, name: String, bpm: Int, measure: Measure) =
        runSuspending { repository.createSong(setlistId, SongValues(name, bpm, measure)) }

    private val seedRows = listOf(
        Row("Song 1", 120, Measure.FOUR_FOUR, 1),
        Row("Song 2", 100, Measure.THREE_FOUR, 2),
        Row("Song 3", 90, Measure.SIX_EIGHT, 3),
    )

    @Test
    fun `starts with Example list holding Song 1 to 3 at positions 1 to 3`() {
        val repository = createRepository()
        val setlists = runSuspending { repository.listSetlists() }

        assertEquals(listOf(SEED_SETLIST_NAME), setlists.map { it.name })
        assertEquals(seedRows, runSuspending { repository.listSongs(setlists.first().id) }.rows())
    }

    @Test
    fun `creates a setlist that lists with no songs of its own`() {
        val repository = createRepository()
        val created = runSuspending { repository.createSetlist("Rehearsal") }

        assertEquals(
            listOf(SEED_SETLIST_NAME, "Rehearsal"),
            runSuspending { repository.listSetlists() }.map { it.name },
        )
        assertEquals(emptyList(), runSuspending { repository.listSongs(created.id) })
    }

    @Test
    fun `renames a setlist and keeps its songs`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }.ids()

        runSuspending { repository.renameSetlist(setlistId, "Encore") }

        assertEquals(listOf("Encore"), runSuspending { repository.listSetlists() }.map { it.name })
        assertEquals(before, runSuspending { repository.listSongs(setlistId) }.ids())
    }

    @Test
    fun `appends a created song after every existing one (R18)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)

        val created = add(repository, setlistId, "Song 4", 88, Measure.TWO_FOUR)

        assertEquals(4, created.position)
        assertEquals(
            seedRows + Row("Song 4", 88, Measure.TWO_FOUR, 4),
            runSuspending { repository.listSongs(setlistId) }.rows(),
        )
    }

    @Test
    fun `saving the same name and tempo twice creates two rows (R18, R5)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)

        val first = add(repository, setlistId, "Bridge", 140, Measure.FOUR_FOUR)
        val second = add(repository, setlistId, "Bridge", 140, Measure.FOUR_FOUR)

        val ids = runSuspending { repository.listSongs(setlistId) }.ids()
        assertNotEquals(first.id, second.id)
        assertEquals(5, ids.size)
        assertEquals(listOf(first.id, second.id), ids.takeLast(2))
    }

    @Test
    fun `editing or deleting one of two same-named songs leaves the other alone (R18)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val edited = add(repository, setlistId, "Bridge", 140, Measure.FOUR_FOUR)
        val untouched = add(repository, setlistId, "Bridge", 140, Measure.FOUR_FOUR)

        runSuspending { repository.updateSong(edited.id, SongValues("Bridge edit", 150, Measure.THREE_FOUR)) }

        assertEquals(
            edited.copy(name = "Bridge edit", bpm = 150, measure = Measure.THREE_FOUR),
            readSong(repository, edited.id),
        )
        assertEquals(untouched, readSong(repository, untouched.id))

        runSuspending { repository.deleteSong(edited.id) }

        // Deleting the earlier twin renumbers the survivor from 5 to 4 (R8); its values stay.
        assertEquals(untouched.copy(position = 4), readSong(repository, untouched.id))
    }

    @Test
    fun `reads a song back with the BPM and measure it was stored with (R6)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)

        val created = add(repository, setlistId, "Night drive", 96, Measure.SIX_EIGHT)

        assertEquals(
            Song(created.id, setlistId, "Night drive", 96, Measure.SIX_EIGHT, 4),
            runSuspending { repository.getSong(created.id) },
        )
    }

    @Test
    fun `deletes a song and renumbers the survivors contiguously from 1 (R8)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val removed = runSuspending { repository.listSongs(setlistId) }[1]

        runSuspending { repository.deleteSong(removed.id) }

        assertEquals(
            listOf(Row("Song 1", 120, Measure.FOUR_FOUR, 1), Row("Song 3", 90, Measure.SIX_EIGHT, 2)),
            runSuspending { repository.listSongs(setlistId) }.rows(),
        )
        assertNull(runSuspending { repository.getSong(removed.id) })
    }

    @Test
    fun `moves a song up by swapping it with its predecessor (R13)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.moveSong(before[1].id, MoveDirection.UP) }

        val after = runSuspending { repository.listSongs(setlistId) }
        assertEquals(
            listOf(
                Row("Song 2", 100, Measure.THREE_FOUR, 1),
                Row("Song 1", 120, Measure.FOUR_FOUR, 2),
                Row("Song 3", 90, Measure.SIX_EIGHT, 3),
            ),
            after.rows(),
        )
        assertEquals(before.ids().sorted(), after.ids().sorted())
    }

    @Test
    fun `moves a song down by swapping it with its successor (R13)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.moveSong(before[1].id, MoveDirection.DOWN) }

        val after = runSuspending { repository.listSongs(setlistId) }
        assertEquals(
            listOf(
                Row("Song 1", 120, Measure.FOUR_FOUR, 1),
                Row("Song 3", 90, Measure.SIX_EIGHT, 2),
                Row("Song 2", 100, Measure.THREE_FOUR, 3),
            ),
            after.rows(),
        )
        assertEquals(before.ids().sorted(), after.ids().sorted())
    }

    @Test
    fun `leaves the order alone when a move would pass either end (R13)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.moveSong(before.first().id, MoveDirection.UP) }
        runSuspending { repository.moveSong(before.last().id, MoveDirection.DOWN) }

        assertEquals(before, runSuspending { repository.listSongs(setlistId) })
    }

    @Test
    fun `a move keeps every song's own values and loses nothing across repeated moves (R13)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.moveSong(before[2].id, MoveDirection.UP) }
        runSuspending { repository.moveSong(before[2].id, MoveDirection.UP) }

        val after = runSuspending { repository.listSongs(setlistId) }
        assertEquals(listOf(1, 2, 3), after.map { it.position })
        assertEquals(before.map { it.copy(position = 0) }.sortedBy { it.id }, after.map { it.copy(position = 0) }.sortedBy { it.id })
        assertEquals(listOf(before[2].id, before[0].id, before[1].id), after.ids())
    }

    @Test
    fun `an unknown id makes every mutation a no-op`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val before = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.renameSetlist("missing", "X") }
        runSuspending { repository.deleteSetlist("missing") }
        runSuspending { repository.updateSong("missing", SongValues("X", 100, Measure.FOUR_FOUR)) }
        runSuspending { repository.deleteSong("missing") }
        runSuspending { repository.moveSong("missing", MoveDirection.UP) }

        assertEquals(listOf(SEED_SETLIST_NAME), runSuspending { repository.listSetlists() }.map { it.name })
        assertEquals(before, runSuspending { repository.listSongs(setlistId) })
        assertNull(runSuspending { repository.getSong("missing") })
    }

    @Test
    fun `deletes a setlist and every song in it (R19)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val doomed = runSuspending { repository.listSongs(setlistId) }

        runSuspending { repository.deleteSetlist(setlistId) }

        assertEquals(emptyList(), runSuspending { repository.listSetlists() })
        assertEquals(emptyList(), runSuspending { repository.listSongs(setlistId) })
        for (song in doomed) assertNull(runSuspending { repository.getSong(song.id) })
    }

    @Test
    fun `takes only its own songs when another setlist exists (R19)`() {
        val repository = createRepository()
        val doomed = seedSetlistId(repository)
        val kept = runSuspending { repository.createSetlist("Keep") }
        val survivor = add(repository, kept.id, "Keeper", 110, Measure.TWO_FOUR)

        runSuspending { repository.deleteSetlist(doomed) }

        assertEquals(survivor, runSuspending { repository.getSong(survivor.id) })
        assertEquals(listOf("Keep"), runSuspending { repository.listSetlists() }.map { it.name })
    }

    @Test
    fun `keeps a write for every later read in the same repository (R7, memory half)`() {
        val repository = createRepository()
        val setlist = runSuspending { repository.createSetlist("Persisted") }
        val song = add(repository, setlist.id, "Kept", 72, Measure.THREE_FOUR)

        assertEquals(listOf(song.id), runSuspending { repository.listSongs(setlist.id) }.ids())
        assertEquals(
            listOf(SEED_SETLIST_NAME, "Persisted"),
            runSuspending { repository.listSetlists() }.map { it.name },
        )
    }

    @Test
    fun `seeded songs carry no duration (R21)`() {
        val repository = createRepository()
        val songs = runSuspending { repository.listSongs(seedSetlistId(repository)) }
        assertEquals(listOf(null, null, null), songs.map { it.durationSeconds })
    }

    @Test
    fun `a created song without a duration reads back null, never 0 (R21)`() {
        val repository = createRepository()
        val created = add(repository, seedSetlistId(repository), "Plain", 100, Measure.FOUR_FOUR)
        assertNull(created.durationSeconds)
        assertNull(readSong(repository, created.id).durationSeconds)
    }

    @Test
    fun `a created song keeps its duration through a read-back (R21)`() {
        val repository = createRepository()
        val created = runSuspending {
            repository.createSong(seedSetlistId(repository), SongValues("Timed", 100, Measure.FOUR_FOUR, 225))
        }
        assertEquals(225, readSong(repository, created.id).durationSeconds)
    }

    @Test
    fun `editing a song sets a duration (R21)`() {
        val repository = createRepository()
        val song = add(repository, seedSetlistId(repository), "S", 90, Measure.THREE_FOUR)
        runSuspending { repository.updateSong(song.id, SongValues("S", 90, Measure.THREE_FOUR, 45)) }
        assertEquals(45, readSong(repository, song.id).durationSeconds)
    }

    @Test
    fun `editing a song changes its duration and clears it (R21)`() {
        val repository = createRepository()
        val song = runSuspending {
            repository.createSong(seedSetlistId(repository), SongValues("S", 90, Measure.THREE_FOUR, 45))
        }
        runSuspending { repository.updateSong(song.id, SongValues("S", 90, Measure.THREE_FOUR, 3599)) }
        assertEquals(3599, readSong(repository, song.id).durationSeconds)
        runSuspending { repository.updateSong(song.id, SongValues("S", 90, Measure.THREE_FOUR, null)) }
        assertNull(readSong(repository, song.id).durationSeconds)
    }

    @Test
    fun `a duration survives a move and a delete of a neighbour (R21, R8, R13)`() {
        val repository = createRepository()
        val setlistId = seedSetlistId(repository)
        val timed = runSuspending {
            repository.createSong(setlistId, SongValues("Timed", 80, Measure.TWO_FOUR, 61))
        }
        runSuspending { repository.moveSong(timed.id, MoveDirection.UP) }
        val first = runSuspending { repository.listSongs(setlistId) }.first()
        runSuspending { repository.deleteSong(first.id) }
        assertEquals(61, readSong(repository, timed.id).durationSeconds)
    }
}
