// Migration 1 on real SQLite (in memory, androidx.sqlite's bundled driver): the four migration
// tests of plan §10 T10, complementing MigrationsTest's recording-driver ones. Roadmap P2.6.

package com.danielneira.setronomo.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.danielneira.setronomo.data.contract.runSuspending
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun open(): Pair<SQLiteConnection, AndroidxSqliteDriver> {
    val connection = BundledSQLiteDriver().open(":memory:")
    return connection to AndroidxSqliteDriver(connection)
}

private fun count(driver: SqliteDriver, table: String): Long =
    runSuspending { driver.all("select count(*) as n from $table") }.single()["n"] as Long

class SqliteMigrationsTest {
    @Test
    fun `a first run writes the schema, the seed and user_version 2`() {
        val (_, driver) = open()
        runSuspending { migrate(driver) }
        assertEquals(2L, runSuspending { driver.all("pragma user_version") }.single()["user_version"])
        assertEquals(1L, count(driver, "setlist"))
        assertEquals(3L, count(driver, "song"))
    }

    @Test
    fun `the seed is Song 1 120 4-4, Song 2 100 3-4, Song 3 90 6-8`() {
        val (_, driver) = open()
        runSuspending { migrate(driver) }
        val rows = runSuspending {
            driver.all("select name, bpm, measure, position from song order by position")
        }.map { listOf(it["name"], it["bpm"], it["measure"], it["position"]) }
        assertEquals(
            listOf(
                listOf("Song 1", 120L, "4/4", 1L),
                listOf("Song 2", 100L, "3/4", 2L),
                listOf("Song 3", 90L, "6/8", 3L),
            ),
            rows,
        )
    }

    @Test
    fun `a second run writes nothing and keeps a deleted seed deleted`() {
        val (_, driver) = open()
        runSuspending { migrate(driver) }
        runSuspending { driver.run("delete from setlist") }
        runSuspending { migrate(driver) }
        assertEquals(0L, count(driver, "setlist"))
        assertEquals(0L, count(driver, "song"))
    }

    @Test
    fun `a version 1 database gains the duration column with every duration empty`() {
        val (_, driver) = open()
        runSuspending {
            driver.execute("pragma foreign_keys = on")
            driver.execute(MIGRATION_1)
            driver.run("insert into setlist (id, name, created_at, updated_at) values ('s', 'S', '0', '0')")
            driver.run(
                "insert into song (id, setlist_id, name, bpm, measure, position, created_at, updated_at) " +
                    "values ('a', 's', 'A', 120, '4/4', 1, '0', '0')",
            )
            driver.execute("pragma user_version = 1")
        }
        runSuspending { migrate(driver) }
        assertEquals(2L, runSuspending { driver.all("pragma user_version") }.single()["user_version"])
        val rows = runSuspending { driver.all("select id, duration_seconds from song") }
        assertEquals(listOf(listOf<Any?>("a", null)), rows.map { listOf(it["id"], it["duration_seconds"]) })
        assertEquals(1L, count(driver, "song"))
    }

    @Test
    fun `a failure inside the migration rolls everything back`() {
        val (connection, real) = open()
        val failing = object : SqliteDriver by real {
            override suspend fun run(sql: String, parameters: List<SqlParameter>) {
                if (sql.contains("insert into song")) error("planted failure")
                real.run(sql, parameters)
            }
        }
        assertFailsWith<IllegalStateException> { runSuspending { migrate(failing) } }
        assertEquals(0L, runSuspending { real.all("pragma user_version") }.single()["user_version"])
        val tables = runSuspending { real.all("select name from sqlite_master where type = 'table'") }
        assertEquals(emptyList(), tables)
        connection.close()
    }
}
