package com.kelotra.app.server.dto

data class CategoryRequestDto(
    val name: String? = null,
    val description: String? = null,
    val iconName: String? = null,
)

data class CategoryResponseDto(
    val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val assetCount: Int,
    val createdAt: String,
    val updatedAt: String,
)
