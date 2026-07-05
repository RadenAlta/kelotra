package com.kelotra.app.data

import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.Borrowing
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.InventoryActivity
import com.kelotra.app.domain.model.UserRole

data class KelotraRepositoryState(
    val assets: List<Asset> = emptyList(),
    val categories: List<Category> = emptyList(),
    val borrowings: List<Borrowing> = emptyList(),
    val activities: List<InventoryActivity> = emptyList(),
    val currentUserRole: UserRole? = null,
    val version: Int = 0,
)
