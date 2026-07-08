package com.kelotra.app.data.remote.session

import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.UserRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ApiSession(
    val token: String,
    val tokenType: String,
    val expiresAtEpochMillis: Long,
    val user: ApiSessionUser,
) {
    fun isExpired(nowEpochMillis: Long): Boolean =
        expiresAtEpochMillis <= nowEpochMillis

    override fun toString(): String =
        "ApiSession(token=<redacted>, tokenType=$tokenType, expiresAtEpochMillis=$expiresAtEpochMillis, user=$user)"
}

@Serializable
data class ApiSessionUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val unit: String,
    val contact: String? = null,
)

interface ApiSessionStorage {
    suspend fun load(): ApiSession?
    suspend fun save(session: ApiSession)
    suspend fun clear()
}

class InMemoryApiSessionStorage(
    initialSession: ApiSession? = null,
) : ApiSessionStorage {
    private var session: ApiSession? = initialSession

    override suspend fun load(): ApiSession? = session

    override suspend fun save(session: ApiSession) {
        this.session = session
    }

    override suspend fun clear() {
        session = null
    }
}

internal val apiSessionJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun encodeApiSession(session: ApiSession): String =
    apiSessionJson.encodeToString(ApiSession.serializer(), session)

internal fun decodeApiSession(raw: String): ApiSession? =
    runCatching {
        apiSessionJson.decodeFromString(ApiSession.serializer(), raw)
    }.getOrNull()

fun ApiSession.toCurrentUser(): CurrentUser =
    CurrentUser(
        id = user.id,
        name = user.name,
        email = user.email,
        unit = user.unit,
        role = user.role.toUserRole(),
    )

internal fun String.toUserRole(): UserRole =
    UserRole.entries.firstOrNull { it.name == uppercase() } ?: UserRole.MEMBER

expect fun createApiSessionStorage(): ApiSessionStorage
