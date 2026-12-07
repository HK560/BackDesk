package com.elbadaernu.vr.backdesk.core.model

/**
 * 包内单个组件（Activity 或 Service）的按需探测结果。
 */
data class ComponentEntry(
    val className: String,
    val simpleName: String,
    val label: String,
    val isExported: Boolean,
    val isEnabled: Boolean,
    val requiredPermission: String?,
    val hasMainAction: Boolean,
    val isLauncher: Boolean,
) {
    /** 是否可直接通过普通非 Root 应用拉起（已导出、已启用且无显式权限锁） */
    val isDirectlyInvocable: Boolean
        get() = isExported && isEnabled && requiredPermission.isNullOrBlank()
}
