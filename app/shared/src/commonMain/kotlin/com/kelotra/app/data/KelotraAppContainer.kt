package com.kelotra.app.data

import com.kelotra.app.data.persistence.createKelotraPersistence

object KelotraAppContainer {
    private val persistence by lazy { createKelotraPersistence() }

    val repository: InMemoryInventoryRepository by lazy {
        InMemoryInventoryRepository(persistence = persistence)
    }
}
