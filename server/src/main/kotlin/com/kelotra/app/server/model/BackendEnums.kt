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

enum class BackendActivityType {
    ASSET_CREATED,
    ASSET_UPDATED,
    ASSET_DELETED,
    CATEGORY_CREATED,
    CATEGORY_UPDATED,
    CATEGORY_DELETED,
    BORROWING_REQUESTED,
    BORROWING_APPROVED,
    BORROWING_REJECTED,
    RETURN_REQUESTED,
    RETURN_VERIFIED,
    ASSET_FLAGGED,
}

enum class BackendAssetAvailability {
    ALL,
    AVAILABLE,
    UNAVAILABLE,
}
