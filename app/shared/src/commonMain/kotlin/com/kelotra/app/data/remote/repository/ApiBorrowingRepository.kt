package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.source.ApiBorrowingDataSource
import com.kelotra.app.data.remote.source.RemoteBorrowingQuery

class ApiBorrowingRepository(
    private val dataSource: ApiBorrowingDataSource,
) {
    suspend fun getMyBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        dataSource.getMyBorrowings(query)

    suspend fun getAdminBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        dataSource.getAdminBorrowings(query)

    suspend fun getBorrowingDetail(id: String): ApiResult<BorrowingResponseDto> =
        dataSource.getBorrowingDetail(id)
}
