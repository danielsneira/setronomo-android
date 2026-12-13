// Plan §8.1's schema as migration 1, gated by `user_version` (§8.3). The seed comes from Seed.kt, so
// the in-memory store and this migration cannot drift into two different first runs. Migration 2's
// duration column is P2.8's surface. Roadmap P2.4.

package com.danielneira.setronomo.data

import java.time.Instant
import java.util.UUID

private const val MIGRATION_1 = """
create table setlist (
  id text primary key,
  name text not null,
  created_at text not null,
  updated_at text not null
);

create table song (
  id text primary key,
  setlist_id text not null references setlist(id) on delete cascade,
  name text not null,
  bpm integer not null check (bpm between 30 and 300),
  measure text not null check (measure in ('2/4', '3/4', '4/4', '6/8')),
  position integer not null,
  song_key text,
  created_at text not null,
  updated_at text not null,
  unique (setlist_id, position)
);
"""

/** Opaque ids (§8.2): nothing may lean on their order. */
internal fun newRowId(prefix: String): String = "$prefix-${UUID.randomUUID()}"

private suspend fun userVersion(driver: SqliteDriver): Int =
    (driver.all("pragma user_version").firstOrNull()?.get("user_version") as? Number)?.toInt() ?: 0

/** First run: one setlist holding the three seeded songs, all at one instant. */
private suspend fun seed(driver: SqliteDriver) {
    val instant = Instant.now().toString()
    val setlistId = newRowId("setlist")
    driver.run(
        "insert into setlist (id, name, created_at, updated_at) values (?, ?, ?, ?)",
        listOf(setlistId, SEED_SETLIST_NAME, instant, instant),
    )
    for (song in SEED_SONGS) {
        driver.run(
            "insert into song (id, setlist_id, name, bpm, measure, position, created_at, updated_at) " +
                "values (?, ?, ?, ?, ?, ?, ?, ?)",
            listOf(newRowId("song"), setlistId, song.name, song.bpm, song.measure.symbol, song.position, instant, instant),
        )
    }
}

/**
 * Brings a database to schema version 1 and seeds it once. `user_version` is the gate, so a second
 * run on a migrated database writes nothing and a deleted seed stays deleted. Foreign keys are
 * switched on first, outside the transaction (the pragma is a no-op inside one).
 */
suspend fun migrate(driver: SqliteDriver) {
    driver.execute("pragma foreign_keys = on")
    if (userVersion(driver) >= 1) return

    driver.execute("begin immediate")
    try {
        driver.execute(MIGRATION_1)
        seed(driver)
        driver.execute("pragma user_version = 1")
        driver.execute("commit")
    } catch (error: Throwable) {
        driver.execute("rollback")
        throw error
    }
}
