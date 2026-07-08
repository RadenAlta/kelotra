package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.NotificationResponseDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.dto.ReadNotificationResponseDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.mapCatching

data class RemotePageQuery(
    val page: Int = 1,
    val pageSize: Int = 20,
) {
    fun toQueryMap(): Map<String, String?> =
        mapOf(
            "page" to page.toString(),
            "pageSize" to pageSize.toString(),
        )
}

class ApiNotificationDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun getNotifications(
        query: RemotePageQuery = RemotePageQuery(),
    ): ApiResult<PagedResponseDto<NotificationResponseDto>> =
        apiClient.getJson(
            path = "/api/v1/notifications",
            query = query.toQueryMap(),
        ).mapCatching { raw ->
            apiJson.decodeFromString(
                PagedResponseDto.serializer(NotificationResponseDto.serializer()),
                raw,
            )
        }

    suspend fun markNotificationRead(id: String): ApiResult<ReadNotificationResponseDto> =
        apiClient.postJson(
            path = "/api/v1/notifications/$id/read",
            body = "{}",
        ).mapCatching { raw ->
            apiJson.decodeFromString(ReadNotificationResponseDto.serializer(), raw)
        }
}
