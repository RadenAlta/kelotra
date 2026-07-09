package com.kelotra.app

import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.KelotraRepositoryState
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.data.persistence.KelotraPersistence
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.UserRole
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.CategoryFormData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class InMemoryInventoryRepositoryTest {
    @Test
    fun repositoryCreatesUpdatesAndDeletesAsset() {
        val repository = InMemoryInventoryRepository(
            initialAssets = emptyList(),
            initialCategories = InMemoryInventoryRepository.defaultCategories.take(1),
            now = { "Hari ini" },
        )

        val createResult = repository.createAsset(validAssetForm())
        assertIs<RepositoryResult.Success<*>>(createResult)
        assertEquals(1, repository.getAssets().size)

        val createdAsset = repository.getAssets().first()
        val updateResult = repository.updateAsset(
            createdAsset.id,
            validAssetForm(name = "Stand Mic Premium", quantity = 10, availableQuantity = 7),
        )

        assertIs<RepositoryResult.Success<*>>(updateResult)
        assertEquals("Stand Mic Premium", repository.getAssets().first().name)
        assertEquals(10, repository.getAssets().first().quantity)

        val deleteResult = repository.deleteAsset(createdAsset.id)
        assertIs<RepositoryResult.Success<*>>(deleteResult)
        assertEquals(0, repository.getAssets().size)
    }

    @Test
    fun repositoryCreatesAndUpdatesCategory() {
        val repository = InMemoryInventoryRepository(
            initialAssets = emptyList(),
            initialCategories = emptyList(),
            now = { "Hari ini" },
        )

        val createResult = repository.createCategory(
            CategoryFormData(
                name = "Dokumentasi",
                description = "Peralatan dokumentasi.",
                iconName = "camera",
            ),
        )
        assertIs<RepositoryResult.Success<*>>(createResult)

        val category = repository.getCategories().firstOrNull()
        assertNotNull(category)

        val updateResult = repository.updateCategory(
            category.id,
            CategoryFormData(
                name = "Media",
                description = "Peralatan media dan dokumentasi.",
                iconName = "media",
            ),
        )
        assertIs<RepositoryResult.Success<*>>(updateResult)
        assertEquals("Media", repository.getCategories().first().name)
    }

    @Test
    fun repositoryRejectsDeletingCategoryUsedByAsset() {
        val repository = InMemoryInventoryRepository()
        val usedCategoryId = repository.getAssets().first().categoryId

        val result = repository.deleteCategory(usedCategoryId)

        assertIs<RepositoryResult.Error>(result)
        assertEquals("Kategori masih dipakai oleh aset.", result.message)
    }

    @Test
    fun repositoryAllowsDeletingUnusedCategory() {
        val repository = InMemoryInventoryRepository(
            initialAssets = emptyList(),
            initialCategories = InMemoryInventoryRepository.defaultCategories.take(1),
        )

        val categoryId = repository.getCategories().first().id
        val result = repository.deleteCategory(categoryId)

        assertIs<RepositoryResult.Success<*>>(result)
        assertEquals(0, repository.getCategories().size)
    }

    @Test
    fun repositoryLoadsSavedLocalState() {
        val persistence = FakeKelotraPersistence()
        val repository = InMemoryInventoryRepository(
            initialAssets = emptyList(),
            initialCategories = InMemoryInventoryRepository.defaultCategories.take(1),
            initialBorrowings = emptyList(),
            initialActivities = emptyList(),
            now = { "Hari ini" },
            persistence = persistence,
        )

        repository.setCurrentUserRole(UserRole.MEMBER)
        val createResult = repository.createAsset(validAssetForm())
        assertIs<RepositoryResult.Success<*>>(createResult)

        val restoredRepository = InMemoryInventoryRepository(
            initialAssets = emptyList(),
            initialCategories = emptyList(),
            initialBorrowings = emptyList(),
            initialActivities = emptyList(),
            persistence = persistence,
        )

        assertEquals(1, restoredRepository.getAssets().size)
        assertEquals(UserRole.MEMBER, restoredRepository.getCurrentUserRole())
    }

    @Test
    fun resetDemoDataRestoresDefaultsAndKeepsActiveLocalRole() {
        val persistence = FakeKelotraPersistence()
        val repository = InMemoryInventoryRepository(persistence = persistence)
        repository.setCurrentUserRole(UserRole.ADMIN)
        repository.createCategory(CategoryFormData("Sementara", "Akan direset", "folder"))

        repository.resetDemoData()

        assertEquals(UserRole.ADMIN, repository.getCurrentUserRole())
        assertEquals(
            InMemoryInventoryRepository.defaultCategories.map { it.id },
            repository.getCategories().map { it.id },
        )

        val restoredRepository = InMemoryInventoryRepository(persistence = persistence)
        assertEquals(UserRole.ADMIN, restoredRepository.getCurrentUserRole())
        assertEquals(
            InMemoryInventoryRepository.defaultCategories.map { it.id },
            restoredRepository.getCategories().map { it.id },
        )
    }

    private fun validAssetForm(
        name: String = "Stand Mic",
        quantity: Int = 12,
        availableQuantity: Int = 8,
    ): AssetFormData =
        AssetFormData(
            name = name,
            assetCode = "AST-NEW",
            categoryId = "cat-audio",
            categoryName = "Audio",
            quantity = quantity,
            availableQuantity = availableQuantity,
            condition = AssetCondition.GOOD,
            location = "Gudang",
            description = "Stand microphone.",
        )

    private class FakeKelotraPersistence : KelotraPersistence {
        private var savedState: KelotraRepositoryState? = null

        override fun load(): KelotraRepositoryState? = savedState

        override fun save(state: KelotraRepositoryState) {
            savedState = state
        }

        override fun clear() {
            savedState = null
        }
    }
}
