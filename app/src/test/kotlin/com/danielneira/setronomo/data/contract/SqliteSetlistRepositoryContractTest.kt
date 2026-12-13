// P2.6's runner: the identical battery, unchanged, against real SQLite (in memory, host JVM,
// androidx.sqlite's bundled driver). The check constraints, the cascade and unique(setlist_id,
// position) are the database's own here. Roadmap P2.6.

package com.danielneira.setronomo.data.contract

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.danielneira.setronomo.data.AndroidxSqliteDriver
import com.danielneira.setronomo.data.SetlistRepository
import com.danielneira.setronomo.data.SqliteSetlistRepository
import com.danielneira.setronomo.data.migrate

class SqliteSetlistRepositoryContractTest : SetlistRepositoryContract() {
    override fun createRepository(): SetlistRepository {
        val driver = AndroidxSqliteDriver(BundledSQLiteDriver().open(":memory:"))
        runSuspending { migrate(driver) }
        return SqliteSetlistRepository(driver)
    }
}
