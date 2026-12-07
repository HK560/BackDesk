package com.elbadaernu.vr.backdesk.core.model

/**
 * 设备上已安装应用的不可变基础快照，与具体 UI 框架完全解耦。
 */
data class InstalledApp(
    val packageName: String,
    val launchActivityName: String?,
    val defaultLabel: String,
    val appType: AppType,
    val launchKind: AppLaunchKind,
    val exportedActivityCount: Int,
    val isLaunchable: Boolean,
    val versionName: String?,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val isSelf: Boolean,
)
