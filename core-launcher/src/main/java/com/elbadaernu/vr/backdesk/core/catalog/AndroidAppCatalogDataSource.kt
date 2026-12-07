package com.elbadaernu.vr.backdesk.core.catalog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.core.content.ContextCompat
import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.ComponentEntry
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/**
 * 基于 Android PackageManager 的全量应用扫描与按需组件探测实现。
 */
class AndroidAppCatalogDataSource(
    private val context: Context,
    private val packageManager: PackageManager = context.packageManager,
) : AppCatalogDataSource {

    override suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val candidateMap = collectLaunchCandidates()
        val packages = loadAllPackagesWithActivities()
        val selfPackage = context.packageName

        if (packages.size < PARALLEL_SCAN_THRESHOLD) {
            packages.mapNotNull { packageInfo ->
                buildInstalledApp(packageInfo, candidateMap, selfPackage)
            }
        } else {
            val chunkSize = ((packages.size + SCAN_WORKER_COUNT - 1) / SCAN_WORKER_COUNT).coerceAtLeast(1)
            coroutineScope {
                packages.chunked(chunkSize)
                    .map { chunk ->
                        async(Dispatchers.IO) {
                            chunk.mapNotNull { packageInfo ->
                                buildInstalledApp(packageInfo, candidateMap, selfPackage)
                            }
                        }
                    }
                    .flatMap { it.await() }
            }
        }
    }

    private fun buildInstalledApp(
        packageInfo: PackageInfo,
        candidateMap: Map<String, LaunchCandidate>,
        selfPackage: String,
    ): InstalledApp? {
        val appInfo = packageInfo.applicationInfo ?: return null
        val packageName = packageInfo.packageName
        val rawActivities = packageInfo.activities

        var exportedCount = 0
        var firstExportedName: String? = null
        if (rawActivities != null) {
            for (activity in rawActivities) {
                if (activity.isDirectlyExported()) {
                    exportedCount++
                    if (firstExportedName == null) {
                        firstExportedName = activity.name
                    }
                }
            }
        }

        val bestCandidate = candidateMap[packageName] ?: firstExportedName?.let {
            LaunchCandidate(
                packageName = packageName,
                activityName = it,
                launchKind = AppLaunchKind.EXPORTED_ACTIVITY_ONLY,
            )
        }

        val launchKind = bestCandidate?.launchKind ?: AppLaunchKind.NONE
        val label = runCatching {
            appInfo.loadLabel(packageManager).toString().trim()
        }.getOrNull().orEmpty().ifEmpty { packageName }

        val appType = AppCatalogMerger.resolveAppType(
            isSystemFlag = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            isUpdatedSystemFlag = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
        )

        return InstalledApp(
            packageName = packageName,
            launchActivityName = bestCandidate?.activityName,
            defaultLabel = label,
            appType = appType,
            launchKind = launchKind,
            exportedActivityCount = exportedCount,
            isLaunchable = launchKind != AppLaunchKind.NONE,
            versionName = packageInfo.versionName,
            firstInstallTime = packageInfo.firstInstallTime,
            lastUpdateTime = packageInfo.lastUpdateTime,
            isSelf = packageName == selfPackage,
        )
    }

    override suspend fun loadPackageComponents(packageName: String): PackageComponents =
        withContext(Dispatchers.IO) {
            val flags = PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.MATCH_DISABLED_COMPONENTS
            val packageInfo = getPackageInfoCompat(packageName, flags)
                ?: return@withContext PackageComponents(packageName, emptyList(), emptyList())

            val launcherClasses = queryComponentNames(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
            )
            val mainClasses = queryComponentNames(
                Intent(Intent.ACTION_MAIN).setPackage(packageName)
            )

            val activities = packageInfo.activities.orEmpty().map { activityInfo ->
                val className = activityInfo.name
                val rawLabel = runCatching {
                    activityInfo.loadLabel(packageManager)?.toString()?.trim()
                }.getOrNull().orEmpty()
                ComponentEntry(
                    className = className,
                    simpleName = AppCatalogMerger.extractSimpleName(className),
                    label = rawLabel.ifEmpty { AppCatalogMerger.extractSimpleName(className) },
                    isExported = activityInfo.exported,
                    isEnabled = isComponentEnabled(activityInfo.enabled, activityInfo.packageName, className),
                    requiredPermission = activityInfo.permission,
                    hasMainAction = className in mainClasses,
                    isLauncher = className in launcherClasses,
                )
            }

            val services = packageInfo.services.orEmpty().map { serviceInfo ->
                val className = serviceInfo.name
                val rawLabel = runCatching {
                    serviceInfo.loadLabel(packageManager)?.toString()?.trim()
                }.getOrNull().orEmpty()
                ComponentEntry(
                    className = className,
                    simpleName = AppCatalogMerger.extractSimpleName(className),
                    label = rawLabel.ifEmpty { AppCatalogMerger.extractSimpleName(className) },
                    isExported = serviceInfo.exported,
                    isEnabled = isComponentEnabled(serviceInfo.enabled, serviceInfo.packageName, className),
                    requiredPermission = serviceInfo.permission,
                    hasMainAction = false,
                    isLauncher = false,
                )
            }

            PackageComponents(
                packageName = packageName,
                activities = AppCatalogMerger.sortComponents(activities),
                services = AppCatalogMerger.sortComponents(services),
            )
        }

    override fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun collectLaunchCandidates(): Map<String, LaunchCandidate> {
        val merged = LinkedHashMap<String, LaunchCandidate>()

        fun mergeIntent(intent: Intent, kind: AppLaunchKind) {
            queryIntentActivitiesCompat(intent).forEach { resolveInfo ->
                val activity = resolveInfo.activityInfo ?: return@forEach
                if (!activity.enabled) return@forEach
                val candidate = LaunchCandidate(
                    packageName = activity.packageName,
                    activityName = activity.name,
                    launchKind = kind,
                )
                merged[activity.packageName] =
                    AppCatalogMerger.pickBestCandidate(merged[activity.packageName], candidate)
            }
        }

        // 1. 标准桌面入口
        mergeIntent(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            AppLaunchKind.STANDARD,
        )
        // 2. VR / TV 专属入口，兼容头显侧载或被系统默认桌面隐藏的应用
        mergeIntent(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            AppLaunchKind.LEANBACK_OR_VR,
        )
        mergeIntent(
            Intent(Intent.ACTION_MAIN).addCategory(CATEGORY_VR_OCULUS),
            AppLaunchKind.LEANBACK_OR_VR,
        )
        mergeIntent(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_INFO),
            AppLaunchKind.LEANBACK_OR_VR,
        )
        // 3. 声明 ACTION_MAIN 但未带桌面 Category 的入口
        mergeIntent(Intent(Intent.ACTION_MAIN), AppLaunchKind.MAIN_NO_LAUNCHER)

        return merged
    }

    private suspend fun loadAllPackagesWithActivities(): List<PackageInfo> {
        // 优先批量拉取 PackageInfo；若系统 Binder 事务过大则自动回退有限并发逐包拉取
        return runCatching {
            getInstalledPackagesCompat(PackageManager.GET_ACTIVITIES)
        }.getOrElse {
            val apps = getInstalledApplicationsCompat()
            if (apps.isEmpty()) return emptyList()
            val chunkSize = ((apps.size + SCAN_WORKER_COUNT - 1) / SCAN_WORKER_COUNT).coerceAtLeast(1)
            coroutineScope {
                apps.chunked(chunkSize)
                    .map { chunk ->
                        async(Dispatchers.IO) {
                            chunk.mapNotNull { appInfo ->
                                getPackageInfoCompat(appInfo.packageName, PackageManager.GET_ACTIVITIES)
                            }
                        }
                    }
                    .flatMap { it.await() }
            }
        }
    }

    private fun queryComponentNames(intent: Intent): Set<String> =
        queryIntentActivitiesCompat(intent)
            .mapNotNull { it.activityInfo?.name }
            .toSet()

    private fun isComponentEnabled(
        manifestEnabled: Boolean,
        packageName: String,
        className: String,
    ): Boolean {
        val state = runCatching {
            packageManager.getComponentEnabledSetting(
                android.content.ComponentName(packageName, className)
            )
        }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> manifestEnabled
        }
    }

    private fun ActivityInfo.isDirectlyExported(): Boolean =
        exported && enabled && permission.isNullOrBlank()

    private fun queryIntentActivitiesCompat(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

    private fun getInstalledPackagesCompat(flags: Int): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledPackages(flags)
        }

    private fun getInstalledApplicationsCompat(): List<ApplicationInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledApplications(0)
        }

    private fun getPackageInfoCompat(packageName: String, flags: Int): PackageInfo? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, flags)
            }
        }.getOrNull()

    private companion object {
        const val CATEGORY_VR_OCULUS = "com.oculus.intent.category.VR"
        const val PARALLEL_SCAN_THRESHOLD = 32
        const val SCAN_WORKER_COUNT = 4
    }
}
