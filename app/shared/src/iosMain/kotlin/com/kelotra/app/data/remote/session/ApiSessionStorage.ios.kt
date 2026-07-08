package com.kelotra.app.data.remote.session

import platform.Foundation.NSUserDefaults

private const val API_SESSION_STORAGE_KEY = "kelotra.remote.session.v1"

actual fun createApiSessionStorage(): ApiSessionStorage = IosApiSessionStorage()

private class IosApiSessionStorage : ApiSessionStorage {
    private val defaults = NSUserDefaults.standardUserDefaults

    override suspend fun load(): ApiSession? =
        defaults.stringForKey(API_SESSION_STORAGE_KEY)?.let(::decodeApiSession)

    override suspend fun save(session: ApiSession) {
        defaults.setObject(encodeApiSession(session), forKey = API_SESSION_STORAGE_KEY)
    }

    override suspend fun clear() {
        defaults.removeObjectForKey(API_SESSION_STORAGE_KEY)
    }
}
