// Migration 1 and 2's gate, asserted against a recording driver (no SQLite on this host). The real-SQLite
// runs are P2.6's. Roadmap P2.4.

package com.danielneira.setronomo.data

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private class RecordingDriver(var version: Int = 0, private val failOn: String? = null) : SqliteDriver {
    val statements = mutableListOf<String>()
    val songRows = mutableListOf<List<SqlParameter>>()

    override suspend fun execute(sql: String) {
        statements += sql.trim()
        if (failOn != null && sql.contains(failOn)) error("planted failure")
        if (sql.trim() == "pragma user_version = 1") version = 1
        if (sql.trim() == "pragma user_version = 2") version = 2
    }

    override suspend fun run(sql: String, parameters: List<SqlParameter>) {
        statements += sql.trim()
        if (sql.contains("insert into song")) songRows += parameters
    }

    override suspend fun all(sql: String, parameters: List<SqlParameter>): List<SqlRow> {
        statements += sql.trim()
        return listOf(mapOf("user_version" to version.toLong()))
    }
}

private fun <T> runSuspending(block: suspend () -> T): T {
    var outcome: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
    return checkNotNull(outcome) { "call suspended for real" }.getOrThrow()
}

class MigrationsTest {
    @Test
    fun `a fresh database gets the schema, the seed and user_version 2 in one transaction`() {
        val driver = RecordingDriver()
        runSuspending { migrate(driver) }
        val s = driver.statements
        assertEquals("pragma foreign_keys = on", s.first())
        assertTrue(s.indexOf("begin immediate") < s.indexOfFirst { it.startsWith("create table setlist") })
        assertEquals("commit", s.last())
        assertEquals("pragma user_version = 2", s[s.size - 2])
        assertEquals(2, driver.version)
    }

    @Test
    fun `migration 2 is one alter table statement and touches nothing else`() {
        val driver = RecordingDriver(version = 1)
        runSuspending { migrate(driver) }
        val writes = driver.statements.filter { it.startsWith("alter") || it.startsWith("create") || it.startsWith("alter") || it.startsWith("insert") }
        assertEquals(listOf(MIGRATION_2), writes)
        assertTrue(MIGRATION_2.startsWith("alter table song add column duration_seconds integer"))
        assertEquals("pragma user_version = 2", driver.statements[driver.statements.size - 2])
        assertEquals("commit", driver.statements.last())
        assertTrue(driver.songRows.isEmpty())
    }

    @Test
    fun `the seed is three songs in order with the seed values`() {
        val driver = RecordingDriver()
        runSuspending { migrate(driver) }
        assertEquals(listOf("Song 1", "Song 2", "Song 3"), driver.songRows.map { it[3] })
        assertEquals(listOf(120, 100, 90), driver.songRows.map { it[4] })
        assertEquals(listOf("4/4", "3/4", "6/8"), driver.songRows.map { it[5] })
        assertEquals(listOf(1, 2, 3), driver.songRows.map { it[6] })
    }

    @Test
    fun `a second run on a migrated database writes nothing`() {
        val driver = RecordingDriver(version = 2)
        runSuspending { migrate(driver) }
        assertTrue(driver.statements.none { it.startsWith("insert") || it.startsWith("create") || it == "begin immediate" })
        assertTrue(driver.songRows.isEmpty())
    }

    @Test
    fun `a failure rolls back and rethrows without committing`() {
        val driver = RecordingDriver(failOn = "pragma user_version = 1")
        assertFailsWith<IllegalStateException> { runSuspending { migrate(driver) } }
        assertEquals("rollback", driver.statements.last())
        assertTrue("commit" !in driver.statements)
    }
}
