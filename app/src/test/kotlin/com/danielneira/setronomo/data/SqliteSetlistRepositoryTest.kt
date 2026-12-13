// P2.5's statement-level tests on a recording driver. No SQLite runs on this host, so these assert
// the shape of what is sent (parking order, transaction framing, created_at floor, cascade by the
// database); P2.6 runs the whole contract battery against real SQLite.

package com.danielneira.setronomo.data

import com.danielneira.setronomo.data.contract.runSuspending
import com.danielneira.setronomo.domain.Measure
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class RecordingDriver(private val rows: (String) -> List<SqlRow>) : SqliteDriver {
    val log = mutableListOf<String>()
    override suspend fun execute(sql: String) { log.add(sql.trim()) }
    override suspend fun run(sql: String, parameters: List<SqlParameter>) { log.add(sql.trim()) }
    override suspend fun all(sql: String, parameters: List<SqlParameter>): List<SqlRow> {
        log.add(sql.trim())
        return rows(sql)
    }
}

private fun songRow(id: String, position: Int) = mapOf<String, Any?>(
    "id" to id, "setlist_id" to "l1", "name" to id, "bpm" to 120L, "measure" to "4/4", "position" to position.toLong(),
)

class SqliteSetlistRepositoryTest {
    @Test
    fun deleteSongParksOnNegativesBeforeWritingFinalsInsideOneTransaction() {
        val driver = RecordingDriver { sql ->
            if ("where id = ?" in sql) listOf(songRow("b", 2))
            else listOf(songRow("a", 1), songRow("c", 3))
        }
        runSuspending { SqliteSetlistRepository(driver).deleteSong("b") }

        val log = driver.log
        assertEquals("begin immediate", log.first())
        assertEquals("commit", log.last())
        val park = log.indexOfFirst { it.startsWith("update song set position = -position") }
        val finals = log.indices.filter { log[it] == "update song set position = ? where id = ?" }
        assertEquals(2, finals.size)
        assertTrue(park in 0 until finals.first())
    }

    @Test
    fun moveAtTheEndIsANoOpThatWritesNothing() {
        val driver = RecordingDriver { sql ->
            if ("where id = ?" in sql) listOf(songRow("a", 1)) else listOf(songRow("a", 1))
        }
        runSuspending { SqliteSetlistRepository(driver).moveSong("a", MoveDirection.UP) }
        assertTrue(driver.log.none { it.startsWith("update song") })
        assertEquals("commit", driver.log.last())
    }

    @Test
    fun createSetlistFloorsCreatedAtOneMillisecondAboveTheNewest() {
        val future = Instant.now().plusSeconds(3600)
        val driver = RecordingDriver { listOf(mapOf("newest" to future.toString())) }
        val captured = mutableListOf<List<SqlParameter>>()
        val recording = object : SqliteDriver by driver {
            override suspend fun run(sql: String, parameters: List<SqlParameter>) {
                driver.run(sql, parameters)
                captured.add(parameters)
            }
        }
        runSuspending { SqliteSetlistRepository(recording).createSetlist("New") }
        assertEquals(future.plusMillis(1).toString(), captured.single()[2])
    }

    @Test
    fun deleteSetlistIssuesOnlyTheSetlistDelete() {
        val driver = RecordingDriver { emptyList() }
        runSuspending { SqliteSetlistRepository(driver).deleteSetlist("l1") }
        assertEquals(listOf("delete from setlist where id = ?"), driver.log)
    }

    @Test
    fun createSongAppendsAfterTheLastPosition() {
        val driver = RecordingDriver { listOf(mapOf("last" to 3L)) }
        val song = runSuspending {
            SqliteSetlistRepository(driver).createSong("l1", SongValues("X", 100, Measure.THREE_FOUR))
        }
        assertEquals(4, song.position)
    }
}
