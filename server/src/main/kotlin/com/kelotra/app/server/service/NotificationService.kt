package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.model.BackendNotificationType
import com.kelotra.app.server.model.NotificationInput
import com.kelotra.app.server.model.NotificationRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.repository.NotificationRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.route.forbidden
import com.kelotra.app.server.route.notFound
import java.util.UUID

class NotificationService(
    private val transactionRunner: TransactionRunner,
    private val notificationRepository: NotificationRepository,
    private val userRepository: UserRepository,
) {
    suspend fun list(actor: AuthenticatedUser, page: Int, pageSize: Int): PagedResult<NotificationRecord> =
        transactionRunner.run {
            notificationRepository.findPage(actor.id, page, pageSize)
        }

    suspend fun markRead(actor: AuthenticatedUser, id: UUID): Boolean =
        transactionRunner.run {
            val notification = notificationRepository.findById(id)
                ?: notFound("Notifikasi tidak ditemukan.")
            if (notification.userId != actor.id) {
                forbidden("Notifikasi tidak dapat diakses oleh user ini.")
            }
            notificationRepository.markRead(id, actor.id)
            true
        }

    suspend fun notifyUser(
        userId: UUID,
        type: BackendNotificationType,
        title: String,
        message: String,
        relatedAssetId: UUID? = null,
        relatedBorrowingId: UUID? = null,
    ) {
        notificationRepository.create(
            NotificationInput(
                userId = userId,
                type = type,
                title = title,
                message = message,
                relatedAssetId = relatedAssetId,
                relatedBorrowingId = relatedBorrowingId,
            ),
        )
    }

    suspend fun notifyActiveAdmins(
        type: BackendNotificationType,
        title: String,
        message: String,
        relatedAssetId: UUID? = null,
        relatedBorrowingId: UUID? = null,
    ) {
        val notifications = userRepository.findActiveAdmins().map { admin ->
            NotificationInput(
                userId = admin.id,
                type = type,
                title = title,
                message = message,
                relatedAssetId = relatedAssetId,
                relatedBorrowingId = relatedBorrowingId,
            )
        }
        notificationRepository.createMany(notifications)
    }
}
