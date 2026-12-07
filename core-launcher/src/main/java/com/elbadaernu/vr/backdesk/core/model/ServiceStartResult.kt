package com.elbadaernu.vr.backdesk.core.model

/**
 * 尝试启动可导出 Service 的强类型结果，真实反映 Android 后台与权限安全边界。
 */
sealed interface ServiceStartResult {
    data object Started : ServiceStartResult
    data object BackgroundRestricted : ServiceStartResult
    data class PermissionDenied(val requiredPermission: String? = null) : ServiceStartResult
    data object ComponentNotFound : ServiceStartResult
    data class Failed(val debugDetail: String? = null) : ServiceStartResult
}
