package com.kelotra.app.data.persistence

import com.kelotra.app.data.KelotraRepositoryState

interface KelotraPersistence {
    fun load(): KelotraRepositoryState?
    fun save(state: KelotraRepositoryState)
    fun clear()
}

object NoOpKelotraPersistence : KelotraPersistence {
    override fun load(): KelotraRepositoryState? = null

    override fun save(state: KelotraRepositoryState) {
        // Android, iOS, and Desktop keep demo data in memory for now.
    }

    override fun clear() {
        // Nothing to clear for the temporary in-memory platform implementation.
    }
}

expect fun createKelotraPersistence(): KelotraPersistence
