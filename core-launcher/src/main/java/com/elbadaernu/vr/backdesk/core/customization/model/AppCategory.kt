package com.elbadaernu.vr.backdesk.core.customization.model

/**
 * 用户自定义的应用分类标签。
 */
data class AppCategory(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAt: Long,
)
