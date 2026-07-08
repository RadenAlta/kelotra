package com.kelotra.app.data.remote.session

import android.content.SharedPreferences

private const val API_SESSION_STORAGE_KEY = "kelotra.remote.session.v1"

actual fun createApiSessionStorage(): ApiSessionStorage = InMemoryApiSessionStorage()

class AndroidApiSessionStorage(
    private val sharedPreferences: SharedPreferences,
) : ApiSessionStorage {
    override suspend fun load(): ApiSession? =
        sharedPreferences.getString(API_SESSION_STORAGE_KEY, null)?.let(::decodeApiSession)

    override suspend fun save(session: ApiSession) {
        sharedPreferences.edit()
            .putString(API_SESSION_STORAGE_KEY, encodeApiSession(session))
            .apply()
    }

    override suspend fun clear() {
        sharedPreferences.edit()
            .remove(API_SESSION_STORAGE_KEY)
            .apply()
    }
}
