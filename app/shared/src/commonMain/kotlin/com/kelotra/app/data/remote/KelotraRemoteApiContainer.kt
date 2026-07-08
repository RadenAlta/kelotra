package com.kelotra.app.data.remote

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.KelotraHttpClientFactory
import com.kelotra.app.data.remote.repository.ApiAssetRepository
import com.kelotra.app.data.remote.repository.ApiAuthRepository
import com.kelotra.app.data.remote.repository.ApiBorrowingRepository
import com.kelotra.app.data.remote.repository.ApiCategoryRepository
import com.kelotra.app.data.remote.repository.ApiNotificationRepository
import com.kelotra.app.data.remote.repository.ApiReportsRepository
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.createApiSessionStorage
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.ApiAuthDataSource
import com.kelotra.app.data.remote.source.ApiBorrowingDataSource
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.data.remote.source.ApiNotificationDataSource
import com.kelotra.app.data.remote.source.ApiReportsDataSource
import io.ktor.client.HttpClient

class KelotraRemoteApiContainer(
    config: ApiConfig = ApiConfig.default(),
    sessionStorage: ApiSessionStorage = createApiSessionStorage(),
    httpClient: HttpClient = KelotraHttpClientFactory.create(config),
) {
    private val apiClient = KelotraApiClient(
        config = config,
        sessionStorage = sessionStorage,
        httpClient = httpClient,
    )

    val authRepository = ApiAuthRepository(
        dataSource = ApiAuthDataSource(apiClient),
        sessionStorage = sessionStorage,
    )
    val categoryRepository = ApiCategoryRepository(ApiCategoryDataSource(apiClient))
    val assetRepository = ApiAssetRepository(ApiAssetDataSource(apiClient))
    val borrowingRepository = ApiBorrowingRepository(ApiBorrowingDataSource(apiClient))
    val notificationRepository = ApiNotificationRepository(ApiNotificationDataSource(apiClient))
    val reportsRepository = ApiReportsRepository(ApiReportsDataSource(apiClient))
}
