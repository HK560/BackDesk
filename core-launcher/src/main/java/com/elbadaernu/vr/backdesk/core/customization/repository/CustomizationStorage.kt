package com.elbadaernu.vr.backdesk.core.customization.repository

import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot

/**
 * 个性化状态持久化后端抽象，支持文件存储及内存测试替身。
 */
interface CustomizationStorage {
    suspend fun load(): LauncherStateSnapshot
    suspend fun save(snapshot: LauncherStateSnapshot)
}
