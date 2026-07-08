package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.dto.DashboardReportDto
import com.kelotra.app.data.remote.dto.InventoryReportDto
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.source.ApiReportsDataSource
import com.kelotra.app.data.remote.source.RemoteInventoryReportQuery

class ApiReportsRepository(
    private val dataSource: ApiReportsDataSource,
) {
    suspend fun getDashboardReport(): ApiResult<DashboardReportDto> =
        dataSource.getDashboardReport()

    suspend fun getInventoryReport(
        query: RemoteInventoryReportQuery = RemoteInventoryReportQuery(),
    ): ApiResult<InventoryReportDto> =
        dataSource.getInventoryReport(query)
}
