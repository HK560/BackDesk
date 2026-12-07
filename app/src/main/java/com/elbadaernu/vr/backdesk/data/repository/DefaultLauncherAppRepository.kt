package com.elbadaernu.vr.backdesk.data.repository

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import com.elbadaernu.vr.backdesk.core.catalog.AppCatalogDataSource
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.repository.CustomizationRepository
import com.elbadaernu.vr.backdesk.core.icon.AppIconLoader
import com.elbadaernu.vr.backdesk.core.icon.CustomIconStore
import com.elbadaernu.vr.backdesk.core.launcher.AppLauncherController
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconImportException
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * 默认仓储实现，组合 :core-launcher 提供的平台无关核心能力。
 */
class DefaultLauncherAppRepository(
    private val catalogDataSource: AppCatalogDataSource,
    private val customizationRepository: CustomizationRepository,
    private val launcherController: AppLauncherController,
    private val customIconStore: CustomIconStore,
    private val iconLoader: AppIconLoader,
    private val contentResolver: ContentResolver,
) : LauncherAppRepository {

    override val customizationState: StateFlow<LauncherStateSnapshot>
        get() = customizationRepository.state

    override suspend fun initialize() {
        customizationRepository.initialize()
    }

    override suspend fun loadInstalledApps(): List<InstalledApp> =
        catalogDataSource.loadInstalledApps()

    override suspend fun loadPackageComponents(packageName: String): PackageComponents =
        catalogDataSource.loadPackageComponents(packageName)

    override fun observePackageChanges(): Flow<Unit> =
        catalogDataSource.observePackageChanges()

    override suspend fun createCategory(name: String): Result<AppCategory> =
        customizationRepository.createCategory(name)

    override suspend fun renameCategory(categoryId: String, newName: String): Result<AppCategory> =
        customizationRepository.renameCategory(categoryId, newName)

    override suspend fun deleteCategory(categoryId: String): Result<Unit> =
        customizationRepository.deleteCategory(categoryId)

    override suspend fun setAppCategories(packageName: String, categoryIds: Set<String>) {
        customizationRepository.setAppCategories(packageName, categoryIds)
    }

    override suspend fun togglePinned(packageName: String) {
        customizationRepository.togglePinned(packageName)
    }

    override suspend fun setHidden(packageName: String, hidden: Boolean) {
        customizationRepository.setHidden(packageName, hidden)
    }

    override suspend fun setCustomLabel(packageName: String, customLabel: String?) {
        customizationRepository.setCustomLabel(packageName, customLabel)
    }

    override suspend fun setCustomIcon(packageName: String, iconSource: IconSource?) {
        customizationRepository.setCustomIcon(packageName, iconSource)
        iconLoader.evict(packageName)
    }

    override suspend fun updateAppCustomization(
        packageName: String,
        customLabel: String?,
        iconSource: IconSource?,
    ) {
        customizationRepository.updateAppCustomization(packageName, customLabel, iconSource)
        iconLoader.evict(packageName)
    }

    override suspend fun setCustomLaunchActivity(packageName: String, activityClassName: String?) {
        customizationRepository.setCustomLaunchActivity(packageName, activityClassName)
    }

    override suspend fun resetAppCustomization(packageName: String) {
        customIconStore.deleteCustomIcon(packageName)
        customizationRepository.resetAppCustomization(packageName)
        iconLoader.evict(packageName)
    }

    override suspend fun recordLaunch(packageName: String, timestampMs: Long) {
        customizationRepository.recordLaunch(packageName, timestampMs)
    }

    override suspend fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
        customizationRepository.updatePreferences(transform)
    }

    override fun launchApp(app: InstalledApp, overrideActivityName: String?): LaunchResult =
        launcherController.launchApp(app, overrideActivityName)

    override fun launchActivity(packageName: String, activityClassName: String): LaunchResult =
        launcherController.launchActivity(packageName, activityClassName)

    override fun startExportedService(packageName: String, serviceClassName: String): ServiceStartResult =
        launcherController.startExportedService(packageName, serviceClassName)

    override fun openAppDetails(packageName: String): Boolean =
        launcherController.openAppDetails(packageName)

    override fun requestUninstall(packageName: String): Boolean =
        launcherController.requestUninstall(packageName)

    override suspend fun importCustomIcon(packageName: String, imageUriString: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val parsedUri = Uri.parse(imageUriString)
                val stream = contentResolver.openInputStream(parsedUri)
                    ?: return@withContext Result.failure(IconImportException(IconImportError.IO_ERROR))
                stream.use { input ->
                    customIconStore.importIcon(packageName, input).also { result ->
                        if (result.isSuccess) {
                            iconLoader.evict(packageName)
                        }
                    }
                }
            } catch (_: SecurityException) {
                Result.failure(IconImportException(IconImportError.IO_ERROR))
            } catch (_: IOException) {
                Result.failure(IconImportException(IconImportError.IO_ERROR))
            }
        }

    override suspend fun deleteCustomIcon(packageName: String) {
        customIconStore.deleteCustomIcon(packageName)
        iconLoader.evict(packageName)
    }

    override fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = iconLoader.getCachedIconBitmap(packageName, source, targetSizePx)

    override suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = iconLoader.loadIconBitmap(packageName, source, targetSizePx)

    override fun evictIcon(packageName: String) {
        iconLoader.evict(packageName)
    }

    override fun listPresetIcons(): List<PresetIconDefinition> =
        customIconStore.listPresetIcons()
}
