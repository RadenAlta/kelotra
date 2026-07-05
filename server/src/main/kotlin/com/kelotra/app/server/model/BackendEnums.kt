package com.kelotra.app.server.model

enum class BackendUserRole {
    ADMIN,
    MEMBER,
}

enum class BackendAssetCondition {
    GOOD,
    DAMAGED,
    LOST,
}

enum class BackendBorrowRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

enum class BackendBorrowingStatus {
    BORROWED,
    RETURN_REQUESTED,
    RETURNED,
    OVERDUE,
}
