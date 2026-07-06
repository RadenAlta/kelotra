package com.kelotra.app.server.dto

data class NotificationResponseDto(
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val relatedAssetId: String?,
    val relatedBorrowingId: String?,
    val readAt: String?,
    val createdAt: String,
)

data class ReadNotificationResponseDto(
    val read: Boolean,
)
