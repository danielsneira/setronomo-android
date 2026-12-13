// The in-memory SetlistRepository (plan §6 "Data", §8.4), roadmap P2.2.
//
// What the UI can run on before SQLite exists, and the first implementation the contract battery
// (P2.3) pins down. It has no constraint to satisfy, so it implements the same observable rules
// directly: R8's contiguous renumber, R13's loss-free swap, R19's cascade, R18's append.

package com.danielneira.setronomo.data

class InMemorySetlistRepository : SetlistRepository {
    private val setlists = mutableListOf<Setlist>()
    private val songs = mutableListOf<Song>()
    private var nextId = 0

    init {
        // §8.3's first run, from the values migration 1 seeds too.
        val seedSetlist = Setlist(id = newId("setlist"), name = SEED_SETLIST_NAME)
        setlists.add(seedSetlist)
        for (seed in SEED_SONGS) {
            songs.add(
                Song(
                    id = newId("song"),
                    setlistId = seedSetlist.id,
                    name = seed.name,
                    bpm = seed.bpm,
                    measure = seed.measure,
                    position = seed.position,
                ),
            )
        }
    }

    // Opaque ids from a counter: nothing may lean on their order (§8.4 item 1).
    private fun newId(prefix: String): String {
        nextId += 1
        return "$prefix-$nextId"
    }

    private fun ordered(setlistId: String): List<Song> =
        songs.filter { it.setlistId == setlistId }.sortedBy { it.position }

    private fun replaceSong(song: Song) {
        val index = songs.indexOfFirst { it.id == song.id }
        if (index != -1) songs[index] = song
    }

    override suspend fun listSetlists(): List<Setlist> = setlists.toList()

    override suspend fun createSetlist(name: String): Setlist {
        val setlist = Setlist(id = newId("setlist"), name = name)
        setlists.add(setlist)
        return setlist
    }

    override suspend fun renameSetlist(id: String, name: String) {
        val index = setlists.indexOfFirst { it.id == id }
        if (index != -1) setlists[index] = Setlist(id = id, name = name)
    }

    override suspend fun deleteSetlist(id: String) {
        if (!setlists.removeAll { it.id == id }) return
        // R19: a setlist takes its songs with it, as the cascade will in SQLite.
        songs.removeAll { it.setlistId == id }
    }

    override suspend fun listSongs(setlistId: String): List<Song> = ordered(setlistId)

    override suspend fun getSong(id: String): Song? = songs.firstOrNull { it.id == id }

    override suspend fun createSong(setlistId: String, values: SongValues): Song {
        val last = ordered(setlistId).lastOrNull()
        val created = Song(
            id = newId("song"),
            setlistId = setlistId,
            name = values.name,
            bpm = values.bpm,
            measure = values.measure,
            durationSeconds = values.durationSeconds,
            // R18: appended after the last row, never inserted between two.
            position = if (last == null) 1 else last.position + 1,
        )
        songs.add(created)
        return created
    }

    override suspend fun updateSong(id: String, values: SongValues) {
        val song = songs.firstOrNull { it.id == id } ?: return
        replaceSong(
            song.copy(
                name = values.name,
                bpm = values.bpm,
                measure = values.measure,
                durationSeconds = values.durationSeconds,
            ),
        )
    }

    override suspend fun deleteSong(id: String) {
        val song = songs.firstOrNull { it.id == id } ?: return
        songs.remove(song)
        // R8: the survivors keep their order and count again from 1.
        ordered(song.setlistId).forEachIndexed { index, survivor ->
            replaceSong(survivor.copy(position = index + 1))
        }
    }

    override suspend fun moveSong(id: String, direction: MoveDirection) {
        val song = songs.firstOrNull { it.id == id } ?: return
        val siblings = ordered(song.setlistId)
        val index = siblings.indexOfFirst { it.id == id }
        val neighbour = siblings.getOrNull(index + if (direction == MoveDirection.UP) -1 else 1)
            ?: return
        // R13: two positions swap, so no song is lost and none is duplicated.
        replaceSong(song.copy(position = neighbour.position))
        replaceSong(neighbour.copy(position = song.position))
    }
}
