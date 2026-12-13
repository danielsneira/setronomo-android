// The SQLite SetlistRepository (plan §6 "Data", §8.4), roadmap P2.5.
//
// Runs the contract battery's rules on real constraints: the cascade is the database's (R19),
// `unique(setlist_id, position)` is checked per row so R8's renumber and R13's swap park the
// positions on negatives first, and `created_at` is floored one millisecond above the newest
// setlist so creation order never leans on opaque ids. Every statement goes through SqliteDriver.

package com.danielneira.setronomo.data

import com.danielneira.setronomo.domain.Measure
import java.time.Instant
import java.time.temporal.ChronoUnit

class SqliteSetlistRepository(private val driver: SqliteDriver) : SetlistRepository {
    // The driver is one connection, so callers are serialised by it; `begin` is never nested here.
    private suspend fun <T> transaction(block: suspend () -> T): T {
        driver.execute("begin immediate")
        try {
            val result = block()
            driver.execute("commit")
            return result
        } catch (error: Throwable) {
            driver.execute("rollback")
            throw error
        }
    }

    private fun SqlRow.toSong(): Song = Song(
        id = this["id"] as String,
        setlistId = this["setlist_id"] as String,
        name = this["name"] as String,
        bpm = (this["bpm"] as Number).toInt(),
        measure = Measure.entries.first { it.symbol == this["measure"] },
        position = (this["position"] as Number).toInt(),
        durationSeconds = (this["duration_seconds"] as? Number)?.toInt(),
    )

    private suspend fun songsOf(setlistId: String): List<Song> =
        driver.all(
            "select id, setlist_id, name, bpm, measure, position, duration_seconds from song " +
                "where setlist_id = ? order by position",
            listOf(setlistId),
        ).map { it.toSong() }

    /**
     * Writes `ordered` as positions 1..n. Parks the whole setlist on negatives first, so no
     * intermediate row collides with the per-row unique check (§8.4 item 2).
     */
    private suspend fun rewritePositions(setlistId: String, ordered: List<Song>) {
        driver.run("update song set position = -position where setlist_id = ?", listOf(setlistId))
        ordered.forEachIndexed { index, song ->
            driver.run("update song set position = ? where id = ?", listOf(index + 1, song.id))
        }
    }

    override suspend fun listSetlists(): List<Setlist> =
        driver.all("select id, name from setlist order by created_at, rowid").map {
            Setlist(id = it["id"] as String, name = it["name"] as String)
        }

    override suspend fun createSetlist(name: String): Setlist = transaction {
        val newest = driver.all("select max(created_at) as newest from setlist")
            .firstOrNull()?.get("newest") as? String
        var instant = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        if (newest != null) {
            // max(now, newest + 1 ms): a create in the same tick as the seed still sorts after it.
            val floor = Instant.parse(newest).plusMillis(1)
            if (instant.isBefore(floor)) instant = floor
        }
        val stamp = instant.toString()
        val setlist = Setlist(id = newRowId("setlist"), name = name)
        driver.run(
            "insert into setlist (id, name, created_at, updated_at) values (?, ?, ?, ?)",
            listOf(setlist.id, name, stamp, stamp),
        )
        setlist
    }

    override suspend fun renameSetlist(id: String, name: String) {
        driver.run(
            "update setlist set name = ?, updated_at = ? where id = ?",
            listOf(name, Instant.now().toString(), id),
        )
    }

    override suspend fun deleteSetlist(id: String) {
        // The songs go with it through `on delete cascade`, not through a second statement.
        driver.run("delete from setlist where id = ?", listOf(id))
    }

    override suspend fun listSongs(setlistId: String): List<Song> = songsOf(setlistId)

    override suspend fun getSong(id: String): Song? =
        driver.all(
            "select id, setlist_id, name, bpm, measure, position, duration_seconds from song where id = ?",
            listOf(id),
        ).firstOrNull()?.toSong()

    override suspend fun createSong(setlistId: String, values: SongValues): Song = transaction {
        val last = driver.all(
            "select max(position) as last from song where setlist_id = ?",
            listOf(setlistId),
        ).firstOrNull()?.get("last") as? Number
        val song = Song(
            id = newRowId("song"),
            setlistId = setlistId,
            name = values.name,
            bpm = values.bpm,
            measure = values.measure,
            durationSeconds = values.durationSeconds,
            position = (last?.toInt() ?: 0) + 1,
        )
        val stamp = Instant.now().toString()
        driver.run(
            "insert into song (id, setlist_id, name, bpm, measure, position, duration_seconds, created_at, updated_at) " +
                "values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            listOf(
                song.id, setlistId, song.name, song.bpm, song.measure.symbol, song.position,
                song.durationSeconds, stamp, stamp,
            ),
        )
        song
    }

    override suspend fun updateSong(id: String, values: SongValues) {
        driver.run(
            "update song set name = ?, bpm = ?, measure = ?, duration_seconds = ?, updated_at = ? where id = ?",
            listOf(
                values.name, values.bpm, values.measure.symbol, values.durationSeconds,
                Instant.now().toString(), id,
            ),
        )
    }

    override suspend fun deleteSong(id: String) = transaction {
        val song = getSong(id) ?: return@transaction
        driver.run("delete from song where id = ?", listOf(id))
        // R8: survivors keep their order and count again from 1.
        rewritePositions(song.setlistId, songsOf(song.setlistId))
    }

    override suspend fun moveSong(id: String, direction: MoveDirection) = transaction {
        val song = getSong(id) ?: return@transaction
        val siblings = songsOf(song.setlistId).toMutableList()
        val index = siblings.indexOfFirst { it.id == id }
        val target = index + if (direction == MoveDirection.UP) -1 else 1
        if (target !in siblings.indices) return@transaction
        // R13: a swap, written through the negative parking.
        siblings[index] = siblings[target].also { siblings[target] = siblings[index] }
        rewritePositions(song.setlistId, siblings)
    }
}
