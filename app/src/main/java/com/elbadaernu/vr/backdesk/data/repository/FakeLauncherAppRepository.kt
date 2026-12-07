package com.elbadaernu.vr.backdesk.data.repository

import android.graphics.Bitmap
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.repository.CustomizationStorage
import com.elbadaernu.vr.backdesk.core.customization.repository.DefaultCustomizationRepository
import com.elbadaernu.vr.backdesk.core.icon.PresetIconRegistry
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 专供 JVM 单元测试与预览验证使用的内存替身仓储，完整模拟持久化与组件探测行为。
 */
class FakeLauncherAppRepository(
    initialApps: List<InstalledApp> = emptyList(),
    initialSnapshot: LauncherStateSnapshot = LauncherStateSnapshot(),
    private val componentsByPackage: Map<String, PackageComponents> = emptyMap(),
) : LauncherAppRepository {

    private var seq = 0
    private val storage = object : CustomizationStorage {
        var current = initialSnapshot
        override suspend fun load(): LauncherStateSnapshot = current
        override suspend fun save(snapshot: LauncherStateSnapshot) {
            current = snapshot
        }
    }
    private val customization = DefaultCustomizationRepository(
        storage = storage,
        clockMs = { 1000L },
        idGenerator = { "cat-${++seq}" },
    )

    var installedApps: List<InstalledApp> = initialApps
    var nextLaunchResult: LaunchResult = LaunchResult.Success
    var nextServiceResult: ServiceStartResult = ServiceStartResult.Started
    var nextImportResult: Result<String> = Result.success("/mock/custom_icons/app.png")
    val launchedActivities = mutableListOf<Pair<String, String?>>()
    val startedServices = mutableListOf<Pair<String, String>>()
    val deletedCustomIcons = mutableListOf<String>()
    val packageChangeFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    var loadInstalledAppsCount: Int = 0
        private set

    override val customizationState: StateFlow<LauncherStateSnapshot>
        get() = customization.state

    override suspend fun initialize() {
        customization.initialize()
    }

    override suspend fun loadInstalledApps(): List<InstalledApp> {
        loadInstalledAppsCount++
        return installedApps
    }

    override suspend fun loadPackageComponents(packageName: String): PackageComponents =
        componentsByPackage[packageName] ?: PackageComponents(packageName, emptyList(), emptyList())

    override fun observePackageChanges(): Flow<Unit> = packageChangeFlow

    override suspend fun createCategory(name: String): Result<AppCategory> =
        customization.createCategory(name)

    override suspend fun renameCategory(categoryId: String, newName: String): Result<AppCategory> =
        customization.renameCategory(categoryId, newName)

    override suspend fun deleteCategory(categoryId: String): Result<Unit> =
        customization.deleteCategory(categoryId)

    override suspend fun setAppCategories(packageName: String, categoryIds: Set<String>) {
        customization.setAppCategories(packageName, categoryIds)
    }

    override suspend fun togglePinned(packageName: String) {
        customization.togglePinned(packageName)
    }

    override suspend fun setHidden(packageName: String, hidden: Boolean) {
        customization.setHidden(packageName, hidden)
    }

    override suspend fun setCustomLabel(packageName: String, customLabel: String?) {
        customization.setCustomLabel(packageName, customLabel)
    }

    override suspend fun setCustomIcon(packageName: String, iconSource: IconSource?) {
        customization.setCustomIcon(packageName, iconSource)
    }

    override suspend fun updateAppCustomization(
        packageName: String,
        customLabel: String?,
        iconSource: IconSource?,
    ) {
        customization.updateAppCustomization(packageName, customLabel, iconSource)
    }

    override suspend fun setCustomLaunchActivity(packageName: String, activityClassName: String?) {
        customization.setCustomLaunchActivity(packageName, activityClassName)
    }

    override suspend fun resetAppCustomization(packageName: String) {
        deletedCustomIcons.add(packageName)
        customization.resetAppCustomization(packageName)
    }

    override suspend fun recordLaunch(packageName: String, timestampMs: Long) {
        customization.recordLaunch(packageName, timestampMs)
    }

    override suspend fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
        customization.updatePreferences(transform)
    }

    override fun launchApp(app: InstalledApp, overrideActivityName: String?): LaunchResult {
        launchedActivities.add(app.packageName to (overrideActivityName ?: app.launchActivityName))
        return nextLaunchResult
    }

    override fun launchActivity(packageName: String, activityClassName: String): LaunchResult {
        launchedActivities.add(packageName to activityClassName)
        return nextLaunchResult
    }

    override fun startExportedService(packageName: String, serviceClassName: String): ServiceStartResult {
        startedServices.add(packageName to serviceClassName)
        return nextServiceResult
    }

    override fun openAppDetails(packageName: String): Boolean = true

    override fun requestUninstall(packageName: String): Boolean = true

    override suspend fun importCustomIcon(packageName: String, imageUriString: String): Result<String> =
        nextImportResult

    override suspend fun deleteCustomIcon(packageName: String) {
        deletedCustomIcons.add(packageName)
    }

    override fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = null

    override suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = null

    override fun evictIcon(packageName: String) {}

    override fun listPresetIcons(): List<PresetIconDefinition> = PresetIconRegistry.all()
}
