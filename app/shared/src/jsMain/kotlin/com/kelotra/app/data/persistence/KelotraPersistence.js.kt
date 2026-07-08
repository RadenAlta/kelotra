package com.kelotra.app.data.persistence

import com.kelotra.app.data.KelotraRepositoryState

private const val STORAGE_KEY = "kelotra.demo.state.v1"

actual fun createKelotraPersistence(): KelotraPersistence = BrowserKelotraPersistence

private object BrowserKelotraPersistence : KelotraPersistence {
    override fun load(): KelotraRepositoryState? =
        localStorageGetItem(STORAGE_KEY)?.let(::decodeKelotraState)

    override fun save(state: KelotraRepositoryState) {
        localStorageSetItem(STORAGE_KEY, encodeKelotraState(state))
    }

    override fun clear() {
        localStorageRemoveItem(STORAGE_KEY)
    }
}

@Suppress("UNUSED_PARAMETER")
private fun localStorageGetItem(key: String): String? =
    js("typeof globalThis !== 'undefined' && globalThis.localStorage ? globalThis.localStorage.getItem(key) : null")

@Suppress("UNUSED_PARAMETER")
private fun localStorageSetItem(key: String, value: String): Unit =
    js("if (typeof globalThis !== 'undefined' && globalThis.localStorage) { globalThis.localStorage.setItem(key, value); }")

@Suppress("UNUSED_PARAMETER")
private fun localStorageRemoveItem(key: String): Unit =
    js("if (typeof globalThis !== 'undefined' && globalThis.localStorage) { globalThis.localStorage.removeItem(key); }")
