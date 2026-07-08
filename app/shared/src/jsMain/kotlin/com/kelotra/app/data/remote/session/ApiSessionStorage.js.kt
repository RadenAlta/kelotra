package com.kelotra.app.data.remote.session

private const val API_SESSION_STORAGE_KEY = "kelotra.remote.session.v1"

actual fun createApiSessionStorage(): ApiSessionStorage = BrowserApiSessionStorage

private object BrowserApiSessionStorage : ApiSessionStorage {
    override suspend fun load(): ApiSession? =
        localStorageGetItem(API_SESSION_STORAGE_KEY)?.let(::decodeApiSession)

    override suspend fun save(session: ApiSession) {
        localStorageSetItem(API_SESSION_STORAGE_KEY, encodeApiSession(session))
    }

    override suspend fun clear() {
        localStorageRemoveItem(API_SESSION_STORAGE_KEY)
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
