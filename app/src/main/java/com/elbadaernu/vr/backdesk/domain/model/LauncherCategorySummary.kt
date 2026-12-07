package com.elbadaernu.vr.backdesk.domain.model

import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory

/**
 * 侧边栏及多分类分配视图使用的分类摘要模型。
 */
data class LauncherCategorySummary(
    val category: AppCategory,
    val appCount: Int,
)
