package com.elbadaernu.vr.backdesk.core.customization.model

import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp

/**
 * 将已安装应用基础信息与用户个性化覆盖配置合成后的最终展示条目。
 */
data class ResolvedAppItem(
    val installed: InstalledApp,
    val displayLabel: String,
    val effectiveIcon: IconSource,
    val customLaunchActivity: String?,
    val effectiveLaunchActivity: String?,
    val isEffectiveLaunchable: Boolean,
    val isPinned: Boolean,
    val isHidden: Boolean,
    val categoryIds: Set<String>,
    val lastLaunchedAt: Long,
    val launchCount: Int,
    val hasCustomName: Boolean,
    val hasCustomIcon: Boolean,
    val hasCustomLaunchActivity: Boolean,
)

data class NavCounts(
    val all: Int = 0,
    val user: Int = 0,
    val system: Int = 0,
    val pinned: Int = 0,
    val recent: Int = 0,
    val allPackages: Int = 0,
    val hidden: Int = 0,
    val byCategory: Map<String, Int> = emptyMap(),
)
