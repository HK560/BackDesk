package com.elbadaernu.vr.backdesk.core.model

/**
 * 启动应用或指定 Activity 的强类型结果，不含面向用户的硬编码文案，由 UI 层映射多语言资源。
 */
sealed interface LaunchResult {
    data object Success : LaunchResult
    data object NotLaunchable : LaunchResult
    data class PermissionDenied(val requiredPermission: String? = null) : LaunchResult
    data object ComponentNotFound : LaunchResult
    data class Failed(val debugDetail: String? = null) : LaunchResult
}
