package com.kelotra.app.server.service

import com.kelotra.app.server.model.BackendBorrowRequestStatus
import com.kelotra.app.server.model.BackendBorrowingStatus

object BorrowingStatusPolicy {
    fun isActive(
        requestStatus: BackendBorrowRequestStatus,
        borrowingStatus: BackendBorrowingStatus?,
    ): Boolean =
        requestStatus == BackendBorrowRequestStatus.PENDING ||
            (
                requestStatus == BackendBorrowRequestStatus.APPROVED &&
                    borrowingStatus in setOf(
                        BackendBorrowingStatus.BORROWED,
                        BackendBorrowingStatus.RETURN_REQUESTED,
                        BackendBorrowingStatus.OVERDUE,
                    )
                )

    fun canRequestReturn(
        requestStatus: BackendBorrowRequestStatus,
        borrowingStatus: BackendBorrowingStatus?,
    ): Boolean =
        requestStatus == BackendBorrowRequestStatus.APPROVED &&
            borrowingStatus in setOf(
                BackendBorrowingStatus.BORROWED,
                BackendBorrowingStatus.OVERDUE,
            )
}
