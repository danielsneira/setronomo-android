// Plan §8.1's schema as migration 1, gated by `user_version` (§8.3). The seed comes from Seed.kt, so
// the in-memory store and this migration cannot drift into two different first runs. Migration 2
// (R21's duration column, one `alter table`) is P2.8's. Roadmap P2.4, P2.8.

package com.danielneira.setronomo.data

import java.time.Instant
import java.util.UUID

internal const val MIGRATION_1 = """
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

/** Migration 2 (§8.1): one statement and nothing else; every existing duration stays empty. */
internal const val MIGRATION_2 =
    "alter table song add column duration_seconds integer check (duration_seconds between 1 and 3599)"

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
 * Brings a database to schema version 2: migration 1 (schema and one-time seed) when `user_version`
 * is below 1, then migration 2 when it is below 2, all in one transaction with a rollback on
 * failure. `user_version` is the gate, so a second run on a migrated database writes nothing and a
 * deleted seed stays deleted. Foreign keys are switched on first, outside the transaction (the
 * pragma is a no-op inside one).
 */
suspend fun migrate(driver: SqliteDriver) {
    driver.execute("pragma foreign_keys = on")
    val current = userVersion(driver)
    if (current >= 2) return

    driver.execute("begin immediate")
    try {
        if (current < 1) {
            driver.execute(MIGRATION_1)
            seed(driver)
            driver.execute("pragma user_version = 1")
        }
        driver.execute(MIGRATION_2)
        driver.execute("pragma user_version = 2")
        driver.execute("commit")
    } catch (error: Throwable) {
        driver.execute("rollback")
        throw error
    }
}
