// P2.3's runner: the in-memory implementation against the shared battery. P2.6 adds the SQLite
// runner, which subclasses the same contract without editing it.

package com.danielneira.setronomo.data.contract

import com.danielneira.setronomo.data.InMemorySetlistRepository
import com.danielneira.setronomo.data.SetlistRepository

class InMemorySetlistRepositoryContractTest : SetlistRepositoryContract() {
    override fun createRepository(): SetlistRepository = InMemorySetlistRepository()
}
