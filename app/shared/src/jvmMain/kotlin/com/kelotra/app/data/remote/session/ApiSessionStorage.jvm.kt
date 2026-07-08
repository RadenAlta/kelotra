package com.kelotra.app.data.remote.session

import java.util.prefs.Preferences

private const val API_SESSION_STORAGE_KEY = "kelotra.remote.session.v1"

actual fun createApiSessionStorage(): ApiSessionStorage = JvmApiSessionStorage()

private class JvmApiSessionStorage : ApiSessionStorage {
    private val preferences = Preferences.userRoot().node("com/kelotra/app")

    override suspend fun load(): ApiSession? =
        preferences.get(API_SESSION_STORAGE_KEY, null)?.let(::decodeApiSession)

    override suspend fun save(session: ApiSession) {
        preferences.put(API_SESSION_STORAGE_KEY, encodeApiSession(session))
    }

    override suspend fun clear() {
        preferences.remove(API_SESSION_STORAGE_KEY)
    }
}
