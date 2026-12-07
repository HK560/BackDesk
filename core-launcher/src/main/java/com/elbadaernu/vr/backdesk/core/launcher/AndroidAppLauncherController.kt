package com.elbadaernu.vr.backdesk.core.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult

/**
 * 基于 Android Context 与 PackageManager 的启动控制器实现。
 */
class AndroidAppLauncherController(
    private val context: Context,
    private val packageManager: PackageManager = context.packageManager,
    private val selfPackageName: String = context.packageName,
) : AppLauncherController {

    override fun launchApp(app: InstalledApp, overrideActivityName: String?): LaunchResult {
        val targetActivity = resolveTargetActivityName(app, overrideActivityName)
        if (targetActivity != null) {
            return launchActivity(app.packageName, targetActivity)
        }
        if (!app.isLaunchable) {
            return LaunchResult.NotLaunchable
        }
        val fallbackIntent = packageManager.getLaunchIntentForPackage(app.packageName)
            ?: packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: return LaunchResult.NotLaunchable
        fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return startActivitySafely(fallbackIntent)
    }

    override fun launchActivity(packageName: String, activityClassName: String): LaunchResult {
        if (packageName.isBlank() || activityClassName.isBlank()) {
            return LaunchResult.NotLaunchable
        }
        val intent = Intent().apply {
            component = ComponentName(packageName, activityClassName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return startActivitySafely(intent)
    }

    override fun startExportedService(packageName: String, serviceClassName: String): ServiceStartResult {
        if (packageName.isBlank() || serviceClassName.isBlank()) {
            return ServiceStartResult.ComponentNotFound
        }
        val intent = Intent().apply {
            component = ComponentName(packageName, serviceClassName)
        }
        return try {
            val started = context.startService(intent)
            if (started != null) ServiceStartResult.Started else ServiceStartResult.ComponentNotFound
        } catch (_: SecurityException) {
            ServiceStartResult.PermissionDenied()
        } catch (_: IllegalStateException) {
            // Android 8+ / 15 禁止对未豁免的后台服务直接调用 startService
            ServiceStartResult.BackgroundRestricted
        } catch (error: Throwable) {
            ServiceStartResult.Failed(error.message)
        }
    }

    override fun openAppDetails(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override fun requestUninstall(packageName: String): Boolean {
        if (!canRequestUninstall(packageName, selfPackageName)) return false
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun startActivitySafely(intent: Intent): LaunchResult =
        try {
            context.startActivity(intent)
            LaunchResult.Success
        } catch (_: SecurityException) {
            LaunchResult.PermissionDenied()
        } catch (_: ActivityNotFoundException) {
            LaunchResult.ComponentNotFound
        } catch (error: Throwable) {
            LaunchResult.Failed(error.message)
        }

    companion object {
        /**
         * 解析实际需要启动的 Activity 类名：用户自定义覆盖优先于扫描到的默认入口。
         */
        fun resolveTargetActivityName(
            app: InstalledApp,
            overrideActivityName: String?,
        ): String? {
            val trimmedOverride = overrideActivityName?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedOverride != null) return trimmedOverride
            return app.launchActivityName?.takeIf { it.isNotBlank() }
        }

        /**
         * 校验是否允许发起卸载请求（禁止卸载自身及空白包名）。
         */
        fun canRequestUninstall(
            packageName: String,
            selfPackageName: String,
            appType: AppType? = null,
        ): Boolean {
            if (packageName.isBlank() || packageName == selfPackageName) return false
            if (appType == AppType.SYSTEM) return false
            return true
        }
    }
}
