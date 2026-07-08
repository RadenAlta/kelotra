package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.dto.ReadNotificationResponseDto
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.source.ApiNotificationDataSource
import com.kelotra.app.data.remote.source.RemotePageQuery
import com.kelotra.app.domain.model.MemberNotification

class ApiNotificationRepository(
    private val dataSource: ApiNotificationDataSource,
) {
    suspend fun getNotifications(
        query: RemotePageQuery = RemotePageQuery(),
    ): ApiResult<PagedResponseDto<MemberNotification>> =
        dataSource.getNotifications(query).map { page ->
            PagedResponseDto(
                items = page.items.map {
                    MemberNotification(
                        id = it.id,
                        title = it.title,
                        description = it.message,
                        timestamp = it.createdAt,
                    )
                },
                pagination = page.pagination,
            )
        }

    suspend fun markNotificationRead(id: String): ApiResult<ReadNotificationResponseDto> =
        dataSource.markNotificationRead(id)
}
