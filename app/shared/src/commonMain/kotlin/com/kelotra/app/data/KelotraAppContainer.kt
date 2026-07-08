package com.kelotra.app.data

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.core.config.KelotraDataMode
import com.kelotra.app.data.persistence.createKelotraPersistence
import com.kelotra.app.data.remote.KelotraRemoteApiContainer

object KelotraAppContainer {
    val dataMode: KelotraDataMode = KelotraDataMode.LOCAL_DEMO

    private val persistence by lazy { createKelotraPersistence() }

    val repository: InMemoryInventoryRepository by lazy {
        InMemoryInventoryRepository(persistence = persistence)
    }

    val remoteApi: KelotraRemoteApiContainer by lazy {
        KelotraRemoteApiContainer(config = ApiConfig.default())
    }
}
