package com.kelotra.app.data.remote.mapper

import com.kelotra.app.data.remote.dto.AssetResponseDto
import com.kelotra.app.data.remote.dto.CategoryResponseDto
import com.kelotra.app.data.remote.dto.CurrentUserResponseDto
import com.kelotra.app.data.remote.dto.LoginResponseDto
import com.kelotra.app.data.remote.dto.LoginUserResponseDto
import com.kelotra.app.data.remote.session.ApiSession
import com.kelotra.app.data.remote.session.ApiSessionUser
import com.kelotra.app.data.remote.session.toUserRole
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.CurrentUser

fun AssetResponseDto.toDomain(): Asset =
    Asset(
        id = id,
        name = name,
        assetCode = assetCode,
        categoryId = categoryId,
        categoryName = categoryName,
        quantity = totalQuantity,
        availableQuantity = availableQuantity,
        condition = condition.toAssetCondition(),
        location = location,
        description = description,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun CategoryResponseDto.toDomain(): Category =
    Category(
        id = id,
        name = name,
        description = description,
        iconName = iconName,
        createdAt = createdAt,
    )

fun CurrentUserResponseDto.toDomain(): CurrentUser =
    CurrentUser(
        id = id,
        name = name,
        email = email,
        unit = unit,
        role = role.toUserRole(),
    )

fun LoginResponseDto.toApiSession(nowEpochMillis: Long): ApiSession =
    ApiSession(
        token = token,
        tokenType = tokenType.ifBlank { "Bearer" },
        expiresAtEpochMillis = nowEpochMillis + (expiresInMinutes * 60_000),
        user = user.toApiSessionUser(),
    )

private fun LoginUserResponseDto.toApiSessionUser(): ApiSessionUser =
    ApiSessionUser(
        id = id,
        name = name,
        email = email,
        role = role,
        unit = unit,
        contact = null,
    )

internal fun String.toAssetCondition(): AssetCondition =
    AssetCondition.entries.firstOrNull { it.name == uppercase() } ?: AssetCondition.GOOD
