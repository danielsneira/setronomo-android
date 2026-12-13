// Adapts one androidx.sqlite connection to the repository's three-call seam (plan §6 "Data", N2),
// so the app's driver and the JVM test driver run the identical SQL. Roadmap P2.6.

package com.danielneira.setronomo.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement

class AndroidxSqliteDriver(private val connection: SQLiteConnection) : SqliteDriver {
    /** Runs DDL: one statement per `;`, since `prepare` takes exactly one. */
    override suspend fun execute(sql: String) {
        for (statement in sql.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
            step(statement, emptyList())
        }
    }

    override suspend fun run(sql: String, parameters: List<SqlParameter>) {
        step(sql, parameters)
    }

    override suspend fun all(sql: String, parameters: List<SqlParameter>): List<SqlRow> {
        val statement = connection.prepare(sql)
        try {
            bind(statement, parameters)
            val rows = mutableListOf<SqlRow>()
            while (statement.step()) {
                rows += (0 until statement.getColumnCount()).associate { index ->
                    statement.getColumnName(index) to
                        if (statement.isNull(index)) null else value(statement, index)
                }
            }
            return rows
        } finally {
            statement.close()
        }
    }

    private fun step(sql: String, parameters: List<SqlParameter>) {
        val statement = connection.prepare(sql)
        try {
            bind(statement, parameters)
            statement.step()
        } finally {
            statement.close()
        }
    }

    private fun bind(statement: SQLiteStatement, parameters: List<SqlParameter>) {
        parameters.forEachIndexed { offset, parameter ->
            val index = offset + 1
            when (parameter) {
                null -> statement.bindNull(index)
                is Int -> statement.bindLong(index, parameter.toLong())
                is Long -> statement.bindLong(index, parameter)
                is String -> statement.bindText(index, parameter)
                else -> throw IllegalArgumentException("unsupported SQL parameter: ${parameter::class}")
            }
        }
    }

    /** Integers come back as `Long`, text as `String` (the seam's `SqlRow` contract). */
    private fun value(statement: SQLiteStatement, index: Int): Any =
        // SQLITE_INTEGER = 1, SQLITE_TEXT = 3
        when (statement.getColumnType(index)) {
            1 -> statement.getLong(index)
            else -> statement.getText(index)
        }
}
