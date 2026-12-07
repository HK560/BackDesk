package com.elbadaernu.vr.backdesk.core.launcher

import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult

/**
 * 负责安全启动应用、显式指定 Activity、尝试启动可导出 Service 及系统详情/卸载跳转。
 */
interface AppLauncherController {
    /** 启动应用，支持优先使用用户指定的自定义 Activity 覆盖入口 */
    fun launchApp(app: InstalledApp, overrideActivityName: String? = null): LaunchResult

    /** 通过显式 ComponentName 直接拉起指定可导出 Activity */
    fun launchActivity(packageName: String, activityClassName: String): LaunchResult

    /** 在 Android 权限与后台限制边界内尝试启动指定可导出 Service */
    fun startExportedService(packageName: String, serviceClassName: String): ServiceStartResult

    /** 打开系统应用信息详情页 */
    fun openAppDetails(packageName: String): Boolean

    /** 调起系统卸载确认界面（不允许卸载自身） */
    fun requestUninstall(packageName: String): Boolean
}
