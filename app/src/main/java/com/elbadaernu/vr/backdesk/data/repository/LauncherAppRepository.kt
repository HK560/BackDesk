package com.elbadaernu.vr.backdesk.data.repository

import android.graphics.Bitmap
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 应用启动器统一仓储契约：整合应用扫描、深层组件探测、个性化持久化、图标处理与启动分发。
 */
interface LauncherAppRepository {
    val customizationState: StateFlow<LauncherStateSnapshot>

    suspend fun initialize()

    suspend fun loadInstalledApps(): List<InstalledApp>

    suspend fun loadPackageComponents(packageName: String): PackageComponents

    fun observePackageChanges(): Flow<Unit>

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

    fun launchApp(app: InstalledApp, overrideActivityName: String? = null): LaunchResult

    fun launchActivity(packageName: String, activityClassName: String): LaunchResult

    fun startExportedService(packageName: String, serviceClassName: String): ServiceStartResult

    fun openAppDetails(packageName: String): Boolean

    fun requestUninstall(packageName: String): Boolean

    suspend fun importCustomIcon(packageName: String, imageUriString: String): Result<String>

    suspend fun deleteCustomIcon(packageName: String)

    /** 同步读取内存图标缓存（未命中返回 null），用于首帧零闪烁展示。 */
    fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int = 192,
    ): Bitmap? = null

    suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int = 192,
    ): Bitmap?

    fun evictIcon(packageName: String)

    fun listPresetIcons(): List<PresetIconDefinition>
}
