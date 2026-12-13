// Plan §13.1 item 5 / N2: the schema's `check` constraints must fire on real SQLite. Each test
// plants one out-of-range insert and expects the database itself to refuse it, then asserts the
// refused row left nothing behind. Roadmap P2.7.

package com.danielneira.setronomo.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.danielneira.setronomo.data.contract.runSuspending
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

private fun migrated(): SqliteDriver {
    val driver = AndroidxSqliteDriver(BundledSQLiteDriver().open(":memory:"))
    runSuspending { migrate(driver) }
    runSuspending {
        driver.run(
            "insert into setlist (id, name, created_at, updated_at) values ('s', 'S', '0', '0')",
        )
    }
    return driver
}

private fun insertSong(driver: SqliteDriver, bpm: Int, measure: String, duration: String = "null") {
    runSuspending {
        driver.run(
            "insert into song (id, setlist_id, name, bpm, measure, position, duration_seconds, created_at, updated_at) " +
                "values ('x', 's', 'X', $bpm, '$measure', 1, $duration, '0', '0')",
        )
    }
}

private fun songsNamedX(driver: SqliteDriver): Long =
    runSuspending { driver.all("select count(*) as n from song where id = 'x'") }.single()["n"] as Long

class SqliteCheckConstraintsTest {
    @Test
    fun `a duration of 0 or 3600 is refused and 1 and 3599 are accepted (R21)`() {
        val driver = migrated()
        for (bad in listOf(0, 3600)) {
            assertFails { insertSong(driver, 120, "4/4", "$bad") }
            assertEquals(0L, songsNamedX(driver))
        }
        insertSong(driver, 120, "4/4", "1")
        runSuspending { driver.run("delete from song where id = 'x'") }
        insertSong(driver, 120, "4/4", "3599")
        assertEquals(1L, songsNamedX(driver))
    }

    @Test
    fun `a bpm above 300 is refused by the database`() {
        val driver = migrated()
        assertFails { insertSong(driver, 301, "4/4") }
        assertEquals(0L, songsNamedX(driver))
    }

    @Test
    fun `a bpm below 30 is refused by the database`() {
        val driver = migrated()
        assertFails { insertSong(driver, 29, "4/4") }
        assertEquals(0L, songsNamedX(driver))
    }

    @Test
    fun `a measure outside the four is refused by the database`() {
        val driver = migrated()
        assertFails { insertSong(driver, 120, "5/4") }
        assertEquals(0L, songsNamedX(driver))
    }

    @Test
    fun `the bounds themselves are accepted`() {
        val driver = migrated()
        insertSong(driver, 300, "6/8")
        assertEquals(1L, songsNamedX(driver))
    }
}
