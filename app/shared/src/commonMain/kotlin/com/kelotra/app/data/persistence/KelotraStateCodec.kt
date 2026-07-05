package com.kelotra.app.data.persistence

import com.kelotra.app.data.KelotraRepositoryState
import com.kelotra.app.domain.model.ActivityType
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.Borrowing
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.InventoryActivity
import com.kelotra.app.domain.model.UserRole

private const val CODEC_VERSION = "kelotra-state-v1"
private const val NULL_VALUE = "<kelotra-null>"

internal fun encodeKelotraState(state: KelotraRepositoryState): String =
    buildList {
        add(CODEC_VERSION)
        add(record("role", state.currentUserRole?.name))
        state.categories.forEach { category ->
            add(
                record(
                    "category",
                    category.id,
                    category.name,
                    category.description,
                    category.iconName,
                    category.createdAt,
                ),
            )
        }
        state.assets.forEach { asset ->
            add(
                record(
                    "asset",
                    asset.id,
                    asset.name,
                    asset.assetCode,
                    asset.categoryId,
                    asset.categoryName,
                    asset.quantity.toString(),
                    asset.availableQuantity.toString(),
                    asset.condition.name,
                    asset.location,
                    asset.description,
                    asset.createdAt,
                    asset.updatedAt,
                ),
            )
        }
        state.borrowings.forEach { borrowing ->
            add(
                record(
                    "borrowing",
                    borrowing.id,
                    borrowing.assetId,
                    borrowing.assetName,
                    borrowing.borrowerId,
                    borrowing.borrowerName,
                    borrowing.borrowerContact,
                    borrowing.eventName,
                    borrowing.quantity.toString(),
                    borrowing.borrowDate,
                    borrowing.dueDate,
                    borrowing.returnDate,
                    borrowing.requestStatus.name,
                    borrowing.borrowingStatus.name,
                    borrowing.returnCondition?.name,
                    borrowing.notes,
                    borrowing.rejectionReason,
                ),
            )
        }
        state.activities.forEach { activity ->
            add(
                record(
                    "activity",
                    activity.id,
                    activity.title,
                    activity.description,
                    activity.timestamp,
                    activity.type.name,
                ),
            )
        }
    }.joinToString("\n")

internal fun decodeKelotraState(raw: String): KelotraRepositoryState? {
    val lines = raw.lineSequence()
        .filter { it.isNotBlank() }
        .toList()
    if (lines.firstOrNull() != CODEC_VERSION) {
        return null
    }

    val categories = mutableListOf<Category>()
    val assets = mutableListOf<Asset>()
    val borrowings = mutableListOf<Borrowing>()
    val activities = mutableListOf<InventoryActivity>()
    var currentUserRole: UserRole? = null

    for (line in lines.drop(1)) {
        val fields = splitRecord(line)
        when (fields.firstOrNull()) {
            "role" -> currentUserRole = fields.getOrNull(1)?.asNullable()?.let { enumValueOrNull<UserRole>(it) }
            "category" -> decodeCategory(fields)?.let(categories::add)
            "asset" -> decodeAsset(fields)?.let(assets::add)
            "borrowing" -> decodeBorrowing(fields)?.let(borrowings::add)
            "activity" -> decodeActivity(fields)?.let(activities::add)
        }
    }

    return KelotraRepositoryState(
        assets = assets,
        categories = categories,
        borrowings = borrowings,
        activities = activities,
        currentUserRole = currentUserRole,
    )
}

private fun decodeCategory(fields: List<String>): Category? {
    if (fields.size < 6) return null
    return Category(
        id = fields[1],
        name = fields[2],
        description = fields[3],
        iconName = fields[4],
        createdAt = fields[5],
    )
}

private fun decodeAsset(fields: List<String>): Asset? {
    if (fields.size < 13) return null
    return Asset(
        id = fields[1],
        name = fields[2],
        assetCode = fields[3],
        categoryId = fields[4],
        categoryName = fields[5],
        quantity = fields[6].toIntOrNull() ?: return null,
        availableQuantity = fields[7].toIntOrNull() ?: return null,
        condition = enumValueOrNull<AssetCondition>(fields[8]) ?: return null,
        location = fields[9],
        description = fields[10],
        createdAt = fields[11],
        updatedAt = fields[12],
    )
}

private fun decodeBorrowing(fields: List<String>): Borrowing? {
    if (fields.size < 17) return null
    return Borrowing(
        id = fields[1],
        assetId = fields[2],
        assetName = fields[3],
        borrowerId = fields[4],
        borrowerName = fields[5],
        borrowerContact = fields[6],
        eventName = fields[7],
        quantity = fields[8].toIntOrNull() ?: return null,
        borrowDate = fields[9],
        dueDate = fields[10],
        returnDate = fields[11].asNullable(),
        requestStatus = enumValueOrNull<BorrowRequestStatus>(fields[12]) ?: return null,
        borrowingStatus = enumValueOrNull<BorrowingStatus>(fields[13]) ?: return null,
        returnCondition = fields[14].asNullable()?.let { enumValueOrNull<AssetCondition>(it) ?: return null },
        notes = fields[15],
        rejectionReason = fields[16].asNullable(),
    )
}

private fun decodeActivity(fields: List<String>): InventoryActivity? {
    if (fields.size < 6) return null
    return InventoryActivity(
        id = fields[1],
        title = fields[2],
        description = fields[3],
        timestamp = fields[4],
        type = enumValueOrNull<ActivityType>(fields[5]) ?: return null,
    )
}

private fun record(type: String, vararg fields: String?): String =
    (listOf(type) + fields.map { it ?: NULL_VALUE })
        .joinToString("|") { it.escapeField() }

private fun String.escapeField(): String =
    buildString {
        for (character in this@escapeField) {
            when (character) {
                '\\' -> append("\\\\")
                '|' -> append("\\p")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(character)
            }
        }
    }

private fun splitRecord(line: String): List<String> {
    val fields = mutableListOf<String>()
    val current = StringBuilder()
    var escaping = false

    for (character in line) {
        if (escaping) {
            current.append(
                when (character) {
                    'p' -> '|'
                    'n' -> '\n'
                    'r' -> '\r'
                    '\\' -> '\\'
                    else -> character
                },
            )
            escaping = false
        } else {
            when (character) {
                '\\' -> escaping = true
                '|' -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(character)
            }
        }
    }

    if (escaping) {
        current.append('\\')
    }
    fields.add(current.toString())
    return fields
}

private fun String.asNullable(): String? =
    if (this == NULL_VALUE) null else this

private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? =
    enumValues<T>().firstOrNull { it.name == name }
