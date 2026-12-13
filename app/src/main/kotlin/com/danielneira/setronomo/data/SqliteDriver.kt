// All the SQLite the data layer is allowed to touch (plan §6 "Data", §10 T10): every statement
// lives in SqliteSetlistRepository.kt and Migrations.kt, so the app's androidx.sqlite driver and a
// JVM test driver run the identical SQL. Roadmap P2.4.

package com.danielneira.setronomo.data

/** The values §8.1's two tables store, so nothing else can reach a statement untyped. */
typealias SqlParameter = Any?

/** One result row: column name to value (`Long`, `String` or `null`). */
typealias SqlRow = Map<String, Any?>

interface SqliteDriver {
    /** Runs DDL, or several statements at once, and returns nothing. */
    suspend fun execute(sql: String)

    /** Runs one statement that produces no rows. */
    suspend fun run(sql: String, parameters: List<SqlParameter> = emptyList())

    /** Runs one query and returns every row it produced. */
    suspend fun all(sql: String, parameters: List<SqlParameter> = emptyList()): List<SqlRow>
}
