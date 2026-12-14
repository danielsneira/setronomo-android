package com.danielneira.setronomo.platform

import android.content.Context
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.danielneira.setronomo.data.AndroidxSqliteDriver
import com.danielneira.setronomo.data.SetlistRepository
import com.danielneira.setronomo.data.SqliteSetlistRepository
import com.danielneira.setronomo.data.migrate

/*
 * Opens the app's one repository (plan §6 "Platform", §10 T17; roadmap P4.3). The seam is this
 * interface: AppSession takes a SetlistRepository directly, so a test substitutes the in-memory store
 * without opening any database. Blocking SQLite work is the caller's to dispatch.
 */
interface RepositoryProvider {
    suspend fun open(): SetlistRepository
}

/** The database file name the source app opened (`DATABASE_NAME` in the source's useSetlistRepository.ts). */
const val DATABASE_NAME = "setronomo.db"

/** Opens `setronomo.db` through androidx.sqlite's framework driver (N2, D5), then runs [migrate]. */
class SqliteRepositoryProvider(private val context: Context) : RepositoryProvider {
    override suspend fun open(): SetlistRepository {
        val path = context.getDatabasePath(DATABASE_NAME).path
        val driver = AndroidxSqliteDriver(AndroidSQLiteDriver().open(path))
        migrate(driver)
        return SqliteSetlistRepository(driver)
    }
}
