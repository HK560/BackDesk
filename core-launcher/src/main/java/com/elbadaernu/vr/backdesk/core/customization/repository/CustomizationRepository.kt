package com.elbadaernu.vr.backdesk.core.customization.repository

import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.model.IconSource
import kotlinx.coroutines.flow.StateFlow

/**
 * 管理分类、应用个性化覆盖及用户偏好的仓储契约。
 */
interface CustomizationRepository {
    val state: StateFlow<LauncherStateSnapshot>

    /** 从持久化存储初始化加载，支持幂等调用 */
    suspend fun initialize()

    suspend fun createCategory(name: String): Result<AppCategory>

    suspend fun renameCategory(categoryId: String, newName: String): Result<AppCategory>

    suspend fun deleteCategory(categoryId: String): Result<Unit>

    suspend fun setAppCategories(packageName: String, categoryIds: Set<String>)

    suspend fun togglePinned(packageName: String)

    suspend fun setHidden(packageName: String, hidden: Boolean)

    suspend fun setCustomLabel(packageName: String, customLabel: String?)

    suspend fun setCustomIcon(packageName: String, iconSource: IconSource?)

    /** 原子更新自定义名称与图标来源，避免连续两次落盘与状态发射。 */
    suspend fun updateAppCustomization(
        packageName: String,
        customLabel: String?,
        iconSource: IconSource?,
    )

    suspend fun setCustomLaunchActivity(packageName: String, activityClassName: String?)

    suspend fun resetAppCustomization(packageName: String)

    suspend fun recordLaunch(packageName: String, timestampMs: Long)

    suspend fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences)
}
