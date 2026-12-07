package com.elbadaernu.vr.backdesk.core.customization.model

import com.elbadaernu.vr.backdesk.core.model.IconSource

/**
 * 单个应用的个性化覆盖配置与使用统计。
 */
data class AppOverride(
    val packageName: String,
    val customLabel: String? = null,
    val iconSource: IconSource? = null,
    val customLaunchActivity: String? = null,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val categoryIds: Set<String> = emptySet(),
    val lastLaunchedAt: Long = 0L,
    val launchCount: Int = 0,
) {
    /**
     * 当所有字段均处于默认空状态时，可从快照中安全裁剪以减小存储体积。
     */
    fun isEmptyDefault(): Boolean =
        customLabel.isNullOrBlank() &&
            iconSource == null &&
            customLaunchActivity.isNullOrBlank() &&
            !isPinned &&
            !isHidden &&
            categoryIds.isEmpty() &&
            lastLaunchedAt == 0L &&
            launchCount == 0
}
