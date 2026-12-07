package com.elbadaernu.vr.backdesk.core.catalog

import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.ComponentEntry

/**
 * 入口候选描述，用于纯逻辑层按优先级合并同一个包的多个入口。
 */
data class LaunchCandidate(
    val packageName: String,
    val activityName: String,
    val launchKind: AppLaunchKind,
)

/**
 * 纯 Kotlin 目录扫描合并与排序辅助工具，便于脱离 Android 运行时做完整单元测试。
 */
object AppCatalogMerger {

    /**
     * 判定应用属于系统应用还是用户安装应用。
     */
    fun resolveAppType(isSystemFlag: Boolean, isUpdatedSystemFlag: Boolean): AppType =
        if (isSystemFlag || isUpdatedSystemFlag) AppType.SYSTEM else AppType.USER

    /**
     * 计算入口等级优先级：数值越小优先级越高。
     */
    fun launchPriority(kind: AppLaunchKind): Int = when (kind) {
        AppLaunchKind.STANDARD -> 0
        AppLaunchKind.LEANBACK_OR_VR -> 1
        AppLaunchKind.MAIN_NO_LAUNCHER -> 2
        AppLaunchKind.EXPORTED_ACTIVITY_ONLY -> 3
        AppLaunchKind.NONE -> 4
    }

    /**
     * 按优先级合并同一个包名的多个候选启动入口。
     */
    fun pickBestCandidate(
        existing: LaunchCandidate?,
        incoming: LaunchCandidate,
    ): LaunchCandidate {
        if (existing == null) return incoming
        return if (launchPriority(incoming.launchKind) < launchPriority(existing.launchKind)) {
            incoming
        } else {
            existing
        }
    }

    /**
     * 按可调用性置顶并按入口标识与类名排序组件列表。
     */
    fun sortComponents(entries: List<ComponentEntry>): List<ComponentEntry> =
        entries.sortedWith(
            compareByDescending<ComponentEntry> { it.isDirectlyInvocable }
                .thenByDescending { it.isExported && it.isEnabled }
                .thenByDescending { it.isLauncher }
                .thenByDescending { it.hasMainAction }
                .thenBy { it.simpleName.lowercase() }
                .thenBy { it.className }
        )

    /**
     * 从完整类名提取简短类名用于展示。
     */
    fun extractSimpleName(className: String): String {
        val lastDot = className.lastIndexOf('.')
        return if (lastDot in 0 until className.lastIndex) {
            className.substring(lastDot + 1)
        } else {
            className
        }
    }
}
