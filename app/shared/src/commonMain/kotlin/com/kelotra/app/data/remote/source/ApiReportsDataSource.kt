package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.DashboardReportDto
import com.kelotra.app.data.remote.dto.InventoryReportDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.mapCatching
import com.kelotra.app.domain.model.AssetCondition

data class RemoteInventoryReportQuery(
    val categoryId: String? = null,
    val condition: AssetCondition? = null,
    val availability: RemoteAssetAvailability = RemoteAssetAvailability.ALL,
) {
    fun toQueryMap(): Map<String, String?> =
        mapOf(
            "categoryId" to categoryId,
            "condition" to condition?.name,
            "availability" to availability.name,
        )
}

class ApiReportsDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun getDashboardReport(): ApiResult<DashboardReportDto> =
        apiClient.getJson("/api/v1/reports/dashboard")
            .mapCatching { raw ->
                apiJson.decodeFromString(DashboardReportDto.serializer(), raw)
            }

    suspend fun getInventoryReport(
        query: RemoteInventoryReportQuery = RemoteInventoryReportQuery(),
    ): ApiResult<InventoryReportDto> =
        apiClient.getJson(
            path = "/api/v1/reports/inventory",
            query = query.toQueryMap(),
        ).mapCatching { raw ->
            apiJson.decodeFromString(InventoryReportDto.serializer(), raw)
        }
}
